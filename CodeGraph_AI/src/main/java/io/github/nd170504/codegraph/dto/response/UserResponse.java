package io.github.nd170504.codegraph.dto.response;

import io.github.nd170504.codegraph.enums.Role;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserResponse {

    private String id;
    private String email;
    private String displayName;
    private Role role;

}
