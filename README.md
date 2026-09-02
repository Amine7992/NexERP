# NexERP

A modular, modern enterprise resource planning platform: HR, inventory, sales, purchasing, finance, production, logistics, analytics and AI-assisted insights on a single, secure, permission-aware backbone.

> **Status:** early build. The core scaffold (frontend, backend, database, Docker, CI) is in place. Business modules are being implemented incrementally — see [`docs/roadmap.md`](docs/roadmap.md) for what's done vs. planned. This README will not claim a feature works until it's real: wired to the database, enforced by permissions, and covered by tests.

## Stack

- **Frontend:** React 19, TypeScript, Vite, Tailwind CSS v4, shadcn-style component primitives, Framer Motion, React Router, TanStack Query, React Hook Form + Zod, Recharts, Lucide icons.
- **Backend:** Java 21, Spring Boot 3.5, Spring Security, Spring Data JPA/Hibernate, PostgreSQL, Redis, WebSocket, Flyway, springdoc-openapi.
- **Architecture:** modular monolith — one deployable backend, packages organized by business domain, clean boundaries so it could split into services later if ever needed. Not microservices.

## Project structure

```text
backend/    Spring Boot API (package-by-feature: common, config, auth, users, ...)
frontend/   React SPA (Vite)
docs/       Architecture, database, security, API and module documentation
.github/    CI workflows
```

## Prerequisites

- Node.js 22+
- Java 21+
- Docker (for Postgres/Redis, or the full stack)

No local Maven or npm-global install is required — the backend uses the Maven Wrapper (`./mvnw`).

## Running locally

### Option A — Docker Compose (full stack)

```bash
cp .env.example .env    # fill in real secrets before using this outside local dev
docker compose up --build
```

Frontend: http://localhost:5173 · Backend: http://localhost:8080 · API docs: http://localhost:8080/docs

### Option B — run services individually

```bash
# Postgres + Redis only
docker compose up postgres redis

# Backend
cd backend
./mvnw spring-boot:run

# Frontend
cd frontend
npm install
cp .env.example .env
npm run dev
```

## Testing

```bash
cd backend && ./mvnw test
cd frontend && npm run test
```

## Environment variables

See [`.env.example`](.env.example) at the repo root (shared/Docker Compose values) and [`frontend/.env.example`](frontend/.env.example) (frontend-only values). Never commit a real `.env` file — secrets belong only in your local environment or your deployment platform's secret store.

## Documentation

- [`docs/architecture.md`](docs/architecture.md)
- [`docs/database.md`](docs/database.md)
- [`docs/security.md`](docs/security.md)
- [`docs/api.md`](docs/api.md)
- [`docs/roadmap.md`](docs/roadmap.md)

## Security

Passwords are hashed with BCrypt. Every endpoint is authorized server-side via Spring Security (RBAC + method-level permission checks) — the frontend never gates access on its own. See [`docs/security.md`](docs/security.md) for the full model, including audit logging and the security event log.
