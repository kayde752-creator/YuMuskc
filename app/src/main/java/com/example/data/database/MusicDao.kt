package com.example.data.database

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.model.PlayedHistory
import com.example.data.model.Song
import kotlinx.coroutines.flow.Flow

@Dao
interface MusicDao {
    @Query("SELECT * FROM favorite_songs ORDER BY addedAt DESC")
    fun getAllFavorites(): Flow<List<Song>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addFavorite(song: Song)

    @Delete
    suspend fun removeFavorite(song: Song)

    @Query("SELECT EXISTS(SELECT 1 FROM favorite_songs WHERE id = :songId)")
    suspend fun isFavorite(songId: String): Boolean

    @Query("SELECT EXISTS(SELECT 1 FROM favorite_songs WHERE id = :songId)")
    fun isFavoriteFlow(songId: String): Flow<Boolean>

    // --- History ---
    @Query("SELECT * FROM played_history ORDER BY playedAt DESC LIMIT 50")
    fun getPlayedHistory(): Flow<List<PlayedHistory>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addHistory(history: PlayedHistory)

    @Query("DELETE FROM played_history WHERE id = :songId")
    suspend fun removeHistory(songId: String)

    @Query("DELETE FROM played_history")
    suspend fun clearHistory()
}
