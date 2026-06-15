-- ============================================================
-- GSIPS — Complete SQL Setup
-- Run all queries in pgAdmin on assetra_dev database
-- Run in ORDER — 01 first, 05 last
-- ============================================================


-- ============================================================
-- 01_security_migration.sql
-- Adds lockout fields for brute force protection
-- ============================================================

ALTER TABLE accounts
    ADD COLUMN IF NOT EXISTS failed_login_attempts INT NOT NULL DEFAULT 0,
    ADD COLUMN IF NOT EXISTS locked_until TIMESTAMP;

-- Verify
SELECT column_name FROM information_schema.columns
WHERE table_name = 'accounts'
  AND column_name IN ('failed_login_attempts', 'locked_until');


-- ============================================================
-- 02_seed_roles.sql
-- Insert the 5 roles GSIPS needs
-- ============================================================

INSERT INTO roles (id, role_name, description, created_at, updated_at)
VALUES
  (gen_random_uuid(), 'investor',      'Regular investor managing SIPs',        NOW(), NOW()),
  (gen_random_uuid(), 'moderator',     'Community content moderator',           NOW(), NOW()),
  (gen_random_uuid(), 'support_agent', 'Customer support agent',                NOW(), NOW()),
  (gen_random_uuid(), 'analyst',       'Read-only analyst for reporting',       NOW(), NOW()),
  (gen_random_uuid(), 'super_admin',   'Full system administrator',             NOW(), NOW())
ON CONFLICT (role_name) DO NOTHING;

-- Verify
SELECT id, role_name FROM roles ORDER BY role_name;


-- ============================================================
-- 03_reset_token_migration.sql
-- Adds password reset fields for forgot-password flow
-- ============================================================

ALTER TABLE accounts
    ADD COLUMN IF NOT EXISTS reset_token       VARCHAR(255),
    ADD COLUMN IF NOT EXISTS reset_token_expiry TIMESTAMP;

-- Verify
SELECT column_name FROM information_schema.columns
WHERE table_name = 'accounts'
  AND column_name IN ('reset_token', 'reset_token_expiry');


-- ============================================================
-- 04_nav_scheduler_migration.sql
-- Adds NAV tracking fields to funds table
-- Used by nightly scheduler and goal progress APIs
-- ============================================================

ALTER TABLE funds
    ADD COLUMN IF NOT EXISTS nav_last_fetched_at  TIMESTAMP,
    ADD COLUMN IF NOT EXISTS nav_fetch_failed     BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN IF NOT EXISTS nav_fetch_error      VARCHAR(500);

-- Verify all NAV columns exist
SELECT column_name, data_type
FROM information_schema.columns
WHERE table_name = 'funds'
  AND column_name IN (
      'current_nav',
      'current_nav_date',
      'nav_last_fetched_at',
      'nav_fetch_failed',
      'nav_fetch_error'
  )
ORDER BY column_name;

-- Expected:
-- current_nav          | numeric
-- current_nav_date     | date
-- nav_fetch_error      | character varying
-- nav_fetch_failed     | boolean
-- nav_last_fetched_at  | timestamp without time zone


-- ============================================================
-- 05_tags_migration.sql
-- Adds tags column to posts table
-- Tags are stored as comma-separated hashtag strings
-- Example: "#sipjourney,#mutualfunds,#longterminvesting"
-- ============================================================

ALTER TABLE posts
    ADD COLUMN IF NOT EXISTS tags VARCHAR(500);

-- Verify
SELECT column_name, data_type, character_maximum_length
FROM information_schema.columns
WHERE table_name = 'posts'
  AND column_name = 'tags';


-- ============================================================
-- VERIFICATION — Run after all migrations
-- ============================================================

-- Check accounts table
SELECT column_name FROM information_schema.columns
WHERE table_name = 'accounts'
ORDER BY ordinal_position;

-- Check funds table NAV columns
SELECT amfi_scheme_name, current_nav, current_nav_date,
       nav_fetch_failed, nav_last_fetched_at
FROM funds
LIMIT 5;

-- Check posts table tags column
SELECT id, title, tags FROM posts LIMIT 5;

-- Check roles
SELECT role_name FROM roles ORDER BY role_name;

-- ============================================================
-- AFTER MIGRATIONS — Do this in Swagger
-- ============================================================
-- 1. Register admin account via POST /api/auth/register
-- 2. Create super_admin role account via POST /api/admin/create-admin
-- 3. Add funds via POST /api/funds (admin token)
-- 4. Trigger NAV update via POST /api/funds/trigger-nav-update
-- 5. Now investors can create SIPs and record instalments
-- ============================================================
