package com.grapevine.backend.audit;

import com.grapevine.backend.audit.dto.AuditLogResponse;
import com.grapevine.backend.user.User;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AuditLogService {

    private final AuditLogRepository auditLogRepository;

    public void record(String action, String description) {
        record(action, description, currentUserOrNull());
    }

    public void record(String action, String description, User user) {
        AuditLog log = AuditLog.builder()
                .action(action)
                .description(description)
                .performedBy(user != null ? user.getFullName() : "Sistema")
                .performedByEmail(user != null ? user.getEmail() : null)
                .createdAt(LocalDateTime.now())
                .build();

        auditLogRepository.save(log);
    }

    public List<AuditLogResponse> findAll(String action, String from, String to) {

        LocalDateTime rangeStart = (from != null && !from.isBlank())
                ? LocalDate.parse(from).atStartOfDay() : null;

        LocalDateTime rangeEnd = (to != null && !to.isBlank())
                ? LocalDate.parse(to).atTime(23, 59, 59) : null;

        return auditLogRepository.findAllByOrderByCreatedAtDesc().stream()
                .filter(l -> action == null || action.isBlank() || l.getAction().equalsIgnoreCase(action))
                .filter(l -> rangeStart == null || !l.getCreatedAt().isBefore(rangeStart))
                .filter(l -> rangeEnd == null || !l.getCreatedAt().isAfter(rangeEnd))
                .map(this::toResponse)
                .toList();
    }

    private User currentUserOrNull() {
        try {
            Object principal = SecurityContextHolder.getContext().getAuthentication().getPrincipal();
            return principal instanceof User ? (User) principal : null;
        } catch (Exception e) {
            return null;
        }
    }

    private AuditLogResponse toResponse(AuditLog l) {
        return AuditLogResponse.builder()
                .id(l.getId())
                .action(l.getAction())
                .description(l.getDescription())
                .performedBy(l.getPerformedBy())
                .performedByEmail(l.getPerformedByEmail())
                .createdAt(l.getCreatedAt())
                .build();
    }
}