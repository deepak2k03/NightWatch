package com.nightwatch.config;

import jakarta.annotation.PostConstruct;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

@ConfigurationProperties(prefix = "nightwatch")
public class NightWatchProperties {

    private String environment = "dev";
    private Cors cors = new Cors();
    private Security security = new Security();
    private Cassandra cassandra = new Cassandra();
    private Processing processing = new Processing();
    private AiService aiService = new AiService();
    private Monitoring monitoring = new Monitoring();
    private Bootstrap bootstrap = new Bootstrap();
    private Playbooks playbooks = new Playbooks();
    private Notifications notifications = new Notifications();

    @PostConstruct
    void validateProductionSecrets() {
        if ("prod".equalsIgnoreCase(environment)) {
            rejectDefaultSecret("nightwatch.security.jwt-secret", security.jwtSecret);
            rejectDefaultSecret("nightwatch.security.webhook-secret", security.webhookSecret);
            rejectDefaultSecret("nightwatch.security.internal-api-token", security.internalApiToken);
            rejectDefaultSecret("nightwatch.bootstrap.admin-password", bootstrap.adminPassword);
            if (security.jwtSecret == null || security.jwtSecret.length() < 32) {
                throw new IllegalStateException("JWT secret must be at least 32 characters in production.");
            }
        }
    }

    private void rejectDefaultSecret(String name, String value) {
        if (value == null || value.isBlank() || value.startsWith("change-me")) {
            throw new IllegalStateException("Default placeholder secret is forbidden in prod for: " + name);
        }
    }

    public String getEnvironment() { return environment; }
    public void setEnvironment(String environment) { this.environment = environment; }
    public Cors getCors() { return cors; }
    public void setCors(Cors cors) { this.cors = cors; }
    public Security getSecurity() { return security; }
    public void setSecurity(Security security) { this.security = security; }
    public Cassandra getCassandra() { return cassandra; }
    public void setCassandra(Cassandra cassandra) { this.cassandra = cassandra; }
    public Processing getProcessing() { return processing; }
    public void setProcessing(Processing processing) { this.processing = processing; }
    public AiService getAiService() { return aiService; }
    public void setAiService(AiService aiService) { this.aiService = aiService; }
    public Monitoring getMonitoring() { return monitoring; }
    public void setMonitoring(Monitoring monitoring) { this.monitoring = monitoring; }
    public Bootstrap getBootstrap() { return bootstrap; }
    public void setBootstrap(Bootstrap bootstrap) { this.bootstrap = bootstrap; }
    public Playbooks getPlaybooks() { return playbooks; }
    public void setPlaybooks(Playbooks playbooks) { this.playbooks = playbooks; }
    public Notifications getNotifications() { return notifications; }
    public void setNotifications(Notifications notifications) { this.notifications = notifications; }

    public static class Cors {
        private List<String> allowedOrigins = List.of("http://localhost:5173");
        public List<String> getAllowedOrigins() { return allowedOrigins; }
        public void setAllowedOrigins(List<String> allowedOrigins) { this.allowedOrigins = allowedOrigins; }
    }

    public static class Security {
        private String jwtSecret = "change-me-dev-only-minimum-32-characters-long";
        private long jwtExpirationSeconds = 3600;
        private String webhookSecret = "change-me-alertmanager-webhook-token";
        private String internalApiToken = "change-me-internal-java-python-shared-secret";

        public String getJwtSecret() { return jwtSecret; }
        public void setJwtSecret(String jwtSecret) { this.jwtSecret = jwtSecret; }
        public long getJwtExpirationSeconds() { return jwtExpirationSeconds; }
        public void setJwtExpirationSeconds(long jwtExpirationSeconds) { this.jwtExpirationSeconds = jwtExpirationSeconds; }
        public String getWebhookSecret() { return webhookSecret; }
        public void setWebhookSecret(String webhookSecret) { this.webhookSecret = webhookSecret; }
        public String getInternalApiToken() { return internalApiToken; }
        public void setInternalApiToken(String internalApiToken) { this.internalApiToken = internalApiToken; }
    }

    public static class Cassandra {
        private int replicationFactor = 1;
        private String migrationsPath = "classpath:db/migration/";
        public int getReplicationFactor() { return replicationFactor; }
        public void setReplicationFactor(int replicationFactor) { this.replicationFactor = replicationFactor; }
        public String getMigrationsPath() { return migrationsPath; }
        public void setMigrationsPath(String migrationsPath) { this.migrationsPath = migrationsPath; }
    }

    public static class Processing {
        private long pollIntervalMs = 3000;
        private long leaseSweepIntervalMs = 15000;
        private long reconciliationIntervalMs = 60000;
        private long leaseDurationSeconds = 180;
        private int maxRetries = 3;
        private int shardCount = 4;
        private int batchSize = 10;

        public long getPollIntervalMs() { return pollIntervalMs; }
        public void setPollIntervalMs(long pollIntervalMs) { this.pollIntervalMs = pollIntervalMs; }
        public long getLeaseSweepIntervalMs() { return leaseSweepIntervalMs; }
        public void setLeaseSweepIntervalMs(long leaseSweepIntervalMs) { this.leaseSweepIntervalMs = leaseSweepIntervalMs; }
        public long getReconciliationIntervalMs() { return reconciliationIntervalMs; }
        public void setReconciliationIntervalMs(long reconciliationIntervalMs) { this.reconciliationIntervalMs = reconciliationIntervalMs; }
        public long getLeaseDurationSeconds() { return leaseDurationSeconds; }
        public void setLeaseDurationSeconds(long leaseDurationSeconds) { this.leaseDurationSeconds = leaseDurationSeconds; }
        public int getMaxRetries() { return maxRetries; }
        public void setMaxRetries(int maxRetries) { this.maxRetries = maxRetries; }
        public int getShardCount() { return shardCount; }
        public void setShardCount(int shardCount) { this.shardCount = shardCount; }
        public int getBatchSize() { return batchSize; }
        public void setBatchSize(int batchSize) { this.batchSize = batchSize; }
    }

    public static class AiService {
        private String baseUrl = "http://ai-service:8001";
        private int connectTimeoutMs = 3000;
        private int readTimeoutMs = 110000;
        private int maxRetries = 0;

        public String getBaseUrl() { return baseUrl; }
        public void setBaseUrl(String baseUrl) { this.baseUrl = baseUrl; }
        public int getConnectTimeoutMs() { return connectTimeoutMs; }
        public void setConnectTimeoutMs(int connectTimeoutMs) { this.connectTimeoutMs = connectTimeoutMs; }
        public int getReadTimeoutMs() { return readTimeoutMs; }
        public void setReadTimeoutMs(int readTimeoutMs) { this.readTimeoutMs = readTimeoutMs; }
        public int getMaxRetries() { return maxRetries; }
        public void setMaxRetries(int maxRetries) { this.maxRetries = maxRetries; }
    }

    public static class Monitoring {
        private String prometheusBaseUrl = "http://prometheus:9090";
        public String getPrometheusBaseUrl() { return prometheusBaseUrl; }
        public void setPrometheusBaseUrl(String prometheusBaseUrl) { this.prometheusBaseUrl = prometheusBaseUrl; }
    }

    public static class Bootstrap {
        private String adminEmail = "admin@nightwatch.local";
        private String adminPassword = "change-me-bootstrap-admin-password";

        public String getAdminEmail() { return adminEmail; }
        public void setAdminEmail(String adminEmail) { this.adminEmail = adminEmail; }
        public String getAdminPassword() { return adminPassword; }
        public void setAdminPassword(String adminPassword) { this.adminPassword = adminPassword; }
    }

    public static class Playbooks {
        private String dir = "../playbooks";
        public String getDir() { return dir; }
        public void setDir(String dir) { this.dir = dir; }
    }

    public static class Notifications {
        private String baseUrl = "http://localhost:5173";
        private List<String> providers = List.of("log");
        private String telegramBotToken = "";
        private String telegramDefaultChatId = "";
        private String smtpHost = "";
        private String smtpFromAddress = "nightwatch@example.local";

        public String getBaseUrl() { return baseUrl; }
        public void setBaseUrl(String baseUrl) { this.baseUrl = baseUrl; }
        public List<String> getProviders() { return providers; }
        public void setProviders(List<String> providers) { this.providers = providers; }
        public String getTelegramBotToken() { return telegramBotToken; }
        public void setTelegramBotToken(String telegramBotToken) { this.telegramBotToken = telegramBotToken; }
        public String getTelegramDefaultChatId() { return telegramDefaultChatId; }
        public void setTelegramDefaultChatId(String telegramDefaultChatId) { this.telegramDefaultChatId = telegramDefaultChatId; }
        public String getSmtpHost() { return smtpHost; }
        public void setSmtpHost(String smtpHost) { this.smtpHost = smtpHost; }
        public String getSmtpFromAddress() { return smtpFromAddress; }
        public void setSmtpFromAddress(String smtpFromAddress) { this.smtpFromAddress = smtpFromAddress; }
    }
}
