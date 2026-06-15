-- ============================================================
-- GSIPS Security Migration
-- Run this in pgAdmin on your assetra_dev database BEFORE
-- starting the application with the new security files.
-- ============================================================

-- Add account lockout columns to accounts table
ALTER TABLE accounts
    ADD COLUMN IF NOT EXISTS failed_login_attempts INT NOT NULL DEFAULT 0,
    ADD COLUMN IF NOT EXISTS locked_until TIMESTAMP;

-- Verify columns added
SELECT column_name, data_type
FROM information_schema.columns
WHERE table_name = 'accounts'
  AND column_name IN ('failed_login_attempts', 'locked_until');

-- ============================================================
-- END OF MIGRATION
-- ============================================================
