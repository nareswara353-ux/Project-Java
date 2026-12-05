CREATE TABLE webhooks (
    id UUID PRIMARY KEY,
    url VARCHAR(500) NOT NULL,
    secret VARCHAR(128) NOT NULL,
    events VARCHAR(500) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    description VARCHAR(255),
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP
);

CREATE INDEX idx_webhooks_active ON webhooks(active);
