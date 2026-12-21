package io.github.nd170504.codegraph.dto.request;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UpdateRepositoryRequest {
    @Pattern(regexp = "(?s).*\\S.*", message = "Tên repository không được để trống")
    @Size(max = 255)
    private String name;

    @Size(max = 255)
    private String description;
}
