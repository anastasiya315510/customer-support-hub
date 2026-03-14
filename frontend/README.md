# Customer Support Hub – React UI

Plain **JavaScript** + **React** + **Redux** (Redux Toolkit) frontend for the Customer Support Hub API.

## Run

1. Start the backend (e.g. `docker compose up` or `./mvnw spring-boot:run` with MySQL).
2. From `frontend/`:

   ```bash
   npm install
   npm run dev
   ```

3. Open http://localhost:3000. Use **admin** / **admin**, **agent1** / **agent1**, or **customer1** / **customer1** to sign in.

API calls are proxied to `http://localhost:8080` (see `vite.config.js`).

## Build

```bash
npm run build
```

Output is in `dist/`.

## Stack

- React 18, React Router 6, Redux (Redux Toolkit), Vite
- No TypeScript; green theme via CSS variables in `src/index.css`
