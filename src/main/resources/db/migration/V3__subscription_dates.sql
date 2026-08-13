ALTER TABLE membership_subscription
    ADD CONSTRAINT chk_subscription_dates
        CHECK (expires_at > started_at);
