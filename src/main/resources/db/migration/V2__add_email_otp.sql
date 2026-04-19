-- ============================================================
-- V2: Email OTP verification for user registration
-- ============================================================

-- 1. Add email_verified column to users
--    Existing seeded users (system user) are pre-verified.
ALTER TABLE users ADD COLUMN IF NOT EXISTS email_verified BOOLEAN NOT NULL DEFAULT FALSE;
UPDATE users SET email_verified = TRUE;   -- all existing rows are verified

-- 2. OTP store (tenant-isolated)
CREATE TABLE IF NOT EXISTS email_otps (
    id         BIGSERIAL    PRIMARY KEY,
    email      VARCHAR(255) NOT NULL,
    tenant_id  BIGINT       NOT NULL,
    otp_code   VARCHAR(6)   NOT NULL,
    expires_at TIMESTAMP    NOT NULL,
    used       BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP    NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_email_otps_lookup
    ON email_otps(email, tenant_id, used);
