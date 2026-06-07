package com.example

import android.annotation.SuppressLint
import android.os.Bundle
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.MusicVideo
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.data.model.Song
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.MusicViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                MainScreen()
            }
        }
    }
}

// Custom Deep Cosmic Neon Color Scheme
val DarkBackground = Color(0xFF03010A)
val SurfaceContainer = Color(0xFF0D0C1A)
val GlowPurple = Color(0xFF8A2BE2)
val NeonCyan = Color(0xFF00FFFF)
val HotPink = Color(0xFFFF1493)
val MutedSlate = Color(0xFF757488)

@SuppressLint("RestrictedApi")
@Composable
fun MainScreen(viewModel: MusicViewModel = viewModel()) {
    val searchQuery by viewModel.searchQuery.collectAsState()
    val searchResults by viewModel.searchResults.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val currentSong by viewModel.currentPlayingSong.collectAsState()
    val isPlaying by viewModel.isPlaying.collectAsState()
    val currentTime by viewModel.currentTime.collectAsState()
    val duration by viewModel.duration.collectAsState()
    val showVideoMode by viewModel.showVideoMode.collectAsState()
    
    val favoriteList by viewModel.favoriteSongs.collectAsState()
    val playHistory by viewModel.playHistory.collectAsState()
    
    val keyboardController = LocalSoftwareKeyboardController.current
    var selectedTab by remember { mutableStateOf(0) } // 0 = Search Results, 1 = Favorites, 2 = History
    var isExpandedPlayer by remember { mutableStateOf(false) }
    
    // Store active webView reference securely to issue evaluateJavascript queries
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBackground),
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(DarkBackground)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(bottom = if (currentSong != null) 90.dp else 0.dp)
        ) {
            // Main Content: Scrollable Area
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp)
            ) {
                // Header Banner
                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "YuMusic Live",
                            style = MaterialTheme.typography.headlineLarge.copy(
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                letterSpacing = 1.sp
                            )
                        )
                        Text(
                            text = "Aesthetic YouTube Music Player",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                color = NeonCyan,
                                fontWeight = FontWeight.Medium
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Modern Glow Search Text Field
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { viewModel.onSearchQueryChanged(it) },
                    placeholder = { Text("Search songs or artists on YouTube...", color = MutedSlate) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("search_input")
                        .shadow(12.dp, RoundedCornerShape(16.dp), ambientColor = GlowPurple, spotColor = GlowPurple),
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedContainerColor = SurfaceContainer,
                        unfocusedContainerColor = SurfaceContainer,
                        focusedBorderColor = NeonCyan,
                        unfocusedBorderColor = GlowPurple.copy(alpha = 0.5f)
                    ),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = {
                        viewModel.performSearch()
                        keyboardController?.hide()
                        selectedTab = 0 // Auto-switch to search tab
                    }),
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Search",
                            tint = NeonCyan
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { viewModel.onSearchQueryChanged("") }) {
                                Icon(
                                    imageVector = Icons.Default.Clear,
                                    contentDescription = "Clear",
                                    tint = MutedSlate
                                )
                            }
                        }
                    }
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Search Trigger Button
                Button(
                    onClick = {
                        viewModel.performSearch()
                        keyboardController?.hide()
                        selectedTab = 0
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("search_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = GlowPurple
                    )
                ) {
                    Text(
                        text = "LIVE SEARCH DETECT",
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        letterSpacing = 1.sp
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Multi-Tab navigation for Database / Search Results
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(SurfaceContainer, RoundedCornerShape(12.dp))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    listOf("Results", "Favorites", "History").forEachIndexed { index, text ->
                        val isSelected = selectedTab == index
                        val countLabel = when (index) {
                            1 -> " (${favoriteList.size})"
                            2 -> " (${playHistory.size})"
                            else -> ""
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isSelected) GlowPurple else Color.Transparent)
                                .clickable { selectedTab = index }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "$text$countLabel",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isSelected) Color.White else MutedSlate
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Segment Body lists based on SelectedTab
                Box(modifier = Modifier.weight(1f)) {
                    if (isLoading) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = NeonCyan)
                        }
                    } else {
                        when (selectedTab) {
                            0 -> { // Search Results
                                if (searchResults.isEmpty()) {
                                    EmptyStateView(
                                        title = "No results found",
                                        subtitle = "Try searching for another favorite artist or sound!"
                                    )
                                } else {
                                    SongList(
                                        songs = searchResults,
                                        onSongClick = { viewModel.selectSong(it) },
                                        onFavoriteToggle = { viewModel.toggleFavorite(it) },
                                        favorites = favoriteList
                                    )
                                }
                            }
                            1 -> { // Favorites Room List
                                if (favoriteList.isEmpty()) {
                                    EmptyStateView(
                                        title = "Your Favorites Library of Tunes is Empty",
                                        subtitle = "Tap the heart icon on any search result to catalog your favorites here!"
                                    )
                                } else {
                                    SongList(
                                        songs = favoriteList,
                                        onSongClick = { viewModel.selectSong(it) },
                                        onFavoriteToggle = { viewModel.toggleFavorite(it) },
                                        favorites = favoriteList
                                    )
                                }
                            }
                            2 -> { // Played History
                                if (playHistory.isEmpty()) {
                                    EmptyStateView(
                                        title = "No recent plays",
                                        subtitle = "Songs you stream will show up here as history tracker!"
                                    )
                                } else {
                                    Column(modifier = Modifier.fillMaxSize()) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.End
                                        ) {
                                            Text(
                                                text = "Clear History",
                                                color = HotPink,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier
                                                    .clickable { viewModel.clearHistory() }
                                                    .padding(8.dp)
                                            )
                                        }
                                        val mappedHistory = playHistory.map {
                                            Song(
                                                id = it.id,
                                                title = it.title,
                                                channel = it.channel,
                                                thumbnailUrl = it.thumbnailUrl,
                                                duration = it.duration
                                            )
                                        }
                                        SongList(
                                            songs = mappedHistory,
                                            onSongClick = { viewModel.selectSong(it) },
                                            onFavoriteToggle = { viewModel.toggleFavorite(it) },
                                            favorites = favoriteList
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // DUAL-BEHAVIOR FLOATING AUDIO CONTROLLER DOCK
            currentSong?.let { song ->
                // Small playback WebView instance (1dp width/height or floating, doesn't block UI)
                Box(
                    modifier = Modifier
                        .size(1.dp)
                        .background(Color.Black)
                ) {
                    YouTubePlayerWebView(
                        videoId = song.id,
                        isPlaying = isPlaying,
                        onPlaybackStateChanged = { playing -> viewModel.setPlayingState(playing) },
                        onProgressUpdate = { current, total -> viewModel.updateProgress(current, total) },
                        onWebViewCreated = { webViewRef = it }
                    )
                }

                // Small Player Bar docked at the bottom of the screen
                AnimatedVisibility(
                    visible = !isExpandedPlayer,
                    enter = fadeIn() + slideInVertically(initialOffsetY = { it }),
                    exit = fadeOut() + slideOutVertically(targetOffsetY = { it }),
                    modifier = Modifier.align(Alignment.BottomCenter)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(84.dp)
                            .background(
                                Brush.verticalGradient(
                                    listOf(SurfaceContainer, DarkBackground)
                                )
                            )
                            .border(1.dp, GlowPurple.copy(alpha = 0.5f), RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                            .clickable { isExpandedPlayer = true }
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Tiny spinning artwork disc or small square
                        val infiniteTransition = rememberInfiniteTransition(label = "mini record")
                        val rotation by infiniteTransition.animateFloat(
                            initialValue = 0f,
                            targetValue = 360f,
                            animationSpec = infiniteRepeatable(
                                animation = tween(12000, easing = LinearEasing),
                                repeatMode = RepeatMode.Restart
                            ),
                            label = "mini record spin"
                        )
                        val discAngle = if (isPlaying) rotation else 0f

                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(CircleShape)
                                .border(1.dp, NeonCyan, CircleShape)
                                .rotate(discAngle)
                        ) {
                            AsyncImage(
                                model = song.thumbnailUrl,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .background(DarkBackground, CircleShape)
                                    .border(1.dp, NeonCyan, CircleShape)
                                    .align(Alignment.Center)
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = song.title,
                                color = Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = song.channel,
                                color = NeonCyan,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        // Play/Pause and Skip
                        IconButton(onClick = { viewModel.togglePlayPause() }) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = "Play or Pause Action",
                                tint = Color.White,
                                modifier = Modifier.size(28.dp)
                            )
                        }

                        IconButton(onClick = { viewModel.playNext() }) {
                            Icon(
                                imageVector = Icons.Default.QueueMusic,
                                contentDescription = "Play Next Track Action",
                                tint = NeonCyan,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }

                // EXPANDED MUSIC PLAYER PANEL SCREEN OVERLAY
                AnimatedVisibility(
                    visible = isExpandedPlayer,
                    enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                    exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(DarkBackground)
                            .windowInsetsPadding(WindowInsets.statusBars)
                            .windowInsetsPadding(WindowInsets.navigationBars)
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        // Top Header Panel
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = { isExpandedPlayer = false },
                                colors = IconButtonDefaults.iconButtonColors(containerColor = SurfaceContainer)
                            ) {
                                Text("▼", color = NeonCyan, fontWeight = FontWeight.Bold)
                            }

                            Text(
                                text = "NOW STREAMING",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = MutedSlate,
                                letterSpacing = 2.sp
                            )

                            // Video Mode Toggle
                            IconButton(
                                onClick = { viewModel.toggleVideoMode() },
                                colors = IconButtonDefaults.iconButtonColors(
                                    containerColor = if (showVideoMode) GlowPurple else SurfaceContainer
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Default.MusicVideo,
                                    contentDescription = "Toggle Video View Mode",
                                    tint = if (showVideoMode) Color.White else NeonCyan
                                )
                            }
                        }

                        // Dynamic Central Panel (Either Glowing Spinning Vinyl or Live Video Display)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(320.dp)
                                .padding(vertical = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (showVideoMode) {
                                // Full Frame Rendered Web Video Player
                                Card(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .shadow(elevation = 32.dp, shape = RoundedCornerShape(24.dp), ambientColor = GlowPurple, spotColor = GlowPurple),
                                    shape = RoundedCornerShape(24.dp),
                                    colors = CardDefaults.cardColors(containerColor = Color.Black)
                                ) {
                                    Box(modifier = Modifier.fillMaxSize()) {
                                        YouTubePlayerWebView(
                                            videoId = song.id,
                                            isPlaying = isPlaying,
                                            onPlaybackStateChanged = { playing -> viewModel.setPlayingState(playing) },
                                            onProgressUpdate = { current, total -> viewModel.updateProgress(current, total) },
                                            onWebViewCreated = { webViewRef = it },
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                }
                            } else {
                                // Large retro glowing vinyl turntable spinning disc
                                val infiniteTransition = rememberInfiniteTransition(label = "Vinyl rotation")
                                val rotationAngle by infiniteTransition.animateFloat(
                                    initialValue = 0f,
                                    targetValue = 360f,
                                    animationSpec = infiniteRepeatable(
                                        animation = tween(durationMillis = 14000, easing = LinearEasing),
                                        repeatMode = RepeatMode.Restart
                                    ),
                                    label = "Vinyl rotation angles"
                                )
                                val currentRotation = if (isPlaying) rotationAngle else 0f

                                Box(
                                    modifier = Modifier
                                        .size(260.dp)
                                        .shadow(elevation = 36.dp, shape = CircleShape, ambientColor = GlowPurple, spotColor = GlowPurple)
                                        .border(4.dp, GlowPurple, CircleShape)
                                        .background(Color(0xFF07050E), CircleShape)
                                        .rotate(currentRotation),
                                    contentAlignment = Alignment.Center
                                ) {
                                    // Vinyl tracks grooves
                                    Box(
                                        modifier = Modifier
                                            .size(230.dp)
                                            .border(1.dp, Color.White.copy(alpha = 0.08f), CircleShape)
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(190.dp)
                                            .border(1.dp, Color.White.copy(alpha = 0.08f), CircleShape)
                                    )

                                    // Center album cover art
                                    Box(
                                        modifier = Modifier
                                            .size(110.dp)
                                            .clip(CircleShape)
                                            .border(2.dp, NeonCyan, CircleShape)
                                    ) {
                                        AsyncImage(
                                            model = song.thumbnailUrl,
                                            contentDescription = "Song artwork",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }

                                    // Turntable center hole
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .background(DarkBackground, CircleShape)
                                            .border(2.dp, NeonCyan, CircleShape)
                                    )
                                }
                            }
                        }

                        // Tracks Metadata
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = song.title,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = song.channel,
                                fontSize = 16.sp,
                                color = NeonCyan,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center
                            )
                        }

                        // Playback Timer slider
                        Column(modifier = Modifier.fillMaxWidth()) {
                            // Slider timeline
                            Slider(
                                value = currentTime,
                                onValueChange = { seekTime ->
                                    // Temporary local progress scroll handling
                                    viewModel.updateProgress(seekTime, duration)
                                },
                                onValueChangeFinished = {
                                    webViewRef?.let { wv ->
                                        wv.evaluateJavascript("if (player && typeof player.seekTo === 'function') player.seekTo($currentTime, true);", null)
                                    }
                                },
                                valueRange = 0f..(if (duration > 0f) duration else 1f),
                                modifier = Modifier.fillMaxWidth(),
                                colors = SliderDefaults.colors(
                                    thumbColor = NeonCyan,
                                    activeTrackColor = NeonCyan,
                                    inactiveTrackColor = GlowPurple.copy(alpha = 0.3f)
                                )
                            )

                            // Timestamp tags
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(text = formatTime(currentTime), color = MutedSlate, fontSize = 12.sp)
                                Text(text = formatTime(duration), color = MutedSlate, fontSize = 12.sp)
                            }
                        }

                        // Primary control interfaces
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Favorite toggle button
                            val isFavorite = favoriteList.any { it.id == song.id }
                            IconButton(
                                onClick = { viewModel.toggleFavorite(song) },
                                colors = IconButtonDefaults.iconButtonColors(containerColor = SurfaceContainer)
                            ) {
                                Icon(
                                    imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                    contentDescription = "Favorite Song",
                                    tint = if (isFavorite) HotPink else NeonCyan
                                )
                            }

                            // Previous Song
                            IconButton(
                                onClick = { viewModel.playPrevious() },
                                modifier = Modifier.size(54.dp),
                                colors = IconButtonDefaults.iconButtonColors(containerColor = SurfaceContainer)
                            ) {
                                Text("⏮", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                            }

                            // Main Play/Pause Sphere
                            IconButton(
                                onClick = { viewModel.togglePlayPause() },
                                modifier = Modifier
                                    .size(72.dp)
                                    .shadow(elevation = 16.dp, shape = CircleShape, ambientColor = GlowPurple, spotColor = GlowPurple),
                                colors = IconButtonDefaults.iconButtonColors(containerColor = GlowPurple)
                            ) {
                                Text(
                                    text = if (isPlaying) "⏸" else "▶",
                                    color = Color.White,
                                    fontSize = 28.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(start = if (isPlaying) 0.dp else 4.dp)
                                )
                            }

                            // Next Song
                            IconButton(
                                onClick = { viewModel.playNext() },
                                modifier = Modifier.size(54.dp),
                                colors = IconButtonDefaults.iconButtonColors(containerColor = SurfaceContainer)
                            ) {
                                Text("⏭", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                            }

                            // Info / Back to Results Button View
                            IconButton(
                                onClick = { isExpandedPlayer = false },
                                colors = IconButtonDefaults.iconButtonColors(containerColor = SurfaceContainer)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.QueueMusic,
                                    contentDescription = "Minimize Screen View",
                                    tint = NeonCyan
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// Format media timers
fun formatTime(seconds: Float): String {
    val sec = seconds.toInt()
    val min = sec / 60
    val remainingSec = sec % 60
    return String.format("%02d:%02d", min, remainingSec)
}

// Single Song Card Component inside scroll list
@Composable
fun SongItemCard(
    song: Song,
    onSongClick: (Song) -> Unit,
    onFavoriteToggle: (Song) -> Unit,
    isFavorite: Boolean
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onSongClick(song) }
            .padding(vertical = 6.dp)
            .shadow(4.dp, RoundedCornerShape(14.dp)),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceContainer)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Rounded Album Artwork Thumbnail
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .border(1.dp, GlowPurple.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
            ) {
                AsyncImage(
                    model = song.thumbnailUrl,
                    contentDescription = "Song cover artwork",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            // Metadata info
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = song.title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(3.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = song.channel,
                        fontSize = 12.sp,
                        color = NeonCyan,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = song.duration,
                        fontSize = 11.sp,
                        color = MutedSlate,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Favorite Quick Icon
            IconButton(
                onClick = { onFavoriteToggle(song) }
            ) {
                Icon(
                    imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    contentDescription = "Add to Favorites Folder",
                    tint = if (isFavorite) HotPink else MutedSlate
                )
            }
        }
    }
}

@Composable
fun SongList(
    songs: List<Song>,
    onSongClick: (Song) -> Unit,
    onFavoriteToggle: (Song) -> Unit,
    favorites: List<Song>
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        items(songs) { song ->
            val isFav = favorites.any { it.id == song.id }
            SongItemCard(
                song = song,
                onSongClick = onSongClick,
                onFavoriteToggle = onFavoriteToggle,
                isFavorite = isFav
            )
        }
        item {
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

// Elegant empty lists feedback
@Composable
fun EmptyStateView(title: String, subtitle: String) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "🎵",
            fontSize = 42.sp,
            modifier = Modifier.padding(bottom = 12.dp)
        )
        Text(
            text = title,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            fontSize = 16.sp,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = subtitle,
            fontSize = 13.sp,
            color = MutedSlate,
            textAlign = TextAlign.Center
        )
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun YouTubePlayerWebView(
    videoId: String,
    isPlaying: Boolean,
    onPlaybackStateChanged: (Boolean) -> Unit,
    onProgressUpdate: (Float, Float) -> Unit,
    onWebViewCreated: (WebView) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val webView = remember {
        WebView(context).apply {
            settings.apply {
                javaScriptEnabled = true
                mediaPlaybackRequiresUserGesture = false
                domStorageEnabled = true
                cacheMode = WebSettings.LOAD_DEFAULT
            }
            webViewClient = WebViewClient()
            webChromeClient = WebChromeClient()

            addJavascriptInterface(object {
                @android.webkit.JavascriptInterface
                fun onReady() {
                }

                @android.webkit.JavascriptInterface
                fun onStateChange(state: Int) {
                    onPlaybackStateChanged(state == 1)
                }

                @android.webkit.JavascriptInterface
                fun onProgress(current: Float, total: Float) {
                    onProgressUpdate(current, total)
                }
            }, "AndroidInterface")
        }
    }

    LaunchedEffect(videoId) {
        val html = """
            <!DOCTYPE html>
            <html>
            <head>
                <meta name="viewport" content="width=device-width, initial-scale=1.0">
                <style>
                    body { margin: 0; padding: 0; background-color: #000000; overflow: hidden; }
                    .video-container { position: relative; width: 100vw; height: 100vh; overflow: hidden; }
                    iframe { width: 100%; height: 100%; border: 0; }
                </style>
            </head>
            <body>
                <div class="video-container">
                    <div id="player"></div>
                </div>
                <script>
                    var tag = document.createElement('script');
                    tag.src = "https://www.youtube.com/iframe_api";
                    var firstScriptTag = document.getElementsByTagName('script')[0];
                    firstScriptTag.parentNode.insertBefore(tag, firstScriptTag);

                    var player;
                    function onYouTubeIframeAPIReady() {
                        player = new YT.Player('player', {
                            height: '100%',
                            width: '100%',
                            videoId: '$videoId',
                            playerVars: {
                                'playsinline': 1,
                                'autoplay': 1,
                                'controls': 1,
                                'rel': 0,
                                'showinfo': 0,
                                'modestbranding': 1,
                                'fs': 0,
                                'iv_load_policy': 3,
                                'autohide': 1
                            },
                            events: {
                                'onReady': onPlayerReady,
                                'onStateChange': onPlayerStateChange
                            }
                        });
                    }

                    function onPlayerReady(event) {
                        player.playVideo();
                    }

                    function onPlayerStateChange(event) {
                        try { window.AndroidInterface.onStateChange(event.data); } catch(e) {}
                    }

                    setInterval(function() {
                        if (player && typeof player.getCurrentTime === 'function' && typeof player.getDuration === 'function') {
                            try {
                                window.AndroidInterface.onProgress(player.getCurrentTime(), player.getDuration());
                            } catch(e) {}
                        }
                    }, 500);
                </script>
            </body>
            </html>
        """.trimIndent()
        webView.loadDataWithBaseURL("https://www.youtube.com", html, "text/html", "UTF-8", null)
        onWebViewCreated(webView)
    }

    LaunchedEffect(isPlaying) {
        if (isPlaying) {
            webView.evaluateJavascript("if (player && typeof player.playVideo === 'function') player.playVideo();", null)
        } else {
            webView.evaluateJavascript("if (player && typeof player.pauseVideo === 'function') player.pauseVideo();", null)
        }
    }

    AndroidView(
        factory = { webView },
        modifier = modifier
    )
}

