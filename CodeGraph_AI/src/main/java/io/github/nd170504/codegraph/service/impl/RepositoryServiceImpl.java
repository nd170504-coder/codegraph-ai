package io.github.nd170504.codegraph.service.impl;

import io.github.nd170504.codegraph.dto.request.CreateRepositoryRequest;
import io.github.nd170504.codegraph.dto.request.UpdateRepositoryRequest;
import io.github.nd170504.codegraph.dto.response.RepositoryPageResponse;
import io.github.nd170504.codegraph.dto.response.RepositoryResponse;
import io.github.nd170504.codegraph.entity.Repository;
import io.github.nd170504.codegraph.entity.User;
import io.github.nd170504.codegraph.repository.RepositoryRepository;
import io.github.nd170504.codegraph.repository.UserRepository;
import io.github.nd170504.codegraph.service.RepositoryService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class RepositoryServiceImpl implements RepositoryService {
    private final RepositoryRepository repositoryRepository;
    private final UserRepository userRepository;
    private final String localRoot;
    private final Set<String> allowedRemoteHosts;

    public RepositoryServiceImpl(RepositoryRepository repositoryRepository, UserRepository userRepository,
                                 @Value("${app.repositories.local-root}") String localRoot,
                                 @Value("${app.repositories.allowed-remote-hosts}") String allowedRemoteHosts) {
        this.repositoryRepository = repositoryRepository;
        this.userRepository = userRepository;
        this.localRoot = localRoot;
        this.allowedRemoteHosts = Arrays.stream(allowedRemoteHosts.split(","))
                .map(String::trim).map(host -> host.toLowerCase(Locale.ROOT))
                .filter(host -> !host.isEmpty()).collect(Collectors.toSet());
    }

    @Override
    @Transactional
    public RepositoryResponse create(String userId, CreateRepositoryRequest request) {
        User user = requireUser(userId);
        String localPath = trimToNull(request.getLocalPath());
        String remoteUrl = trimToNull(request.getRemoteUrl());
        if ((localPath == null) == (remoteUrl == null)) {
            throw badRequest("Cần cung cấp đúng một nguồn: localPath hoặc remoteUrl");
        }
        if (localPath != null) {
            localPath = validateLocalPath(localPath);
        } else {
            validateRemoteUrl(remoteUrl);
        }
        Repository repository = Repository.builder()
                .user(user)
                .name(request.getName().trim())
                .description(trimToNull(request.getDescription()))
                .localPath(localPath)
                .remoteUrl(remoteUrl)
                .build();
        return toResponse(repositoryRepository.saveAndFlush(repository));
    }

    @Override
    public RepositoryPageResponse list(String userId, int page, int size) {
        requireUser(userId);
        if (page < 0 || size < 1 || size > 100) {
            throw badRequest("page phải >= 0, size phải từ 1 đến 100");
        }
        var result = repositoryRepository.findAllByUser_Id(userId,
                PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt", "id")));
        return RepositoryPageResponse.builder()
                .content(result.getContent().stream().map(this::toResponse).toList())
                .page(result.getNumber()).size(result.getSize())
                .totalElements(result.getTotalElements()).totalPages(result.getTotalPages())
                .build();
    }

    @Override
    public RepositoryResponse get(String userId, String id) {
        requireUser(userId);
        return toResponse(requireOwnedRepository(userId, id));
    }

    @Override
    @Transactional
    public RepositoryResponse update(String userId, String id, UpdateRepositoryRequest request) {
        requireUser(userId);
        Repository repository = requireOwnedRepository(userId, id);
        // Null/omitted fields stay unchanged; an empty description clears it.
        if (request.getName() != null) {
            repository.setName(request.getName().trim());
        }
        if (request.getDescription() != null) {
            repository.setDescription(trimToNull(request.getDescription()));
        }
        return toResponse(repositoryRepository.saveAndFlush(repository));
    }

    @Override
    @Transactional
    public void delete(String userId, String id) {
        requireUser(userId);
        repositoryRepository.delete(requireOwnedRepository(userId, id));
        repositoryRepository.flush();
    }

    private User requireUser(String userId) {
        return userRepository.findById(userId).filter(User::isEnabled)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED, "Thông tin đăng nhập không hợp lệ"));
    }

    private Repository requireOwnedRepository(String userId, String id) {
        return repositoryRepository.findByIdAndUser_Id(id, userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Không tìm thấy repository"));
    }

    private String validateLocalPath(String value) {
        try {
            Path requested = Path.of(value);
            if (!requested.isAbsolute()) {
                throw badRequest("localPath phải là đường dẫn tuyệt đối trên máy backend");
            }
            Path root = Path.of(localRoot).toRealPath();
            Path resolved = requested.toRealPath();
            if (!resolved.startsWith(root) || !Files.isDirectory(resolved) || !Files.isReadable(resolved)) {
                throw badRequest("localPath phải là thư mục đọc được trong vùng mã nguồn cho phép");
            }
            if (resolved.toString().length() > 255) {
                throw badRequest("localPath sau khi chuẩn hóa không được vượt quá 255 ký tự");
            }
            return resolved.toString();
        } catch (IOException | InvalidPathException | SecurityException exception) {
            throw badRequest("Không thể truy cập localPath hoặc thư mục gốc được cấu hình");
        }
    }

    private void validateRemoteUrl(String value) {
        try {
            URI uri = new URI(value);
            if (!"https".equalsIgnoreCase(uri.getScheme()) || uri.getHost() == null
                    || !allowedRemoteHosts.contains(uri.getHost().toLowerCase(Locale.ROOT))
                    || uri.getRawUserInfo() != null || uri.getRawQuery() != null || uri.getRawFragment() != null
                    || (uri.getPort() != -1 && uri.getPort() != 443)
                    || uri.getPath() == null || uri.getPath().isBlank() || "/".equals(uri.getPath())) {
                throw badRequest("remoteUrl phải là URL HTTPS của repository trên Git host được cho phép");
            }
        } catch (URISyntaxException exception) {
            throw badRequest("remoteUrl không hợp lệ");
        }
    }

    private String trimToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }

    private RepositoryResponse toResponse(Repository repository) {
        return RepositoryResponse.builder()
                .id(repository.getId()).name(repository.getName()).description(repository.getDescription())
                .localPath(repository.getLocalPath()).remoteUrl(repository.getRemoteUrl())
                .createdAt(repository.getCreatedAt()).updatedAt(repository.getUpdatedAt())
                .build();
    }
}
