package com.erp.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.core.io.support.ResourcePatternResolver;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

/**
 * Development-only seeder that executes raw SQL scripts from
 * {@code classpath:mock-data/*.sql} once, right after Spring Boot finishes
 * starting up.
 *
 * <h2>Activation</h2>
 * Only registered when the {@code dev} profile is active
 * ({@code spring.profiles.active=dev} in {@code application.yml}, or via
 * {@code --spring.profiles.active=dev} / {@code SPRING_PROFILES_ACTIVE=dev}).
 * In any other profile (including production) this bean simply does not exist,
 * so there is no runtime cost and no accidental data pollution.
 *
 * <h2>Idempotency</h2>
 * Before running any script we probe the {@code products} table. If it already
 * contains rows we assume a developer (or an earlier run of this seeder) has
 * already populated the database and we skip everything. This keeps restarts
 * fast and prevents duplicate-key / unique-constraint errors on re-run.
 *
 * <h2>Error handling</h2>
 * <ul>
 *   <li>If the {@code mock-data} folder is missing or empty we log a warning
 *       and return cleanly &mdash; the application still boots.</li>
 *   <li>If a single script fails we log the failure (including the offending
 *       file) and continue with the next script. A broken test fixture should
 *       never take down the dev backend.</li>
 * </ul>
 *
 * <h2>Execution order</h2>
 * Scripts are executed in lexicographic (filename) order, which is why the
 * files on disk are prefixed with {@code 01_}, {@code 02_}, &hellip; &mdash;
 * this lets us satisfy foreign-key dependencies (e.g. products &rarr;
 * warehouse requests &rarr; purchase orders) without any extra code.
 */
@Component
@Profile("dev")
@Order(Ordered.LOWEST_PRECEDENCE)
public class MockDataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(MockDataSeeder.class);

    /** Classpath location pattern that picks up every {@code .sql} file under {@code mock-data/}. */
    private static final String MOCK_DATA_LOCATION = "classpath:mock-data/*.sql";

    /**
     * Table we probe to decide whether the database already has mock data.
     * {@code products} is the central entity every seeding script depends on,
     * so its emptiness is a reliable "fresh DB" signal for this project.
     */
    private static final String EMPTINESS_PROBE_SQL = "SELECT COUNT(*) FROM products";

    private final DataSource dataSource;
    private final JdbcTemplate jdbcTemplate;

    public MockDataSeeder(DataSource dataSource, JdbcTemplate jdbcTemplate) {
        if (dataSource == null || jdbcTemplate == null) {
            throw new IllegalArgumentException("DataSource and JdbcTemplate must not be null");
        }
        this.dataSource = dataSource;
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void run(String... args) {
        log.info("[MockDataSeeder] dev profile active - evaluating mock data seeding...");

        if (!isDatabaseEmpty()) {
            log.info("[MockDataSeeder] Database already contains data (products table is non-empty); skipping mock seeding.");
            return;
        }

        List<Resource> scripts = resolveMockScripts();
        if (scripts.isEmpty()) {
            log.warn("[MockDataSeeder] No SQL files found at '{}'. Nothing to seed.", MOCK_DATA_LOCATION);
            return;
        }

        log.info("[MockDataSeeder] Database is empty. Executing {} mock script(s) in order:", scripts.size());
        scripts.forEach(r -> log.info("[MockDataSeeder]   - {}", r.getFilename()));

        int succeeded = 0;
        int failed = 0;
        for (Resource script : scripts) {
            if (executeScript(script)) {
                succeeded++;
            } else {
                failed++;
            }
        }

        log.info("[MockDataSeeder] Done. {} script(s) succeeded, {} failed.", succeeded, failed);
    }

    /**
     * Resolve every {@code classpath:mock-data/*.sql} resource and return them
     * sorted by filename. Returns an empty list (never {@code null}) if the
     * folder does not exist or is empty.
     */
    private List<Resource> resolveMockScripts() {
        try {
            ResourcePatternResolver resolver = new PathMatchingResourcePatternResolver();
            Resource[] found = resolver.getResources(MOCK_DATA_LOCATION);
            return Arrays.stream(found)
                    .filter(Resource::isReadable)
                    .sorted(Comparator.comparing(r -> {
                        String name = r.getFilename();
                        return name == null ? "" : name;
                    }))
                    .toList();
        } catch (Exception e) {
            log.warn("[MockDataSeeder] Failed to scan '{}': {}", MOCK_DATA_LOCATION, e.getMessage());
            return List.of();
        }
    }

    /**
     * Run a single SQL file using Spring's {@link ResourceDatabasePopulator}.
     * We tell the populator to <em>continue</em> on individual statement errors
     * because many of the legacy scripts mix DDL with idempotent {@code ON
     * CONFLICT DO NOTHING} inserts, and we do not want one odd statement to
     * abort an otherwise valid fixture file.
     *
     * @return {@code true} if the script ran without throwing, {@code false} otherwise.
     */
    private boolean executeScript(Resource script) {
        String name = script.getFilename();
        log.info("[MockDataSeeder] Executing '{}'...", name);
        try {
            ResourceDatabasePopulator populator = new ResourceDatabasePopulator();
            populator.addScript(script);
            populator.setSeparator(";");
            populator.setContinueOnError(true);
            populator.setIgnoreFailedDrops(true);
            populator.execute(dataSource);
            log.info("[MockDataSeeder]   -> OK: {}", name);
            return true;
        } catch (Exception e) {
            log.error("[MockDataSeeder]   -> FAILED: {} ({}). Continuing with next script.",
                    name, e.getMessage());
            return false;
        }
    }

    /**
     * {@code true} when the {@code products} table has zero rows. Any JDBC
     * failure here (missing table, connection error, etc.) is treated as
     * "do not seed" to stay on the safe side.
     */
    private boolean isDatabaseEmpty() {
        try {
            Integer count = jdbcTemplate.queryForObject(EMPTINESS_PROBE_SQL, Integer.class);
            return count != null && count == 0;
        } catch (Exception e) {
            log.warn("[MockDataSeeder] Could not probe products table ({}). Assuming non-empty and skipping seeding.",
                    e.getMessage());
            return false;
        }
    }
}
