package app.ownloft.ui.nav

import android.net.Uri

/** Separadores da Biblioteca, pela ordem em que aparecem. */
object LibraryTab {
    const val PLAYLISTS = 0
    const val ALBUMS = 1
    const val ARTISTS = 2
    const val SONGS = 3
    const val FOLDERS = 4
}

/** Rotas de navegacao. */
object Routes {
    const val HOME = "home"
    const val SEARCH = "search"
    const val LIBRARY = "library?tab={tab}"
    const val ALBUM = "album/{id}"
    const val ARTIST = "artist/{id}"
    const val FOLDER = "folder?path={path}"
    const val PLAYLIST = "playlist/{id}"
    const val PLAYER = "player"
    const val QUEUE = "queue"
    const val EQUALIZER = "equalizer"
    const val FAVORITES = "favorites"
    const val RECENT = "recent"
    const val MOST_PLAYED = "most_played"
    const val STATS = "stats"
    const val SETTINGS = "settings"

    fun library(tab: Int = LibraryTab.PLAYLISTS) = "library?tab=$tab"
    fun album(id: Long) = "album/$id"
    fun artist(id: Long) = "artist/$id"
    fun folder(path: String) = "folder?path=${Uri.encode(path)}"
    fun playlist(id: Long) = "playlist/$id"
}
