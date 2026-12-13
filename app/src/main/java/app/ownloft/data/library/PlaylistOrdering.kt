package app.ownloft.data.library

import app.ownloft.data.db.PlaylistSort
import app.ownloft.data.media.Song

/** Regras puras de ordenacao e reordenacao (testadas sem Android). */
object PlaylistOrdering {

    /** Ordena as faixas de uma playlist (a ordem manual e a ordem recebida). */
    fun sort(songs: List<Song>, sortOrder: Int, addedAt: Map<Long, Long> = emptyMap()): List<Song> =
        when (sortOrder) {
            PlaylistSort.TITLE -> songs.sortedWith(compareBy(TextNormalizer.collator) { it.title })
            PlaylistSort.ARTIST -> songs.sortedWith(
                compareBy<Song, String?>(TextNormalizer.collator) { it.artist }.thenBy(TextNormalizer.collator) { it.title },
            )
            PlaylistSort.DATE_ADDED -> songs.sortedByDescending { addedAt[it.id] ?: 0L }
            else -> songs
        }

    /** Indice da faixa que deve tocar primeiro. */
    fun startIndex(songs: List<Song>, startSongId: Long?): Int =
        startSongId?.let { id -> songs.indexOfFirst { it.id == id }.takeIf { it >= 0 } } ?: 0

    /** Move um elemento de [from] para [to], devolvendo uma nova lista. */
    fun <T> move(list: List<T>, from: Int, to: Int): List<T> {
        if (from !in list.indices || to !in list.indices || from == to) return list
        val result = list.toMutableList()
        val item = result.removeAt(from)
        result.add(to, item)
        return result
    }
}
