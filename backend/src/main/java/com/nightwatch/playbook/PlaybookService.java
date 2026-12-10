package com.nightwatch.playbook;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nightwatch.common.ResourceNotFoundException;
import com.nightwatch.config.NightWatchProperties;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

@Service
public class PlaybookService {

    private final Path playbooksDir;
    private final ObjectMapper objectMapper;

    public PlaybookService(NightWatchProperties properties, ObjectMapper objectMapper) {
        this.playbooksDir = Path.of(properties.getPlaybooks().getDir()).toAbsolutePath().normalize();
        this.objectMapper = objectMapper;
    }

    public List<PlaybookSummary> listPlaybooks() {
        JsonNode root = readRegistry();
        List<PlaybookSummary> items = new ArrayList<>();
        for (JsonNode node : root.path("playbooks")) {
            items.add(toSummary(node));
        }
        return items;
    }

    public PlaybookDetail getPlaybook(String playbookId) {
        if (playbookId == null || !playbookId.matches("^[a-zA-Z0-9_-]{1,64}$")) {
            throw new IllegalArgumentException("Invalid playbookId format");
        }
        JsonNode root = readRegistry();
        for (JsonNode node : root.path("playbooks")) {
            if (playbookId.equals(node.path("id").asText())) {
                PlaybookSummary summary = toSummary(node);
                Path mdPath = playbooksDir.resolve(node.path("path").asText()).normalize();
                if (!mdPath.startsWith(playbooksDir) || !Files.exists(mdPath)) {
                    throw new ResourceNotFoundException("Playbook file not found: " + playbookId);
                }
                try {
                    String content = Files.readString(mdPath, StandardCharsets.UTF_8);
                    return new PlaybookDetail(
                            summary.id(),
                            summary.version(),
                            summary.title(),
                            summary.category(),
                            summary.supportedIncidentTypes(),
                            content
                    );
                } catch (IOException ex) {
                    throw new IllegalStateException("Failed reading playbook: " + playbookId, ex);
                }
            }
        }
        throw new ResourceNotFoundException("Playbook not found: " + playbookId);
    }

    private JsonNode readRegistry() {
        Path registryPath = playbooksDir.resolve("registry.json");
        if (!Files.exists(registryPath)) {
            throw new ResourceNotFoundException("Playbook registry not found");
        }
        try {
            return objectMapper.readTree(Files.readString(registryPath, StandardCharsets.UTF_8));
        } catch (IOException ex) {
            throw new IllegalStateException("Failed reading playbook registry", ex);
        }
    }

    private PlaybookSummary toSummary(JsonNode node) {
        List<String> types = new ArrayList<>();
        for (JsonNode t : node.path("supported_incident_types")) {
            types.add(t.asText());
        }
        return new PlaybookSummary(
                node.path("id").asText(),
                node.path("version").asText(),
                node.path("title").asText(),
                node.path("category").asText(),
                types
        );
    }

    public record PlaybookSummary(
            String id,
            String version,
            String title,
            String category,
            List<String> supportedIncidentTypes
    ) {
    }

    public record PlaybookDetail(
            String id,
            String version,
            String title,
            String category,
            List<String> supportedIncidentTypes,
            String markdownContent
    ) {
    }
}
