package com.muhil.music.domain.model

import org.junit.Assert.*
import org.junit.Test

class LibraryPolicyTest {
    private val first = Song(1, "Sample A", "Artist One", "Collection", 1000, "content://test/1")
    private val second = Song(2, "Sample B", "Artist One", "Collection", 2000, "content://test/2")
    private val third = Song(3, "Example", "Artist Two", "Collection", 1000, "content://test/3")

    @Test fun rejectsEmptyAndInvalidQueues() {
        assertFalse(LibraryPolicy.canPlay(emptyList(), 0))
        assertFalse(LibraryPolicy.canPlay(listOf(first), -1))
        assertFalse(LibraryPolicy.canPlay(listOf(first), 1))
        assertTrue(LibraryPolicy.canPlay(listOf(first, second), 1))
    }

    @Test fun handlesUnknownAndOutOfRangeProgress() {
        assertEquals(0f, LibraryPolicy.progress(1, 0), 0f)
        assertEquals(0f, LibraryPolicy.progress(-1, 100), 0f)
        assertEquals(.5f, LibraryPolicy.progress(50, 100), .001f)
        assertEquals(1f, LibraryPolicy.progress(200, 100), 0f)
    }

    @Test fun validatesPhoneAndOtp() {
        assertTrue(LibraryPolicy.validPhone(" +919876543210 "))
        assertEquals("+919876543210", LibraryPolicy.normalizePhone("+91 98765-43210"))
        assertTrue(LibraryPolicy.validPhone("+91 98765-43210"))
        assertFalse(LibraryPolicy.validPhone("9876543210"))
        assertFalse(LibraryPolicy.validPhone("+0123456789"))
        assertFalse(LibraryPolicy.validPhone("+91abc"))
        assertTrue(LibraryPolicy.validOtp("session", "123456"))
        assertFalse(LibraryPolicy.validOtp("", "123456"))
        assertFalse(LibraryPolicy.validOtp("session", "12345x"))
    }

    @Test fun filtersByTitleArtistAlbumAndIgnoresCase() {
        val songs = listOf(first, second, third)
        assertEquals(listOf(first), LibraryPolicy.filter(songs, " sample a "))
        assertEquals(listOf(first, second), LibraryPolicy.filter(songs, "artist one"))
        assertEquals(songs, LibraryPolicy.filter(songs, "collection"))
        assertTrue(LibraryPolicy.filter(songs, " ").isEmpty())
        assertTrue(LibraryPolicy.filter(songs, "missing").isEmpty())
    }

    @Test fun separatesSameNamedAlbumsByArtist() {
        val groups = LibraryPolicy.albums(listOf(first, second, third))
        assertEquals(2, groups.size)
        assertEquals(2, groups.first { it.artist == "Artist One" }.songCount)
        assertEquals(1, groups.first { it.artist == "Artist Two" }.songCount)
    }

    @Test fun countsArtistAlbumsAndTracks() {
        val groups = LibraryPolicy.artists(listOf(first, second, third))
        assertEquals(2, groups.size)
        assertEquals(1, groups.first().albumCount)
        assertEquals(2, groups.first().songCount)
    }
}
