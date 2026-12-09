package com.sahithi.kinora.data.repo

import com.sahithi.kinora.data.remote.TmdbItemDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Unit tests for the TMDB-to-UI mapping helpers in Models.kt. Run with: ./gradlew test */
class ModelsTest {

    @Test
    fun formatTmdbDate_readableDate() {
        assertEquals("12 Mar 2025", formatTmdbDate("2025-03-12"))
        assertEquals("1 Jan 2000", formatTmdbDate("2000-01-01"))
    }

    @Test
    fun formatTmdbDate_blankOrNull_returnsNull() {
        assertNull(formatTmdbDate(null))
        assertNull(formatTmdbDate(""))
        assertNull(formatTmdbDate("   "))
    }

    @Test
    fun formatTmdbDate_unexpectedFormat_keepsOriginal() {
        assertEquals("2025", formatTmdbDate("2025"))
        assertEquals("2025-13-01", formatTmdbDate("2025-13-01"))
    }

    @Test
    fun mediaTypeFrom_knownAndUnknown() {
        assertEquals(MediaType.MOVIE, MediaType.from("movie"))
        assertEquals(MediaType.TV, MediaType.from("tv"))
        assertNull(MediaType.from("person"))
        assertNull(MediaType.from(null))
    }

    @Test
    fun toMediaItem_movie_usesTitleAndYear() {
        val dto = TmdbItemDto(id = 1, title = "Movie A", releaseDate = "2024-07-19", mediaType = "movie", voteAverage = 7.5)
        val item = dto.toMediaItem()!!
        assertEquals("Movie A", item.title)
        assertEquals(MediaType.MOVIE, item.type)
        assertEquals("2024", item.year)
        assertEquals(7.5, item.rating, 0.0)
    }

    @Test
    fun toMediaItem_tv_usesNameAndFirstAirDate() {
        val dto = TmdbItemDto(id = 2, name = "Show B", firstAirDate = "2019-01-05")
        val item = dto.toMediaItem(fallbackType = MediaType.TV)!!
        assertEquals("Show B", item.title)
        assertEquals(MediaType.TV, item.type)
        assertEquals("2019", item.year)
    }

    @Test
    fun toMediaItem_personResult_isSkipped() {
        val dto = TmdbItemDto(id = 3, name = "Some Actor", mediaType = "person")
        assertNull(dto.toMediaItem())
    }

    @Test
    fun toMediaItem_missingRating_defaultsToZero() {
        val dto = TmdbItemDto(id = 4, title = "No Rating", mediaType = "movie")
        assertEquals(0.0, dto.toMediaItem()!!.rating, 0.0)
    }
}
