package com.nightwatch.resource;

import com.nightwatch.audit.AuditService;
import com.nightwatch.common.ResourceNotFoundException;
import com.nightwatch.resource.dto.ResourceView;
import com.nightwatch.resource.dto.UpsertResourceRequest;
import com.nightwatch.user.UserService;
import com.nightwatch.user.UserStore;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class ResourceService {

    private final ResourceStore resourceStore;
    private final UserService userService;
    private final AuditService auditService;

    public ResourceService(
            ResourceStore resourceStore,
            UserService userService,
            AuditService auditService
    ) {
        this.resourceStore = resourceStore;
        this.userService = userService;
        this.auditService = auditService;
    }

    public List<ResourceView> listResources() {
        return resourceStore.findAll().stream()
                .map(this::toView)
                .sorted(Comparator.comparing(ResourceView::resourceId))
                .toList();
    }

    public ResourceView getResource(String resourceId) {
        ResourceStore.ResourceEntity entity = resourceStore.findById(resourceId)
                .orElseThrow(() -> new ResourceNotFoundException("Resource not found: " + resourceId));
        return toView(entity);
    }

    public ResourceView upsertResource(UpsertResourceRequest req, String actor) {
        Instant now = Instant.now();
        Optional<ResourceStore.ResourceEntity> existing = resourceStore.findById(req.resourceId());
        Instant createdAt = existing.map(ResourceStore.ResourceEntity::createdAt).orElse(now);
        String health = (req.healthStatus() == null || req.healthStatus().isBlank())
                ? existing.map(ResourceStore.ResourceEntity::healthStatus).orElse("UNKNOWN")
                : req.healthStatus().trim().toUpperCase();

        ResourceStore.ResourceEntity entity = new ResourceStore.ResourceEntity(
                req.resourceId().trim(),
                req.name().trim(),
                req.resourceType().trim().toUpperCase(),
                req.environment().trim().toLowerCase(),
                req.hostAddress().trim(),
                health,
                req.metadata() == null ? Map.of() : req.metadata(),
                createdAt,
                now
        );
        resourceStore.saveResource(entity);
        auditService.recordEvent(
                "ADMIN-RES-" + entity.resourceId(),
                existing.isPresent() ? "RESOURCE_UPDATED" : "RESOURCE_CREATED",
                actor,
                null,
                null,
                "Saved resource " + entity.resourceId() + " (" + entity.resourceType() + ")"
        );
        return toView(entity);
    }

    public ResourceView assignOwner(String resourceId, String userId, String ownershipRole, String actor) {
        resourceStore.findById(resourceId)
                .orElseThrow(() -> new ResourceNotFoundException("Resource not found: " + resourceId));
        UserStore.UserEntity user = userService.findEntityById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + userId));
        if (!user.active()) {
            throw new IllegalArgumentException("Cannot assign inactive user as resource owner: " + userId);
        }
        resourceStore.saveOwner(resourceId, userId, ownershipRole.toUpperCase(), Instant.now());
        auditService.recordEvent(
                "ADMIN-RES-" + resourceId,
                "RESOURCE_OWNER_ASSIGNED",
                actor,
                null,
                ownershipRole,
                "Assigned user=" + user.email() + " (" + ownershipRole + ") to resource=" + resourceId
        );
        return getResource(resourceId);
    }

    public ResourceView removeOwner(String resourceId, String userId, String actor) {
        resourceStore.findById(resourceId)
                .orElseThrow(() -> new ResourceNotFoundException("Resource not found: " + resourceId));
        resourceStore.removeOwner(resourceId, userId);
        auditService.recordEvent(
                "ADMIN-RES-" + resourceId,
                "RESOURCE_OWNER_REMOVED",
                actor,
                null,
                null,
                "Removed owner userId=" + userId + " from resource=" + resourceId
        );
        return getResource(resourceId);
    }

    public Optional<String> findPrimaryOwnerId(String resourceId) {
        List<ResourceStore.ResourceOwnerEntity> owners = resourceStore.findOwners(resourceId);
        if (owners.isEmpty()) {
            return Optional.empty();
        }
        return owners.stream()
                .filter(o -> "PRIMARY".equalsIgnoreCase(o.ownershipRole()))
                .map(ResourceStore.ResourceOwnerEntity::userId)
                .findFirst()
                .or(() -> Optional.of(owners.get(0).userId()));
    }

    private ResourceView toView(ResourceStore.ResourceEntity entity) {
        List<ResourceView.ResourceOwnerView> ownerViews = resourceStore.findOwners(entity.resourceId()).stream()
                .map(owner -> {
                    Optional<UserStore.UserEntity> userOpt = userService.findEntityById(owner.userId());
                    return new ResourceView.ResourceOwnerView(
                            owner.userId(),
                            userOpt.map(UserStore.UserEntity::email).orElse("unknown"),
                            userOpt.map(UserStore.UserEntity::fullName).orElse("Unknown User"),
                            owner.ownershipRole(),
                            owner.assignedAt()
                    );
                })
                .toList();
        return new ResourceView(
                entity.resourceId(),
                entity.name(),
                entity.resourceType(),
                entity.environment(),
                entity.hostAddress(),
                entity.healthStatus(),
                entity.metadata(),
                entity.createdAt(),
                entity.updatedAt(),
                ownerViews
        );
    }
}
