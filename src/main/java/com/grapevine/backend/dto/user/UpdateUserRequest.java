package com.grapevine.backend.dto.user;

import com.grapevine.backend.model.enums.Role;
import lombok.Data;

@Data
public class UpdateUserRequest {

    private String fullName;
    private Role role;
    private Boolean enabled;
}