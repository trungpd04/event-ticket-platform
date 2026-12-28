#!/bin/sh
set -eu

case "${DEPLOY_ENV-}" in
  test)
    app_stack=event-ticket-test-app
    ;;
  prod)
    app_stack=event-ticket-prod-app
    ;;
  *)
    echo "ERROR: DEPLOY_ENV must be test or prod" >&2
    exit 1
    ;;
esac

if [ -z "${BACKEND_IMAGE-}" ] && [ -z "${PROCESS_IMAGE-}" ] && [ -z "${FRONTEND_IMAGE-}" ]; then
  echo "ERROR: provide at least one digest-pinned image" >&2
  exit 1
fi

validate_image() {
  image=$1
  component=$2
  expected_prefix="ghcr.io/${GHCR_OWNER}/event-ticket-${component}@sha256:"
  case "$image" in
    "$expected_prefix"*) ;;
    *)
      echo "ERROR: $component image must come from $expected_prefix" >&2
      exit 1
      ;;
  esac
  digest=${image#"$expected_prefix"}
  printf '%s\n' "$digest" | grep -Eq '^[a-f0-9]{64}$' || {
    echo "ERROR: invalid $component image; use a GHCR image pinned by sha256 digest" >&2
    exit 1
  }
}

wait_for_service() {
  service_name=$1
  attempt=1
  while [ "$attempt" -le 90 ]; do
    state=$(docker service inspect --format '{{if .UpdateStatus}}{{.UpdateStatus.State}}{{end}}' "$service_name" 2>/dev/null || true)
    svc_id=$(docker service inspect --format '{{.ID}}' "$service_name" 2>/dev/null || true)
    replicas=$(docker service ls --filter "id=$svc_id" --format '{{.Replicas}}' 2>/dev/null || true)
    case "$state" in
      paused|rollback_started|rollback_paused|rollback_completed)
        docker service ps --no-trunc "$service_name" >&2 || true
        return 1
        ;;
    esac
    if [ "$replicas" = "1/1" ] && [ "$state" = "completed" ]; then
      return 0
    fi
    sleep 5
    attempt=$((attempt + 1))
  done
  docker service ps --no-trunc "$service_name" >&2 || true
  return 1
}

printf '%s' "$GHCR_TOKEN" | docker login ghcr.io -u "$GHCR_OWNER" --password-stdin

if [ -n "${BACKEND_IMAGE-}" ]; then
  validate_image "$BACKEND_IMAGE" be
  backend_service="${app_stack}_backend"
  docker service update --detach=true --with-registry-auth --image "$BACKEND_IMAGE" "$backend_service"
  sleep 2
  wait_for_service "$backend_service"
fi

if [ -n "${PROCESS_IMAGE-}" ]; then
  validate_image "$PROCESS_IMAGE" process
  process_service="${app_stack}_process"
  docker service update --detach=true --with-registry-auth --image "$PROCESS_IMAGE" "$process_service"
  sleep 2
  wait_for_service "$process_service"
fi

if [ -n "${FRONTEND_IMAGE-}" ]; then
  validate_image "$FRONTEND_IMAGE" fe
  frontend_service="${app_stack}_frontend"
  docker service update --detach=true --with-registry-auth --image "$FRONTEND_IMAGE" "$frontend_service"
  sleep 2
  wait_for_service "$frontend_service"
fi

echo "Rollback completed"
