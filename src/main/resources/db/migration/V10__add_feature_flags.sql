CREATE TABLE feature_flags (
    name VARCHAR(100) PRIMARY KEY,
    enabled BOOLEAN NOT NULL DEFAULT FALSE,
    rollout_percentage INTEGER NOT NULL DEFAULT 100,
    description VARCHAR(500),
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP
);

INSERT INTO feature_flags (name, enabled, rollout_percentage, description, created_at)
VALUES ('bulk-import', true, 100, 'CSV bulk import feature', CURRENT_TIMESTAMP),
       ('webhook-admin', true, 100, 'Admin webhook management', CURRENT_TIMESTAMP),
       ('advanced-filter', true, 100, 'Advanced multi-criteria filter', CURRENT_TIMESTAMP);
