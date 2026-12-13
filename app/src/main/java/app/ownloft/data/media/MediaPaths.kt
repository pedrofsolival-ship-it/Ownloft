package app.ownloft.data.media

/** Funcoes puras para tratar caminhos de pastas devolvidos pelo MediaStore. */
object MediaPaths {

    /**
     * Normaliza o caminho da pasta de uma faixa.
     * - Android 10+: RELATIVE_PATH, por exemplo "Music/Rock/".
     * - Android 8 e 9: DATA (caminho absoluto do ficheiro), por exemplo "/storage/emulated/0/Music/Rock/a.mp3".
     */
    fun folderPath(relativePath: String?, absoluteData: String?): String {
        if (!relativePath.isNullOrBlank()) {
            return relativePath.trim().trimStart('/').let { if (it.endsWith('/')) it else "$it/" }
        }
        if (!absoluteData.isNullOrBlank()) {
            val parent = absoluteData.substringBeforeLast('/', missingDelimiterValue = "")
            val withoutVolume = STORAGE_PREFIX.find(parent)?.let { parent.removePrefix(it.value) } ?: parent
            val cleaned = withoutVolume.trim('/')
            return if (cleaned.isEmpty()) "" else "$cleaned/"
        }
        return ""
    }

    /** Ultimo segmento do caminho ("Music/Rock/" -> "Rock"). */
    fun folderName(folderPath: String): String =
        folderPath.trimEnd('/').substringAfterLast('/').ifEmpty { "/" }

    private val STORAGE_PREFIX = Regex("^/storage/(emulated/\\d+|[^/]+)")
}
