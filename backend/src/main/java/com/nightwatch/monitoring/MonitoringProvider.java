package com.nightwatch.monitoring;

import java.time.Instant;
import java.util.Map;

public interface MonitoringProvider {

    String providerName();

    boolean isHealthy();

    Map<String, Double> queryCurrentMetrics(String resourceId, Instant at);
}
