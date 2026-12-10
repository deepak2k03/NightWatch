package com.nightwatch.resource;

import com.nightwatch.audit.AuditController;
import com.nightwatch.audit.AuditService;
import com.nightwatch.config.JwtTokenService;
import com.nightwatch.config.NightWatchProperties;
import com.nightwatch.config.SecurityConfig;
import com.nightwatch.playbook.PlaybookController;
import com.nightwatch.playbook.PlaybookService;
import com.nightwatch.resource.dto.ResourceView;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest({ResourceController.class, InternalResourceController.class, PlaybookController.class, AuditController.class})
@Import({SecurityConfig.class, JwtTokenService.class})
@EnableConfigurationProperties(NightWatchProperties.class)
@ActiveProfiles("test")
class ResourcePlaybookAuditControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtTokenService jwtTokenService;

    @MockitoBean
    private ResourceService resourceService;

    @MockitoBean
    private PlaybookService playbookService;

    @MockitoBean
    private AuditService auditService;

    @Test
    void enforcesRbacAcrossResourcesPlaybooksAndAuditLogs() throws Exception {
        String viewerToken = jwtTokenService.generateToken("USR-V", "v@nightwatch.local", "VIEWER");
        String adminToken = jwtTokenService.generateToken("USR-A", "a@nightwatch.local", "ADMIN");

        var view = new ResourceView(
                "demo-nginx", "Demo Nginx", "SERVICE", "demo",
                "http://demo-nginx:8088/healthz", "HEALTHY", Map.of(),
                Instant.now(), Instant.now(), List.of()
        );
        when(resourceService.listResources()).thenReturn(List.of(view));
        when(resourceService.getResource("demo-nginx")).thenReturn(view);
        when(playbookService.listPlaybooks()).thenReturn(List.of(
                new PlaybookService.PlaybookSummary("high_cpu", "1.0.0", "High CPU", "infrastructure", List.of("HIGH_CPU"))
        ));
        when(auditService.getAuditLogsForDay(any(), any(Integer.class))).thenReturn(List.of());

        mockMvc.perform(get("/api/v1/resources").header("Authorization", "Bearer " + viewerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].resourceId").value("demo-nginx"));

        mockMvc.perform(post("/api/v1/resources")
                        .header("Authorization", "Bearer " + viewerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"resourceId":"r1","name":"R1","resourceType":"HOST","environment":"dev","hostAddress":"10.0.0.1"}
                                """))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/playbooks").header("Authorization", "Bearer " + viewerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value("high_cpu"));

        mockMvc.perform(get("/api/v1/audit-logs").header("Authorization", "Bearer " + viewerToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/audit-logs").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());
    }

    @Test
    void protectsInternalResourceEndpointWithInternalToken() throws Exception {
        var view = new ResourceView(
                "demo-nginx", "Demo Nginx", "SERVICE", "demo",
                "http://demo-nginx:8088/healthz", "HEALTHY", Map.of(),
                Instant.now(), Instant.now(), List.of()
        );
        when(resourceService.getResource("demo-nginx")).thenReturn(view);

        mockMvc.perform(get("/internal/v1/resources/demo-nginx"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/internal/v1/resources/demo-nginx")
                        .header("X-Internal-Token", "change-me-internal-java-python-shared-secret"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.resourceId").value("demo-nginx"));
    }
}
