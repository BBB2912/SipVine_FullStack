-- ============================================================
-- GSIPS — Roles Seed Script
-- Run this ONCE in pgAdmin on assetra_dev
-- BEFORE starting the application
-- ============================================================

-- Insert all platform roles (safe — uses INSERT ... ON CONFLICT DO NOTHING)
INSERT INTO roles (id, name, description, is_system)
VALUES
  (gen_random_uuid(), 'investor',      'Default role — all public registrations', true),
  (gen_random_uuid(), 'moderator',     'Community moderator — can flag/remove posts and comments', true),
  (gen_random_uuid(), 'support_agent', 'Support team — manages tickets and messages', true),
  (gen_random_uuid(), 'analyst',       'Read-only admin — views reports and audit logs', true),
  (gen_random_uuid(), 'super_admin',   'Full access — manages users, roles, permissions', true)
ON CONFLICT (name) DO NOTHING;

-- Verify
SELECT id, name, description FROM roles ORDER BY name;

-- ============================================================
-- IMPORTANT: Run this to create the first super_admin account
-- Change the email and password before running
-- Password below = Test@1234 (hashed — change it after login)
-- ============================================================
-- After running the app, use POST /api/admin/create-admin endpoint
-- to create admin accounts securely.
-- ============================================================
