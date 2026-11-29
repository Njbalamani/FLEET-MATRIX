# FleetMatrix Frontend

React + TypeScript control tower for the FleetMatrix logistics API. This package provides authentication, role-aware navigation, operational dashboards, a live fleet map, and management screens for fleet, drivers, shipments, routes, warehouses, analytics, finance, notifications, audit, and users.

For the complete platform architecture and Docker deployment guide, see the [project README](../README.md) and the [repository README](../../README.md).

## UI Flow

```mermaid
flowchart TD
    A["Login"] --> B["JWT + tenant context"]
    B --> C["Protected AppShell"]
    C --> D["Dashboard and operational modules"]
    C --> E["Global command palette Ctrl/Cmd + K"]
    D --> F["REST API via typed client"]
    F --> G[("Spring Boot backend")]
    G --> H["WebSocket tracking stream"]
    H --> I["Live fleet map"]
    F --> J["Offline preview when API is unavailable"]
    J --> K["Clearly labelled preview banner"]
```

## Requirements

- Node.js 20+
- npm 10+
- FleetMatrix backend on `http://localhost:8080/api/v1` for live data

## Commands

```bash
npm install
cp .env.example .env.local
npm run dev
npm run typecheck
npm test -- --run
npm run build
```

Windows PowerShell:

```powershell
npm install
Copy-Item .env.example .env.local
npm run dev
npm run typecheck
npm test -- --run
npm run build
```

## Configuration

| Variable | Default | Description |
| --- | --- | --- |
| `VITE_API_BASE_URL` | `http://localhost:8080/api/v1` | REST API base URL |
| `VITE_WS_URL` | `ws://localhost:8080/ws` | WebSocket endpoint |
| `VITE_MAP_PROVIDER` | `LEAFLET` | Map adapter |
| `VITE_MAP_TILE_URL` | OpenStreetMap tiles | Tile server template |
| `VITE_MAP_ATTRIBUTION` | OpenStreetMap attribution | Map attribution HTML |

## Professional Features

- Lazy-loaded route bundles for faster initial load.
- Shared navigation config for sidebar and command palette.
- Toast notifications for create, update, and error workflows.
- Reusable modal dialogs for create and ingest actions.
- Sortable, CSV-exportable, paginated data tables.
- Explicit preview and simulated-position labelling.

## License

MIT License. Copyright (c) 2026 N J Bala Manikantan. See [LICENSE](../LICENSE).
