# corporate-credit backend

Spring Boot 4.2 API on Java 25.

```bash
podman compose up -d      # PostgreSQL, settings from DB_* variables
./mvnw spring-boot:run    # http://localhost:8080
./mvnw verify             # all tests; needs the container socket, see below
```

Docs: [architecture](../docs/architecture.md) · [API](../docs/api.md) · [operations](../docs/operations.md) · [testing and Podman](../docs/testing.md#podman) · [development](../docs/development.md).
