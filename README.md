# Smart Pharmacy ERP System

Welcome to the Smart Pharmacy ERP repository! This system consists of a robust Spring Boot backend, a modern React/Vue frontend (Arabic RTL), a PostgreSQL database, and deep integration with Odoo for financial tracking.

## Architecture Stack
- **Backend:** Java 17+, Spring Boot, Maven, Flyway
- **Frontend:** Node.js 18+, React (TailwindCSS, RTL)
- **Database:** PostgreSQL (Containerized via Docker)
- **Integrations:** Odoo v16/v17 (via XML-RPC), AI microservices (Python/Flask)

---

## 🐳 Docker Orchestration (Production/Testing)

This project is fully containerized using Docker and Docker Compose. Follow these instructions to spin up the entire stack with a single command.

### Prerequisites
- Docker & Docker Compose installed on your local machine.

### 1. Configure Environment Variables
Copy the example environment file and configure your secrets in the root directory:
```bash
cp .env.example .env
```
Ensure you set your `JWT_SECRET` and Odoo credentials inside `.env`.

### 2. Start the Application
Run the master orchestrator to build and start the containers in the background:
```bash
docker-compose up --build -d
```
The services will be dynamically linked and available at:
- **Frontend UI (Nginx):** `http://localhost:3000`
- **Backend API (Spring Boot):** `http://localhost:8080`
- **Database (PostgreSQL):** `localhost:5432`

### 3. View Logs
To follow the logs for all running services in real-time:
```bash
docker-compose logs -f
```
To view logs for a specific service (e.g., the backend):
```bash
docker-compose logs -f backend
```

### 4. Shut Down Safely
To gracefully stop the application and remove the containers (your database data will persist safely in the named volume):
```bash
docker-compose down
```
If you ever want to completely wipe the database and start fresh with new Flyway migrations:
```bash
docker-compose down -v
```

---

## 🧪 Local Development (Non-Docker)
If you prefer running components locally for debugging:
1. Start DB: `docker-compose up -d db`
2. Backend: `cd modules/backend/erp-backend && mvn clean spring-boot:run`
3. Frontend: `cd modules/frontend/erp-web && npm install && npm run dev`


