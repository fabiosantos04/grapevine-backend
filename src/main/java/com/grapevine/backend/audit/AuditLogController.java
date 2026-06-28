package com.grapevine.backend.audit;

import com.grapevine.backend.audit.dto.AuditLogResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/audit-logs")
@RequiredArgsConstructor
public class AuditLogController {

    private final AuditLogService auditLogService;

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'SOFTWARE_ENGINEER')")
    public List<AuditLogResponse> findAll(@RequestParam(required = false) String action,
                                          @RequestParam(required = false) String from,
                                          @RequestParam(required = false) String to) {
        return auditLogService.findAll(action, from, to);
    }
}