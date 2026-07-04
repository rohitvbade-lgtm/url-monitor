CREATE TABLE monitored_urls (
    id BIGSERIAL PRIMARY KEY,
    url VARCHAR(2048) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE health_checks (
    id BIGSERIAL PRIMARY KEY,
    monitored_url_id BIGINT NOT NULL REFERENCES monitored_urls (id) ON DELETE CASCADE,
    status_code INTEGER,
    response_time_ms BIGINT NOT NULL,
    is_up BOOLEAN NOT NULL,
    error_message VARCHAR(1024),
    checked_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_monitored_urls_active ON monitored_urls (active);
CREATE UNIQUE INDEX uq_monitored_urls_active_url ON monitored_urls (url) WHERE active = TRUE;
CREATE INDEX idx_health_checks_url_checked_at ON health_checks (monitored_url_id, checked_at DESC);
