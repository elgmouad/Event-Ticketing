#!/bin/sh
# Database per Service: one database and one account for each service.
# The PostgreSQL image runs this script once, when the data volume is empty.
set -eu

create_database() {
    name="$1"
    password="$2"
    psql -v ON_ERROR_STOP=1 -v db="${name}_db" -v role="${name}_user" -v password="$password" \
        --username "$POSTGRES_USER" --dbname postgres <<'SQL'
CREATE ROLE :"role" LOGIN PASSWORD :'password';
CREATE DATABASE :"db" OWNER :"role";
REVOKE ALL ON DATABASE :"db" FROM PUBLIC;
SQL
}

create_database auth "$AUTH_DB_PASSWORD"
create_database event "$EVENT_DB_PASSWORD"
create_database booking "$BOOKING_DB_PASSWORD"
create_database payment "$PAYMENT_DB_PASSWORD"
