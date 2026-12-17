-- Executed by the one-shot migration service, never by the application.
\set ON_ERROR_STOP on
\getenv runtime_password DB_PASSWORD
\getenv profile SPRING_PROFILES_ACTIVE
BEGIN;
REVOKE CREATE ON SCHEMA public FROM PUBLIC;
SELECT 'CREATE ROLE dymsher_runtime LOGIN'
WHERE NOT EXISTS (SELECT FROM pg_roles WHERE rolname = 'dymsher_runtime') \gexec
ALTER ROLE dymsher_runtime PASSWORD :'runtime_password';
\ir schema.sql
\ir runtime-grants.sql
SELECT :'profile' = 'dev' AS seed_dev \gset
\if :seed_dev
  \ir demo-data.sql
\endif
COMMIT;
