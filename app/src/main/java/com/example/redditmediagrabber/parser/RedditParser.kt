package com.example.redditmediagrabber.parser

import android.content.Context
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.Request
import com.example.redditmediagrabber.util.Network

data class MediaItem(val url: String, val title: String) {
    fun fileName(index: Int): String {
        val safeTitle = title.ifBlank { "reddit_post" }
            .replace(Regex("[^a-zA-Z0-9._-]"), "_")
            .take(40)
        val ext = when {
            url.contains(".mp4") -> "mp4"
            url.contains(".gif") -> "gif"
            url.contains(".jpg") || url.contains(".jpeg") -> "jpg"
            url.contains(".png") -> "png"
            else -> "bin"
        }
        return "${safeTitle}_${index + 1}.$ext"
    }
}

object RedditParser {
    private val json = Json { ignoreUnknownKeys = true }

    fun fetchMediaUrls(context: Context, postUrl: String): List<MediaItem> {
        val normalized = normalizeRedditUrl(postUrl)
        val jsonUrl = if (normalized.endsWith(".json")) normalized else "$normalized.json"
        val req = Request.Builder()
            .url(jsonUrl)
            .header("User-Agent", "RedditMediaGrabber/1.0 (by u/anonymous)")
            .build()
        Network.client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return emptyList()
            val body = resp.body?.string() ?: return emptyList()
            val parsed = json.decodeFromString<List<Listing>>(body)
            val post = parsed.firstOrNull()?.data?.children?.firstOrNull()?.data ?: return emptyList()
            return parseMediaFromPost(post)
        }
    }

    internal fun parseMediaFromPost(post: PostData): List<MediaItem> {
        val title = post.title ?: "reddit_post"
        val items = mutableListOf<MediaItem>()

        // Gallery
        if (post.mediaMetadata != null) {
            post.mediaMetadata.forEach { (_, md) ->
                val source = md.s?.u ?: md.p?.lastOrNull()?.u
                val url = source?.replace("&amp;", "&")
                if (url != null) items.add(MediaItem(url, title))
            }
        }
        // Reddit video
        post.media?.redditVideo?.fallbackUrl?.let { url ->
            items.add(MediaItem(url, title))
        }
        // Direct image
        post.urlOverriddenByDest?.let { direct ->
            if (direct.contains("i.redd.it") || direct.contains("i.reddituploads.com") ||
                direct.endsWith(".jpg") || direct.endsWith(".png") || direct.endsWith(".gif") || direct.endsWith(".jpeg")
            ) {
                items.add(MediaItem(direct, title))
            }
        }
        return items.distinctBy { it.url }
    }

    private fun normalizeRedditUrl(url: String): String {
        // Strip tracking params and mobile m.reddit.com
    var u = url.trim()
        u = u.replace("https://m.reddit.com", "https://www.reddit.com")
        u = u.substringBefore("?")
    // Ensure we only proceed for reddit threads to avoid non-JSON responses
    return u
    }
}

// Minimal models for Reddit JSON
@Serializable
data class Listing(val data: ListingData)

@Serializable
data class ListingData(val children: List<Child>)

@Serializable
data class Child(val data: PostData)

@Serializable
data class PostData(
    val title: String? = null,
    @SerialName("url_overridden_by_dest") val urlOverriddenByDest: String? = null,
    val media: Media? = null,
    @SerialName("media_metadata") val mediaMetadata: Map<String, GalleryItem>? = null
)

@Serializable
data class Media(val reddit_video: RedditVideo? = null) {
    val redditVideo: RedditVideo? get() = reddit_video
}

@Serializable
data class RedditVideo(@SerialName("fallback_url") val fallbackUrl: String? = null)

@Serializable
data class GalleryItem(
    val status: String? = null,
    val e: String? = null,
    val m: String? = null,
    val p: List<GalleryImage>? = null,
    val s: GalleryImage? = null,
)

@Serializable
data class GalleryImage(
    val u: String? = null,
    val x: Int? = null,
    val y: Int? = null
)
