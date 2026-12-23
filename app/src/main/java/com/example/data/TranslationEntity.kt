package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "translations")
data class TranslationEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sourceText: String,
    val translatedText: String,
    val sourceLang: String,
    val targetLang: String,
    val isFavorite: Boolean = false,
    val confidence: Float? = null,
    val mode: String = "LIVE",
    val timestamp: Long = System.currentTimeMillis()
)

@Dao
interface TranslationDao {
    @Query("SELECT * FROM translations ORDER BY timestamp DESC")
    fun getAll(): Flow<List<TranslationEntry>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: TranslationEntry): Long

    @Query("UPDATE translations SET isFavorite = :isFavorite WHERE id = :id")
    suspend fun setFavorite(id: Long, isFavorite: Boolean)

    @Query("DELETE FROM translations WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM translations WHERE isFavorite = 0")
    suspend fun clearNonFavorites()
}

@Database(entities = [TranslationEntry::class], version = 1, exportSchema = false)
abstract class VoxBridgeDatabase : RoomDatabase() {
    abstract fun translationDao(): TranslationDao

    companion object {
        @Volatile
        private var instance: VoxBridgeDatabase? = null

        fun getInstance(context: Context): VoxBridgeDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    VoxBridgeDatabase::class.java,
                    "voxbridge_offline.db"
                ).build().also { instance = it }
            }
        }
    }
}

class TranslationRepository(private val dao: TranslationDao) {
    val allEntries: Flow<List<TranslationEntry>> = dao.getAll()

    suspend fun saveTranslation(entry: TranslationEntry): Long = dao.insert(entry)

    suspend fun toggleFavorite(id: Long, favorite: Boolean) = dao.setFavorite(id, favorite)

    suspend fun delete(id: Long) = dao.deleteById(id)

    suspend fun clearNonFavorites() = dao.clearNonFavorites()
}
