package com.example.model

data class BlogPost(
    val id: String,
    val title: String,
    val date: String,
    val versionTag: String?,
    val description: String,
    val authorName: String,
    val authorHandle: String,
    val highlights: List<String>,
    val sections: List<DocSection>,
    val externalUrl: String? = null
)

data class TestimonialItem(
    val name: String,
    val handle: String,
    val quote: String,
    val url: String
)

data class ShowcaseCompany(
    val name: String,
    val category: String,
    val url: String,
    val pinned: Boolean = true
)

data class RemoteCacheMetrics(
    val totalHoursSaved: Long,
    val remoteCacheMinutesSaved: Long,
    val localCacheMinutesSaved: Long,
    val isLive: Boolean
)
