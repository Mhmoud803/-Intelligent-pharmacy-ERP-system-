# Smart ERP System

## Requirements

- Java 17+
- Maven
- Node.js 18+
- PostgreSQL

## Project Structure

- `modules/backend/erp-backend` – Spring Boot backend (Warehouse, Inventory, Purchases, etc.)
- `modules/frontend/erp-web` – React frontend (Arabic RTL UI)
- `docs/` – Technical documentation (data dictionary, architecture notes)

## Setup Instructions

1. **Clone the repository**

   ```bash
   git clone https://github.com/your-org/smart-erp.git
   cd smart-erp
   ```

2. **Configure the database in `application.yml`**

   Edit `modules/backend/erp-backend/src/main/resources/application.yml` and update:

   ```yaml
   spring:
     datasource:
       url: jdbc:postgresql://localhost:5432/pharmacy
       username: your_db_user
       password: your_db_password
   ```

3. **Run the setup script**

   Linux / macOS:

   ```bash
   ./setup.sh
   ```

   Windows:

   ```bat
   setup.bat
   ```

4. **Start the backend**

   ```bash
   cd modules/backend/erp-backend
   mvn spring-boot:run
   ```

5. **Start the frontend**

   ```bash
   cd modules/frontend/erp-web
   npm run dev
   ```

## Database

- Flyway runs automatically on application startup.
- All schema and seed data are defined under:

  ```text
  modules/backend/erp-backend/src/main/resources/db/migration
  ```

- No manual SQL is required to create or update the schema.

## Testing

To run the Warehouse module unit tests:

```bash
cd modules/backend/erp-backend
mvn test -Dtest=\"com.erp.warehouse.service.*Test\"
```

To run the full backend test suite:

```bash
mvn test
```
