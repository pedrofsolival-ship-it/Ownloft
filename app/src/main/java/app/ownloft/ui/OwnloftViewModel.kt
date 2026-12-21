package app.ownloft.ui

import android.content.IntentSender
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.ownloft.AppContainer
import app.ownloft.data.db.PlaylistEntity
import app.ownloft.data.db.PlaylistSongEntity
import app.ownloft.data.db.PlaylistSummary
import app.ownloft.data.library.Album
import app.ownloft.data.library.Artist
import app.ownloft.data.library.ImportResult
import app.ownloft.data.library.Library
import app.ownloft.data.library.ListeningStats
import app.ownloft.data.library.PlaylistCovers
import app.ownloft.data.library.PlaylistOrdering
import app.ownloft.data.library.TextNormalizer
import app.ownloft.data.media.Song
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Pedidos da eliminacao de musicas a interface, que tem de falar com o sistema. */
sealed interface DeleteEvent {
    /** Mostrar a confirmacao do sistema. */
    data class UserAction(val sender: IntentSender) : DeleteEvent

    /** Android 8 e 9: pedir a permissao de escrita no armazenamento. */
    data object NeedsWritePermission : DeleteEvent

    data class Finished(val deleted: Int, val failed: Int, val cancelled: Boolean) : DeleteEvent
}

/** Faixa de uma playlist com a respetiva entrada (para reordenar e remover). */
data class PlaylistTrack(val entry: PlaylistSongEntity, val song: Song)

data class PlaylistDetail(
    val playlist: PlaylistEntity,
    /** Faixas pela ordem de reproducao (ja aplicada a ordenacao escolhida). */
    val tracks: List<PlaylistTrack>,
)

data class SearchResults(
    val query: String = "",
    val songs: List<Song> = emptyList(),
    val albums: List<Album> = emptyList(),
    val artists: List<Artist> = emptyList(),
    val playlists: List<PlaylistSummary> = emptyList(),
) {
    val isEmpty: Boolean get() = songs.isEmpty() && albums.isEmpty() && artists.isEmpty() && playlists.isEmpty()
}

@OptIn(FlowPreview::class)
class OwnloftViewModel(private val c: AppContainer) : ViewModel() {

    val library: StateFlow<Library> = c.libraryRepository.library
    val libraryLoaded: StateFlow<Boolean> = c.libraryRepository.loaded

    val playlists: StateFlow<List<PlaylistSummary>> =
        c.playlistRepository.summaries.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val favoriteIds: StateFlow<Set<Long>> =
        c.statsRepository.favoriteIds.map { it.toSet() }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    val favorites: StateFlow<List<Song>> =
        combine(c.statsRepository.favoriteIds, library) { ids, lib -> lib.songs(ids) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val recent: StateFlow<List<Song>> =
        combine(c.statsRepository.recent(50), library) { ids, lib -> lib.songs(ids) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val mostPlayed: StateFlow<List<Pair<Song, Int>>> =
        combine(c.statsRepository.mostPlayed(50), library) { counts, lib ->
            counts.mapNotNull { pc -> lib.song(pc.songId)?.let { it to pc.plays } }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Ate quatro faixas (de albuns diferentes) por playlist, para a capa em mosaico. */
    val playlistCovers: StateFlow<Map<Long, List<Song>>> =
        combine(c.playlistRepository.allEntries, library) { entries, lib -> PlaylistCovers.build(entries, lib) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    val listeningStats: StateFlow<ListeningStats> =
        combine(c.statsRepository.allPlayCounts(), library) { counts, lib -> ListeningStats.build(counts, lib) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ListeningStats())

    // ------------------------------------------------------------------ pesquisa

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    val searchResults: StateFlow<SearchResults> =
        combine(_query.debounce(150), library, playlists) { q, lib, pls -> search(q, lib, pls) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SearchResults())

    fun setQuery(q: String) {
        _query.value = q
    }

    // ------------------------------------------------------------------ biblioteca

    fun refreshLibrary() = c.libraryRepository.refresh()

    // ------------------------------------------------------------------ importar musicas

    private val _importing = MutableStateFlow(false)
    /** Verdadeiro enquanto ficheiros ou pastas estao a ser lidos. */
    val importing: StateFlow<Boolean> = _importing.asStateFlow()

    private val _importResults = MutableSharedFlow<ImportResult>(extraBufferCapacity = 4)
    val importResults: SharedFlow<ImportResult> = _importResults

    /** Adiciona ficheiros de audio escolhidos no seletor de ficheiros do sistema. */
    fun importFiles(uris: List<Uri>) {
        if (uris.isEmpty()) return
        runImport { c.importedTracks.importFiles(uris) }
    }

    /** Procura musicas numa pasta escolhida (incluindo subpastas). */
    fun importFolder(uri: Uri) {
        runImport { c.importedTracks.importFolder(uri) }
    }

    /** Remove da biblioteca uma musica adicionada manualmente (o ficheiro nao e apagado). */
    fun removeImported(song: Song) {
        viewModelScope.launch { c.importedTracks.remove(song) }
    }

    // ------------------------------------------------------------------ apagar do telemovel

    private val _deleteEvents = MutableSharedFlow<DeleteEvent>(extraBufferCapacity = 8)
    val deleteEvents: SharedFlow<DeleteEvent> = _deleteEvents

    private var deleteRunning = false
    private val deletedSoFar = ArrayList<Song>()
    private var failedSoFar = 0
    private var remainingToDelete: List<Song> = emptyList()
    private var systemDeletesAll = false
    private var laterToDelete: List<Song> = emptyList()

    /** Apaga os ficheiros do telemovel. So deve ser chamado depois de o utilizador confirmar. */
    fun deleteFromDevice(songs: List<Song>) {
        if (songs.isEmpty() || deleteRunning) return
        deleteRunning = true
        deletedSoFar.clear()
        failedSoFar = 0
        viewModelScope.launch { handleDeleteStep(c.deviceDeleter.step(songs)) }
    }

    /** Resposta ao pedido de confirmacao do sistema. */
    fun onDeleteUserActionResult(accepted: Boolean) {
        if (!deleteRunning) return
        val remaining = remainingToDelete
        val later = laterToDelete
        remainingToDelete = emptyList()
        laterToDelete = emptyList()
        viewModelScope.launch {
            when {
                !accepted -> finishDelete(cancelled = true)
                systemDeletesAll -> {
                    deletedSoFar += remaining
                    if (later.isEmpty()) finishDelete(cancelled = false) else handleDeleteStep(c.deviceDeleter.step(later))
                }
                else -> handleDeleteStep(c.deviceDeleter.step(remaining))
            }
        }
    }

    /** Resposta ao pedido de permissao de escrita (Android 8 e 9). */
    fun onWritePermissionResult(granted: Boolean) {
        if (!deleteRunning) return
        val remaining = remainingToDelete
        remainingToDelete = emptyList()
        viewModelScope.launch {
            if (granted) {
                handleDeleteStep(c.deviceDeleter.step(remaining))
            } else {
                failedSoFar += remaining.size
                finishDelete(cancelled = false)
            }
        }
    }

    private suspend fun handleDeleteStep(step: app.ownloft.data.library.DeviceDeleter.Step) {
        deletedSoFar += step.deleted
        failedSoFar += step.failed
        when {
            step.action != null -> {
                remainingToDelete = step.remaining
                laterToDelete = step.later
                systemDeletesAll = step.systemDeletesAll
                _deleteEvents.emit(DeleteEvent.UserAction(step.action))
            }

            step.needsWritePermission -> {
                remainingToDelete = step.remaining
                _deleteEvents.emit(DeleteEvent.NeedsWritePermission)
            }

            else -> finishDelete(cancelled = false)
        }
    }

    private suspend fun finishDelete(cancelled: Boolean) {
        val ids = deletedSoFar.map { it.id }
        val deleted = ids.size
        val failed = failedSoFar
        // Limpa tudo o que ainda apontava para as musicas apagadas.
        c.playlistRepository.forgetSongs(ids)
        c.statsRepository.forgetSongs(ids)
        if (ids.isNotEmpty()) {
            c.playerConnection.removeSongsFromQueue(ids.map { it.toString() }.toSet())
            c.libraryRepository.refresh()
        }
        deleteRunning = false
        deletedSoFar.clear()
        failedSoFar = 0
        remainingToDelete = emptyList()
        laterToDelete = emptyList()
        _deleteEvents.emit(DeleteEvent.Finished(deleted, failed, cancelled))
    }

    private fun runImport(block: suspend () -> ImportResult) {
        if (_importing.value) return
        viewModelScope.launch {
            _importing.value = true
            try {
                _importResults.tryEmit(block())
            } finally {
                _importing.value = false
            }
        }
    }

    fun toggleFavorite(songId: Long) {
        viewModelScope.launch { c.statsRepository.toggleFavorite(songId) }
    }

    // ------------------------------------------------------------------ playlists

    fun playlistDetail(id: Long): Flow<PlaylistDetail?> =
        combine(c.playlistRepository.playlist(id), c.playlistRepository.entries(id), library) { p, entries, lib ->
            if (p == null) return@combine null
            val tracks = entries.mapNotNull { e -> lib.song(e.songId)?.let { PlaylistTrack(e, it) } }
            val addedAt = entries.associate { it.songId to it.addedAt }
            val sortedSongs = PlaylistOrdering.sort(tracks.map { it.song }, p.sortOrder, addedAt)
            val bySong = tracks.associateBy { it.song.id }
            PlaylistDetail(p, sortedSongs.mapNotNull { bySong[it.id] })
        }

    fun createPlaylist(name: String, description: String = "", songIds: List<Long> = emptyList(), onCreated: (Long) -> Unit = {}) {
        if (name.isBlank()) return
        viewModelScope.launch { onCreated(c.playlistRepository.create(name, description, songIds)) }
    }

    fun renamePlaylist(id: Long, name: String, description: String) {
        if (name.isBlank()) return
        viewModelScope.launch { c.playlistRepository.rename(id, name, description) }
    }

    fun deletePlaylist(id: Long) {
        viewModelScope.launch { c.playlistRepository.delete(id) }
    }

    fun addToPlaylist(id: Long, songIds: List<Long>) {
        viewModelScope.launch { c.playlistRepository.addSongs(id, songIds) }
    }

    fun removeFromPlaylist(id: Long, songId: Long) {
        viewModelScope.launch { c.playlistRepository.removeSong(id, songId) }
    }

    /** Grava uma nova ordem manual (lista de entradas pela ordem pretendida). */
    fun reorderPlaylist(id: Long, ordered: List<PlaylistTrack>) {
        viewModelScope.launch { c.playlistRepository.reorder(id, ordered.map { it.entry.entryId }) }
    }

    fun updatePlaylist(playlist: PlaylistEntity) {
        viewModelScope.launch { c.playlistRepository.update(playlist) }
    }

    fun setPlaylistCover(id: Long, uri: Uri) {
        viewModelScope.launch { c.playlistRepository.setCover(id, uri) }
    }

    fun removePlaylistCover(id: Long) {
        viewModelScope.launch { c.playlistRepository.removeCover(id) }
    }

    /**
     * Reproduz uma playlist com as definicoes guardadas: ordenacao, musica inicial,
     * aleatorio e repeticao. [fromSongId] forca o inicio numa faixa especifica.
     */
    fun playPlaylist(detail: PlaylistDetail, fromSongId: Long? = null, forceShuffle: Boolean? = null) {
        val songs = detail.tracks.map { it.song }
        if (songs.isEmpty()) return
        val p = detail.playlist
        val shuffle = forceShuffle ?: p.shuffle
        val start = when {
            fromSongId != null -> PlaylistOrdering.startIndex(songs, fromSongId)
            p.startSongId != null -> PlaylistOrdering.startIndex(songs, p.startSongId)
            shuffle -> songs.indices.random()
            else -> 0
        }
        c.playerConnection.playSongs(songs, start, playlistId = p.id, shuffle = shuffle, repeatMode = p.repeatMode)
    }

    companion object {
        fun search(query: String, lib: Library, playlists: List<PlaylistSummary>): SearchResults {
            val q = query.trim()
            if (q.isEmpty()) return SearchResults(query = q)
            return SearchResults(
                query = q,
                songs = lib.songs.filter { TextNormalizer.matches(q, it.title, it.artist, it.album) }.take(200),
                albums = lib.albums.filter { TextNormalizer.matches(q, it.title, it.artist) }.take(50),
                artists = lib.artists.filter { TextNormalizer.matches(q, it.name) }.take(50),
                playlists = playlists.filter { TextNormalizer.matches(q, it.name, it.description) },
            )
        }
    }
}
