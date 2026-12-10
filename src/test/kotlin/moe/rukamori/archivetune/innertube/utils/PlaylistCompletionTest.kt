/*
 * ArchiveTune (2026)
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package moe.rukamori.archivetune.innertube.utils

import kotlinx.coroutines.runBlocking
import moe.rukamori.archivetune.innertube.models.Artist
import moe.rukamori.archivetune.innertube.models.PlaylistItem
import moe.rukamori.archivetune.innertube.models.SongItem
import moe.rukamori.archivetune.innertube.pages.PlaylistContinuationPage
import moe.rukamori.archivetune.innertube.pages.PlaylistPage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaylistCompletionTest {
    @Test
    fun `a 2500-song playlist is fetched to the end`() =
        runBlocking {
            val page =
                Result.success(page(songs = 0 until 100, continuation = "c-1"))
                    .completedOrThrow { continuation, _ -> pageFor(continuation) }
                    .getOrThrow()
            assertEquals(2_500, page.songs.size)
            assertNull(page.songsContinuation)
            assertNull(page.continuation)
        }

    @Test
    fun `a playlist with no continuation is not fetched again`() =
        runBlocking {
            var fetches = 0
            val page =
                Result.success(page(songs = 0 until 40, continuation = null))
                    .completedOrThrow { _, _ ->
                        fetches++
                        null
                    }.getOrThrow()
            assertEquals(40, page.songs.size)
            assertEquals(0, fetches)
        }

    @Test
    fun `a failing continuation is a failure, not a short success`() =
        runBlocking {
            val result =
                Result.success(page(songs = 0 until 100, continuation = "c-1"))
                    .completedOrThrow { _, _ -> throw IllegalStateException("offline") }
            assertTrue(result.isFailure)
            assertEquals("offline", result.exceptionOrNull()?.message)
        }

    @Test
    fun `a repeated continuation token terminates`() =
        runBlocking {
            val page =
                Result.success(page(songs = 0 until 100, continuation = "same"))
                    .completedOrThrow { _, _ ->
                        PlaylistContinuationPage(
                            songs = (100 until 200).map(::song),
                            continuation = "same",
                        )
                    }.getOrThrow()
            assertEquals(200, page.songs.size)
        }

    private fun pageFor(continuation: String): PlaylistContinuationPage {
        val pageIndex = continuation.removePrefix("c-").toInt()
        val start = pageIndex * 100
        val end = if (pageIndex == 24) 2_500 else start + 100
        return PlaylistContinuationPage(
            songs = (start until end).map(::song),
            continuation = if (end >= 2_500) null else "c-${pageIndex + 1}",
        )
    }

    private fun page(
        songs: IntRange,
        continuation: String?,
    ) = PlaylistPage(
        playlist =
            PlaylistItem(
                id = "playlist",
                title = "Test playlist",
                author = Artist(name = "Tester", id = null),
                songCountText = "2,500 songs",
                thumbnail = null,
                playEndpoint = null,
                shuffleEndpoint = null,
                radioEndpoint = null,
            ),
        songs = songs.map(::song),
        songsContinuation = continuation,
        continuation = null,
    )

    private fun song(index: Int) =
        SongItem(
            id = "video-$index",
            title = "Song $index",
            artists = listOf(Artist(name = "Artist", id = null)),
            thumbnail = "https://example.invalid/$index.jpg",
            setVideoId = "set-$index",
        )
}
