# CI/CD operations

## Quality gates

Pull requests into `dev`, `test`, or `prod` run `.github/workflows/ci.yml`.
Configure the **Required quality gate** job as a required status check in branch protection.

Push deployments also run the applicable backend or frontend checks before publishing an image, so a direct push cannot bypass the build gates.

## Swarm deployments

- `test` deploys to the GitHub `test` Environment.
- `prod` deploys to the GitHub `production` Environment.
- Application images are deployed by registry digest. The Git SHA tag is retained for discovery, but it is not used as the runtime reference.
- Test builds also publish a content-hash candidate tag. Production promotes that exact candidate manifest instead of rebuilding it; a direct production change without a tested candidate fails closed.
- Database, application proxy, and shared edge changes are detected separately. An ordinary backend or frontend release does not restart PostgreSQL or the shared edge.
- The workflow pre-pulls application images sequentially, applies detached Swarm updates, and then waits in one shared convergence loop for every affected service (requiring stable replicas, Running tasks, and container IDs before declaring convergence) and checks the public health and frontend endpoints.
- Deployment secrets are versioned Docker Swarm secrets. They are not persisted as plaintext files under `/home/event-ticket/secrets`.

Configure at least one required reviewer on the `production` Environment before enabling the production workflow.

## Rollback

Run **Roll back Docker Swarm application** manually and provide one or both previous GHCR image references in digest form:

```text
ghcr.io/<repository-owner>/event-ticket-be@sha256:<64-hex-digest>
ghcr.io/<repository-owner>/event-ticket-fe@sha256:<64-hex-digest>
```

The rollback workflow restricts images to this repository owner, waits for Swarm convergence, and performs a public health check.

Old versioned secrets are intentionally retained because running and rollback service specifications may still reference them. Remove a secret only after `docker secret inspect` confirms that no service uses it.
