package com.enfos.takehome.reporting.config;

import com.enfos.takehome.reporting.data.MockDataGenerator;
import com.enfos.takehome.reporting.data.SeedData;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

/**
 * Wires the generated dataset into the application context.
 *
 * <p>{@link MockDataGenerator} is deliberately a plain class rather than a component, so it can be
 * unit-tested without an application context. This configuration is the single place that turns it
 * into a bean, which keeps the Spring-specific wiring separate from the generation logic.
 *
 * <p>The resulting {@link SeedData} bean is a singleton, created once at startup and never mutated.
 * Every repository shares that one instance.
 */
@Configuration
@EnableConfigurationProperties(DataProperties.class)
public class DataConfig {

    private static final Logger log = LoggerFactory.getLogger(DataConfig.class);

    /**
     * The clock used to derive generated dates.
     *
     * <p>Exposed as a bean rather than calling {@code LocalDate.now()} inline so that tests can
     * substitute a fixed clock and assert on exact dates.
     *
     * @return the system UTC clock
     */
    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }

    /**
     * Generates the dataset the whole application reads from.
     *
     * @param properties configured sizes and RNG seed
     * @param clock      supplies "today" for generated dates
     * @return the validated, immutable dataset
     */
    @Bean
    public SeedData seedData(DataProperties properties, Clock clock) {
        long startedAt = System.nanoTime();
        SeedData data = new MockDataGenerator(properties.seed(), clock)
                .generate(properties.departments(), properties.users(), properties.projects());

        log.info("Seed data ready in {} ms (seed={}): {}",
                (System.nanoTime() - startedAt) / 1_000_000, properties.seed(), data.summary());
        return data;
    }
}
