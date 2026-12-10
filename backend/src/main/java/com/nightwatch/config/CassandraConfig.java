package com.nightwatch.config;

import com.datastax.oss.driver.api.core.CqlSession;
import com.datastax.oss.driver.api.core.CqlSessionBuilder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.cassandra.CqlSessionBuilderCustomizer;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.cassandra.config.SessionBuilderConfigurer;

import java.net.InetSocketAddress;
import java.util.List;

@Configuration
@ConditionalOnProperty(name = "spring.cassandra.contact-points")
public class CassandraConfig {

    @Bean
    public CqlSessionBuilderCustomizer keyspaceBootstrapCustomizer(
            NightWatchProperties properties,
            @Value("${spring.cassandra.contact-points:localhost}") List<String> contactPoints,
            @Value("${spring.cassandra.port:9042}") int port,
            @Value("${spring.cassandra.local-datacenter:datacenter1}") String localDatacenter,
            @Value("${spring.cassandra.keyspace-name:nightwatch}") String keyspaceName
    ) {
        return builder -> {
            CqlSessionBuilder bootstrapBuilder = CqlSession.builder()
                    .withLocalDatacenter(localDatacenter);
            for (String host : contactPoints) {
                bootstrapBuilder.addContactPoint(new InetSocketAddress(host.trim(), port));
            }
            try (CqlSession bootstrapSession = bootstrapBuilder.build()) {
                new CassandraMigrationRunner(properties.getCassandra().getMigrationsPath())
                        .runMigrations(bootstrapSession, keyspaceName, properties.getCassandra().getReplicationFactor());
            }
        };
    }
}
