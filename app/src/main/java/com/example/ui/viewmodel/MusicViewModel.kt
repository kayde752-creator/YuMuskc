package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.database.MusicDatabase
import com.example.data.model.PlayedHistory
import com.example.data.model.Song
import com.example.data.network.YouTubeSearchEngine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MusicViewModel(application: Application) : AndroidViewModel(application) {
    private val database = MusicDatabase.getDatabase(application)
    private val musicDao = database.musicDao()

    // UI States
    private val _searchQuery = MutableStateFlow("")
    val searchQuery = _searchQuery.asStateFlow()

    private val _searchResults = MutableStateFlow<List<Song>>(emptyList())
    val searchResults = _searchResults.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading = _isLoading.asStateFlow()

    private val _currentPlayingSong = MutableStateFlow<Song?>(null)
    val currentPlayingSong = _currentPlayingSong.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying = _isPlaying.asStateFlow()

    private val _currentTime = MutableStateFlow(0f)
    val currentTime = _currentTime.asStateFlow()

    private val _duration = MutableStateFlow(1f) // avoid division by zero
    val duration = _duration.asStateFlow()

    private val _showVideoMode = MutableStateFlow(false)
    val showVideoMode = _showVideoMode.asStateFlow()

    // Playback Queue
    private val _queue = MutableStateFlow<List<Song>>(emptyList())
    val queue = _queue.asStateFlow()

    // Room Database Flows
    val favoriteSongs: StateFlow<List<Song>> = musicDao.getAllFavorites()
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val playHistory: StateFlow<List<PlayedHistory>> = musicDao.getPlayedHistory()
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    init {
        // Initial load with preseeded tracks
        _searchResults.value = YouTubeSearchEngine.PRESEEDED_SONGS
        _queue.value = YouTubeSearchEngine.PRESEEDED_SONGS
    }

    fun onSearchQueryChanged(query: String) {
        _searchQuery.value = query
    }

    fun performSearch() {
        val query = _searchQuery.value
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val results = YouTubeSearchEngine.search(query)
                _searchResults.value = results
                _queue.value = results
            } catch (e: Exception) {
                _searchResults.value = emptyList()
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun selectSong(song: Song) {
        _currentPlayingSong.value = song
        _isPlaying.value = true
        _currentTime.value = 0f
        
        // Add to history
        viewModelScope.launch {
            musicDao.addHistory(
                PlayedHistory(
                    id = song.id,
                    title = song.title,
                    channel = song.channel,
                    thumbnailUrl = song.thumbnailUrl,
                    duration = song.duration,
                    playedAt = System.currentTimeMillis()
                )
            )
        }
    }

    fun togglePlayPause() {
        _isPlaying.value = !_isPlaying.value
    }

    fun setPlayingState(playing: Boolean) {
        _isPlaying.value = playing
    }

    fun updateProgress(current: Float, total: Float) {
        _currentTime.value = current
        if (total > 0f) {
            _duration.value = total
        }
    }

    fun toggleVideoMode() {
        _showVideoMode.value = !_showVideoMode.value
    }

    fun toggleFavorite(song: Song) {
        viewModelScope.launch {
            val isFav = musicDao.isFavorite(song.id)
            if (isFav) {
                musicDao.removeFavorite(song)
            } else {
                musicDao.addFavorite(song)
            }
        }
    }

    fun isSongFavorite(songId: String, callback: (Boolean) -> Unit) {
        viewModelScope.launch {
            callback(musicDao.isFavorite(songId))
        }
    }

    fun playNext() {
        val currentQueue = _queue.value
        val current = _currentPlayingSong.value ?: return
        val currentIndex = currentQueue.indexOfFirst { it.id == current.id }
        if (currentIndex != -1 && currentIndex < currentQueue.size - 1) {
            selectSong(currentQueue[currentIndex + 1])
        } else if (currentQueue.isNotEmpty()) {
            selectSong(currentQueue[0]) // wrap around
        }
    }

    fun playPrevious() {
        val currentQueue = _queue.value
        val current = _currentPlayingSong.value ?: return
        val currentIndex = currentQueue.indexOfFirst { it.id == current.id }
        if (currentIndex != -1 && currentIndex > 0) {
            selectSong(currentQueue[currentIndex - 1])
        } else if (currentQueue.isNotEmpty()) {
            selectSong(currentQueue.last()) // wrap back
        }
    }
    
    fun removeFavorite(song: Song) {
        viewModelScope.launch {
            musicDao.removeFavorite(song)
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            musicDao.clearHistory()
        }
    }
}
