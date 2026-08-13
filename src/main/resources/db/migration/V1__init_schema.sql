CREATE TABLE app_user (
    id BIGSERIAL PRIMARY KEY,
    email VARCHAR(255) NOT NULL UNIQUE,
    full_name VARCHAR(255) NOT NULL,
    cohort_code VARCHAR(64),
    created_at TIMESTAMPTZ NOT NULL
);

CREATE TABLE membership_plan (
    id BIGSERIAL PRIMARY KEY,
    code VARCHAR(64) NOT NULL UNIQUE,
    name VARCHAR(128) NOT NULL,
    duration_months INTEGER NOT NULL CHECK (duration_months > 0),
    price NUMERIC(12, 2) NOT NULL CHECK (price >= 0),
    currency VARCHAR(3) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE membership_tier (
    id BIGSERIAL PRIMARY KEY,
    code VARCHAR(64) NOT NULL UNIQUE,
    name VARCHAR(128) NOT NULL,
    rank INTEGER NOT NULL UNIQUE,
    active BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE membership_benefit (
    id BIGSERIAL PRIMARY KEY,
    code VARCHAR(64) NOT NULL UNIQUE,
    benefit_type VARCHAR(64) NOT NULL,
    name VARCHAR(128) NOT NULL,
    description VARCHAR(512),
    discount_percent NUMERIC(5, 2),
    applicable_categories VARCHAR(512),
    coupon_code VARCHAR(64),
    active BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE tier_benefit (
    tier_id BIGINT NOT NULL REFERENCES membership_tier (id),
    benefit_id BIGINT NOT NULL REFERENCES membership_benefit (id),
    PRIMARY KEY (tier_id, benefit_id)
);

CREATE TABLE tier_eligibility_rule (
    id BIGSERIAL PRIMARY KEY,
    rule_type VARCHAR(64) NOT NULL,
    target_tier_id BIGINT NOT NULL REFERENCES membership_tier (id),
    min_order_count INTEGER,
    min_monthly_order_value NUMERIC(12, 2),
    cohort_code VARCHAR(64),
    active BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE membership_subscription (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES app_user (id),
    plan_id BIGINT NOT NULL REFERENCES membership_plan (id),
    tier_id BIGINT NOT NULL REFERENCES membership_tier (id),
    status VARCHAR(32) NOT NULL,
    started_at TIMESTAMPTZ NOT NULL,
    expires_at TIMESTAMPTZ NOT NULL,
    cancelled_at TIMESTAMPTZ,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL
);

-- One active membership per user. Cancelled/expired history is allowed.
CREATE UNIQUE INDEX uq_active_subscription_per_user
    ON membership_subscription (user_id)
    WHERE status = 'ACTIVE';

CREATE INDEX idx_subscription_user ON membership_subscription (user_id);
CREATE INDEX idx_subscription_status ON membership_subscription (status);
CREATE INDEX idx_subscription_expires ON membership_subscription (expires_at);

CREATE TABLE user_order_metrics (
    user_id BIGINT PRIMARY KEY REFERENCES app_user (id),
    lifetime_order_count INTEGER NOT NULL DEFAULT 0 CHECK (lifetime_order_count >= 0),
    monthly_order_value NUMERIC(12, 2) NOT NULL DEFAULT 0 CHECK (monthly_order_value >= 0),
    metrics_month DATE NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_tier_rule_type ON tier_eligibility_rule (rule_type);
CREATE INDEX idx_tier_rule_target ON tier_eligibility_rule (target_tier_id);
