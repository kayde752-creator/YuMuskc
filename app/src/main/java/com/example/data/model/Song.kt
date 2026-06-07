package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "favorite_songs")
data class Song(
    @PrimaryKey val id: String, // YouTube Video ID
    val title: String,
    val channel: String,
    val thumbnailUrl: String,
    val duration: String,
    val addedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "played_history")
data class PlayedHistory(
    @PrimaryKey val id: String, // YouTube Video ID
    val title: String,
    val channel: String,
    val thumbnailUrl: String,
    val duration: String,
    val playedAt: Long = System.currentTimeMillis()
)
