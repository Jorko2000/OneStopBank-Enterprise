# Local Operations Runbook

## Start / stop

```bash
docker compose up -d
docker compose ps
docker compose logs -f kafka
docker compose down
```

## Reset local data

```bash
docker compose down -v
```

This permanently removes local development volumes.

## Common checks

- PostgreSQL: `pg_isready -h localhost -p 5432`
- Redis: `redis-cli -h localhost -p 6379 -a "$REDIS_PASSWORD" ping`
- Kafka UI: open `http://localhost:8080`
- Prometheus: open `http://localhost:9090`
- Grafana: open `http://localhost:3001`

Do not run destructive reset commands against shared or production environments.
