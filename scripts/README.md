# scripts/

Repository-level operational scripts. **None** of the files under this folder
are executed automatically by the application &mdash; they exist purely for
developer and operator use.

```
scripts/
├── db/
│   ├── mock-data/     # Pointer to the classpath-bundled seed scripts (see README there)
│   └── ops/           # Standalone maintenance SQL (manual execution)
└── dev-tools/         # Shell helpers for local development
```

## `db/ops/` &mdash; Manual maintenance SQL

These are **not** Flyway migrations. They are one-off scripts intended to be
executed by hand against a running database when the corresponding feature is
needed. The authoritative schema lives in
`modules/backend/erp-backend/src/main/resources/db/migration/`.

| File | Purpose |
|------|---------|
| `01-ai-supplier-analytics-bootstrap.sql` | Creates `ai_supplier_order_log` and backfills sample data for the optional AI supplier-ranking service. Run only if that service is being used. |
| `02-add-replenishment-status-values.sql`  | Adds `SENT` and `RECEIVED` values to the `generic_status_t` enum. Required by the extended replenishment status workflow (`APPROVED → SENT → RECEIVED`). |

Run them with `psql`, e.g.:

```bash
PGPASSWORD="${DB_PASSWORD:?set DB_PASSWORD}" \
  psql -h "${DB_HOST:-localhost}" -U "${DB_USERNAME:-postgres}" -d "${DB_NAME:-pharmacy}" \
  -f scripts/db/ops/01-ai-supplier-analytics-bootstrap.sql
```

## `db/mock-data/` &mdash; Seed data pointer

See [`db/mock-data/README.md`](db/mock-data/README.md). The actual seed SQL
lives on the classpath at
`modules/backend/erp-backend/src/main/resources/mock-data/` because it is
loaded by `com.erp.config.MockDataSeeder` at startup.

## `dev-tools/` &mdash; Developer shell helpers

| Script | What it does |
|--------|--------------|
| `install-deps.sh`    | Builds the backend (`mvn clean install -DskipTests`) and installs frontend dependencies (`npm install`). Run once after a fresh clone. |
| `create-db.sh`       | Creates the PostgreSQL `pharmacy` database if it does not already exist. |
| `check-database.sh`  | Prints the Postgres version and first tables &mdash; a quick liveness probe. |
| `run-backend.sh`     | Starts the Spring Boot backend with the usual dev environment variables. |
| `start-dev-env.sh`   | Starts **both** backend (`:8080`) and frontend (`:5173`) with logs in `/tmp/`. |

### Environment variables

All dev-tools scripts read the database connection from environment variables
(never from hardcoded values). Defaults shown:

| Variable      | Default       |
|---------------|---------------|
| `DB_HOST`     | `localhost`   |
| `DB_NAME`     | `pharmacy`    |
| `DB_USERNAME` | `postgres`    |
| `DB_PASSWORD` | *(required)*  |

Set them once per shell session (e.g. in a `.env` you `source`, or export
manually):

```bash
export DB_HOST=localhost
export DB_NAME=pharmacy
export DB_USERNAME=postgres
export DB_PASSWORD=yoursecret
```
