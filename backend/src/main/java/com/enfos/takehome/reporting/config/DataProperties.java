package com.enfos.takehome.reporting.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Externalised configuration for the generated dataset, bound from {@code app.data.*}.
 *
 * <p>Sizes are configuration rather than constants so the dataset can be scaled for a demo, a
 * screenshot, or a rough load check without touching code. Defaults model the mid-size company
 * (500–1,000 employees) assumed in the design document.
 *
 * @param departments how many departments to generate; capped at the seed catalog's size
 * @param users       how many users to generate
 * @param projects    how many projects to generate
 * @param seed        RNG seed; holding this fixed is what makes the dataset reproducible
 */
@ConfigurationProperties(prefix = "app.data")
public record DataProperties(
        @DefaultValue("18") int departments,
        @DefaultValue("750") int users,
        @DefaultValue("120") int projects,
        @DefaultValue("42") long seed) {
}
