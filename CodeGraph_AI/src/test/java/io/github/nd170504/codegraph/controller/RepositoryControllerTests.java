package io.github.nd170504.codegraph.controller;

import io.github.nd170504.codegraph.config.SecurityConfig;
import io.github.nd170504.codegraph.dto.request.CreateRepositoryRequest;
import io.github.nd170504.codegraph.dto.request.UpdateRepositoryRequest;
import io.github.nd170504.codegraph.dto.response.RepositoryPageResponse;
import io.github.nd170504.codegraph.dto.response.RepositoryResponse;
import io.github.nd170504.codegraph.service.RepositoryService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Bean;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockServletContext;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.web.FilterChainProxy;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.support.AnnotationConfigWebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class RepositoryControllerTests {
    private AnnotationConfigWebApplicationContext context;
    private MockMvc mvc;
    private RepositoryService service;

    @BeforeEach
    void setup() {
        context = new AnnotationConfigWebApplicationContext();
        context.setServletContext(new MockServletContext());
        context.register(TestConfig.class);
        context.refresh();
        service = context.getBean(RepositoryService.class);
        mvc = MockMvcBuilders.webAppContextSetup(context)
                .addFilters(context.getBean(FilterChainProxy.class)).build();
    }

    @AfterEach
    void close() {
        context.close();
    }

    @Test
    void allFiveEndpointsRequireAuthentication() throws Exception {
        mvc.perform(post("/api/repositories").contentType(MediaType.APPLICATION_JSON)
                .content("{}")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/repositories")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/repositories/repo")).andExpect(status().isUnauthorized());
        mvc.perform(patch("/api/repositories/repo").contentType(MediaType.APPLICATION_JSON)
                .content("{}")).andExpect(status().isUnauthorized());
        mvc.perform(delete("/api/repositories/repo")).andExpect(status().isUnauthorized());
        verifyNoInteractions(service);
    }

    @Test
    void routesAllOperationsWithJwtSubjectAndExpectedStatuses() throws Exception {
        RepositoryResponse response = RepositoryResponse.builder().id("repo").name("Project").build();
        when(service.create(eq("owner"), any(CreateRepositoryRequest.class))).thenReturn(response);
        when(service.list("owner", 0, 20)).thenReturn(RepositoryPageResponse.builder()
                .content(List.of(response)).page(0).size(20).totalElements(1).totalPages(1).build());
        when(service.get("owner", "repo")).thenReturn(response);
        when(service.update(eq("owner"), eq("repo"), any(UpdateRepositoryRequest.class))).thenReturn(response);

        mvc.perform(post("/api/repositories").header("Authorization", "Bearer test-token")
                .contentType(MediaType.APPLICATION_JSON).content("""
                        {"name":"Project","remoteUrl":"https://github.com/acme/project"}
                        """))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.id").value("repo"));
        mvc.perform(get("/api/repositories").header("Authorization", "Bearer test-token"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content[0].id").value("repo"))
                .andExpect(jsonPath("$.totalElements").value(1));
        mvc.perform(get("/api/repositories/repo").header("Authorization", "Bearer test-token"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.name").value("Project"));
        mvc.perform(patch("/api/repositories/repo").header("Authorization", "Bearer test-token")
                .contentType(MediaType.APPLICATION_JSON).content("{\"description\":\"Updated\"}"))
                .andExpect(status().isOk());
        mvc.perform(delete("/api/repositories/repo").header("Authorization", "Bearer test-token"))
                .andExpect(status().isNoContent()).andExpect(content().string(""));
        verify(service).delete("owner", "repo");
    }

    @Test
    void validatesRequestBodiesAndPaginationTypes() throws Exception {
        mvc.perform(post("/api/repositories").header("Authorization", "Bearer test-token")
                .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\" \"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(patch("/api/repositories/repo").header("Authorization", "Bearer test-token")
                .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\" \"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/repositories").header("Authorization", "Bearer test-token")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"" + "a".repeat(256) + "\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/repositories?page=invalid").header("Authorization", "Bearer test-token"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(service);
    }

    @TestConfiguration(proxyBeanMethods = false)
    @EnableWebMvc
    @EnableWebSecurity
    @Import({SecurityConfig.class, RepositoryController.class})
    static class TestConfig {
        @Bean
        RepositoryService repositoryService() {
            return mock(RepositoryService.class);
        }

        @Bean
        JwtDecoder jwtDecoder() {
            // Only decoding is stubbed; requests still pass through the production security chain.
            return token -> Jwt.withTokenValue(token).header("alg", "HS256").subject("owner").build();
        }
    }
}
