package com.nightwatch.resource;

import com.datastax.oss.driver.api.core.CqlSession;
import com.datastax.oss.driver.api.core.cql.PreparedStatement;
import com.datastax.oss.driver.api.core.cql.Row;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Repository
public class ResourceStore {

    private final CqlSession session;
    private final PreparedStatement upsertResource;
    private final PreparedStatement selectById;
    private final PreparedStatement selectAllResources;
    private final PreparedStatement insertOwner;
    private final PreparedStatement deleteOwner;
    private final PreparedStatement selectOwnersByResource;

    public ResourceStore(CqlSession session) {
        this.session = session;
        this.upsertResource = session.prepare(
                "INSERT INTO resources_by_id (resource_id, name, resource_type, environment, host_address, health_status, metadata, created_at, updated_at) " +
                        "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)"
        );
        this.selectById = session.prepare(
                "SELECT resource_id, name, resource_type, environment, host_address, health_status, metadata, created_at, updated_at " +
                        "FROM resources_by_id WHERE resource_id = ?"
        );
        this.selectAllResources = session.prepare(
                "SELECT resource_id, name, resource_type, environment, host_address, health_status, metadata, created_at, updated_at " +
                        "FROM resources_by_id LIMIT 200"
        );
        this.insertOwner = session.prepare(
                "INSERT INTO resource_owners (resource_id, user_id, ownership_role, assigned_at) VALUES (?, ?, ?, ?)"
        );
        this.deleteOwner = session.prepare(
                "DELETE FROM resource_owners WHERE resource_id = ? AND user_id = ?"
        );
        this.selectOwnersByResource = session.prepare(
                "SELECT resource_id, user_id, ownership_role, assigned_at FROM resource_owners WHERE resource_id = ?"
        );
    }

    public void saveResource(ResourceEntity entity) {
        session.execute(upsertResource.bind(
                entity.resourceId(),
                entity.name(),
                entity.resourceType(),
                entity.environment(),
                entity.hostAddress(),
                entity.healthStatus(),
                entity.metadata(),
                entity.createdAt(),
                entity.updatedAt()
        ));
    }

    public Optional<ResourceEntity> findById(String resourceId) {
        Row row = session.execute(selectById.bind(resourceId)).one();
        return row == null ? Optional.empty() : Optional.of(mapResource(row));
    }

    public List<ResourceEntity> findAll() {
        List<ResourceEntity> list = new ArrayList<>();
        for (Row row : session.execute(selectAllResources.bind())) {
            list.add(mapResource(row));
        }
        return list;
    }

    public void saveOwner(String resourceId, String userId, String ownershipRole, Instant assignedAt) {
        session.execute(insertOwner.bind(resourceId, userId, ownershipRole, assignedAt));
    }

    public void removeOwner(String resourceId, String userId) {
        session.execute(deleteOwner.bind(resourceId, userId));
    }

    public List<ResourceOwnerEntity> findOwners(String resourceId) {
        List<ResourceOwnerEntity> list = new ArrayList<>();
        for (Row row : session.execute(selectOwnersByResource.bind(resourceId))) {
            list.add(new ResourceOwnerEntity(
                    row.getString("resource_id"),
                    row.getString("user_id"),
                    row.getString("ownership_role"),
                    row.getInstant("assigned_at")
            ));
        }
        return list;
    }

    private ResourceEntity mapResource(Row row) {
        return new ResourceEntity(
                row.getString("resource_id"),
                row.getString("name"),
                row.getString("resource_type"),
                row.getString("environment"),
                row.getString("host_address"),
                row.getString("health_status"),
                row.getMap("metadata", String.class, String.class),
                row.getInstant("created_at"),
                row.getInstant("updated_at")
        );
    }

    public record ResourceEntity(
            String resourceId,
            String name,
            String resourceType,
            String environment,
            String hostAddress,
            String healthStatus,
            Map<String, String> metadata,
            Instant createdAt,
            Instant updatedAt
    ) {
    }

    public record ResourceOwnerEntity(
            String resourceId,
            String userId,
            String ownershipRole,
            Instant assignedAt
    ) {
    }
}
