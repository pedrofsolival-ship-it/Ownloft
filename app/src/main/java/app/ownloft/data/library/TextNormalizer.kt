package app.ownloft.data.library

import java.text.Collator
import java.text.Normalizer
import java.util.Locale

/** Normalizacao de texto para pesquisa e ordenacao (sem acentos e sem distinguir maiusculas). */
object TextNormalizer {
    private val marks = Regex("\\p{Mn}+")

    fun normalize(text: String?): String {
        if (text.isNullOrEmpty()) return ""
        val decomposed = Normalizer.normalize(text, Normalizer.Form.NFD)
        return marks.replace(decomposed, "").lowercase(Locale.ROOT).trim()
    }

    /** Verifica se todas as palavras da pesquisa aparecem em algum dos campos. */
    fun matches(query: String, vararg fields: String?): Boolean {
        val terms = normalize(query).split(' ').filter { it.isNotBlank() }
        if (terms.isEmpty()) return false
        val haystack = fields.joinToString(" ") { normalize(it) }
        return terms.all { haystack.contains(it) }
    }

    val collator: Comparator<String?> = object : Comparator<String?> {
        private val base = Collator.getInstance(Locale.getDefault()).apply { strength = Collator.PRIMARY }
        override fun compare(a: String?, b: String?): Int = base.compare(a ?: "", b ?: "")
    }
}
