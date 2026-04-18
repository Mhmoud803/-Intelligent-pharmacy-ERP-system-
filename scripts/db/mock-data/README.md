# Mock Data Scripts

**Authoritative location:**
`modules/backend/erp-backend/src/main/resources/mock-data/`

Scripts in that folder are **not** orphaned development SQL &mdash; they are loaded
at runtime from the Java classpath by the `MockDataSeeder` Spring bean
(`com.erp.config.MockDataSeeder`) whenever the backend starts with the `dev`
profile active *and* the `products` table is empty.

Do **not** move these scripts here, or out of `src/main/resources/mock-data/`:
if they are moved out of the classpath the seeder will silently find nothing
and the dev database will never be populated.

## Execution order

Scripts are executed in lexicographic filename order. FK-dependent fixtures
use numeric prefixes (e.g. `01_inventory_sample_data.sql`, `02_low_stock_test_data.sql`)
to guarantee deterministic ordering.

## Adding a new fixture

1. Drop the new `.sql` file into
   `modules/backend/erp-backend/src/main/resources/mock-data/` using the next
   available two-digit prefix.
2. Make the statements idempotent (`ON CONFLICT DO NOTHING`, `WHERE NOT EXISTS`,
   etc.). Even though the seeder only fires on an empty database, idempotent
   fixtures are safer to re-run manually and easier to review.
3. Restart the backend on an empty database (drop/create `pharmacy`, then
   `mvn spring-boot:run`).

## Running fixtures manually

If you just want to reload fixtures without dropping the database, you can run
them by hand:

```bash
PGPASSWORD="${DB_PASSWORD:?set DB_PASSWORD}" \
  psql -h "${DB_HOST:-localhost}" -U "${DB_USERNAME:-postgres}" -d "${DB_NAME:-pharmacy}" \
  -f modules/backend/erp-backend/src/main/resources/mock-data/01_inventory_sample_data.sql
```

## Why this directory exists

The project's script layout reserves `scripts/db/mock-data/` for documentation
and for any future mock-data artifacts that are **not** consumed by the Spring
seeder (e.g. CSV dumps or JSON fixtures for a microservice).
