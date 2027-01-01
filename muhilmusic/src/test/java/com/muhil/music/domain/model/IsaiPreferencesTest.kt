package com.muhil.music.domain.model

import org.junit.Assert.*
import org.junit.Test

class IsaiPreferencesTest {
    private val track = Song(1, "Original test", "Artist One", "Demo", 180_000, "content://media/external/audio/media/1")
    @Test fun fullTrackPolicyRejectsOnlinePreviewsAndVideos() {
        assertTrue(IsaiPreferences.fullLocal(track))
        assertFalse(IsaiPreferences.fullLocal(track.copy(isPreview = true)))
        assertFalse(IsaiPreferences.fullLocal(track.copy(isOnline = true)))
        assertFalse(IsaiPreferences.fullLocal(track.copy(uri = "https://example.com/preview.mp3")))
        assertFalse(IsaiPreferences.fullLocal(track.copy(uri = "content://media/external/video/media/1")))
    }
    @Test fun profileRequiresNameAndLanguage() {
        assertFalse(IsaiProfile(firstName = "Test").completed)
        assertFalse(IsaiProfile(languages = setOf("Tamil")).completed)
        assertTrue(IsaiProfile(firstName = "Test", languages = setOf("Tamil")).completed)
    }
    @Test fun rankingUsesActualArtistMetadataAndFiltersPreview() {
        val other = track.copy(id = 2, artist = "Artist Two", dateAdded = 100)
        val sample = track.copy(id = 3, isPreview = true)
        val result = IsaiPreferences.rank(listOf(other, track, sample), IsaiProfile(favoriteArtists = listOf("artist one")))
        assertEquals(listOf(track, other), result)
    }
    @Test fun parsesOptionalNamesWithoutDuplicates() {
        assertEquals(listOf("Artist One", "Artist Two"), IsaiPreferences.parseNames("Artist One, artist one, Artist Two"))
    }
}
