# corporate-credit backend

## Local database

```
podman compose up -d
```

Connection settings come from `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USER` and `DB_PASSWORD`; the defaults match `compose.yaml`.

## Tests on Podman

Tests use Testcontainers and need the Podman API socket:

```
systemctl --user enable --now podman.socket
export DOCKER_HOST=unix://$XDG_RUNTIME_DIR/podman/podman.sock
export TESTCONTAINERS_RYUK_DISABLED=true
./mvnw verify
```

## API docs and operations

With the application on `localhost:8080`:

- Swagger UI: http://localhost:8080/swagger-ui.html
- OpenAPI JSON: http://localhost:8080/v3/api-docs
- Health: http://localhost:8080/actuator/health (probes: `/actuator/health/liveness`, `/actuator/health/readiness`)
- Info: http://localhost:8080/actuator/info
- Metrics: http://localhost:8080/actuator/metrics
- Prometheus: http://localhost:8080/actuator/prometheus

The `prod` profile turns Swagger UI and the OpenAPI JSON off. The API title, description and version come from `credit.api-docs.*`.
