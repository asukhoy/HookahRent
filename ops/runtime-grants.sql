-- Run as schema owner after schema.sql. The deployment creates dymsher_runtime separately.
GRANT USAGE ON SCHEMA public TO dymsher_runtime;
GRANT USAGE ON ALL SEQUENCES IN SCHEMA public TO dymsher_runtime;
GRANT SELECT, INSERT, UPDATE ON app_user, rental, dispute, point_code_guard TO dymsher_runtime;
GRANT SELECT, INSERT, UPDATE, DELETE ON point, kit, tariff TO dymsher_runtime;
GRANT SELECT, INSERT, DELETE ON login_attempt, registration_event, security_event TO dymsher_runtime;
GRANT SELECT, INSERT ON audit_event TO dymsher_runtime;
