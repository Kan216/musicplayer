package com.example

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import com.example.data.local.AudioSourceType
import com.example.data.local.SongEntity
import com.example.ui.components.SectionHeader
import com.example.ui.components.TrackRowItem
import com.example.ui.components.formatSpokenDuration
import com.example.ui.theme.SonoraTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Guards the Phase 1 accessibility work in docs/UX_IMPROVEMENT_PLAN.md (A1, A3, A9). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AccessibilitySemanticsTest {

    @get:Rule
    val rule = createComposeRule()

    private val song = SongEntity(
        id = "s1",
        title = "Midnight Drive",
        artistId = "a1",
        artistName = "Kael Voss",
        albumId = "al1",
        albumTitle = "Night Shift",
        durationMs = 187_000L,
        artworkKey = "img_album_midnight",
        sourceType = AudioSourceType.SAMPLE,
    )

    @Test
    fun `track row is one TalkBack stop with state and custom actions`() {
        var likeCalls = 0
        var moreCalls = 0
        rule.setContent {
            SonoraTheme {
                TrackRowItem(
                    song = song,
                    isCurrent = true,
                    isPlaying = true,
                    isLiked = false,
                    onClick = {},
                    onLikeToggle = { likeCalls++ },
                    onMoreClick = { moreCalls++ },
                )
            }
        }

        val row = rule.onNodeWithContentDescription("Midnight Drive, Kael Voss, 3 minutes 7 seconds")
        row.assert(
            SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "now playing, available offline")
        )

        val actions = row.fetchSemanticsNode().config.getOrNull(SemanticsActions.CustomActions).orEmpty()
        assertEquals(listOf("Like track", "More options"), actions.map { it.label })
        actions.forEach { it.action() }
        assertEquals(1, likeCalls)
        assertEquals(1, moreCalls)

        // The visible like / more buttons and the artwork don't create extra focus stops.
        rule.onAllNodesWithContentDescription("Like track").fetchSemanticsNodes().let {
            assertTrue("like button should only be a custom action", it.isEmpty())
        }
        rule.onAllNodesWithContentDescription("Album artwork").fetchSemanticsNodes().let {
            assertTrue("list artwork should be decorative", it.isEmpty())
        }
    }

    @Test
    fun `section headers are headings`() {
        rule.setContent { SonoraTheme { SectionHeader(title = "Recently Played") } }
        rule.onNodeWithText("Recently Played").assert(isHeading())
    }

    @Test
    fun `spoken durations read naturally`() {
        assertEquals("3 minutes 7 seconds", formatSpokenDuration(187_000L))
        assertEquals("1 minute 0 seconds", formatSpokenDuration(60_000L))
        assertEquals("45 seconds", formatSpokenDuration(45_000L))
        assertEquals("1 hour 2 minutes 5 seconds", formatSpokenDuration(3_725_000L))
    }
}
