package app.ownloft.data.library

import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import app.ownloft.data.media.MediaStoreRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Mantem a biblioteca em memoria e atualiza-a quando o MediaStore muda. */
class LibraryRepository(
    private val mediaStore: MediaStoreRepository,
    private val contentResolver: android.content.ContentResolver,
    private val scope: CoroutineScope,
) {
    private val _library = MutableStateFlow(Library())
    val library: StateFlow<Library> = _library.asStateFlow()

    private val _loaded = MutableStateFlow(false)
    val loaded: StateFlow<Boolean> = _loaded.asStateFlow()

    private var observerRegistered = false
    private var pendingRefresh: Job? = null

    private val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean) {
            // Agrupa varias alteracoes seguidas numa so atualizacao.
            pendingRefresh?.cancel()
            pendingRefresh = scope.launch {
                delay(1_500)
                refreshNow()
            }
        }
    }

    /** Carrega a biblioteca (so deve ser chamado com a permissao concedida). */
    fun refresh() {
        scope.launch { refreshNow() }
        if (!observerRegistered) {
            runCatching {
                contentResolver.registerContentObserver(MediaStoreRepository.audioCollection(), true, observer)
                observerRegistered = true
            }
        }
    }

    suspend fun refreshNow(): Library {
        val songs = runCatching { mediaStore.loadSongs() }.getOrDefault(emptyList())
        val lib = Library.build(songs)
        _library.value = lib
        _loaded.value = true
        return lib
    }

    /** Devolve a biblioteca, carregando-a se ainda nao foi lida. */
    suspend fun ensureLoaded(): Library = if (_loaded.value) _library.value else refreshNow()
}
