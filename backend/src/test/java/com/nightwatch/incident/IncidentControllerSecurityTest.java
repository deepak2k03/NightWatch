package com.nightwatch.incident;

import com.nightwatch.common.InvalidStateTransitionException;
import com.nightwatch.common.Severity;
import com.nightwatch.config.JwtTokenService;
import com.nightwatch.config.NightWatchProperties;
import com.nightwatch.config.SecurityConfig;
import com.nightwatch.incident.dto.IncidentRecord;
import com.nightwatch.incident.dto.IncidentSummaryResponse;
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
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(IncidentController.class)
@Import({SecurityConfig.class, JwtTokenService.class})
@EnableConfigurationProperties(NightWatchProperties.class)
@ActiveProfiles("test")
class IncidentControllerSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtTokenService jwtTokenService;

    @MockitoBean
    private IncidentService incidentService;

    @Test
    void rejectsUnauthenticatedRequests() throws Exception {
        mockMvc.perform(get("/api/v1/incidents/summary"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void allowsViewerToReadSummaryButForbidsAcknowledge() throws Exception {
        String viewerToken = jwtTokenService.generateToken("user-v", "viewer@nightwatch.local", "VIEWER");
        when(incidentService.getSummary()).thenReturn(
                new IncidentSummaryResponse(1, 1, 0, 1, 0, 0, 0, Map.of("AWAITING_ENGINEER", 1L))
        );

        mockMvc.perform(get("/api/v1/incidents/summary")
                        .header("Authorization", "Bearer " + viewerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalOpen").value(1));

        mockMvc.perform(post("/api/v1/incidents/INC-1/acknowledge")
                        .header("Authorization", "Bearer " + viewerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"note\":\"taking look\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void allowsEngineerToAcknowledgeAndReturnsConflictOnInvalidState() throws Exception {
        String engToken = jwtTokenService.generateToken("user-e", "eng@nightwatch.local", "ENGINEER");
        IncidentRecord acknowledged = new IncidentRecord(
                "INC-1", "fp", "HIGH_CPU", "linux-vm-01", Severity.CRITICAL,
                IncidentStatus.ACKNOWLEDGED, "CPU high", "CPU 95%", 95.0, 85.0, "percent",
                "high_cpu", "user-e", Map.of(), Map.of(), "corr", Instant.now(), Instant.now(),
                Instant.now(), null, null, null, Instant.now(), 2L
        );
        when(incidentService.acknowledge(eq("INC-1"), eq("user-e"), any())).thenReturn(acknowledged);
        when(incidentService.resolve(eq("INC-2"), eq("user-e"), any()))
                .thenThrow(new InvalidStateTransitionException("Cannot resolve NEW incident"));

        mockMvc.perform(post("/api/v1/incidents/INC-1/acknowledge")
                        .header("Authorization", "Bearer " + engToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"note\":\"investigating\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACKNOWLEDGED"));

        mockMvc.perform(post("/api/v1/incidents/INC-2/resolve")
                        .header("Authorization", "Bearer " + engToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"resolutionSummary\":\"Fixed cpu leak\"}"))
                .andExpect(status().isConflict());
    }
}
