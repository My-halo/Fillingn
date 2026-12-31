package com.example.data

import com.example.model.BlogPost
import com.example.model.DocSection
import com.example.model.ShowcaseCompany
import com.example.model.TestimonialItem

object BlogAndShowcaseCatalog {

    val testimonials: List<TestimonialItem> = listOf(
        TestimonialItem(
            name = "Matt Pocock",
            handle = "@mattpocockuk",
            quote = "🤯 @turborepo saved us 67 HOURS of CI since we adopted it. That's a team of only 4 full-time devs at @statelyai. Nuts.",
            url = "https://x.com/mattpocockuk/status/1498696992943452168"
        ),
        TestimonialItem(
            name = "Cory House",
            handle = "@housecor",
            quote = "I'm really enjoying @turborepo. It's a game changer. With Turbo, I have an incentive to break my repo down into many small, focused packages. So when I hit save, only the package I changed needs to recompile.",
            url = "https://x.com/housecor/status/1580923528596946944"
        ),
        TestimonialItem(
            name = "Andrew Lisowski",
            handle = "@HipsterSmoothie",
            quote = "Just setting up @turborepo in @DescriptApp's front-end cut our bill in half and saved us $20k.",
            url = "https://x.com/HipsterSmoothie/status/1829245704386269515"
        ),
        TestimonialItem(
            name = "Jono Alford",
            handle = "@jonoalford",
            quote = "The second we started using this for monorepos is the second we stopped having to worry about using monorepos.",
            url = "https://x.com/jonoalford/status/1989274609192169943"
        ),
        TestimonialItem(
            name = "Pontus Abrahamsson",
            handle = "@pontusab",
            quote = "I love a monorepo setup, having everything in one place powered by Turborepo 🔥",
            url = "https://x.com/pontusab/status/1827264818765799931"
        ),
        TestimonialItem(
            name = "Lewis ⚡",
            handle = "@lewisbuildsai",
            quote = "If turborepo has a million fans, then I am one of them. If turborepo has ten fans, then I am one of them.",
            url = "https://x.com/lewisbuildsai/status/1906014322926420104"
        )
    )

    val showcaseCompanies: List<ShowcaseCompany> = listOf(
        ShowcaseCompany("Vercel", "Cloud & Frontend", "https://vercel.com/"),
        ShowcaseCompany("AWS", "Cloud Infrastructure", "https://aws.amazon.com/"),
        ShowcaseCompany("Microsoft", "Enterprise & Cloud", "https://www.microsoft.com/"),
        ShowcaseCompany("Netflix", "Streaming & Media", "https://netflix.com/"),
        ShowcaseCompany("Disney", "Entertainment", "https://www.disney.com/"),
        ShowcaseCompany("GitHub", "Developer Tools", "https://www.github.com/"),
        ShowcaseCompany("Linear", "Product Management", "https://www.linear.app/"),
        ShowcaseCompany("Shopify", "E-Commerce", "https://www.shopify.com/"),
        ShowcaseCompany("Datadog", "Observability", "https://www.datadoghq.com/"),
        ShowcaseCompany("Adobe", "Creative Software", "https://www.adobe.com/"),
        ShowcaseCompany("PayPal", "Payments", "https://www.paypal.com/"),
        ShowcaseCompany("Snap", "Social Media", "https://snap.com/"),
        ShowcaseCompany("SAP", "Enterprise Software", "https://www.sap.com/"),
        ShowcaseCompany("Twilio", "Communications", "https://www.twilio.com/"),
        ShowcaseCompany("Segment", "Customer Data", "https://segment.com/"),
        ShowcaseCompany("Twitch", "Live Streaming", "https://www.twitch.tv/"),
        ShowcaseCompany("Alibaba", "E-Commerce & Cloud", "https://www.alibaba.com/"),
        ShowcaseCompany("Ant Group", "Fintech", "https://antgroup.com/"),
        ShowcaseCompany("Xiaomi", "Consumer Electronics", "https://www.mi.com/"),
        ShowcaseCompany("Line", "Messaging", "https://line.me/"),
        ShowcaseCompany("ESPN", "Sports Media", "https://www.espn.com/"),
        ShowcaseCompany("Volvo", "Automotive", "https://www.volvo.com/"),
        ShowcaseCompany("Hearst", "Media & Publishing", "https://www.hearst.com/"),
        ShowcaseCompany("The Washington Post", "News & Media", "https://www.washingtonpost.com/"),
        ShowcaseCompany("Wayfair", "E-Commerce", "https://www.wayfair.com/"),
        ShowcaseCompany("Hulu", "Streaming", "https://www.hulu.com/"),
        ShowcaseCompany("CrowdStrike", "Cybersecurity", "https://www.crowdstrike.com/"),
        ShowcaseCompany("Binance", "Exchange", "https://www.binance.com/"),
        ShowcaseCompany("Plex", "Media Server", "https://www.plex.tv/"),
        ShowcaseCompany("Groupon", "Marketplace", "https://groupon.com/"),
        ShowcaseCompany("Vimeo", "Video Platform", "https://vimeo.com/"),
        ShowcaseCompany("GoodRx", "Healthcare", "https://www.goodrx.com/"),
        ShowcaseCompany("Tripadvisor", "Travel", "https://www.tripadvisor.com/"),
        ShowcaseCompany("RapidAPI", "API Hub", "https://rapidapi.com/"),
        ShowcaseCompany("Miro", "Collaboration", "https://miro.com/"),
        ShowcaseCompany("Lattice", "People Ops", "https://lattice.com/"),
        ShowcaseCompany("Watershed", "Climate Tech", "https://watershed.com/"),
        ShowcaseCompany("N26", "Banking", "https://n26.com/"),
        ShowcaseCompany("Sourcegraph", "Code Search", "https://sourcegraph.com/"),
        ShowcaseCompany("BigCommerce", "E-Commerce", "https://www.bigcommerce.com/"),
        ShowcaseCompany("Framer", "Design & Web", "https://www.framer.com/"),
        ShowcaseCompany("Builder.io", "Visual CMS", "https://www.builder.io/"),
        ShowcaseCompany("Contentful", "Headless CMS", "https://www.contentful.com/"),
        ShowcaseCompany("Xata", "Database", "https://xata.io/"),
        ShowcaseCompany("Cal.com", "Scheduling", "https://cal.com/"),
        ShowcaseCompany("CodeSandbox", "Cloud Dev", "https://codesandbox.io/"),
        ShowcaseCompany("WooCommerce", "E-Commerce", "https://woocommerce.com/"),
        ShowcaseCompany("Expo", "Mobile Platform", "https://expo.dev/"),
        ShowcaseCompany("Endear", "Retail CRM", "https://endearhq.com/"),
        ShowcaseCompany("Makeswift", "Visual Builder", "https://www.makeswift.com/")
    )

    val blogPosts: List<BlogPost> = listOf(
        BlogPost(
            id = "turbo-2-10",
            title = "Turborepo 2.10",
            date = "June 24, 2026",
            versionTag = "v2.10",
            description = "Graceful task shutdown, deferred input hashing, composable --affected and --filter, local cache eviction.",
            authorName = "Anthony Shew",
            authorHandle = "@anthonysheww",
            highlights = listOf(
                "Graceful task shutdown for clean dev environments",
                "Deferred input hashing after upstream tasks finish",
                "Composable --affected and --filter flags",
                "Automatic local cache eviction via cacheMaxAge"
            ),
            sections = listOf(
                DocSection(
                    heading = "Graceful task shutdown",
                    body = "When exiting `turbo dev` or `turbo watch`, Turborepo sends clean shutdown signals so database containers, dev servers, and background workers flush state and exit gracefully instead of leaving orphaned processes."
                ),
                DocSection(
                    heading = "Deferred input hashing",
                    body = "Tasks depending on upstream generated files (like GraphQL schemas or OpenAPI bindings) now hash those inputs after upstream tasks complete, eliminating false cache misses.",
                    codeTitle = "Composable --affected + --filter",
                    codeSnippet = "turbo run test --affected --filter=\"./apps/*\""
                ),
                DocSection(
                    heading = "Local cache eviction",
                    body = "Configure `cacheMaxAge` in root `turbo.json` (for example `\"7d\"`) to evict stale local cache artifacts automatically in a background thread."
                )
            )
        ),
        BlogPost(
            id = "turbo-2-9",
            title = "Turborepo 2.9",
            date = "March 30, 2026",
            versionTag = "v2.9",
            description = "Up to 96% faster time to first task, turbo query is stable, OpenTelemetry support, and structured JSON logging.",
            authorName = "Anthony Shew",
            authorHandle = "@anthonysheww",
            highlights = listOf(
                "Up to 96% faster Time to First Task",
                "turbo query graduated to stable",
                "Circular package dependencies supported for easier adoption",
                "Experimental OpenTelemetry & structured JSON logging"
            ),
            sections = listOf(
                DocSection(
                    heading = "Faster Time to First Task",
                    body = "Deep profiling of workspace discovery and lockfile parsing trimmed startup overhead by up to 96% on large monorepos."
                ),
                DocSection(
                    heading = "turbo query is stable",
                    body = "Inspect your repository's packages, dependencies, and affected tasks programmatically using GraphQL or `turbo query affected`.",
                    codeTitle = "Query & JSON logs",
                    codeSnippet = "turbo query affected\nturbo run build --json --log-file=./run.json"
                )
            )
        ),
        BlogPost(
            id = "turbo-2-8",
            title = "Turborepo 2.8",
            date = "January 2026",
            versionTag = "v2.8",
            description = "Enhanced task runner reliability, improved daemon stability, and smoother workspace diagnostics.",
            authorName = "Anthony Shew",
            authorHandle = "@anthonysheww",
            highlights = listOf(
                "Improved daemon connection stability",
                "Faster cache archive restoration",
                "Expanded AI agent skill support"
            ),
            sections = listOf(
                DocSection(
                    heading = "Highlights",
                    body = "Turborepo 2.8 focused on deterministic cache archive restoration, refined TUI rendering via libghostty-vt, and developer ergonomics for monorepo teams."
                )
            )
        ),
        BlogPost(
            id = "turbo-2-7",
            title = "Turborepo 2.7",
            date = "November 2025",
            versionTag = "v2.7",
            description = "Introducing Turborepo Devtools for live package and task graph visualization.",
            authorName = "Anthony Shew",
            authorHandle = "@anthonysheww",
            highlights = listOf(
                "New `turbo devtools` command with live WebSocket graph streaming",
                "Interactive Package & Task DAG inspection",
                "4-step dependency focus cycling"
            ),
            sections = listOf(
                DocSection(
                    heading = "Visualize your monorepo live",
                    body = "Run `turbo devtools` in any repository to inspect package relationships and task execution graphs in real time as files change.",
                    codeTitle = "Start Devtools",
                    codeSnippet = "turbo devtools"
                )
            )
        ),
        BlogPost(
            id = "turbo-2-0",
            title = "Turborepo 2.0",
            date = "June 2024",
            versionTag = "v2.0",
            description = "New interactive terminal UI, watch mode, Strict Environment Mode, and stable Rust architecture.",
            authorName = "Anthony Shew",
            authorHandle = "@anthonysheww",
            highlights = listOf(
                "Interactive terminal UI (`\"ui\": \"tui\"`)",
                "`turbo watch` dependency-aware re-execution",
                "Strict Environment Variable Mode by default",
                "Redesigned `tasks` key replacing `pipeline`"
            ),
            sections = listOf(
                DocSection(
                    heading = "A major milestone",
                    body = "Turborepo 2.0 completed the migration to Rust and introduced an interactive TUI, built-in watch mode, and stricter cache safety by default."
                )
            )
        ),
        BlogPost(
            id = "porting-to-rust",
            title = "How Turborepo is porting from Go to Rust",
            date = "May 2023",
            versionTag = "Engineering",
            description = "Behind the scenes of rewriting Turborepo's CLI, daemon, hashing engine, and lockfile parsers in Rust.",
            authorName = "Greg Soltis",
            authorHandle = "@gsoltis",
            highlights = listOf(
                "Incremental strangler-fig migration from Go to Rust",
                "Zero-copy lockfile parsing across npm, pnpm, yarn, and bun",
                "Shared architecture with Turbopack"
            ),
            sections = listOf(
                DocSection(
                    heading = "Why Rust?",
                    body = "Moving Turborepo to Rust unlocked lower memory overhead, faster startup times, and native integration with modern tooling across Vercel's build stack."
                )
            ),
            externalUrl = "https://vercel.com/blog/how-turborepo-is-porting-from-go-to-rust"
        )
    )
}
