package io.github.nd170504.codegraph.dto.response;

import lombok.*;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RepositoryPageResponse {
    private List<RepositoryResponse> content;
    private int page;
    private int size;
    private long totalElements;
    private int totalPages;
}
