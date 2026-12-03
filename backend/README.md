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
