package com.nightwatch.resource;

import com.nightwatch.resource.dto.AssignOwnerRequest;
import com.nightwatch.resource.dto.ResourceView;
import com.nightwatch.resource.dto.UpsertResourceRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/resources")
public class ResourceController {

    private final ResourceService resourceService;

    public ResourceController(ResourceService resourceService) {
        this.resourceService = resourceService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'ENGINEER', 'VIEWER')")
    public List<ResourceView> listResources() {
        return resourceService.listResources();
    }

    @GetMapping("/{resourceId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'ENGINEER', 'VIEWER')")
    public ResourceView getResource(@PathVariable String resourceId) {
        return resourceService.getResource(resourceId);
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ResourceView> upsertResource(
            @Valid @RequestBody UpsertResourceRequest request,
            Authentication authentication
    ) {
        ResourceView saved = resourceService.upsertResource(request, authentication.getName());
        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }

    @PostMapping("/{resourceId}/owners")
    @PreAuthorize("hasRole('ADMIN')")
    public ResourceView assignOwner(
            @PathVariable String resourceId,
            @Valid @RequestBody AssignOwnerRequest request,
            Authentication authentication
    ) {
        return resourceService.assignOwner(resourceId, request.userId(), request.ownershipRole(), authentication.getName());
    }

    @DeleteMapping("/{resourceId}/owners/{userId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResourceView removeOwner(
            @PathVariable String resourceId,
            @PathVariable String userId,
            Authentication authentication
    ) {
        return resourceService.removeOwner(resourceId, userId, authentication.getName());
    }
}
