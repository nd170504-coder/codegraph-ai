package io.github.nd170504.codegraph.service;

import io.github.nd170504.codegraph.dto.request.CreateRepositoryRequest;
import io.github.nd170504.codegraph.dto.request.UpdateRepositoryRequest;
import io.github.nd170504.codegraph.dto.response.RepositoryPageResponse;
import io.github.nd170504.codegraph.dto.response.RepositoryResponse;

public interface RepositoryService {
    RepositoryResponse create(String userId, CreateRepositoryRequest request);
    RepositoryPageResponse list(String userId, int page, int size);
    RepositoryResponse get(String userId, String id);
    RepositoryResponse update(String userId, String id, UpdateRepositoryRequest request);
    void delete(String userId, String id);
}
