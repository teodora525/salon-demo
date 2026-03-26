#!/usr/bin/env bash
# Clears all data from the salon database and resets Flyway so migrations re-run.
# Usage: bash /opt/salon/salon-demo/scripts/clear-db.sh

set -euo pipefail

COMPOSE_DIR="/opt/salon/salon-demo"
DB_CONTAINER="salon-demo-db-1"
DB_USER="salon"
DB_NAME="salon"

echo "=== Salon DB Reset ==="
echo "This will DELETE all data and drop all tables."
read -p "Are you sure? (y/N): " confirm
[[ "$confirm" =~ ^[Yy]$ ]] || { echo "Aborted."; exit 0; }

echo "Dropping all tables..."
docker exec -i "$DB_CONTAINER" psql -U "$DB_USER" -d "$DB_NAME" <<'SQL'
DO $$
DECLARE
    r RECORD;
BEGIN
    -- Drop all tables in public schema (cascade handles FKs)
    FOR r IN (SELECT tablename FROM pg_tables WHERE schemaname = 'public') LOOP
        EXECUTE 'DROP TABLE IF EXISTS public.' || quote_ident(r.tablename) || ' CASCADE';
    END LOOP;
END $$;
SQL

echo "Tables dropped. Restarting backend so Flyway re-creates everything..."
cd "$COMPOSE_DIR"
docker compose restart backend

echo ""
echo "Done. Flyway will re-run all migrations (V1, V2, V3) on startup."
echo "Admin PIN will be re-initialized from .env (ADMIN_PIN=${ADMIN_PIN:-1234})."
