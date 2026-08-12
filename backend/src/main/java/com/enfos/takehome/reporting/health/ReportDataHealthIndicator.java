package com.enfos.takehome.reporting.health;

import com.enfos.takehome.reporting.data.SeedData;
import com.enfos.takehome.reporting.dto.ReportSummary;
import com.enfos.takehome.reporting.service.ReportService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Reports whether the instance can actually serve reports, not merely whether the process is alive.
 *
 * <p>A plain liveness ping answers "is the JVM up", which is not the question an orchestrator or
 * load balancer needs answered before routing traffic. This instance is only useful if its dataset
 * generated successfully and every registered report has rows, so that is what it checks — and it
 * surfaces the row counts as detail, which doubles as a quick sanity check when demoing.
 *
 * <p>Spring derives the health key from the bean name, so this appears under {@code reportData} in
 * {@code /actuator/health}.
 *
 * <p>Note that in this application the dataset is generated at startup and immutable thereafter, so
 * a failure here would mean the context never came up at all. The check earns its place as the
 * shape a real system needs — where the same endpoint would be verifying a database connection or
 * the freshness of the last ETL run.
 */
@Component
public class ReportDataHealthIndicator implements HealthIndicator {

    private static final Logger log = LoggerFactory.getLogger(ReportDataHealthIndicator.class);

    private final ReportService reportService;
    private final SeedData seedData;

    public ReportDataHealthIndicator(ReportService reportService, SeedData seedData) {
        this.reportService = reportService;
        this.seedData = seedData;
    }

    @Override
    public Health health() {
        try {
            List<ReportSummary> summaries = reportService.listReports();

            Map<String, Integer> rowCounts = new LinkedHashMap<>();
            summaries.forEach(summary -> rowCounts.put(summary.id(), summary.rowCount()));

            List<String> emptyReports = summaries.stream()
                    .filter(summary -> summary.rowCount() == 0)
                    .map(ReportSummary::id)
                    .toList();

            Health.Builder builder = emptyReports.isEmpty() ? Health.up() : Health.down();
            builder.withDetail("reports", rowCounts)
                    .withDetail("projectMemberships", seedData.projectMembers().size())
                    .withDetail("generatedAt", seedData.generatedAt().toString());

            if (!emptyReports.isEmpty()) {
                log.warn("Health check degraded: reports with no rows: {}", emptyReports);
                builder.withDetail("emptyReports", emptyReports);
            }
            return builder.build();

        } catch (RuntimeException ex) {
            log.error("Health check failed while inspecting report data", ex);
            return Health.down(ex).build();
        }
    }
}
