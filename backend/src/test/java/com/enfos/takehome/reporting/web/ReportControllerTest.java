package com.enfos.takehome.reporting.web;

import com.enfos.takehome.reporting.dto.PageMeta;
import com.enfos.takehome.reporting.dto.ReportEnvelope;
import com.enfos.takehome.reporting.dto.ReportStat;
import com.enfos.takehome.reporting.dto.ReportSummary;
import com.enfos.takehome.reporting.dto.StatTone;
import com.enfos.takehome.reporting.exception.ReportNotFoundException;
import com.enfos.takehome.reporting.service.ReportService;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Tests the HTTP layer in isolation: routing, parameter binding, defaults, validation and error
 * translation. The service is mocked, so nothing here depends on the generated dataset.
 *
 * <p>{@code @WebMvcTest} loads only the web slice, which is why the metric registry has to be
 * supplied explicitly — the metrics auto-configuration is not part of that slice.
 */
@WebMvcTest(ReportController.class)
class ReportControllerTest {

    @TestConfiguration
    static class MetricsTestConfig {
        @Bean
        MeterRegistry meterRegistry() {
            return new SimpleMeterRegistry();
        }
    }

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ReportService reportService;

    private static ReportEnvelope<?> sampleUserPage() {
        return new ReportEnvelope<>(
                List.of(Map.of("userId", "USR-0001", "name", "Bram Vance")),
                PageMeta.of(750, 0, 50));
    }

    @Test
    @DisplayName("GET /api/reports returns the report list in an envelope")
    void listsReports() throws Exception {
        doReturn(List.of(
                new ReportSummary("users", "Users", "People in the system", 750, Instant.EPOCH,
                        List.of(ReportStat.of("Active", 603, StatTone.GOOD),
                                ReportStat.of("On leave", 54, StatTone.WARNING))),
                new ReportSummary("departments", "Departments", "Org structure", 18, Instant.EPOCH,
                        List.of(new ReportStat("Largest", "Engineering · 143", StatTone.GOOD))),
                new ReportSummary("projects", "Projects", "Active & past work", 120, Instant.EPOCH,
                        List.of())))
                .when(reportService).listReports();

        mockMvc.perform(get("/api/reports"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(3))
                .andExpect(jsonPath("$.data[0].id").value("users"))
                .andExpect(jsonPath("$.data[0].description").value("People in the system"))
                .andExpect(jsonPath("$.data[0].rowCount").value(750))
                .andExpect(jsonPath("$.data[0].stats.length()").value(2))
                .andExpect(jsonPath("$.data[0].stats[0].label").value("Active"))
                .andExpect(jsonPath("$.data[0].stats[0].value").value("603"))
                .andExpect(jsonPath("$.data[0].stats[0].tone").value("GOOD"))
                // A composite figure travels as a string, so it needs no extra field
                .andExpect(jsonPath("$.data[1].stats[0].value").value("Engineering · 143"))
                // Stats are optional; a report with none still serialises cleanly
                .andExpect(jsonPath("$.data[2].stats.length()").value(0))
                .andExpect(jsonPath("$.meta.total").value(3));
    }

    @Test
    @DisplayName("GET /api/reports/{id} returns rows and pagination metadata")
    void returnsAPageOfRows() throws Exception {
        doReturn(sampleUserPage()).when(reportService)
                .fetchPage(anyString(), any(), anyInt(), anyInt());

        mockMvc.perform(get("/api/reports/users"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].userId").value("USR-0001"))
                .andExpect(jsonPath("$.meta.total").value(750))
                .andExpect(jsonPath("$.meta.totalPages").value(15))
                .andExpect(jsonPath("$.meta.hasNext").value(true));
    }

    @Test
    @DisplayName("applies documented defaults when page and size are omitted")
    void appliesDefaultParameters() throws Exception {
        doReturn(sampleUserPage()).when(reportService)
                .fetchPage(anyString(), any(), anyInt(), anyInt());

        mockMvc.perform(get("/api/reports/users")).andExpect(status().isOk());

        verify(reportService).fetchPage("users", null, 0, 50);
    }

    @Test
    @DisplayName("passes the search query and paging parameters through unchanged")
    void passesParametersThrough() throws Exception {
        doReturn(sampleUserPage()).when(reportService)
                .fetchPage(anyString(), any(), anyInt(), anyInt());

        mockMvc.perform(get("/api/reports/projects?q=atlas&page=3&size=25"))
                .andExpect(status().isOk());

        verify(reportService).fetchPage("projects", "atlas", 3, 25);
    }

    @Test
    @DisplayName("an unknown report returns 404 listing the ids that would have worked")
    void unknownReportReturns404() throws Exception {
        doThrow(new ReportNotFoundException("nope", List.of("users", "departments", "projects")))
                .when(reportService).fetchPage(anyString(), any(), anyInt(), anyInt());

        mockMvc.perform(get("/api/reports/nope"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith("application/problem+json"))
                .andExpect(jsonPath("$.title").value("Report not found"))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.requestedReport").value("nope"))
                .andExpect(jsonPath("$.availableReports.length()").value(3));
    }

    @Test
    @DisplayName("rejects pagination parameters outside their allowed range")
    void rejectsOutOfRangePagination() throws Exception {
        doReturn(sampleUserPage()).when(reportService)
                .fetchPage(anyString(), any(), anyInt(), anyInt());

        for (String query : List.of("size=0", "size=201", "size=-5", "page=-1")) {
            mockMvc.perform(get("/api/reports/users?" + query))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.title").value("Invalid request parameters"));
        }
    }

    @Test
    @DisplayName("rejects a non-numeric page")
    void rejectsNonNumericPage() throws Exception {
        mockMvc.perform(get("/api/reports/users?page=abc"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("accepts the boundary values of the allowed range")
    void acceptsBoundaryValues() throws Exception {
        doReturn(sampleUserPage()).when(reportService)
                .fetchPage(anyString(), any(), anyInt(), anyInt());

        mockMvc.perform(get("/api/reports/users?page=0&size=1")).andExpect(status().isOk());
        mockMvc.perform(get("/api/reports/users?size=200")).andExpect(status().isOk());
    }

    @Test
    @DisplayName("an unexpected failure returns 500 without leaking internals")
    void unexpectedFailureIsSanitised() throws Exception {
        doThrow(new IllegalStateException("index corrupt: /var/secret/path"))
                .when(reportService).fetchPage(anyString(), any(), anyInt(), anyInt());

        mockMvc.perform(get("/api/reports/users"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.title").value("Internal server error"))
                .andExpect(jsonPath("$.detail").value(
                        "An unexpected error occurred while processing the request."));
    }
}
