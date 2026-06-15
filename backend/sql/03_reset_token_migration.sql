-- ============================================================
-- GSIPS Reset Token Migration
-- Run AFTER 01_security_migration.sql
-- ============================================================
ALTER TABLE accounts
    ADD COLUMN IF NOT EXISTS reset_token        VARCHAR(100),
    ADD COLUMN IF NOT EXISTS reset_token_expiry TIMESTAMP;

-- Verify
SELECT column_name, data_type
FROM information_schema.columns
WHERE table_name = 'accounts'
  AND column_name IN ('reset_token', 'reset_token_expiry');
