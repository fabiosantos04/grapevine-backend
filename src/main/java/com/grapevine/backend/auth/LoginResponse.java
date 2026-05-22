package com.grapevine.backend.auth;

import com.grapevine.backend.model.enums.Role;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class LoginResponse {

    private String token;
    private Long id;
    private String fullName;
    private String email;
    private Role role;
    private Boolean mustChangePassword;
}