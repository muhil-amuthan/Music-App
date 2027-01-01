package com.muhil.music.domain.model

data class IsaiProfile(
    val firstName: String = "",
    val lastName: String = "",
    val languages: Set<String> = emptySet(),
    val favoriteArtists: List<String> = emptyList(),
    val favoriteActors: List<String> = emptyList(),
    val dataSaver: Boolean = true
) {
    val completed: Boolean get() = firstName.isNotBlank() && languages.isNotEmpty()
}

object IsaiPreferences {
    val languages = listOf("Tamil", "Malayalam", "Japanese", "English", "Hindi", "Telugu", "Kannada", "Other")

    fun parseNames(text: String): List<String> = text.split(',', '\n')
        .map { it.trim().take(80) }.filter { it.isNotEmpty() }
        .distinctBy { it.lowercase() }.take(30)

    fun fullLocal(song: Song): Boolean {
        if (song.isOnline || song.isPreview || song.duration <= 0) return false
        val uri = song.uri.lowercase()
        return (uri.startsWith("content://media/") && "/audio/media/" in uri) ||
            (uri.startsWith("file://") && uri.substringBefore('?').substringAfterLast('.') in
                setOf("mp3", "m4a", "aac", "flac", "wav", "ogg", "opus", "wma", "aiff"))
    }

    fun rank(songs: List<Song>, profile: IsaiProfile): List<Song> = songs.filter(::fullLocal)
        .sortedWith(compareByDescending<Song> { song ->
            profile.favoriteArtists.any { song.artist.contains(it, ignoreCase = true) }
        }.thenByDescending { it.dateAdded })

    fun matchesArtist(song: Song, profile: IsaiProfile): Boolean =
        profile.favoriteArtists.any { song.artist.contains(it, ignoreCase = true) }
}
