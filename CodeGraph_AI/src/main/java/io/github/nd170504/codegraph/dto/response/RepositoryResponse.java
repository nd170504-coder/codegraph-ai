package io.github.nd170504.codegraph.dto.response;

import lombok.*;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RepositoryResponse {
    private String id;
    private String name;
    private String description;
    private String localPath;
    private String remoteUrl;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
