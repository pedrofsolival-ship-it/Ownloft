package app.ownloft.data.library

import android.content.ContentResolver
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import app.ownloft.data.media.MediaStoreRepository
import app.ownloft.data.media.Song
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Mantem a biblioteca em memoria: musicas do MediaStore (com permissao de audio) mais as
 * musicas escolhidas manualmente (sem permissao). Atualiza-se quando algum dos dois muda.
 */
class LibraryRepository(
    private val mediaStore: MediaStoreRepository,
    private val contentResolver: ContentResolver,
    private val scope: CoroutineScope,
    private val imported: ImportedTracksRepository,
) {
    private val _library = MutableStateFlow(Library())
    val library: StateFlow<Library> = _library.asStateFlow()

    private val _loaded = MutableStateFlow(false)
    val loaded: StateFlow<Boolean> = _loaded.asStateFlow()

    private var mediaSongs: List<Song> = emptyList()
    private var importedSongs: List<Song> = emptyList()
    private val publishLock = Mutex()

    private var observerRegistered = false
    private var pendingRefresh: Job? = null
    private var importedCollector: Job? = null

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

    /** Comeca a observar as musicas escolhidas manualmente (nao precisa de permissao). */
    fun start() {
        if (importedCollector != null) return
        importedCollector = scope.launch {
            imported.songs.collect { list ->
                importedSongs = list
                publish()
            }
        }
    }

    /** Le de novo o MediaStore (so deve ser chamado com a permissao concedida). */
    fun refresh() {
        start()
        scope.launch { refreshNow() }
        if (!observerRegistered) {
            runCatching {
                contentResolver.registerContentObserver(MediaStoreRepository.audioCollection(), true, observer)
                observerRegistered = true
            }
        }
    }

    suspend fun refreshNow(): Library {
        mediaSongs = runCatching { mediaStore.loadSongs() }.getOrDefault(emptyList())
        importedSongs = runCatching { imported.current() }.getOrDefault(importedSongs)
        // Marcar como lida so depois de publicar, para ensureLoaded nao devolver uma biblioteca vazia.
        val library = publish()
        _loaded.value = true
        return library
    }

    /** Devolve a biblioteca, carregando-a se ainda nao foi lida. */
    suspend fun ensureLoaded(): Library = if (_loaded.value) _library.value else refreshNow()

    private suspend fun publish(): Library = publishLock.withLock {
        val lib = withContext(Dispatchers.Default) { Library.build(mediaSongs + importedSongs) }
        _library.value = lib
        lib
    }
}
