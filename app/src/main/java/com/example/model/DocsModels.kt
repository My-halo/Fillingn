package com.example.model

enum class DocCategory(val title: String, val subtitle: String) {
    GETTING_STARTED("Getting Started", "Install and adopt Turborepo"),
    CORE_CONCEPTS("Core Concepts", "Graphs, packages, and Remote Cache"),
    CRAFTING_REPO("Crafting Your Repo", "Tasks, caching, CI, and env vars"),
    REFERENCE("API & CLI Reference", "turbo.json options and CLI commands"),
    GUIDES("Guides & Tools", "Frameworks, microfrontends, and linters")
}

data class DocSection(
    val heading: String,
    val body: String,
    val codeTitle: String? = null,
    val codeSnippet: String? = null,
    val calloutTitle: String? = null,
    val calloutBody: String? = null,
    val isWarning: Boolean = false
)

data class DocArticle(
    val id: String,
    val category: DocCategory,
    val title: String,
    val summary: String,
    val readTimeMinutes: Int,
    val tags: List<String>,
    val sections: List<DocSection>
)

data class DevtoolsPreset(
    val id: String,
    val title: String,
    val subtitle: String,
    val graphState: GraphState
)
