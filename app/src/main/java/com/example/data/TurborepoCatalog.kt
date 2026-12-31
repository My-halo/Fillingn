package com.example.data

import com.example.model.DevtoolsPreset
import com.example.model.DocArticle
import com.example.model.DocCategory
import com.example.model.DocSection
import com.example.model.GraphEdge
import com.example.model.GraphState
import com.example.model.PackageGraphData
import com.example.model.PackageNode
import com.example.model.TaskGraphData
import com.example.model.TaskNode

object TurborepoCatalog {

    val devtoolsPresets: List<DevtoolsPreset> = listOf(
        DevtoolsPreset(
            id = "starter",
            title = "create-turbo Starter",
            subtitle = "2 apps, 3 shared packages, 12 tasks",
            graphState = GraphState(
                repoRoot = "/Users/dev/my-turborepo",
                turboVersion = "2.10.0",
                packageGraph = PackageGraphData(
                    nodes = listOf(
                        PackageNode("web", "web", "apps/web", listOf("dev", "build", "lint", "check-types")),
                        PackageNode("docs", "docs", "apps/docs", listOf("dev", "build", "lint", "check-types")),
                        PackageNode("@repo/ui", "@repo/ui", "packages/ui", listOf("lint", "check-types", "generate:component")),
                        PackageNode("@repo/eslint-config", "@repo/eslint-config", "packages/eslint-config", emptyList()),
                        PackageNode("@repo/typescript-config", "@repo/typescript-config", "packages/typescript-config", emptyList()),
                        PackageNode("__ROOT__", "// (root)", ".", listOf("build", "dev", "lint", "format"), isRoot = true)
                    ),
                    edges = listOf(
                        GraphEdge("web", "@repo/ui"),
                        GraphEdge("web", "@repo/eslint-config"),
                        GraphEdge("web", "@repo/typescript-config"),
                        GraphEdge("docs", "@repo/ui"),
                        GraphEdge("docs", "@repo/eslint-config"),
                        GraphEdge("docs", "@repo/typescript-config"),
                        GraphEdge("@repo/ui", "@repo/eslint-config"),
                        GraphEdge("@repo/ui", "@repo/typescript-config")
                    )
                ),
                taskGraph = TaskGraphData(
                    nodes = listOf(
                        TaskNode("web#build", "web", "build", "next build"),
                        TaskNode("docs#build", "docs", "build", "next build"),
                        TaskNode("@repo/ui#build", "@repo/ui", "build", "tsc --build"),
                        TaskNode("web#lint", "web", "lint", "eslint --max-warnings 0"),
                        TaskNode("docs#lint", "docs", "lint", "eslint --max-warnings 0"),
                        TaskNode("@repo/ui#lint", "@repo/ui", "lint", "eslint --max-warnings 0"),
                        TaskNode("web#check-types", "web", "check-types", "tsc --noEmit"),
                        TaskNode("docs#check-types", "docs", "check-types", "tsc --noEmit"),
                        TaskNode("@repo/ui#check-types", "@repo/ui", "check-types", "tsc --noEmit"),
                        TaskNode("//#format", "// (root)", "format", "prettier --write \"**/*.{ts,tsx,md}\"")
                    ),
                    edges = listOf(
                        GraphEdge("web#build", "@repo/ui#build"),
                        GraphEdge("docs#build", "@repo/ui#build"),
                        GraphEdge("web#lint", "@repo/ui#lint"),
                        GraphEdge("docs#lint", "@repo/ui#lint"),
                        GraphEdge("web#check-types", "@repo/ui#check-types"),
                        GraphEdge("docs#check-types", "@repo/ui#check-types"),
                        GraphEdge("web#build", "web#check-types"),
                        GraphEdge("docs#build", "docs#check-types")
                    )
                )
            )
        ),
        DevtoolsPreset(
            id = "microfrontends",
            title = "Enterprise Microfrontends",
            subtitle = "3 apps, 5 packages (with Transit Node)",
            graphState = GraphState(
                repoRoot = "/workspace/commerce-monorepo",
                turboVersion = "2.10.0",
                packageGraph = PackageGraphData(
                    nodes = listOf(
                        PackageNode("storefront", "storefront", "apps/storefront", listOf("build", "dev", "test", "lint")),
                        PackageNode("checkout", "checkout", "apps/checkout", listOf("build", "dev", "test", "lint")),
                        PackageNode("admin", "admin", "apps/admin", listOf("build", "dev", "lint")),
                        PackageNode("@acme/design-system", "@acme/design-system", "packages/design-system", listOf("build", "test", "storybook")),
                        PackageNode("@acme/api-client", "@acme/api-client", "packages/api-client", listOf("lint")),
                        PackageNode("@acme/core", "@acme/core", "packages/core", listOf("build", "test")),
                        PackageNode("@acme/auth", "@acme/auth", "packages/auth", listOf("build", "test")),
                        PackageNode("@acme/env", "@acme/env", "packages/env", emptyList())
                    ),
                    edges = listOf(
                        GraphEdge("storefront", "@acme/design-system"),
                        GraphEdge("storefront", "@acme/api-client"),
                        GraphEdge("checkout", "@acme/design-system"),
                        GraphEdge("checkout", "@acme/auth"),
                        GraphEdge("checkout", "@acme/api-client"),
                        GraphEdge("admin", "@acme/design-system"),
                        GraphEdge("admin", "@acme/auth"),
                        GraphEdge("@acme/api-client", "@acme/core"),
                        GraphEdge("@acme/auth", "@acme/core"),
                        GraphEdge("@acme/design-system", "@acme/core")
                    )
                ),
                taskGraph = TaskGraphData(
                    nodes = listOf(
                        TaskNode("storefront#build", "storefront", "build", "next build"),
                        TaskNode("checkout#build", "checkout", "build", "next build"),
                        TaskNode("admin#build", "admin", "build", "vite build"),
                        TaskNode("@acme/design-system#build", "@acme/design-system", "build", "tsup src/index.ts"),
                        TaskNode("@acme/auth#build", "@acme/auth", "build", "tsup src/index.ts"),
                        TaskNode("@acme/core#build", "@acme/core", "build", "tsc --build"),
                        TaskNode("storefront#test", "storefront", "test", "vitest run"),
                        TaskNode("checkout#test", "checkout", "test", "vitest run"),
                        TaskNode("@acme/core#test", "@acme/core", "test", "vitest run"),
                        TaskNode("@acme/api-client#lint", "@acme/api-client", "lint", "oxlint .")
                    ),
                    edges = listOf(
                        GraphEdge("storefront#build", "@acme/design-system#build"),
                        GraphEdge("storefront#build", "@acme/core#build"),
                        GraphEdge("checkout#build", "@acme/design-system#build"),
                        GraphEdge("checkout#build", "@acme/auth#build"),
                        GraphEdge("admin#build", "@acme/design-system#build"),
                        GraphEdge("admin#build", "@acme/auth#build"),
                        GraphEdge("@acme/design-system#build", "@acme/core#build"),
                        GraphEdge("@acme/auth#build", "@acme/core#build"),
                        GraphEdge("storefront#test", "storefront#build"),
                        GraphEdge("checkout#test", "checkout#build"),
                        GraphEdge("storefront#test", "@acme/core#test"),
                        GraphEdge("checkout#test", "@acme/core#test")
                    )
                )
            )
        ),
        DevtoolsPreset(
            id = "turborepo-self",
            title = "vercel/turborepo",
            subtitle = "Docs, AI Agents & CLI JS Packages",
            graphState = GraphState(
                repoRoot = "/github/vercel/turborepo",
                turboVersion = "2.10.0",
                packageGraph = PackageGraphData(
                    nodes = listOf(
                        PackageNode("docs", "docs", "apps/docs", listOf("dev", "build", "lint", "test")),
                        PackageNode("agents", "agents", "apps/agents", listOf("typecheck", "lint")),
                        PackageNode("turbo", "turbo", "packages/turbo", listOf("build", "test")),
                        PackageNode("@turbo/codemod", "@turbo/codemod", "packages/turbo-codemod", listOf("build", "test")),
                        PackageNode("@turbo/gen", "@turbo/gen", "packages/turbo-gen", listOf("build", "test")),
                        PackageNode("eslint-plugin-turbo", "eslint-plugin-turbo", "packages/eslint-plugin-turbo", listOf("build", "test")),
                        PackageNode("eslint-config-turbo", "eslint-config-turbo", "packages/eslint-config-turbo", listOf("build")),
                        PackageNode("@turbo/types", "@turbo/types", "packages/turbo-types", listOf("build")),
                        PackageNode("@turbo/workspaces", "@turbo/workspaces", "packages/turbo-workspaces", listOf("build", "test"))
                    ),
                    edges = listOf(
                        GraphEdge("eslint-config-turbo", "eslint-plugin-turbo"),
                        GraphEdge("eslint-plugin-turbo", "@turbo/types"),
                        GraphEdge("@turbo/codemod", "@turbo/workspaces"),
                        GraphEdge("@turbo/codemod", "@turbo/types"),
                        GraphEdge("@turbo/gen", "@turbo/workspaces"),
                        GraphEdge("docs", "@turbo/types"),
                        GraphEdge("docs", "eslint-config-turbo")
                    )
                ),
                taskGraph = TaskGraphData(
                    nodes = listOf(
                        TaskNode("docs#build", "docs", "build", "next build"),
                        TaskNode("eslint-config-turbo#build", "eslint-config-turbo", "build", "tsup"),
                        TaskNode("eslint-plugin-turbo#build", "eslint-plugin-turbo", "build", "tsup"),
                        TaskNode("@turbo/codemod#build", "@turbo/codemod", "build", "tsup"),
                        TaskNode("@turbo/gen#build", "@turbo/gen", "build", "tsup"),
                        TaskNode("@turbo/workspaces#build", "@turbo/workspaces", "build", "tsup"),
                        TaskNode("@turbo/types#build", "@turbo/types", "build", "tsc"),
                        TaskNode("agents#typecheck", "agents", "typecheck", "tsc --noEmit")
                    ),
                    edges = listOf(
                        GraphEdge("docs#build", "eslint-config-turbo#build"),
                        GraphEdge("docs#build", "@turbo/types#build"),
                        GraphEdge("eslint-config-turbo#build", "eslint-plugin-turbo#build"),
                        GraphEdge("eslint-plugin-turbo#build", "@turbo/types#build"),
                        GraphEdge("@turbo/codemod#build", "@turbo/workspaces#build"),
                        GraphEdge("@turbo/codemod#build", "@turbo/types#build"),
                        GraphEdge("@turbo/gen#build", "@turbo/workspaces#build")
                    )
                )
            )
        )
    )

    val docsArticles: List<DocArticle> = listOf(
        DocArticle(
            id = "intro",
            category = DocCategory.GETTING_STARTED,
            title = "Introduction to Turborepo",
            summary = "High-performance build system for JavaScript and TypeScript codebases, written in Rust.",
            readTimeMinutes = 3,
            tags = listOf("Overview", "Monorepo", "Rust"),
            sections = listOf(
                DocSection(
                    heading = "What is Turborepo?",
                    body = "Turborepo is a high-performance build system for JavaScript and TypeScript codebases. It is designed for scaling monorepos and also makes workflows in single-package workspaces faster. Using incremental adoption, it leverages your existing package.json scripts, declared dependencies, and a single turbo.json configuration."
                ),
                DocSection(
                    heading = "The monorepo problem & solution",
                    body = "Monorepos often struggle to scale because each workspace has its own test suite, linting, and build pipeline. Without orchestration, CI runs redundant work sequentially. Turborepo fingerprints task inputs, schedules execution across all available CPU cores via a DAG, and restores cached outputs in milliseconds—locally and across teams via Remote Caching.",
                    codeTitle = "Quick Start",
                    codeSnippet = "npx create-turbo@latest\n\n# Run tasks across your workspace\nturbo run build lint test"
                )
            )
        ),
        DocArticle(
            id = "installation",
            category = DocCategory.GETTING_STARTED,
            title = "Installation",
            summary = "Install turbo globally for speed and in your repository for deterministic CI.",
            readTimeMinutes = 4,
            tags = listOf("CLI", "npm", "pnpm", "yarn", "bun"),
            sections = listOf(
                DocSection(
                    heading = "Global & Repository Installation",
                    body = "We recommend installing turbo both globally and as a devDependency in the root of your repository. Global turbo gives fast CLI shortcuts like `turbo build` from any directory, while the repository-pinned dependency guarantees consistent versions for every contributor and CI pipeline.",
                    codeTitle = "Terminal",
                    codeSnippet = "# Global install\nnpm install turbo --global\n\n# Repository devDependency\nnpm install turbo --save-dev\n\n# Dry run graph inspection\nturbo build --filter=docs --dry"
                ),
                DocSection(
                    heading = "Verify binary path",
                    body = "Avoid multiple global installations across different package managers. Use `turbo bin` to verify which binary path is active.",
                    calloutTitle = "Shorthand alias",
                    calloutBody = "`turbo build` is an alias for `turbo run build`."
                )
            )
        ),
        DocArticle(
            id = "package-and-task-graph",
            category = DocCategory.CORE_CONCEPTS,
            title = "Package and Task Graphs",
            summary = "How Turborepo uses Directed Acyclic Graphs (DAGs) and Transit Nodes to schedule tasks.",
            readTimeMinutes = 5,
            tags = listOf("DAG", "Transit Nodes", "dependsOn"),
            sections = listOf(
                DocSection(
                    heading = "Package Graph vs Task Graph",
                    body = "Your package manager establishes the Package Graph through internal workspace dependencies. Turborepo builds the Task Graph on top of it using `turbo.json`. When `build` specifies `\"dependsOn\": [\"^build\"]`, the caret (`^`) instructs Turborepo to execute the `build` task of all dependency packages first."
                ),
                DocSection(
                    heading = "Transit Nodes",
                    body = "If `docs` depends on `ui`, and `ui` depends on `core`, but `ui` has no `build` script, Turborepo treats `ui` as a Transit Node. It executes nothing for `ui#build` while preserving the dependency path so `core#build` still runs before `docs#build`.",
                    codeTitle = "turbo.json",
                    codeSnippet = "{\n  \"tasks\": {\n    \"build\": {\n      \"dependsOn\": [\"^build\"],\n      \"outputs\": [\".next/**\", \"dist/**\"]\n    }\n  }\n}"
                )
            )
        ),
        DocArticle(
            id = "remote-caching",
            category = DocCategory.CORE_CONCEPTS,
            title = "Remote Caching",
            summary = "Share build artifacts and task logs across your team and CI pipelines.",
            readTimeMinutes = 6,
            tags = listOf("Cache", "HMAC-SHA256", "Vercel", "Self-Hosted"),
            sections = listOf(
                DocSection(
                    heading = "Never do the same work twice",
                    body = "By default, Turborepo caches task outputs in `.turbo/cache` on your local disk. Enabling Remote Caching shares those compressed tarball artifacts across developers and CI runners. When inputs match an existing hash, Turborepo downloads the artifact and replays task logs immediately.",
                    codeTitle = "Link Remote Cache",
                    codeSnippet = "turbo login\nturbo link\nturbo run build"
                ),
                DocSection(
                    heading = "Artifact Integrity & Signatures",
                    body = "Enable `remoteCache.signature = true` in `turbo.json` and set `TURBO_REMOTE_CACHE_SIGNATURE_KEY` to sign artifacts with HMAC-SHA256 before upload and verify them on download.",
                    codeTitle = "turbo.json",
                    codeSnippet = "{\n  \"remoteCache\": {\n    \"signature\": true\n  }\n}",
                    calloutTitle = "OpenAPI v8 Spec",
                    calloutBody = "Any HTTP server implementing the Turborepo Remote Cache OpenAPI specification (available in the API tab) works with `turbo login --manual`."
                )
            )
        ),
        DocArticle(
            id = "internal-packages",
            category = DocCategory.CORE_CONCEPTS,
            title = "Internal Packages & Package Types",
            summary = "Compare Just-in-Time, Compiled, and Publishable packages in your monorepo.",
            readTimeMinutes = 4,
            tags = listOf("Packages", "Exports", "TypeScript"),
            sections = listOf(
                DocSection(
                    heading = "Three compilation strategies",
                    body = "1. Just-in-Time Packages: Export raw TypeScript/JSX (`\"main\": \"./src/index.ts\"`) compiled directly by the consuming app bundler (Next.js, Vite).\n2. Compiled Packages: Built independently with `tsc` or `tsup`, cached by Turborepo for instant restores.\n3. Publishable Packages: Versioned and published to npm registries with explicit `exports` and `files`."
                )
            )
        ),
        DocArticle(
            id = "caching",
            category = DocCategory.CRAFTING_REPO,
            title = "Caching & Inputs Fingerprinting",
            summary = "Configure inputs, outputs, deferred input hashing, and local cache eviction.",
            readTimeMinutes = 6,
            tags = listOf("inputs", "outputs", "cacheMaxAge", "eviction"),
            sections = listOf(
                DocSection(
                    heading = "Inputs, Outputs & \$TURBO_DEFAULT\$",
                    body = "Turborepo hashes git-tracked files in each package by default. Use `\$TURBO_DEFAULT\$` to extend default file inputs while adding or negating specific globs, and declare `outputs` so artifacts are captured and restored.",
                    codeTitle = "turbo.json",
                    codeSnippet = "{\n  \"cacheMaxAge\": \"7d\",\n  \"tasks\": {\n    \"build\": {\n      \"inputs\": [\"\$TURBO_DEFAULT\$\", \"!README.md\"],\n      \"outputs\": [\"dist/**\", \".next/**\", \"!.next/cache/**\"]\n    }\n  }\n}"
                ),
                DocSection(
                    heading = "Local Cache Eviction (2.10)",
                    body = "Set `cacheMaxAge` (e.g., `\"7d\"`, `\"24h\"`, `\"2w\"`) in root `turbo.json` to automatically prune stale local cache entries in a background thread at the start of `turbo run`."
                )
            )
        ),
        DocArticle(
            id = "running-tasks",
            category = DocCategory.CRAFTING_REPO,
            title = "Running Tasks & Filtering",
            summary = "Master --filter, --affected, --concurrency, and continuous dev tasks.",
            readTimeMinutes = 5,
            tags = listOf("--filter", "--affected", "--continue"),
            sections = listOf(
                DocSection(
                    heading = "Filtering & Affected Packages",
                    body = "Target specific packages, their dependents (`...pkg`), or dependencies (`pkg...`), and combine `--affected` with `--filter` (added in Turborepo 2.10) to scope CI runs strictly to changed workspaces within a subset.",
                    codeTitle = "Filter Examples",
                    codeSnippet = "# Build web and its dependencies\nturbo run build --filter=web...\n\n# Run tests for changed apps only\nturbo run test --affected --filter=\"./apps/*\""
                )
            )
        ),
        DocArticle(
            id = "env-vars",
            category = DocCategory.CRAFTING_REPO,
            title = "Using Environment Variables",
            summary = "Strict Environment Mode, env, passThroughEnv, and wildcard negation.",
            readTimeMinutes = 5,
            tags = listOf("env", "globalEnv", "Strict Mode"),
            sections = listOf(
                DocSection(
                    heading = "Strict Environment Variable Mode",
                    body = "In Strict Mode (default in Turbo 2.0+), only variables listed in `env`, `globalEnv`, `passThroughEnv`, or `globalPassThroughEnv` are exposed to tasks. Variables in `env` participate in the cache hash; `passThroughEnv` variables are available at runtime without busting cache.",
                    codeTitle = "turbo.json",
                    codeSnippet = "{\n  \"globalEnv\": [\"NODE_ENV\"],\n  \"tasks\": {\n    \"build\": {\n      \"env\": [\"NEXT_PUBLIC_*\", \"!NEXT_PUBLIC_DEBUG\"]\n    }\n  }\n}"
                )
            )
        ),
        DocArticle(
            id = "turbo-json-reference",
            category = DocCategory.REFERENCE,
            title = "turbo.json Configuration Reference",
            summary = "Complete reference for global options, task definitions, and package configurations.",
            readTimeMinutes = 8,
            tags = listOf("Schema", "turbo.json", "extends"),
            sections = listOf(
                DocSection(
                    heading = "Global Options",
                    body = "• `extends`: Inherit root config in package-level `turbo.json` via `[\"//\"]`.\n• `globalDependencies`: Globs hashed into every task.\n• `globalEnv` / `globalPassThroughEnv`: Global environment variables.\n• `ui`: `\"tui\"` (interactive) or `\"stream\"`.\n• `concurrency`: Max concurrent tasks (e.g. `\"10\"` or `\"50%\"`).\n• `cacheDir`: Default `\".turbo/cache\"`.\n• `cacheMaxAge`: Automatic local cache eviction duration.",
                    codeTitle = "Full turbo.json Example",
                    codeSnippet = "{\n  \"\$schema\": \"https://turborepo.dev/schema.json\",\n  \"ui\": \"tui\",\n  \"concurrency\": \"50%\",\n  \"cacheMaxAge\": \"7d\",\n  \"tasks\": {\n    \"build\": {\n      \"dependsOn\": [\"^build\"],\n      \"outputs\": [\"dist/**\"],\n      \"inputs\": [\"\$TURBO_DEFAULT\$\"]\n    },\n    \"dev\": {\n      \"persistent\": true,\n      \"cache\": false,\n      \"interruptible\": true\n    }\n  }\n}"
                )
            )
        ),
        DocArticle(
            id = "cli-commands",
            category = DocCategory.REFERENCE,
            title = "CLI Commands Reference",
            summary = "run, watch, query, prune, boundaries, ls, devtools, and login/link.",
            readTimeMinutes = 7,
            tags = listOf("CLI", "query", "prune", "boundaries", "devtools"),
            sections = listOf(
                DocSection(
                    heading = "Core Commands",
                    body = "• `turbo run <tasks>`: Execute tasks in topological order.\n• `turbo watch <tasks>`: Re-run tasks automatically on file changes.\n• `turbo query`: Query package/task graphs with GraphQL or `turbo query affected`.\n• `turbo prune <pkg>`: Generate a minimal sparse monorepo subset for Docker.\n• `turbo boundaries`: Enforce package import and tag isolation rules.\n• `turbo devtools`: Launch WebSocket server for interactive graph visualization.\n• `turbo ls`: List all packages in the workspace.",
                    codeTitle = "CLI Snippets",
                    codeSnippet = "turbo prune web --docker\nturbo boundaries\nturbo query affected\nturbo devtools --port 9001"
                )
            )
        ),
        DocArticle(
            id = "boundaries-guide",
            category = DocCategory.GUIDES,
            title = "Boundaries & Microfrontends",
            summary = "Isolate monorepo domains with package tags and coordinate multi-app development.",
            readTimeMinutes = 5,
            tags = listOf("Boundaries", "Microfrontends", "Architecture"),
            sections = listOf(
                DocSection(
                    heading = "Enforcing Architectural Boundaries",
                    body = "Use `boundaries` in `turbo.json` with package tags (`tags`) to prevent accidental cross-domain imports or restrict dependencies between apps and internal libraries.",
                    codeTitle = "boundaries config",
                    codeSnippet = "{\n  \"boundaries\": {\n    \"tags\": {\n      \"public\": {\n        \"dependencies\": { \"deny\": [\"internal\"] }\n      }\n    }\n  }\n}"
                )
            )
        ),
        DocArticle(
            id = "docker-ci-guide",
            category = DocCategory.GUIDES,
            title = "Docker & CI Optimization",
            summary = "Build lean container images using turbo prune and maximize Remote Cache hit rates.",
            readTimeMinutes = 5,
            tags = listOf("Docker", "GitHub Actions", "CI"),
            sections = listOf(
                DocSection(
                    heading = "Multi-stage Docker builds with turbo prune",
                    body = "`turbo prune <package> --docker` splits output into `json/` (package.json + lockfile for layer caching) and `full/` (source files), dramatically shrinking Docker image size and build duration.",
                    codeTitle = "Dockerfile",
                    codeSnippet = "FROM node:22-alpine AS builder\nRUN npm i -g turbo\nCOPY . .\nRUN turbo prune web --docker\n\nFROM node:22-alpine AS installer\nCOPY --from=builder /app/out/json/ .\nRUN npm ci"
                )
            )
        )
    )
}
