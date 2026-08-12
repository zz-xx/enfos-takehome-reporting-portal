package com.enfos.takehome.reporting.config;

import com.enfos.takehome.reporting.dto.DepartmentRow;
import com.enfos.takehome.reporting.dto.ProjectRow;
import com.enfos.takehome.reporting.dto.UserRow;
import io.swagger.v3.core.converter.ModelConverters;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.servers.Server;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;
import java.util.stream.Stream;

/**
 * Document-level metadata for the generated OpenAPI specification.
 *
 * <p>springdoc discovers the endpoints, parameters and schemas by itself; this only supplies the
 * title, version and prose that a generated spec cannot infer. Everything else comes from the
 * {@code @Operation} and {@code @Parameter} annotations on the controller.
 *
 * <p>The payoff is that a reviewer can exercise the whole API from {@code /swagger-ui.html} without
 * curl and without the frontend running — which also makes it a reasonable screenshot for the
 * submission.
 */
@Configuration
public class OpenApiConfig {

    /**
     * @return the OpenAPI document description served at {@code /v3/api-docs}
     */
    @Bean
    public OpenAPI reportingApiDefinition() {
        return new OpenAPI()
                .info(new Info()
                        .title("Enfos Reporting API")
                        .version("0.0.1")
                        .description("""
                                REST API behind the Enfos reporting portal.

                                Three reports are available — **Users**, **Departments** and \
                                **Projects**. `GET /api/reports` lists them for the landing page; \
                                `GET /api/reports/{reportId}` returns a page of one report's rows.

                                Every list response uses the same envelope, `{ "data": [...], \
                                "meta": {...} }`, so clients can parse them all identically. \
                                Errors are RFC 7807 `application/problem+json`.

                                Data is generated in memory at startup from a fixed seed, so it is \
                                reproducible across restarts. No database is involved.
                                """))
                .servers(List.of(new Server()
                        .url("/")
                        .description("This instance")));
    }

    /**
     * Publishes the three report row schemas into the generated document.
     *
     * <p>Needed because {@code GET /api/reports/{reportId}} returns
     * {@code ReportEnvelope<?>} — one generic handler serving every report, which is the whole
     * point of the registry design. springdoc can only resolve that wildcard to {@code Object}, so
     * it emits {@code data: [object]} and the row types never appear anywhere in the
     * specification.
     *
     * <p>Rather than give up the generic handler, or misdescribe the response as being one of the
     * row types when it is actually an envelope wrapping them, this registers the row schemas
     * directly. Swagger UI then lists {@code UserRow}, {@code DepartmentRow} and
     * {@code ProjectRow} under Schemas, and the operation description points at them.
     *
     * @return a customizer that adds the row schemas to the document's components
     */
    @Bean
    public OpenApiCustomizer reportRowSchemas() {
        return openApi -> {
            if (openApi.getComponents() == null) {
                openApi.setComponents(new Components());
            }
            Stream.of(UserRow.class, DepartmentRow.class, ProjectRow.class)
                    .flatMap(rowType -> ModelConverters.getInstance().readAll(rowType).entrySet().stream())
                    .forEach(schema -> openApi.getComponents().addSchemas(schema.getKey(), schema.getValue()));
        };
    }
}
