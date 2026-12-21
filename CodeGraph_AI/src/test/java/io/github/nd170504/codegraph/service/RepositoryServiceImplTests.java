package io.github.nd170504.codegraph.service;

import io.github.nd170504.codegraph.dto.request.CreateRepositoryRequest;
import io.github.nd170504.codegraph.dto.request.UpdateRepositoryRequest;
import io.github.nd170504.codegraph.entity.Repository;
import io.github.nd170504.codegraph.entity.User;
import io.github.nd170504.codegraph.repository.RepositoryRepository;
import io.github.nd170504.codegraph.repository.UserRepository;
import io.github.nd170504.codegraph.service.impl.RepositoryServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class RepositoryServiceImplTests {
    @TempDir
    Path temp;
    private RepositoryRepository repositories;
    private UserRepository users;
    private RepositoryService service;
    private Path root;

    @BeforeEach
    void setup() throws Exception {
        root = Files.createDirectory(temp.resolve("allowed"));
        repositories = mock(RepositoryRepository.class);
        users = mock(UserRepository.class);
        when(users.findById("owner")).thenReturn(Optional.of(
                User.builder().id("owner").enabled(true).build()));
        service = new RepositoryServiceImpl(repositories, users, root.toString(), "github.com");
    }

    @Test
    void createsRemoteWithAuthenticatedOwnerAndTrimmedMetadata() {
        when(repositories.saveAndFlush(any())).thenAnswer(invocation -> {
            Repository saved = invocation.getArgument(0);
            assertEquals("owner", saved.getUser().getId());
            saved.setId("repo");
            return saved;
        });
        var result = service.create("owner", CreateRepositoryRequest.builder()
                .name(" Project ").description(" Description ")
                .remoteUrl(" https://github.com/acme/project.git ").build());
        assertEquals("repo", result.getId());
        assertEquals("Project", result.getName());
        assertEquals("Description", result.getDescription());
        assertNull(result.getLocalPath());
        assertEquals("https://github.com/acme/project.git", result.getRemoteUrl());
    }

    @Test
    void createsLocalWithCanonicalPath() throws Exception {
        Path project = Files.createDirectory(root.resolve("project"));
        when(repositories.saveAndFlush(any())).thenAnswer(invocation -> invocation.getArgument(0));
        var result = service.create("owner", CreateRepositoryRequest.builder()
                .name("Project").localPath(project.toString()).build());
        assertEquals(project.toRealPath().toString(), result.getLocalPath());
        assertNull(result.getRemoteUrl());
    }

    @Test
    void rejectsMissingOrMultipleSources() {
        assertBadRequest(() -> service.create("owner", CreateRepositoryRequest.builder().name("Project").build()));
        assertBadRequest(() -> service.create("owner", CreateRepositoryRequest.builder().name("Project")
                .localPath(root.toString()).remoteUrl("https://github.com/acme/project").build()));
        verifyNoInteractions(repositories);
    }

    @Test
    void rejectsLocalOutsideRootMissingDirectoryAndFile() throws Exception {
        Path outside = Files.createDirectory(temp.resolve("outside"));
        Path file = Files.createFile(root.resolve("file.java"));
        for (String path : List.of(outside.toString(), root.resolve("missing").toString(),
                file.toString(), "relative/path", root.resolve("../outside").toString())) {
            assertBadRequest(() -> service.create("owner", CreateRepositoryRequest.builder()
                    .name("Project").localPath(path).build()));
        }
        verifyNoInteractions(repositories);
    }

    @ParameterizedTest
    @ValueSource(strings = {"http://github.com/acme/repo", "https://evil.example/acme/repo",
            "https://github.com.evil.example/acme/repo", "https://user:secret@github.com/acme/repo",
            "https://github.com", "https://github.com/", "https://github.com/acme/repo?token=secret",
            "https://github.com/acme/repo#branch", "https://github.com:8443/acme/repo", "not a url"})
    void rejectsInvalidRemoteUrls(String url) {
        assertBadRequest(() -> service.create("owner", CreateRepositoryRequest.builder()
                .name("Project").remoteUrl(url).build()));
        verifyNoInteractions(repositories);
    }

    @Test
    void listsOnlyCurrentUsersRepositoriesWithPagination() {
        when(repositories.findAllByUser_Id(eq("owner"), any(Pageable.class))).thenReturn(
                new PageImpl<>(List.of(Repository.builder().id("repo").name("Project").build()),
                        PageRequest.of(0, 20), 1));
        var result = service.list("owner", 0, 20);
        assertEquals(1, result.getTotalElements());
        assertEquals("repo", result.getContent().getFirst().getId());
        verify(repositories).findAllByUser_Id(eq("owner"), argThat(page -> page.getPageSize() == 20
                && page.getSort().getOrderFor("createdAt").isDescending()));
    }

    @Test
    void rejectsInvalidPagination() {
        assertBadRequest(() -> service.list("owner", -1, 20));
        assertBadRequest(() -> service.list("owner", 0, 0));
        assertBadRequest(() -> service.list("owner", 0, 101));
        verifyNoInteractions(repositories);
    }

    @Test
    void getsOwnedRepository() {
        when(repositories.findByIdAndUser_Id("repo", "owner"))
                .thenReturn(Optional.of(Repository.builder().id("repo").name("Project").build()));
        assertEquals("Project", service.get("owner", "repo").getName());
    }

    @Test
    void hidesMissingOrOtherUsersRepositoryForReadUpdateAndDelete() {
        when(repositories.findByIdAndUser_Id("other-repo", "owner")).thenReturn(Optional.empty());
        for (Runnable action : List.<Runnable>of(
                () -> service.get("owner", "other-repo"),
                () -> service.update("owner", "other-repo", new UpdateRepositoryRequest()),
                () -> service.delete("owner", "other-repo"))) {
            assertEquals(HttpStatus.NOT_FOUND, assertThrows(ResponseStatusException.class, action::run).getStatusCode());
        }
        verify(repositories, never()).saveAndFlush(any());
        verify(repositories, never()).delete(any(Repository.class));
    }

    @Test
    void patchPreservesOmittedFieldsAndCanClearDescription() {
        Repository repo = Repository.builder().id("repo").name("Before").description("Description")
                .remoteUrl("https://github.com/acme/project").build();
        when(repositories.findByIdAndUser_Id("repo", "owner")).thenReturn(Optional.of(repo));
        when(repositories.saveAndFlush(any())).thenAnswer(invocation -> invocation.getArgument(0));
        var renamed = service.update("owner", "repo", UpdateRepositoryRequest.builder().name(" After ").build());
        assertEquals("After", renamed.getName());
        assertEquals("Description", renamed.getDescription());
        var cleared = service.update("owner", "repo", UpdateRepositoryRequest.builder().description(" ").build());
        assertEquals("After", cleared.getName());
        assertNull(cleared.getDescription());
        assertEquals("https://github.com/acme/project", cleared.getRemoteUrl());
    }

    @Test
    void deletionLeavesLocalSourceUntouched() throws Exception {
        Path project = Files.createDirectory(root.resolve("project"));
        Path source = Files.writeString(project.resolve("Main.java"), "class Main {}");
        Repository repo = Repository.builder().id("repo").localPath(project.toString()).build();
        when(repositories.findByIdAndUser_Id("repo", "owner")).thenReturn(Optional.of(repo));
        service.delete("owner", "repo");
        verify(repositories).delete(repo);
        verify(repositories).flush();
        assertTrue(Files.exists(source));
    }

    @Test
    void rejectsDisabledAndDeletedUsers() {
        when(users.findById("owner")).thenReturn(Optional.of(User.builder().enabled(false).build()));
        assertEquals(HttpStatus.UNAUTHORIZED, assertThrows(ResponseStatusException.class,
                () -> service.list("owner", 0, 20)).getStatusCode());
        when(users.findById("owner")).thenReturn(Optional.empty());
        assertEquals(HttpStatus.UNAUTHORIZED, assertThrows(ResponseStatusException.class,
                () -> service.get("owner", "repo")).getStatusCode());
        verifyNoInteractions(repositories);
    }

    private void assertBadRequest(Runnable action) {
        assertEquals(HttpStatus.BAD_REQUEST,
                assertThrows(ResponseStatusException.class, action::run).getStatusCode());
    }
}
