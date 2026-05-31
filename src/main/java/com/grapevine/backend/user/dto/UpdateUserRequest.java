package com.grapevine.backend.user.dto;

import com.grapevine.backend.user.Role;

import lombok.Data;

@Data
public class UpdateUserRequest {

    private String fullName;
    private Role role;
    private Boolean enabled;
}