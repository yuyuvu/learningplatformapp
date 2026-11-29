#!/bin/sh
set -eu
# Создаём отдельного пользователя приложения без административных прав PostgreSQL и отдельную базу для тестов.
psql --username "$POSTGRES_USER" --dbname postgres --set=ON_ERROR_STOP=1 --set=app_password="$APP_DB_PASSWORD" <<'SQL'
CREATE ROLE learning LOGIN PASSWORD :'app_password' NOSUPERUSER NOCREATEDB NOCREATEROLE;
CREATE DATABASE learning OWNER learning;
CREATE DATABASE learning_test OWNER learning;
SQL
