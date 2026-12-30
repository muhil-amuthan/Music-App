package com.muhil.music.domain.model

/** Pure policies used by the player, library and authentication UI. */
object LibraryPolicy {
    fun canPlay(songs: List<Song>, index: Int) = index in songs.indices

    fun progress(position: Long, duration: Long): Float =
        if (duration > 0) (position.toFloat() / duration).coerceIn(0f, 1f) else 0f

    fun normalizePhone(number: String) = number.trim().filterNot { it.isWhitespace() || it == '-' }

    fun validPhone(number: String): Boolean =
        normalizePhone(number).matches(Regex("^\\+[1-9][0-9]{7,14}$"))

    fun validOtp(verificationId: String, code: String): Boolean =
        verificationId.isNotBlank() && code.matches(Regex("[0-9]{6}"))

    fun filter(songs: List<Song>, query: String): List<Song> {
        val text = query.trim()
        if (text.isEmpty()) return emptyList()
        return songs.filter {
            it.title.contains(text, ignoreCase = true) ||
                it.artist.contains(text, ignoreCase = true) ||
                it.album.contains(text, ignoreCase = true)
        }
    }

    fun albums(songs: List<Song>): List<Album> =
        songs.groupBy { it.album to it.artist }.map { (key, tracks) ->
            Album(tracks.first().id, key.first, key.second, tracks.first().albumArtUri, tracks.size)
        }.sortedBy { it.title }

    fun artists(songs: List<Song>): List<Artist> =
        songs.groupBy { it.artist }.map { (name, tracks) ->
            Artist(
                id = tracks.first().id,
                name = name,
                albumCount = tracks.map { it.album }.distinct().size,
                songCount = tracks.size,
                artUri = tracks.first().albumArtUri
            )
        }.sortedBy { it.name }
}
