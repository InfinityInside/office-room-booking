# Office Room Booking System
[![CI](https://github.com/infinityinside/office-room-booking/actions/workflows/ci.yml/badge.svg)](https://github.com/infinityinside/office-room-booking/actions/workflows/ci.yml)

A room booking system for an office building.

## Running locally

Requirements: Docker Desktop,Node.js 24 (see `.nvmrc`), and JDK 25 (only for working on the Spring backend outside Docker).

1. Create your environment file and fill in the values:

   ```bash
   cp .env.example .env
   ```

   `JWT_SECRET` must be Base64 of at least 32 random bytes, e.g. `openssl rand -base64 32`.

2. Start the database and the Spring backend:

   ```bash
   docker compose --profile spring up --build -d
   ```

   This starts PostgreSQL, applies the migrations and demo data with Flyway, then starts the backend.

   | URL | What |
   |-----|------|
   | http://localhost:8080/api | The API (see `api-contract/`) |
   | http://localhost:8081/actuator/health | Health check (management port) |

   Demo users (password `demo-password`): `anna@office.test` (admin), `tom@office.test`, `ivy@office.test` (IT).

   To work on the backend in your IDE instead, run only `docker compose up -d` (database and migrations) and start the app from IntelliJ.

3. Start the frontend (with the backend running):

   ```bash
   cd frontend-react
   npm install
   npm run dev
   ```

   Open http://localhost:5173. In development, Vite forwards `/api` requests to the backend on port 8080,
   so the browser only talks to one origin.

4. Stop everything with `docker compose --profile spring down`. The database data is kept in a Docker volume.

