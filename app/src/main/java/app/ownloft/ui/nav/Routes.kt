package app.ownloft.ui.nav

import android.net.Uri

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

    fun library(tab: Int = 0) = "library?tab=$tab"
    fun album(id: Long) = "album/$id"
    fun artist(id: Long) = "artist/$id"
    fun folder(path: String) = "folder?path=${Uri.encode(path)}"
    fun playlist(id: Long) = "playlist/$id"
}
