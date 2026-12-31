# Turborepo Android

Native Kotlin & Jetpack Compose Android rewrite of the Turborepo companion experience.

## Features

- **Home & Showcase**: Overview, Remote Cache hours-saved ticker, package manager install switcher (`npm`, `pnpm`, `yarn`, `bun`), `turbo.json` setup snippets, builder testimonials, and searchable 50+ company showcase.
- **Interactive Devtools DAG Visualizer**: Pan-and-zoom Package and Task dependency graphs with depth-based layout, 4-state node focus cycling (`direct`, `blocks`, `dependsOn`, `none`), node search, disconnected node explorer, and live `turbo devtools` WebSocket streaming (`ws://<host>:<port>/?token=...`).
- **Documentation & CLI Reference**: Categorized and searchable Turborepo docs covering Getting Started, Core Concepts, Caching, `turbo.json` configuration, CLI commands, and Boundaries/Docker guides.
- **Remote Cache OpenAPI Explorer**: Interactive OpenAPI 3.0.3 viewer and live HTTP request runner for all 6 Turborepo Remote Cache `v8` endpoints (`/artifacts/status`, `/artifacts/{hash}`, `/artifacts`, `/artifacts/events`).
- **Blog & Releases**: Release notes (Turborepo 2.0–2.10) and engineering articles.

## Build

```bash
gradle assembleDebug
```
