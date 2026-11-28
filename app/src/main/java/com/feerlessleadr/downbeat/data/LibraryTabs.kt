package com.feerlessleadr.downbeat.data

/**
 * The kinds of music shown as tabs inside the Library, in the order the person picks. Radio is off by default because most
 * libraries have none. Ids are stored in the preferences, so never rename one.
 */
object LibraryTabs {
    val ALL = listOf("albums", "artists", "playlists", "radios", "tracks")
    val DEFAULT = listOf("albums", "artists", "playlists", "tracks")

    /** Drops unknown and repeated ids and falls back to [DEFAULT] if nothing is left. */
    fun sanitize(ids: List<String>): List<String> = ids.filter { it in ALL }.distinct().ifEmpty { DEFAULT }

    fun encode(ids: List<String>): String = ids.joinToString(",")

    fun decode(text: String?): List<String> =
        if (text.isNullOrBlank()) DEFAULT else sanitize(text.split(",").map { it.trim() })

    fun label(id: String): String = when (id) {
        "albums" -> "Albums"
        "artists" -> "Artists"
        "playlists" -> "Playlists"
        "radios" -> "Radio"
        "tracks" -> "Tracks"
        else -> id
    }

    /** The word after a number, for example "312 albums". */
    fun noun(id: String, count: Int): String = when (id) {
        "albums" -> if (count == 1) "album" else "albums"
        "artists" -> if (count == 1) "artist" else "artists"
        "playlists" -> if (count == 1) "playlist" else "playlists"
        "radios" -> if (count == 1) "radio station" else "radio stations"
        "tracks" -> if (count == 1) "track" else "tracks"
        else -> id
    }

    /** "312 albums · 148 artists": counts that are not known yet are left out. */
    fun summary(ids: List<String>, counts: Map<String, Int>): String =
        ids.mapNotNull { id -> counts[id]?.let { "%,d %s".format(it, noun(id, it)) } }.joinToString(" · ")
}
