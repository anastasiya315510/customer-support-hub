# Customer Support Hub

A full-stack **customer support management system** with role-based access: agents manage customers and tickets, customers open and track tickets, and admins have full control. The application exposes a REST API secured by JWT and provides a React-based web UI.

---

## Table of contents

- [What the application does](#what-the-application-does)
- [Architecture](#architecture)
- [Technology stack](#technology-stack)
- [Prerequisites](#prerequisites)
- [How to run locally](#how-to-run-locally)
- [Postman collection](#postman-collection)
- [Docker](#docker)
- [Project structure](#project-structure)
- [API overview](#api-overview)
- [Tests](#tests)
- [Notes and trade-offs](#notes-and-trade-offs)

---

## What the application does

### Roles and capabilities

| Role     | Description | Main capabilities |
|----------|-------------|-------------------|
| **ADMIN** | System administrator | Full access: all customers, all tickets, assign customers to agents, reset any customer password. |
| **AGENT** | Support agent | Create and manage **assigned** customers; list and **search** their customers’ tickets; update ticket **status** (OPEN → IN_PROGRESS → RESOLVED/CLOSED); reset customer passwords. |
| **CUSTOMER** | End customer | View/update own profile; create tickets; list own tickets (no search). |

### Main features

- **Authentication:** Username/password login; API returns a JWT. All `/api/**` requests require `Authorization: Bearer <token>`.
- **Customers:** Agents create customers (each gets a login); list/update/reset-password with role-based visibility.
- **Tickets:** Customers create tickets (status starts as OPEN); agents/admins list and search; agents/admins update status.
- **Profile:** Any user can view and update their profile; change own password. Agents can reset a customer’s password.
- **Security:** Access is enforced in the service layer (e.g. agents see only their customers), not only at the URL level.

### Default users (created when the DB is empty)

| Username   | Password  | Role    |
|------------|-----------|---------|
| admin      | admin     | ADMIN   |
| agent1     | agent1    | AGENT   |
| agent2     | agent2    | AGENT   |
| customer1  | customer1 | CUSTOMER (linked to agent1) |

---

## Architecture

### High-level flow

```
┌─────────────┐     ┌─────────────┐     ┌─────────────┐
│   Browser   │────▶│  Frontend   │────▶│   Backend   │────▶ MySQL
│  (React UI) │     │  (Vite)     │     │(Spring Boot)│
└─────────────┘     └─────────────┘     └─────────────┘
       │                    │                   │
       │                    │  /api/*, /oauth2  │
       │                    │  (proxy to :8080) │
       │                    └───────────────────┘
       │
       │  Postman (optional): same backend base URL
       └───────────────────────────────────────────▶ http://localhost:8080
```

- **Frontend** (port 3000) proxies `/api` and `/oauth2` to the backend (port 8080), so the UI talks to the same origin in development.
- **Backend** handles auth (JWT issuance), REST API, and persistence. Access rules are enforced in **services**, not only in controllers.
- **MySQL** holds users, customers, and tickets. Initial data is loaded by a `DataLoader` when the repository is empty.

### Backend layers

| Layer        | Responsibility |
|-------------|-----------------|
| **Web**     | REST controllers; resolve current user from JWT; delegate to services. |
| **Service** | Business logic; role and resource checks (e.g. agent sees only own customers). |
| **Repository** | JPA repositories; custom queries with fetch joins / `EntityGraph` to avoid lazy-load issues. |
| **Domain**  | Entities: `User`, `Customer`, `Ticket` (and enums `Role`, `TicketStatus`). |
| **DTO**     | Request/response objects; validation on requests; `@JsonInclude` where needed (e.g. no `initialPassword` in list/get). |
| **Config**  | Security (JWT resource server, token endpoint), DataLoader. |
| **Exception** | `GlobalExceptionHandler`: map exceptions to HTTP status and error body. |

### Security flow

1. **Login:** `POST /oauth2/token` with `grant_type=password`, `username`, `password` → backend validates against DB, returns JWT (subject = username, claim `role`).
2. **API calls:** Client sends `Authorization: Bearer <token>`. Resource server validates JWT and sets authentication; controllers use `CurrentUserResolver` to load the `User` entity.
3. **Authorization:** Services check role and resource ownership (e.g. `ensureCanAccessCustomer`, `ensureCanAccessTicket`) and throw `AccessDeniedException` when not allowed.

---

## Technology stack

### Backend

| Technology | Why |
|------------|-----|
| **Spring Boot 4.x** | Fast setup, embedded server, dependency management, production-ready defaults. |
| **Spring Security + OAuth2 Resource Server** | JWT validation and integration with the rest of the stack; we add a custom token endpoint (password grant). |
| **Spring Data JPA** | Repositories, `EntityGraph`/fetch joins to control loading and avoid N+1 / lazy-load issues with `open-in-view=false`. |
| **MySQL** | Relational store for users, customers, tickets; good fit for structured, transactional data. |
| **Lombok** | Reduces boilerplate (getters, setters, builders, `@RequiredArgsConstructor`). |
| **Bean Validation (Jakarta)** | Declarative validation on DTOs; consistent 400 responses with `validationErrors`. |

### Frontend

| Technology | Why |
|------------|-----|
| **React 18** | Component-based UI; large ecosystem and familiarity. |
| **Vite** | Fast dev server and builds; simple proxy to backend. |
| **Redux (Redux Toolkit)** | Global auth state (token, role from JWT); minimal and predictable. |
| **React Router** | Client-side routes (e.g. `/profile`, `/customers`, `/tickets`); private routes for authenticated users. |

### API testing

| Tool | Why |
|------|-----|
| **Postman** | Ready-made collection for all endpoints; variables for `base_url` and `token`; easy to share and run manually or in CI. |

---

## Prerequisites

- **Java 17**
- **Maven 3.6+** (or use the wrapper `./mvnw`)
- **Node.js 18+** and **npm** (for the frontend)
- **MySQL 8** (or run only MySQL via Docker; see below)
- **Docker** and **Docker Compose** (optional, for MySQL and/or full stack)

---

## How to run locally

You can run **backend**, **frontend**, and **Postman** against the same backend. Two common setups:

- **Option A:** Only MySQL in Docker; backend and frontend on your machine (recommended for development).
- **Option B:** Backend + MySQL in Docker; frontend on your machine (or run frontend with `npm run dev` pointing at the Docker backend).

Below is Option A: everything local except MySQL in Docker.

### Step 1: Start MySQL

From the project root:

```bash
docker compose up mysql -d
```

- MySQL listens on **localhost:3307** (host) and creates database `customer_support` and user `app` / password `appsecret` (see `init.sql`).
- To keep data across restarts, use `docker compose down` without `-v`. Using `-v` deletes the volume and resets the DB.

### Step 2: Run the backend

**Using Maven (with `local` profile so it connects to `localhost:3307`):**

```bash
./mvnw spring-boot:run -Dspring.profiles.active=local
```

**Using your IDE:** run the main class `il.co.perfectahr.customersupporthub.CustomerSupportHubApplication` with **Active profiles:** `local`.

- Backend runs at **http://localhost:8080**.
- On first run with an empty DB, `DataLoader` creates the default users (admin, agent1, agent2, customer1).

The `local` profile is in `src/main/resources/application-local.properties` (localhost, port 3307, user `app` / password `appsecret`).

### Step 3: Run the frontend

In a **new terminal**, from the project root:

```bash
cd frontend
npm install
npm run dev
```

- Frontend runs at **http://localhost:3000**.
- Vite proxies `/api` and `/oauth2` to `http://localhost:8080`, so the UI calls the backend without CORS issues.

Open **http://localhost:3000** in the browser, log in with e.g. `admin` / `admin` or `agent1` / `agent1`, and use Profile, Customers, and Tickets.

### Step 4: Use the Postman collection (optional)

1. Open Postman → **Import** → **File** → select `postman/Customer-Support-Hub-API.postman_collection.json`.
2. Ensure **Variables**: `base_url` = `http://localhost:8080` (default).
3. Run **Auth** → **Get Token (admin)** (or agent1, customer1). The collection script saves the token into the `token` variable.
4. Call any request under **Profile**, **Customers**, or **Tickets**; they use `Authorization: Bearer {{token}}`.

See [Postman collection](#postman-collection) and `postman/README.md` for more detail.

---

## Postman collection

- **File:** `postman/Customer-Support-Hub-API.postman_collection.json`
- **Variables:** `base_url` (default `http://localhost:8080`), `token` (set by the “Get Token” test script).

**Folders:**

- **Auth** – Get JWT for admin, agent1, agent2, customer1.
- **Profile** – GET/PUT profile; PUT `/api/profile/password` to change own password.
- **Customers** – Create, list, get by id, update, reset customer password (ADMIN/AGENT).
- **Tickets** – Create (customer), list, get by id, **PATCH** `/api/tickets/:id/status` (AGENT/ADMIN).

Replace IDs in URLs (e.g. `/api/customers/1`, `/api/tickets/1`) with real IDs from list responses. Full description of each request and response shapes are in `postman/README.md`.

---

## Docker

### Full stack (backend + MySQL)

```bash
docker compose up --build
```

- MySQL (internal port 3306, host 3307); backend at **http://localhost:8080**.
- To keep data: use `docker compose down` (do **not** use `-v` unless you want to wipe the DB).

### Only MySQL (backend and frontend on host)

```bash
docker compose up mysql -d
```

Then run backend with profile `local` and frontend with `npm run dev` as in [How to run locally](#how-to-run-locally). Postman uses `base_url` `http://localhost:8080`.

### MySQL auth warning

If you see a `sha256_password` deprecation warning, either start with a fresh volume (`docker compose down -v` then `docker compose up mysql -d`) or run the user-alter commands from `init.sql` inside the MySQL container, e.g.:

```bash
docker exec -it customer-support-mysql mysql -u root -prootsecret -e "ALTER USER 'root'@'%' IDENTIFIED WITH caching_sha2_password BY 'rootsecret'; ALTER USER 'app'@'%' IDENTIFIED WITH caching_sha2_password BY 'appsecret'; FLUSH PRIVILEGES;"
```

---

## Project structure

```
customer-support-hub/
├── frontend/                 # React + Vite UI
│   ├── src/
│   │   ├── api/              # API client (login, profile, customers, tickets)
│   │   ├── components/      # Layout, nav
│   │   ├── pages/            # Login, Profile, Customers, Tickets
│   │   ├── store/            # Redux (auth slice)
│   │   └── utils/            # e.g. JWT decode for role
│   ├── package.json
│   └── vite.config.js        # dev server, proxy to backend
├── postman/
│   ├── Customer-Support-Hub-API.postman_collection.json
│   └── README.md
├── src/main/java/il/co/perfectahr/customersupporthub/
│   ├── config/               # Security, DataLoader, JWT converter
│   ├── domain/               # User, Customer, Ticket, Role, TicketStatus
│   ├── dto/                  # Request/response DTOs
│   ├── exception/            # GlobalExceptionHandler, custom exceptions
│   ├── repository/           # JPA repositories
│   ├── service/              # Customer, Ticket, UserProfile services
│   ├── web/                  # Controllers, CurrentUserResolver
│   └── CustomerSupportHubApplication.java
├── src/main/resources/
│   ├── application.properties
│   ├── application-local.properties   # localhost:3307 for local run
│   └── application-dev.properties     # DevTools
├── src/test/                 # Unit and integration tests
├── init.sql                  # MySQL init (users, caching_sha2_password)
├── docker-compose.yml
├── Dockerfile
└── pom.xml
```

---

## API overview

- **Auth:** `POST /oauth2/token` (form: `grant_type=password`, `username`, `password`) → `{ "access_token", "token_type", "expires_in" }`.
- **Profile:** `GET /api/profile`, `PUT /api/profile`, `PUT /api/profile/password` (body: `currentPassword`, `newPassword`).
- **Customers:** `POST /api/customers`, `GET /api/customers`, `GET /api/customers/:id`, `PUT /api/customers/:id`, `PUT /api/customers/:id/reset-password` (body: `newPassword`).
- **Tickets:** `POST /api/tickets`, `GET /api/tickets` (optional `?search=...` for agents), `GET /api/tickets/:id`, `PATCH /api/tickets/:id/status` (body: `{ "status": "OPEN"|"IN_PROGRESS"|"RESOLVED"|"CLOSED" }`).

Responses use standard HTTP status codes (200, 201, 204, 400, 401, 403, 404, 409). Error body: `status`, `error`, `message`, optional `validationErrors`. DTOs and examples are documented in the Postman collection and `postman/README.md`.

---

## Tests

- **Unit:** e.g. `CustomerServiceTest`, `TicketServiceTest`, `UserProfileServiceTest` (mocked repositories).
- **Integration:** `SecurityIntegrationTest` (401 without token, token endpoint, API with token), `ApiIntegrationTest` (security, customers, tickets, profile, admin, password, status update).

Run all tests:

```bash
./mvnw test
```

Tests use the `test` profile and an in-memory H2 database; no MySQL required.

---

## Notes and trade-offs

- **Auth:** Custom token endpoint implementing the OAuth2 Resource Owner Password Credentials flow. Suitable for first-party or trusted clients; not for third-party public clients.
- **JWT:** Signed with an in-process RSA key. For production, use an external issuer or key store and validate issuer/audience.
- **Roles:** Enforced in the service layer so behaviour is consistent regardless of client (UI, Postman, or other).
- **Data:** `DataLoader` runs only when the user repository is empty; it does not overwrite existing data. Keep the MySQL volume if you want data to persist across container restarts.

---

## License

This project is for assignment/educational use.
