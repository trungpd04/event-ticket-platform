#!/bin/sh
set -eu

required_variables="DEPLOY_ENV GHCR_OWNER GHCR_TOKEN SWARM_ADVERTISE_ADDR BACKEND_CHANGED PROCESS_CHANGED FRONTEND_CHANGED APP_INFRA_CHANGED DB_INFRA_CHANGED EDGE_INFRA_CHANGED"
for variable_name in $required_variables; do
  eval "variable_value=\${$variable_name-}"
  if [ -z "$variable_value" ]; then
    echo "ERROR: required variable $variable_name is empty" >&2
    exit 1
  fi
done

case "$DEPLOY_ENV" in
  test)
    config_dir=/home/event-ticket/event-ticket-configuration/test
    app_manifest=docker-compose.swarm.test-app.yml
    db_manifest=docker-compose.swarm.test-db.yml
    app_stack=event-ticket-test-app
    db_stack=event-ticket-test-db
    legacy_stack=event-ticket-test
    network=event-ticket-network-test
    db_volume=event-ticket-configuration_postgres_test_data
    tunnel_name=event-ticket-test-pg-local
    tunnel_port=5433
    ;;
  prod)
    config_dir=/home/event-ticket/event-ticket-configuration/prod
    app_manifest=docker-compose.swarm.prod-app.yml
    db_manifest=docker-compose.swarm.prod-db.yml
    app_stack=event-ticket-prod-app
    db_stack=event-ticket-prod-db
    legacy_stack=event-ticket-prod
    network=event-ticket-network-prod
    db_volume=event-ticket-configuration_postgres_prod_data
    tunnel_name=event-ticket-prod-pg-local
    tunnel_port=5434
    ;;
  *)
    echo "ERROR: DEPLOY_ENV must be test or prod" >&2
    exit 1
    ;;
esac

edge_dir=/home/event-ticket/event-ticket-configuration/edge
edge_stack=event-ticket-edge

service_exists() {
  docker service inspect "$1" >/dev/null 2>&1
}

wait_for_service() {
  service_name=$1
  attempt=1
  while [ "$attempt" -le 90 ]; do
    update_state=$(docker service inspect --format '{{if .UpdateStatus}}{{.UpdateStatus.State}}{{end}}' "$service_name" 2>/dev/null || true)
    replicas=$(docker service ls --filter "name=$service_name" --format '{{.Replicas}}' 2>/dev/null || true)

    case "$update_state" in
      paused|rollback_started|rollback_paused|rollback_completed)
        echo "ERROR: $service_name entered update state $update_state" >&2
        docker service ps --no-trunc "$service_name" >&2 || true
        return 1
        ;;
    esac

    if [ "$replicas" = "1/1" ] && { [ -z "$update_state" ] || [ "$update_state" = "completed" ]; }; then
      echo "$service_name converged ($replicas, state=${update_state:-initial})"
      return 0
    fi

    if [ $((attempt % 6)) -eq 0 ]; then
      echo "Waiting for $service_name ($replicas, state=${update_state:-initial}, attempt $attempt/90) ..."
    fi
    sleep 5
    attempt=$((attempt + 1))
  done

  echo "ERROR: timed out waiting for $service_name" >&2
  docker service ps --no-trunc "$service_name" >&2 || true
  return 1
}

current_image() {
  service_name=$1
  image=$(docker service inspect --format '{{.Spec.TaskTemplate.ContainerSpec.Image}}' "$service_name" 2>/dev/null || true)
  if [ -z "$image" ]; then
    echo "ERROR: no running image found for unchanged service $service_name" >&2
    echo "Deploy backend and frontend once before an infrastructure-only deployment." >&2
    exit 1
  fi
  printf '%s' "$image"
}

ensure_secret() {
  logical_name=$1
  value=$2
  export_name=$3
  if [ -z "$value" ]; then
    echo "ERROR: secret value for $logical_name is empty" >&2
    exit 1
  fi
  value_digest=$(printf '%s' "$value" | sha256sum | cut -c 1-16)
  swarm_secret_name="event-ticket-${DEPLOY_ENV}-${logical_name}-${value_digest}"
  if ! docker secret inspect "$swarm_secret_name" >/dev/null 2>&1; then
    printf '%s' "$value" | docker secret create "$swarm_secret_name" - >/dev/null
  fi
  eval "$export_name=\$swarm_secret_name"
  export "$export_name"
}

validate_running_nginx() {
  service_name=$1
  container_id=$(docker ps -q --filter "label=com.docker.swarm.service.name=$service_name" | head -n 1)
  if [ -n "$container_id" ]; then
    docker exec "$container_id" nginx -t
  fi
}

swarm_state=$(docker info --format '{{.Swarm.LocalNodeState}}')
case "$swarm_state" in
  active) ;;
  inactive)
    docker swarm init --advertise-addr "$SWARM_ADVERTISE_ADDR"
    ;;
  *)
    echo "ERROR: Docker Swarm is in unexpected state: $swarm_state" >&2
    exit 1
    ;;
esac

printf '%s' "$GHCR_TOKEN" | docker login ghcr.io -u "$GHCR_OWNER" --password-stdin

ensure_secret db-password "${DB_PASSWORD_VALUE-}" DB_PASSWORD_SECRET
ensure_secret jwt-secret "${JWT_SECRET_VALUE-}" JWT_SECRET_SECRET
ensure_secret google-client-id "${GOOGLE_CLIENT_ID_VALUE-}" GOOGLE_CLIENT_ID_SECRET
ensure_secret mail-username "${MAIL_USERNAME_VALUE-}" MAIL_USERNAME_SECRET
ensure_secret mail-password "${MAIL_PASSWORD_VALUE-}" MAIL_PASSWORD_SECRET
ensure_secret admin-email "${ADMIN_EMAIL_VALUE-}" ADMIN_EMAIL_SECRET
ensure_secret admin-password "${ADMIN_PASSWORD_VALUE-}" ADMIN_PASSWORD_SECRET
ensure_secret cloudinary-cloud-name "${CLOUDINARY_CLOUD_NAME_VALUE-}" CLOUDINARY_CLOUD_NAME_SECRET
ensure_secret cloudinary-api-key "${CLOUDINARY_API_KEY_VALUE-}" CLOUDINARY_API_KEY_SECRET
ensure_secret cloudinary-api-secret "${CLOUDINARY_API_SECRET_VALUE-}" CLOUDINARY_API_SECRET_SECRET
ensure_secret sepay-webhook-secret "${SEPAY_WEBHOOK_SECRET_VALUE-}" SEPAY_WEBHOOK_SECRET_SECRET
ensure_secret sepay-account-number "${SEPAY_ACCOUNT_NUMBER_VALUE-}" SEPAY_ACCOUNT_NUMBER_SECRET
ensure_secret sepay-bank-code "${SEPAY_BANK_CODE_VALUE-}" SEPAY_BANK_CODE_SECRET
ensure_secret sepay-payment-prefix "${SEPAY_PAYMENT_PREFIX_VALUE-}" SEPAY_PAYMENT_PREFIX_SECRET

if docker stack ls --format '{{.Name}}' | grep -qx "$legacy_stack"; then
  echo "Removing legacy stack $legacy_stack ..."
  docker stack rm "$legacy_stack"
  attempt=1
  while docker stack ls --format '{{.Name}}' | grep -qx "$legacy_stack"; do
    [ "$attempt" -le 30 ] || { echo "ERROR: legacy stack removal timed out" >&2; exit 1; }
    sleep 2
    attempt=$((attempt + 1))
  done
fi

for overlay_network in event-ticket-network-test event-ticket-network-prod; do
  if ! docker network inspect "$overlay_network" >/dev/null 2>&1; then
    docker network create --driver overlay --attachable "$overlay_network"
  fi
done

if ! docker volume inspect "$db_volume" >/dev/null 2>&1; then
  docker volume create "$db_volume"
fi

db_service="${db_stack}_postgres"
if [ "$DB_INFRA_CHANGED" = "true" ] || ! service_exists "$db_service"; then
  rendered_db_manifest=$(mktemp "$config_dir/${db_manifest}.rendered.XXXXXX")
  trap 'rm -f "$rendered_db_manifest"' EXIT HUP INT TERM
  envsubst '${DB_PASSWORD_SECRET}' < "$config_dir/$db_manifest" > "$rendered_db_manifest"
  docker stack deploy -c "$rendered_db_manifest" "$db_stack" --with-registry-auth
  rm -f "$rendered_db_manifest"
  trap - EXIT HUP INT TERM
  sleep 2
  wait_for_service "$db_service"
fi

if ! docker ps --format '{{.Names}}' | grep -qx "$tunnel_name"; then
  docker rm -f "$tunnel_name" >/dev/null 2>&1 || true
  docker run -d --restart unless-stopped --name "$tunnel_name" \
    --network "$network" \
    -p "127.0.0.1:$tunnel_port:5432" \
    alpine/socat \
    TCP-LISTEN:5432,fork,reuseaddr "TCP:${db_stack}_postgres:5432"
fi

backend_service="${app_stack}_backend"
process_service="${app_stack}_process"
frontend_service="${app_stack}_frontend"
app_nginx_service="${app_stack}_nginx"

if [ "$BACKEND_CHANGED" = "true" ]; then
  BE_IMAGE=${BACKEND_IMAGE:?BACKEND_IMAGE is required when backend changed}
else
  BE_IMAGE=$(current_image "$backend_service")
fi
if [ "$PROCESS_CHANGED" = "true" ]; then
  PROCESS_IMAGE=${PROCESS_IMAGE:?PROCESS_IMAGE is required when process changed}
else
  PROCESS_IMAGE=$(current_image "$process_service")
fi
if [ "$FRONTEND_CHANGED" = "true" ]; then
  FE_IMAGE=${FRONTEND_IMAGE:?FRONTEND_IMAGE is required when frontend changed}
else
  FE_IMAGE=$(current_image "$frontend_service")
fi
export BE_IMAGE PROCESS_IMAGE FE_IMAGE

if [ "$APP_INFRA_CHANGED" = "true" ]; then
  validate_running_nginx "$app_nginx_service"
fi

if [ "$BACKEND_CHANGED" = "true" ] || [ "$PROCESS_CHANGED" = "true" ] || [ "$FRONTEND_CHANGED" = "true" ] || [ "$APP_INFRA_CHANGED" = "true" ] || ! service_exists "$backend_service" || ! service_exists "$process_service"; then
  rendered_manifest=$(mktemp "$config_dir/${app_manifest}.rendered.XXXXXX")
  trap 'rm -f "$rendered_manifest"' EXIT HUP INT TERM
  envsubst '${BE_IMAGE} ${PROCESS_IMAGE} ${FE_IMAGE} ${DB_PASSWORD_SECRET} ${JWT_SECRET_SECRET} ${GOOGLE_CLIENT_ID_SECRET} ${MAIL_USERNAME_SECRET} ${MAIL_PASSWORD_SECRET} ${ADMIN_EMAIL_SECRET} ${ADMIN_PASSWORD_SECRET} ${CLOUDINARY_CLOUD_NAME_SECRET} ${CLOUDINARY_API_KEY_SECRET} ${CLOUDINARY_API_SECRET_SECRET} ${SEPAY_WEBHOOK_SECRET_SECRET} ${SEPAY_ACCOUNT_NUMBER_SECRET} ${SEPAY_BANK_CODE_SECRET} ${SEPAY_PAYMENT_PREFIX_SECRET}' < "$config_dir/$app_manifest" > "$rendered_manifest"
  docker stack deploy -c "$rendered_manifest" "$app_stack" --with-registry-auth
  rm -f "$rendered_manifest"
  trap - EXIT HUP INT TERM

  sleep 2
  wait_for_service "$backend_service"
  wait_for_service "$process_service"
  wait_for_service "$frontend_service"
  wait_for_service "$app_nginx_service"
  if [ "$APP_INFRA_CHANGED" = "true" ]; then
    docker service update --force "$app_nginx_service"
    sleep 2
    wait_for_service "$app_nginx_service"
  fi
fi

edge_service="${edge_stack}_nginx"
if [ "$EDGE_INFRA_CHANGED" = "true" ]; then
  validate_running_nginx "$edge_service"
fi

if [ "$EDGE_INFRA_CHANGED" = "true" ] || ! service_exists "$edge_service"; then
  docker stack deploy -c "$edge_dir/docker-compose.swarm.edge.yml" "$edge_stack" --with-registry-auth
  sleep 2
  wait_for_service "$edge_service"
  if [ "$EDGE_INFRA_CHANGED" = "true" ]; then
    docker service update --force "$edge_service"
    sleep 2
    wait_for_service "$edge_service"
  fi
fi

echo "Deployment completed with digest-pinned application images:"
docker service inspect --format '{{.Spec.Name}} {{.Spec.TaskTemplate.ContainerSpec.Image}}' "$backend_service" "$process_service" "$frontend_service"
