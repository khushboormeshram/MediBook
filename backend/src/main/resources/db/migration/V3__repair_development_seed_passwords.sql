-- Repair the development seed password hashes.
-- V2 shipped a legacy BCrypt hash that does not match the documented local
-- demo password. This migration rewrites only those unchanged seed hashes so
-- any password changed by a developer is preserved. Local demos only.
UPDATE app_user
SET password_hash = '$2a$12$MEdg0TYKnBPiTBNVTs1RlO/6.p5NpCQSxpxvoehybC3h162Le.bMy'
WHERE email IN ('admin@medibook.local','patient@medibook.local','doctor@medibook.local','doctor2@medibook.local')
  AND password_hash = '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy';
