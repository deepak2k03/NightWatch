package com.nightwatch.incident;

import com.nightwatch.incident.dto.IncidentRecord;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/internal/v1")
public class InternalContextController {

    private final IncidentService incidentService;

    public InternalContextController(IncidentService incidentService) {
        this.incidentService = incidentService;
    }

    @GetMapping("/incidents/{incidentId}")
    public IncidentRecord getIncidentForAgent(@PathVariable String incidentId) {
        return incidentService.getIncidentRecord(incidentId);
    }

    @GetMapping("/resources/{resourceId}/incidents")
    public List<IncidentStore.StatusBucketItem> getResourceIncidentHistory(
            @PathVariable String resourceId,
            @RequestParam(defaultValue = "5") int limit
    ) {
        return incidentService.getRecentIncidentsForResource(resourceId, limit);
    }
}
