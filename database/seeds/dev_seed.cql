-- =============================================================================
-- NightWatch Development Seed Data (Non-Production Demo Targets Only)
-- =============================================================================

USE nightwatch;

INSERT INTO resources_by_id (
    resource_id, name, resource_type, environment, host_address, health_status, metadata, created_at, updated_at
) VALUES (
    'linux-vm-01',
    'Local Docker Linux Host',
    'HOST',
    'dev',
    'node-exporter:9100',
    'HEALTHY',
    {'exporter': 'node-exporter', 'tier': 'infrastructure'},
    toTimestamp(now()),
    toTimestamp(now())
) IF NOT EXISTS;

INSERT INTO resources_by_id (
    resource_id, name, resource_type, environment, host_address, health_status, metadata, created_at, updated_at
) VALUES (
    'demo-nginx',
    'Demo Nginx Web Service',
    'SERVICE',
    'demo',
    'http://demo-nginx:8088/healthz',
    'HEALTHY',
    {'exporter': 'blackbox-exporter', 'tier': 'application'},
    toTimestamp(now()),
    toTimestamp(now())
) IF NOT EXISTS;

INSERT INTO resources_by_id (
    resource_id, name, resource_type, environment, host_address, health_status, metadata, created_at, updated_at
) VALUES (
    'demo-mysql',
    'Demo MySQL Target (Monitored Only)',
    'DATABASE',
    'demo',
    'demo-mysql:3306',
    'HEALTHY',
    {'exporter': 'blackbox-exporter', 'tier': 'database'},
    toTimestamp(now()),
    toTimestamp(now())
) IF NOT EXISTS;
