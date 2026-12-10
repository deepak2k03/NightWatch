package com.nightwatch.config;

import com.datastax.oss.driver.api.core.CqlSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Comparator;

public class CassandraMigrationRunner {

    private static final Logger log = LoggerFactory.getLogger(CassandraMigrationRunner.class);

    private final String migrationsLocationPattern;

    public CassandraMigrationRunner(String migrationsPath) {
        String normalized = migrationsPath.endsWith("/") ? migrationsPath : migrationsPath + "/";
        this.migrationsLocationPattern = normalized + "V*.cql";
    }

    public void runMigrations(CqlSession session, String keyspace, int replicationFactor) {
        String createKeyspaceCql = String.format(
                "CREATE KEYSPACE IF NOT EXISTS %s WITH replication = {'class': 'SimpleStrategy', 'replication_factor': %d} AND durable_writes = true;",
                keyspace, Math.max(1, replicationFactor)
        );
        session.execute(createKeyspaceCql);
        session.execute("USE " + keyspace + ";");

        try {
            PathMatchingResourcePatternResolver resolver = new PathMatchingResourcePatternResolver();
            Resource[] resources = resolver.getResources(migrationsLocationPattern);
            Arrays.sort(resources, Comparator.comparing(r -> r.getFilename() == null ? "" : r.getFilename()));

            for (Resource resource : resources) {
                log.info("Applying Cassandra migration resource={}", resource.getFilename());
                String content = new String(resource.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
                executeStatements(session, content);
            }
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to load Cassandra CQL migrations from " + migrationsLocationPattern, ex);
        }
    }

    private void executeStatements(CqlSession session, String rawScript) {
        StringBuilder cleaned = new StringBuilder();
        for (String line : rawScript.split("\n")) {
            String trimmed = line.trim();
            if (!trimmed.startsWith("--")) {
                cleaned.append(line).append('\n');
            }
        }
        for (String stmt : cleaned.toString().split(";")) {
            String cql = stmt.trim();
            if (!cql.isEmpty()) {
                session.execute(cql);
            }
        }
    }
}
