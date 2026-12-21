package io.github.nd170504.codegraph.controller;

import io.github.nd170504.codegraph.dto.request.CreateRepositoryRequest;
import io.github.nd170504.codegraph.dto.request.UpdateRepositoryRequest;
import io.github.nd170504.codegraph.dto.response.RepositoryPageResponse;
import io.github.nd170504.codegraph.dto.response.RepositoryResponse;
import io.github.nd170504.codegraph.service.RepositoryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Repositories", description = "Quản lý repository của tài khoản hiện tại")
@SecurityRequirement(name = "bearerAuth")
@RestController
@RequestMapping("/api/repositories")
@RequiredArgsConstructor
public class RepositoryController {
    private final RepositoryService repositoryService;

    @Operation(summary = "Thêm repository từ đường dẫn local hoặc URL Git")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RepositoryResponse create(@AuthenticationPrincipal Jwt jwt,
                                     @Valid @RequestBody CreateRepositoryRequest request) {
        return repositoryService.create(jwt.getSubject(), request);
    }

    @Operation(summary = "Danh sách repository của tài khoản hiện tại")
    @GetMapping
    public RepositoryPageResponse list(@AuthenticationPrincipal Jwt jwt,
                                       @RequestParam(defaultValue = "0") int page,
                                       @RequestParam(defaultValue = "20") int size) {
        return repositoryService.list(jwt.getSubject(), page, size);
    }

    @Operation(summary = "Chi tiết repository")
    @GetMapping("/{id}")
    public RepositoryResponse get(@AuthenticationPrincipal Jwt jwt, @PathVariable String id) {
        return repositoryService.get(jwt.getSubject(), id);
    }

    @Operation(summary = "Cập nhật tên và mô tả repository")
    @PatchMapping("/{id}")
    public RepositoryResponse update(@AuthenticationPrincipal Jwt jwt, @PathVariable String id,
                                     @Valid @RequestBody UpdateRepositoryRequest request) {
        return repositoryService.update(jwt.getSubject(), id, request);
    }

    @Operation(summary = "Xóa repository và dữ liệu liên quan, giữ nguyên mã nguồn trên đĩa")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal Jwt jwt, @PathVariable String id) {
        repositoryService.delete(jwt.getSubject(), id);
    }
}
