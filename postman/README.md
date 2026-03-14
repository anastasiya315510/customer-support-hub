# Postman – Customer Support Hub API

## Import

1. Open Postman.
2. **Import** → **File** → choose `Customer-Support-Hub-API.postman_collection.json`.
3. The collection uses a **collection variable** `base_url` (default `http://localhost:8080`). Change it in the collection if needed.

## Quick test

1. Start the app (e.g. `docker compose up` or `./mvnw spring-boot:run` with MySQL).
2. In the collection, open **Auth** → **Get Token (admin)** → **Send**.
3. In the response you should see `access_token`, `token_type`, `expires_in`.  
   The collection **Tests** script saves the token into the variable `token`.
4. Call any request under **Profile**, **Customers**, or **Tickets**; they use `Authorization: Bearer {{token}}`.

If you don’t use the script, copy `access_token` from the token response and set it in the collection variables: **Customer Support Hub API** → **Variables** → `token` = `<paste>`.

## Users (from DataLoader)

| Username   | Password  | Role    |
|-----------|-----------|---------|
| admin     | admin     | ADMIN   |
| agent1    | agent1    | AGENT   |
| agent2    | agent2    | AGENT   |
| customer1 | customer1 | CUSTOMER|

## Response shapes (backend DTOs)

- **Token:** `access_token`, `token_type`, `expires_in`
- **Profile:** `name`, `email`
- **Customer:** `id`, `name`, `email`, `agentId`, `username` (optional), `initialPassword` (only on create)
- **Ticket:** `id`, `subject`, `description`, `customerId`, `createdAt` (ISO-8601)
- **Errors:** `status`, `error`, `message`, `validationErrors` (optional). OAuth errors: `error`, `error_description`

## Folders

- **Auth** – Get JWT for admin, agent1, agent2, or customer1 (token is auto-saved when Tests run).
- **Profile** – GET / PUT own profile (ProfileResponse). PUT /api/profile/password to change own password (body: `currentPassword`, `newPassword`); returns 204.
- **Customers** – Create (POST), list (GET), get by id (GET), update (PUT), reset password (PUT /api/customers/:id/reset-password, body: `newPassword`; ADMIN or AGENT for own customers). Every new customer gets a login; create returns `username` and `initialPassword`. Optional body: `username`, `password`. Use admin or agent token for create/list.
- **Tickets** – Create (POST) as customer (status OPEN); list (GET); get by id (GET); **AGENT/ADMIN:** PATCH `/api/tickets/:id/status` with `{ "status": "OPEN"|"IN_PROGRESS"|"RESOLVED"|"CLOSED" }`. **AGENT only:** optional `?search=...` to filter by subject/description.

Replace IDs in URLs (e.g. `/api/customers/1`, `/api/tickets/1`) with real IDs from your list responses.
