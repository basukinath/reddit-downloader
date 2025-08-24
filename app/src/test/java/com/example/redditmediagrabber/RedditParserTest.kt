package com.example.redditmediagrabber

import com.example.redditmediagrabber.parser.*
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

class RedditParserTest {

    @Test
    fun `parse gallery + video + direct image`() {
        val post = PostData(
            title = "My Post",
            urlOverriddenByDest = "https://i.redd.it/abc123.jpg",
            media = Media(reddit_video = RedditVideo(fallbackUrl = "https://v.redd.it/xyz/DASH_720.mp4")),
            mediaMetadata = mapOf(
                "item1" to GalleryItem(s = GalleryImage(u = "https://i.redd.it/img1.jpg")),
                "item2" to GalleryItem(p = listOf(GalleryImage(u = "https://i.redd.it/img2.png")))
            )
        )

        val items = RedditParser.parseMediaFromPost(post)
        val urls = items.map { it.url }.toSet()
        assertEquals(setOf(
            "https://i.redd.it/img1.jpg",
            "https://i.redd.it/img2.png",
            "https://v.redd.it/xyz/DASH_720.mp4",
            "https://i.redd.it/abc123.jpg"
        ), urls)
    }
}
