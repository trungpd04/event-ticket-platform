#!/bin/sh
set -eu

read_secret() {
  secret_path=$1
  variable_name=$2
  if [ -f "$secret_path" ]; then
    secret_value=$(cat "$secret_path")
    export "$variable_name=$secret_value"
  fi
}

read_secret /run/secrets/db_password SPRING_DATASOURCE_PASSWORD
read_secret /run/secrets/mail_username MAIL_USERNAME
read_secret /run/secrets/mail_password MAIL_PASSWORD
read_secret /run/secrets/admin_email ADMIN_EMAIL
read_secret /run/secrets/admin_password ADMIN_PASSWORD

if [ -n "${SPRING_DATASOURCE_URL:-}" ]; then
  db_host=$(printf '%s' "$SPRING_DATASOURCE_URL" | sed -n 's|jdbc:postgresql://\([^:/]*\).*|\1|p')
  db_port=$(printf '%s' "$SPRING_DATASOURCE_URL" | sed -n 's|jdbc:postgresql://[^:/]*:\([0-9]*\).*|\1|p')
  db_port=${db_port:-5432}
  attempts=0
  until nc -z "$db_host" "$db_port" 2>/dev/null; do
    attempts=$((attempts + 1))
    [ "$attempts" -lt 150 ] || break
    sleep 2
  done
fi

exec "$@"
