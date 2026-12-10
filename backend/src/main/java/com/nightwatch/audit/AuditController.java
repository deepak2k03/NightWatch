package com.nightwatch.audit;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;

@RestController
@RequestMapping("/api/v1/audit-logs")
public class AuditController {

    private final AuditService auditService;

    public AuditController(AuditService auditService) {
        this.auditService = auditService;
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public List<AuditService.AuditLogDto> getAuditLogs(
            @RequestParam(required = false) String date,
            @RequestParam(defaultValue = "50") int limit
    ) {
        String bucketDate = (date == null || date.isBlank())
                ? LocalDate.now(ZoneOffset.UTC).toString()
                : date.trim();
        return auditService.getAuditLogsForDay(bucketDate, limit);
    }
}
