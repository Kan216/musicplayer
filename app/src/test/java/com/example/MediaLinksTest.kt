package com.example

import com.example.data.download.MediaLinks
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MediaLinksTest {

    @Test
    fun `extracts video id from common YouTube link shapes`() {
        val id = "dQw4w9WgXcQ"
        listOf(
            "https://www.youtube.com/watch?v=$id",
            "https://m.youtube.com/watch?feature=share&v=$id&t=42",
            "https://music.youtube.com/watch?v=$id&list=RDAMVM$id",
            "https://youtu.be/$id?si=abcdef",
            "https://www.youtube.com/shorts/$id",
            "https://www.youtube-nocookie.com/embed/$id?autoplay=1",
            "https://www.youtube.com/live/$id",
            "Check this out! https://youtu.be/$id",
            id,
        ).forEach { link ->
            assertEquals(link, id, MediaLinks.extractYouTubeVideoId(link))
        }
    }

    @Test
    fun `rejects non video links`() {
        assertNull(MediaLinks.extractYouTubeVideoId("https://www.youtube.com/@somechannel"))
        assertNull(MediaLinks.extractYouTubeVideoId("https://notyoutube.com/watch?v=dQw4w9WgXcQ"))
        assertNull(MediaLinks.extractYouTubeVideoId("hello world"))
        assertNull(MediaLinks.normalize("   "))
        assertNull(MediaLinks.normalize("just some words"))
    }

    @Test
    fun `normalize strips playlist parameters and keeps other sites`() {
        val yt = MediaLinks.normalize("https://music.youtube.com/watch?v=dQw4w9WgXcQ&list=PL123")!!
        assertTrue(yt.isYouTube)
        assertEquals("https://www.youtube.com/watch?v=dQw4w9WgXcQ", yt.url)

        val other = MediaLinks.normalize("Listen: https://soundcloud.com/artist/track.")!!
        assertFalse(other.isYouTube)
        assertEquals("https://soundcloud.com/artist/track", other.url)
        assertEquals(other.id, MediaLinks.normalize("https://soundcloud.com/artist/track")!!.id)
    }

    @Test
    fun `splits artist and title and removes video decorations`() {
        assertEquals("Song Name" to "Artist", MediaLinks.splitTitle("Artist - Song Name (Official Music Video)"))
        assertEquals("Plain Title" to null, MediaLinks.splitTitle("Plain Title [Lyrics]"))
        assertEquals("Band", MediaLinks.cleanUploader("Band - Topic"))
        assertEquals("Singer", MediaLinks.cleanUploader("SingerVEVO"))
    }
}
