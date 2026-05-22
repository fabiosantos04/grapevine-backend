package com.grapevine.backend.dto.user;

import lombok.Data;

@Data
public class UpdateProfileRequest {

    private String fullName;
    private String avatar;
}