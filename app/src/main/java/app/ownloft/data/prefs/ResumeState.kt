package app.ownloft.data.prefs

/** Estado guardado para retomar a ultima musica e posicao. */
data class ResumeState(
    val mediaIds: List<Long>,
    val index: Int,
    val positionMs: Long,
    val shuffle: Boolean,
    val repeatMode: Int,
    val playlistId: Long?,
) {
    val isEmpty: Boolean get() = mediaIds.isEmpty()

    companion object {
        val EMPTY = ResumeState(emptyList(), 0, 0L, false, 0, null)

        /** Limite de faixas guardadas na fila (evita ficheiros enormes). */
        const val MAX_ITEMS = 5_000

        fun encodeIds(ids: List<Long>): String = ids.take(MAX_ITEMS).joinToString(",")

        fun decodeIds(text: String?): List<Long> =
            text.orEmpty().split(',').mapNotNull { it.trim().toLongOrNull() }
    }
}
