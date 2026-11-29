# FleetMatrix

FleetMatrix is an enterprise fleet, logistics, shipment orchestration, and live telemetry platform. It combines a multi-tenant Spring Boot API with a React TypeScript control tower, PostgreSQL persistence, Redis caching, Kafka eventing, and WebSocket-based vehicle tracking.

The deployable project is located in the [`Fleet-Matrix`](Fleet-Matrix/) folder of this repository.

## Table of Contents

- [Highlights](#highlights)
- [System Architecture](#system-architecture)
- [Operational Flow](#operational-flow)
- [Shipment Lifecycle](#shipment-lifecycle)
- [Domain Model](#domain-model)
- [Deployment Topology](#deployment-topology)
- [Requirements](#requirements)
- [Quick Start with Docker](#quick-start-with-docker)
- [Local Development](#local-development)
- [Configuration](#configuration)
- [API Surface](#api-surface)
- [Testing and Quality Checks](#testing-and-quality-checks)
- [Project Structure](#project-structure)
- [Troubleshooting](#troubleshooting)
- [License](#license)

## Highlights

- Multi-tenant authentication with JWT access and refresh tokens.
- Role-aware navigation and protected routes in the React control tower.
- Fleet, driver, shipment, route, warehouse, finance, audit, notification, and analytics modules.
- Live fleet map with WebSocket telemetry and explicit simulated-position labelling.
- Offline preview mode that is clearly labelled and never presented as live backend data.
- Global command palette with `Ctrl/Cmd + K`.
- Toast notifications for create, update, and error workflows.
- Sortable, exportable, and paginated tables across operational screens.
- Create and ingest dialogs for vehicles, drivers, shipments, warehouses, and GPS readings.
- Docker and Docker Compose deployment for the complete stack.

## System Architecture

```mermaid
flowchart LR
    UI["React + TypeScript Control Tower"] -->|REST /api/v1| API["Spring Boot API"]
    UI -->|WebSocket /ws| WS["Tracking WebSocket"]
    API --> DB[("PostgreSQL")]
    API --> CACHE[("Redis")]
    API --> MQ{{"Kafka / Redpanda"}}
    MQ --> CONSUMERS["Audit, Notification, and Analytics Consumers"]
    GPS["GPS Devices / Simulator"] --> API
    API --> WS
    WS --> UI
```

## Operational Flow

```mermaid
flowchart TD
    A["User signs in"] --> B["JWT issued with tenant context"]
    B --> C["Operator opens a module"]
    C --> D["Create or update domain record"]
    D --> E[("PostgreSQL via Flyway migrations")]
    D --> F["Domain event published to Kafka"]
    F --> G["Audit trail"]
    F --> H["Notifications"]
    I["GPS reading ingested"] --> J["Tracking service"]
    J --> K[("Latest position state")]
    J --> L["WebSocket broadcast"]
    L --> M["Live fleet map"]
    M --> N["Toast and refreshed view"]
```

## Shipment Lifecycle

```mermaid
sequenceDiagram
    participant U as Operator
    participant UI as React UI
    participant API as Spring Boot API
    participant DB as PostgreSQL
    participant MQ as Kafka
    participant WS as WebSocket

    U->>UI: Create shipment
    UI->>API: POST /api/v1/shipments
    API->>DB: Persist shipment
    API->>MQ: Publish shipment event
    API-->>UI: 201 Created
    MQ->>API: Consume shipment event
    API->>WS: Broadcast tracking update
    WS-->>UI: Live update
    UI-->>U: Toast and refreshed board
```

## Domain Model

```mermaid
erDiagram
    TENANT ||--o{ USER : has
    TENANT ||--o{ VEHICLE : owns
    TENANT ||--o{ DRIVER : employs
    TENANT ||--o{ WAREHOUSE : operates
    VEHICLE ||--o{ VEHICLE_DOCUMENT : has
    VEHICLE ||--o{ VEHICLE_POSITION : reports
    DRIVER ||--o{ DRIVER_ASSIGNMENT : receives
    SHIPMENT ||--o{ SHIPMENT_STOP : contains
    SHIPMENT ||--o{ SHIPMENT_EVENT : records
    WAREHOUSE ||--o{ INVENTORY_ITEM : stores
    SHIPMENT ||--o{ INVOICE : billed_by
    USER ||--o{ AUDIT_LOG : generates
    USER ||--o{ NOTIFICATION : receives
```

## Deployment Topology

```mermaid
flowchart LR
    BROWSER["Browser"] --> NGINX["Nginx Frontend Container"]
    NGINX -->|"/api/v1"| BACKEND["Backend Container"]
    NGINX -->|"/ws"| BACKEND
    BACKEND --> PG[("PostgreSQL")]
    BACKEND --> REDIS[("Redis")]
    BACKEND --> KAFKA{{"Kafka / Redpanda"}}
```

## Requirements

| Component | Version | Purpose |
| --- | --- | --- |
| Docker | 24+ | Container runtime for the full stack |
| Docker Compose | v2+ | Multi-service orchestration |
| Node.js | 20+ | Frontend tooling and build |
| npm | 10+ | Frontend dependency management |
| Java | 21 | Backend runtime |
| Maven | 3.9+ | Backend build, or use the bundled Maven wrapper |
| PostgreSQL | 16+ | Relational persistence |
| Redis | 7+ | Cache and ephemeral state |
| Kafka or Redpanda | Recent stable | Domain event streaming |

Docker Compose is the fastest path because PostgreSQL, Redis, Redpanda, backend, and frontend are already wired together.

## Quick Start with Docker

From the repository root:

```powershell
git clone https://github.com/Njbalamani/FLEET-MATRIX.git Fleet-Matrix
cd Fleet-Matrix\Fleet-Matrix
Copy-Item deploy\.env.example deploy\.env
docker compose -f deploy/docker-compose.yml --env-file deploy/.env up -d --build
```

On macOS or Linux:

```bash
git clone https://github.com/Njbalamani/FLEET-MATRIX.git Fleet-Matrix
cd Fleet-Matrix/Fleet-Matrix
cp deploy/.env.example deploy/.env
docker compose -f deploy/docker-compose.yml --env-file deploy/.env up -d --build
```

Open the application:

| Service | URL |
| --- | --- |
| Control tower | `http://localhost:3000` |
| API base | `http://localhost:8080/api/v1` |
| Swagger UI | `http://localhost:8080/swagger-ui.html` |
| Health check | `http://localhost:8080/actuator/health` |

Default bootstrap administrator:

| Field | Value |
| --- | --- |
| Email | `admin@fleetmatrix.local` |
| Password | `Admin@12345` |

Change the bootstrap password and JWT secret in `deploy/.env` before exposing the stack outside a development machine.

Useful Compose commands:

```bash
docker compose -f deploy/docker-compose.yml --env-file deploy/.env ps
docker compose -f deploy/docker-compose.yml --env-file deploy/.env logs -f backend
docker compose -f deploy/docker-compose.yml --env-file deploy/.env down
docker compose -f deploy/docker-compose.yml --env-file deploy/.env down -v
```

## Local Development

Run these commands from the `Fleet-Matrix/Fleet-Matrix` project folder.

### Backend

```powershell
cd backend
.\mvnw.cmd -q test
.\mvnw.cmd spring-boot:run
```

On macOS or Linux:

```bash
cd backend
./mvnw -q test
./mvnw spring-boot:run
```

The backend expects PostgreSQL, Redis, and Kafka on their default local ports unless environment variables are overridden. Flyway applies migrations from `backend/src/main/resources/db/migration`.

### Frontend

```bash
cd frontend
npm install
cp .env.example .env.local
npm run dev
```

On Windows PowerShell:

```powershell
cd frontend
npm install
Copy-Item .env.example .env.local
npm run dev
```

The Vite dev server runs on `http://localhost:5173` and calls `http://localhost:8080/api/v1` by default.

## Configuration

### Backend environment variables

| Variable | Default | Description |
| --- | --- | --- |
| `SERVER_PORT` | `8080` | Backend HTTP port |
| `DB_URL` | `jdbc:postgresql://localhost:5432/fleetmatrix` | JDBC connection string |
| `DB_USER` | `fleetmatrix` | Database user |
| `DB_PASSWORD` | `fleetmatrix` | Database password |
| `DB_POOL_SIZE` | `20` | Hikari pool size |
| `FLYWAY_ENABLED` | `true` | Enables schema migrations |
| `REDIS_HOST` | `localhost` | Redis host |
| `REDIS_PORT` | `6379` | Redis port |
| `REDIS_PASSWORD` | empty | Redis password |
| `KAFKA_BOOTSTRAP_SERVERS` | `localhost:9092` | Kafka broker list |
| `JWT_SECRET` | development placeholder | JWT signing secret |
| `JWT_ACCESS_TTL` | `900s` | Access token lifetime |
| `JWT_REFRESH_TTL` | `7d` | Refresh token lifetime |
| `BOOTSTRAP_ENABLED` | `true` | Creates the initial tenant and admin |
| `BOOTSTRAP_ADMIN_EMAIL` | `admin@fleetmatrix.local` | Initial admin email |
| `BOOTSTRAP_ADMIN_PASSWORD` | `Admin@12345` | Initial admin password |
| `GPS_MODE` | `SIMULATED` | `SIMULATED` or `EXTERNAL` GPS source |
| `GPS_SIMULATED_INTERVAL_MS` | `5000` | Simulated GPS publish interval |
| `MAP_PROVIDER` | `LEAFLET` | Map provider identifier |

### Frontend environment variables

| Variable | Default | Description |
| --- | --- | --- |
| `VITE_API_BASE_URL` | `http://localhost:8080/api/v1` | REST API base URL |
| `VITE_WS_URL` | `ws://localhost:8080/ws` | WebSocket endpoint |
| `VITE_MAP_PROVIDER` | `LEAFLET` | Map adapter |
| `VITE_MAP_TILE_URL` | OpenStreetMap tiles | Tile server template |
| `VITE_MAP_ATTRIBUTION` | OpenStreetMap attribution | Map attribution HTML |

## API Surface

| Module | Representative endpoints |
| --- | --- |
| Authentication | `/api/v1/auth/login`, `/api/v1/auth/refresh` |
| Fleet | `/api/v1/fleet/vehicles`, `/api/v1/fleet/availability`, `/api/v1/fleet/documents/expiring` |
| Drivers | `/api/v1/drivers`, `/api/v1/drivers/{id}/performance` |
| Shipments | `/api/v1/shipments`, `/api/v1/shipments/{id}/status`, `/api/v1/shipments/{id}/track` |
| Routes | `/api/v1/routes`, `/api/v1/routes/optimize` |
| Warehouses | `/api/v1/warehouses`, `/api/v1/warehouses/{id}/inventory` |
| Tracking | `/api/v1/tracking/vehicles`, `/api/v1/tracking/ingest` |
| Analytics | `/api/v1/analytics/dashboard`, `/api/v1/analytics/fleet-utilization` |
| Finance | `/api/v1/finance/summary`, `/api/v1/finance/invoices` |
| Administration | `/api/v1/users`, `/api/v1/notifications`, `/api/v1/audit` |

The live OpenAPI document is available at `/v3/api-docs`, with Swagger UI at `/swagger-ui.html`.

## Testing and Quality Checks

Frontend, from `Fleet-Matrix/frontend`:

```bash
npm run typecheck
npm test -- --run
npm run build
```

Backend, from `Fleet-Matrix/backend`:

```bash
./mvnw -q test
```

Windows backend:

```powershell
.\mvnw.cmd -q test
```

The repository verifies the frontend typecheck, frontend production build, frontend unit tests, and backend test suite before release.

## Project Structure

```text
Fleet-Matrix/                         repository root
├── README.md
├── LICENSE
├── .gitignore
└── Fleet-Matrix/                     deployable project
    ├── backend/
    │   ├── Dockerfile
    │   ├── pom.xml
    │   ├── mvnw
    │   └── src/
    │       ├── main/java/com/fleetmatrix/
    │       ├── main/resources/
    │       │   ├── application.yml
    │       │   └── db/migration/
    │       └── test/java/com/fleetmatrix/
    ├── frontend/
    │   ├── Dockerfile
    │   ├── nginx.conf
    │   ├── package.json
    │   └── src/
    │       ├── api/
    │       ├── auth/
    │       ├── components/
    │       ├── config/
    │       ├── data/
    │       ├── hooks/
    │       ├── maps/
    │       ├── pages/
    │       ├── realtime/
    │       ├── test/
    │       └── utils/
    └── deploy/
        ├── .env.example
        └── docker-compose.yml
```

## Troubleshooting

| Symptom | Check |
| --- | --- |
| Frontend shows offline preview | Backend is unreachable; verify API URL and container health |
| Login fails | Confirm tenant bootstrap and admin credentials in `Fleet-Matrix/deploy/.env` |
| Database connection fails | Check `DB_URL`, `DB_USER`, `DB_PASSWORD`, and PostgreSQL health |
| WebSocket does not connect | Confirm nginx `/ws` proxy and backend WebSocket endpoint |
| Kafka consumers are idle | Check `KAFKA_BOOTSTRAP_SERVERS` and Redpanda logs |
| Map tiles are blank | Verify `VITE_MAP_TILE_URL` and network access to the tile provider |
| Compose build is slow | Docker layer caching improves on subsequent builds; use `docker compose pull` first |

## License

MIT License

Copyright (c) 2026 N J Bala Manikantan

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE.
