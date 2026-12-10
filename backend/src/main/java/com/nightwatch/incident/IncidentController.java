package com.nightwatch.incident;

import com.nightwatch.common.PageResponse;
import com.nightwatch.common.Severity;
import com.nightwatch.incident.dto.AcknowledgeIncidentRequest;
import com.nightwatch.incident.dto.IncidentDetailResponse;
import com.nightwatch.incident.dto.IncidentRecord;
import com.nightwatch.incident.dto.IncidentSummaryResponse;
import com.nightwatch.incident.dto.ResolveIncidentRequest;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/incidents")
public class IncidentController {

    private final IncidentService incidentService;

    public IncidentController(IncidentService incidentService) {
        this.incidentService = incidentService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'ENGINEER', 'VIEWER')")
    public PageResponse<IncidentStore.StatusBucketItem> listIncidents(
            @RequestParam(required = false) IncidentStatus status,
            @RequestParam(required = false) Severity severity,
            @RequestParam(required = false) String resourceId,
            @RequestParam(required = false) String assignedTo,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return incidentService.listIncidents(status, severity, resourceId, assignedTo, search, page, size);
    }

    @GetMapping("/summary")
    @PreAuthorize("hasAnyRole('ADMIN', 'ENGINEER', 'VIEWER')")
    public IncidentSummaryResponse getSummary() {
        return incidentService.getSummary();
    }

    @GetMapping("/{incidentId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'ENGINEER', 'VIEWER')")
    public IncidentDetailResponse getIncident(@PathVariable String incidentId) {
        return incidentService.getIncidentDetail(incidentId);
    }

    @PostMapping("/{incidentId}/acknowledge")
    @PreAuthorize("hasAnyRole('ADMIN', 'ENGINEER')")
    public IncidentRecord acknowledge(
            @PathVariable String incidentId,
            @Valid @RequestBody(required = false) AcknowledgeIncidentRequest request,
            Authentication authentication
    ) {
        String note = request == null ? null : request.note();
        return incidentService.acknowledge(incidentId, authentication.getName(), note);
    }

    @PostMapping("/{incidentId}/resolve")
    @PreAuthorize("hasAnyRole('ADMIN', 'ENGINEER')")
    public IncidentRecord resolve(
            @PathVariable String incidentId,
            @Valid @RequestBody ResolveIncidentRequest request,
            Authentication authentication
    ) {
        return incidentService.resolve(incidentId, authentication.getName(), request.resolutionSummary());
    }
}
