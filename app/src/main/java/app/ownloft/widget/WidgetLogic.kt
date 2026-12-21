package app.ownloft.widget

import app.ownloft.data.prefs.ResumeState

/** Regras do widget sem dependencias do Android. */
object WidgetLogic {
    /** A faixa do leitor vivo tem prioridade; sem leitor, usa o estado guardado. */
    fun currentSongId(liveId: Long?, resume: ResumeState): Long? = liveId ?: resume.mediaIds.getOrNull(resume.index)

    /** Passa a faixa anterior ou seguinte no estado guardado (a fila da a volta). */
    fun step(resume: ResumeState, delta: Int): ResumeState {
        if (resume.isEmpty) return resume
        val size = resume.mediaIds.size
        return resume.copy(index = ((resume.index + delta) % size + size) % size, positionMs = 0L)
    }
}
