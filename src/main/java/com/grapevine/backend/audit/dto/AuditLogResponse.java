package com.grapevine.backend.audit.dto;

import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@Builder
public class AuditLogResponse {

    private Long id;
    private String action;
    private String description;
    private String performedBy;
    private String performedByEmail;
    private LocalDateTime createdAt;
}