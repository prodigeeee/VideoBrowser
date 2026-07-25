package com.example.videobrowser.ui.player

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.extractor.DefaultExtractorsFactory
import androidx.media3.extractor.mp4.Mp4Extractor
import com.example.videobrowser.data.BrowserRepository
import com.example.videobrowser.data.MediaFile
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.io.File

enum class LoopMode { OFF, ONE, ALL }
enum class AspectRatioMode(val label: String) {
    FIT("Ajuster"),
    FILL("Remplir"),
    ZOOM("Zoom 1.5×"),
    RATIO_16_9("16:9"),
    RATIO_4_3("4:3"),
    RATIO_1_1("1:1"),
}

data class PlayerUiState(
    val title: String = "",
    val isPlaying: Boolean = false,
    val duration: Long = 0L,
    val position: Long = 0L,
    val loopMode: LoopMode = LoopMode.ONE,
    val aspectRatio: AspectRatioMode = AspectRatioMode.FIT,
    val showControls: Boolean = true,
    val currentIndex: Int = 0,
    val totalFiles: Int = 1,
    val playlist: List<MediaFile> = emptyList(),
    val isBuffering: Boolean = false,
    val hasError: Boolean = false,
    val errorMessage: String? = null,
)

class VideoPlayerViewModel(context: Context) : ViewModel() {

    private val repo = BrowserRepository(context.applicationContext)

    private val renderersFactory = androidx.media3.exoplayer.DefaultRenderersFactory(context)
        .setEnableDecoderFallback(true)

    private val loadControl = androidx.media3.exoplayer.DefaultLoadControl.Builder()
        .setBufferDurationsMs(
            2500,  // minBufferMs
            30000, // maxBufferMs
            1000,  // bufferForPlaybackMs
            2000   // bufferForPlaybackAfterRebufferMs
        )
        .setPrioritizeTimeOverSizeThresholds(true)
        .build()

    // ExtractorsFactory robuste : tolère les MP4 avec edit-lists corrompues
    // et les MKV avec des index de keyframes incomplets en fin de fichier
    private val extractorsFactory = DefaultExtractorsFactory()
        .setMp4ExtractorFlags(
            Mp4Extractor.FLAG_WORKAROUND_IGNORE_EDIT_LISTS
        )

    val player: ExoPlayer = ExoPlayer.Builder(context, renderersFactory)
        .setLoadControl(loadControl)
        .setMediaSourceFactory(DefaultMediaSourceFactory(context, extractorsFactory))
        .setHandleAudioBecomingNoisy(true)
        .build()

    /** Emis à chaque fois que les tags du fichier courant sont modifiés depuis le player.
     *  Transporte le fichier modifié et ses nouveaux tags pour permettre une mise à jour
     *  in-place dans BrowserViewModel (sans rechargement du dossier = scroll préservé). */
    private val _tagsChanged = MutableSharedFlow<Pair<java.io.File, List<String>>>(extraBufferCapacity = 1)
    val tagsChanged: SharedFlow<Pair<java.io.File, List<String>>> = _tagsChanged.asSharedFlow()

    private val _state = MutableStateFlow(PlayerUiState())
    val state: StateFlow<PlayerUiState> = _state.asStateFlow()

    private var lastSeekTimestamp = 0L

    init {
        player.setSeekParameters(androidx.media3.exoplayer.SeekParameters.DEFAULT)

        // Single listener — avoids race condition from duplicate onIsPlayingChanged calls
        player.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                _state.update { it.copy(isPlaying = isPlaying) }
                showControls() // restart auto-hide on every play/pause
            }
            override fun onPlaybackStateChanged(playbackState: Int) {
                _state.update { it.copy(isBuffering = playbackState == Player.STATE_BUFFERING) }
                if (playbackState == Player.STATE_ENDED) {
                    handlePlaybackEnded()
                }
            }
            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                val idx = player.currentMediaItemIndex
                _state.update { it.copy(
                    currentIndex = idx,
                    title = it.playlist.getOrNull(idx)?.name ?: "",
                    hasError = false,
                    errorMessage = null,
                )}
            }
            override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                _state.update { it.copy(
                    isBuffering = false,
                    hasError = true,
                    errorMessage = "Codec ou format vidéo non lisible : ${error.localizedMessage ?: "Fichier corrompu"}"
                )}
            }
        })

        // Position polling — delay() is non-blocking, safe on Main
        viewModelScope.launch {
            while (true) {
                delay(250)
                if (player.playbackState != Player.STATE_IDLE) {
                    val pos = player.currentPosition.coerceAtLeast(0L)
                    val dur = player.duration.coerceAtLeast(0L)
                    _state.update { it.copy(
                        position = pos,
                        duration = dur,
                    )}
                }
            }
        }

        // Watchdog anti-freeze & déblocage de buffer local en fin de vidéo
        viewModelScope.launch {
            var lastPos = -1L
            var stuckCount = 0
            var bufferStuckCount = 0
            while (true) {
                delay(1000)
                val timeSinceSeek = System.currentTimeMillis() - lastSeekTimestamp
                val playbackState = player.playbackState
                val dur = player.duration.coerceAtLeast(0L)
                val currentPos = player.currentPosition.coerceAtLeast(0L)
                // On considère qu'on est "près de la fin" à partir de 95% de la durée
                val nearEnd = dur > 0L && currentPos >= (dur * 0.95).toLong()

                // 1) Buffering bloqué — détection après 3s sans sortir du buffering
                if (playbackState == Player.STATE_BUFFERING && timeSinceSeek > 500L) {
                    bufferStuckCount++
                    if (bufferStuckCount >= 3) { // Bloqué > 3s en buffering
                        bufferStuckCount = 0
                        if (nearEnd) {
                            // On est à la fin : traiter comme fin de lecture
                            handlePlaybackEnded()
                        } else {
                            // Au milieu : reculer de 1.5s et reprendre
                            player.seekTo((currentPos - 1500L).coerceAtLeast(0L))
                            player.prepare()
                            player.play()
                        }
                    }
                } else {
                    bufferStuckCount = 0
                }

                // 2) Watchdog position bloquée (lecture active mais position figée)
                if (timeSinceSeek >= 2000L && player.isPlaying && playbackState == Player.STATE_READY) {
                    if (currentPos == lastPos && currentPos > 0) {
                        stuckCount++
                        if (stuckCount >= 3) { // Bloqué ~3s sans avancer
                            stuckCount = 0
                            if (nearEnd) {
                                handlePlaybackEnded()
                            } else {
                                player.seekTo(currentPos + 500L)
                            }
                        }
                    } else {
                        stuckCount = 0
                    }
                    lastPos = currentPos
                } else {
                    lastPos = -1L
                    stuckCount = 0
                }
            }
        }
    }

    private fun handlePlaybackEnded() {
        when (_state.value.loopMode) {
            LoopMode.ONE -> {
                player.seekTo(0L)
                player.playWhenReady = true
                player.prepare()
                player.play()
            }
            LoopMode.ALL -> playNext()
            LoopMode.OFF -> {
                player.pause()
                _state.update { it.copy(isPlaying = false, position = player.duration.coerceAtLeast(0L)) }
            }
        }
    }

    private var autoHideJob: kotlinx.coroutines.Job? = null

    /** Load a playlist starting at [startIndex] */
    fun loadPlaylist(files: List<MediaFile>, startIndex: Int = 0) {
        val safeIndex = startIndex.coerceIn(0, (files.size - 1).coerceAtLeast(0))
        val currentMedia = files.getOrNull(safeIndex) ?: return

        lastSeekTimestamp = System.currentTimeMillis()
        player.stop()
        player.clearMediaItems()
        player.setSeekParameters(androidx.media3.exoplayer.SeekParameters.DEFAULT)

        val mediaItem = MediaItem.fromUri(android.net.Uri.fromFile(currentMedia.file))
        player.setMediaItem(mediaItem)
        player.prepare()
        player.playWhenReady = true
        player.repeatMode = if (_state.value.loopMode == LoopMode.ONE) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF

        _state.update { it.copy(
            playlist     = files,
            totalFiles   = files.size,
            currentIndex = safeIndex,
            title        = currentMedia.name,
            position     = 0L,
            hasError     = false,
            errorMessage = null,
        )}
        showControls()
    }

    fun togglePlayPause() {
        if (player.playbackState == Player.STATE_ENDED) {
            handlePlaybackEnded()
        } else if (player.isPlaying) {
            player.pause()
        } else {
            player.play()
        }
    }

    fun seekTo(posMs: Long) {
        lastSeekTimestamp = System.currentTimeMillis()
        val dur = player.duration.coerceAtLeast(0L)
        // Guard against seeking past last video keyframe: clamp max position to (dur - 2500ms) for videos > 3s
        val maxAllowed = if (dur > 3000L) dur - 2500L else if (dur > 1500L) dur - 1000L else dur
        val safePos = posMs.coerceIn(0L, maxAllowed)

        player.setSeekParameters(androidx.media3.exoplayer.SeekParameters.DEFAULT)
        if (player.playbackState == Player.STATE_ENDED) {
            player.seekTo(safePos)
            player.prepare()
            player.playWhenReady = true
            player.play()
        } else {
            player.seekTo(safePos)
        }
        _state.update { it.copy(position = safePos) }
        showControls()
    }

    fun skipForward(ms: Long = 10_000L) {
        val dur = player.duration.coerceAtLeast(0L)
        val maxAllowed = if (dur > 2000L) dur - 1200L else (dur - 300L).coerceAtLeast(0L)
        val target = if (dur > 0) (player.currentPosition + ms).coerceAtMost(maxAllowed) else player.currentPosition + ms
        seekTo(target)
    }

    fun skipBackward(ms: Long = 10_000L) {
        val target = (player.currentPosition - ms).coerceAtLeast(0L)
        seekTo(target)
    }

    fun playNext() {
        val st = _state.value
        if (st.playlist.isEmpty()) return
        val nextIdx = if (st.currentIndex + 1 < st.playlist.size) st.currentIndex + 1 else 0
        val nextMedia = st.playlist[nextIdx]

        lastSeekTimestamp = System.currentTimeMillis()
        player.stop()
        player.clearMediaItems()
        player.setSeekParameters(androidx.media3.exoplayer.SeekParameters.DEFAULT)
        player.setMediaItem(MediaItem.fromUri(android.net.Uri.fromFile(nextMedia.file)))
        player.prepare()
        player.playWhenReady = true

        _state.update { it.copy(
            currentIndex = nextIdx,
            title        = nextMedia.name,
            position     = 0L,
            hasError     = false,
            errorMessage = null,
        )}
        showControls()
    }

    fun playPrevious() {
        val st = _state.value
        if (st.playlist.isEmpty()) return
        val prevIdx = if (st.currentIndex - 1 >= 0) st.currentIndex - 1 else st.playlist.size - 1
        val prevMedia = st.playlist[prevIdx]

        lastSeekTimestamp = System.currentTimeMillis()
        player.stop()
        player.clearMediaItems()
        player.setSeekParameters(androidx.media3.exoplayer.SeekParameters.DEFAULT)
        player.setMediaItem(MediaItem.fromUri(android.net.Uri.fromFile(prevMedia.file)))
        player.prepare()
        player.playWhenReady = true

        _state.update { it.copy(
            currentIndex = prevIdx,
            title        = prevMedia.name,
            position     = 0L,
            hasError     = false,
            errorMessage = null,
        )}
        showControls()
    }

    fun cycleLoopMode() {
        // ONE (default) → ALL → OFF → ONE
        val next = when (_state.value.loopMode) {
            LoopMode.ONE -> LoopMode.ALL
            LoopMode.ALL -> LoopMode.OFF
            LoopMode.OFF -> LoopMode.ONE
        }
        player.repeatMode = when (next) {
            LoopMode.ONE -> Player.REPEAT_MODE_ONE
            LoopMode.ALL -> Player.REPEAT_MODE_ALL
            LoopMode.OFF -> Player.REPEAT_MODE_OFF
        }
        _state.update { it.copy(loopMode = next) }
    }

    fun setAspectRatio(mode: AspectRatioMode) {
        _state.update { it.copy(aspectRatio = mode) }
    }

    fun showControls() {
        _state.update { it.copy(showControls = true) }
        autoHideJob?.cancel()
        autoHideJob = viewModelScope.launch {
            delay(3500)
            _state.update { it.copy(showControls = false) }
        }
    }

    fun updateCurrentFileTags(tags: List<String>) {
        val st = _state.value
        val currentMedia = st.playlist.getOrNull(st.currentIndex) ?: return
        val updatedMedia = currentMedia.copy(tags = tags)
        val updatedPlaylist = st.playlist.toMutableList()
        if (st.currentIndex in updatedPlaylist.indices) {
            updatedPlaylist[st.currentIndex] = updatedMedia
            _state.update { it.copy(playlist = updatedPlaylist) }
        }
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            repo.updateFileTags(currentMedia.file, tags)
            // Transmet le fichier + les nouveaux tags pour une mise à jour
            // in-place dans le browser (scroll préservé, pas de rechargement)
            _tagsChanged.tryEmit(Pair(currentMedia.file, tags))
        }
    }

    override fun onCleared() {
        player.release()
        super.onCleared()
    }

    class Factory(private val context: Context) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            VideoPlayerViewModel(context.applicationContext) as T
    }
}
