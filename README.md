# Laundry Order Management System

A laundry order management website and API. The frontend is a lightweight static site; the backend is a Java 17 and Spring Boot API backed by MySQL. It supports customer accounts, laundry services, addresses, pickup slots, orders, status history, invoices, and payments. Authentication uses JWT.

## Requirements

- Java 17 or later
- Maven 3.9 or later
- Node.js for running the static website without Docker
- Docker Desktop with Docker Compose, or MySQL 8 for a local database

## Run through npm

Open a terminal in the project root and run:

npm start

You can also use npm run dev. The command starts the local database, API, and website, then opens the site in your browser. No npm install is needed for this project.

The local MySQL setup uses host port 3308, database `laundry_db`, username `laundry`, and password `laundry-local`. In MySQL Workbench, use host `127.0.0.1` and port `3308`.

To create the schema manually in Workbench, open `database/workbench-schema.sql` and run it. It selects `laundry_db` and uses `CREATE TABLE IF NOT EXISTS`, so existing tables are left in place. Do not rerun the versioned files under `backend/src/main/resources/db/migration`; Flyway applies those automatically when the application starts.

## Start with Docker Compose

From the project folder, run:

```sh
docker compose up --build
```

Open the laundry website at <http://localhost:5173>. The API listens on <http://localhost:8080>; check its health at <http://localhost:8080/api/health> and browse the API documentation at <http://localhost:8080/swagger-ui.html>.

Stop the services with `Ctrl+C`. Run `docker compose down` to stop them while keeping the database volume. The database data is kept in the `laundry_mysql` volume.

## Run without Docker

Create a MySQL database and user:

```sql
CREATE DATABASE laundry_db CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
CREATE USER 'laundry'@'localhost' IDENTIFIED BY 'laundry-local';
GRANT ALL PRIVILEGES ON laundry_db.* TO 'laundry'@'localhost';
```

Then start the API from the project folder:

```sh
mvn spring-boot:run
```

In a second terminal, serve the website:

```sh
node frontend/server.mjs
```

Open <http://127.0.0.1:5173>. The website calls the API at <http://localhost:8080/api> by default. Change the API constant at the top of `frontend/app.js` if the API is hosted elsewhere.

The default connection is `jdbc:mysql://localhost:3308/laundry_db`, with user `laundry` and password `laundry-local`. Set `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD` to use different MySQL settings.

The local demo administrator is `admin@laundry.local` with password `Laundry123!`. Set `DEMO_ADMIN_EMAIL` and `DEMO_ADMIN_PASSWORD` to change these values. These defaults are for local development only.

## HTTP endpoints

| Method | Path | Purpose |
| --- | --- | --- |
| `GET` | `/api/health` | Check that the API is running |
| `POST` | `/api/auth/register` | Create a customer account |
| `POST` | `/api/auth/login` | Sign in and receive a JWT |
| `GET` | `/api/me` | Read the signed-in account |
| `GET/POST` | `/api/addresses` | List and save customer pickup addresses |
| `GET` | `/api/services`, `/api/pickup-slots` | Browse services and available pickup windows |
| `GET/POST` | `/api/orders` | List customer orders and book a pickup |
| `GET` | `/api/orders/{id}/history`, `/api/orders/{id}/invoice` | Read order updates and invoices |
| `POST` | `/api/orders/{id}/payments`, `/api/orders/{id}/delivery/confirm` | Record a payment or confirm delivery |
| `GET` | `/api/admin/dashboard`, `/api/admin/orders`, `/api/admin/staff` | View operations totals, search orders, and list staff |
| `POST` | `/api/admin/staff` | Add a laundry or delivery team member |
| `GET/POST/PUT` | `/api/admin/services` | Manage the laundry service menu |
| `PATCH` | `/api/admin/orders/{id}/assign` | Assign staff to an order |
| `GET` | `/api/staff/orders` | View assigned staff work |
| `PATCH` | `/api/orders/{id}/status`, `/api/orders/{id}/measurements` | Advance work or record measurements |
| `GET` | `/swagger-ui.html` | Explore the API documentation |

Authenticated requests use `Authorization: Bearer <token>`. The available laundry entities and service logic are organized under `backend/src/main/java/com/nishantpatel/laundry`.

## Project layout

```text
backend/src/main/java/   Application, API, security, services, domain, and repositories
backend/src/main/resources/   Application settings and Flyway database migrations
backend/src/test/java/    Order lifecycle and pricing rule tests
frontend/                 Laundry website and static web server configuration
docker-compose.yml        Local MySQL, backend, and website services
```

Existing Flyway migration files remain in place to preserve migration history. On startup, migration 5 drops the old distributor tables and their data, removes wholesale-only user metadata, and changes any remaining dealer accounts to customer accounts. Their shared user records are retained.

## Configuration

| Variable | Default | Purpose |
| --- | --- | --- |
| `PORT` | `8080` | API port |
| `DB_URL` | `jdbc:mysql://localhost:3308/laundry_db?...` | MySQL connection URL |
| `DB_USERNAME` | `laundry` | MySQL username |
| `DB_PASSWORD` | `laundry-local` | MySQL password |
| `JWT_SECRET` | Development-only value | Secret used to sign JWTs; set a private value outside local development |
| `JWT_EXPIRATION_MINUTES` | `720` | JWT lifetime |
| `FRONTEND_ORIGIN` | `http://localhost:5173` | Allowed browser origin for CORS |
| `DEMO_ADMIN_EMAIL` | `admin@laundry.local` | Local demo administrator email |
| `DEMO_ADMIN_PASSWORD` | `Laundry123!` | Local demo administrator password |

