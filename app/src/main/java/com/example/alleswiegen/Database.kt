package com.example.alleswiegen

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Upsert
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "player_scores")
data class PlayerScoreEntry(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0, // Wichtig für die Datenbank

    val name: String = "",
    val playerCount: Int = 0,
    val averageError: Double = 0.0,
    val sipCount: Int = 0,
    val sipCountWithoutExer: Int = 0,
    val totalErrorClassic: Int= 0,
    val classicPosition : Int=0,
    val totalErrorWithoutExer: Int= 0,
    val withoutExerPosition: Int=0,
    val bagelCount: Int = 0,
    val gameMode: Int=0,//0 = normal mode , 1 = chaos



    // Besserer Typ: Long speichert Millisekunden.
    // Lässt sich super sortieren und später einfach formatieren.
    val timestamp: Long =0//System.currentTimeMillis() / 1000) - 1704067200L).toInt()
)
@Entity(
    tableName = "events",
    indices = [Index(value = ["name"], unique = true)] // This makes the name unique
)
data class EventEntry(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val startTimestamp: Long, // Dein gewohntes Format
    val endTimestamp: Long
)
{
    override fun toString(): String {
        return "$name: $startTimestamp - $endTimestamp"
    }
}
@Entity(
    tableName = "achievements",
    indices = [Index(value = ["playerName", "achievementId"], unique = true)]
)
data class AchievementEntry(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val playerName: String,
    val achievementId: String,
    val progress: Int = 0,
    val tier: Int = 0, // 0 = Locked, 1 = Bronze, 2 = Silver, 3 = Gold
    val timestamp: Long = System.currentTimeMillis()
)

@Dao
interface PlayerScoreDao {
    @Insert
    suspend fun insertScore(score: PlayerScoreEntry)

    @Query("SELECT * FROM player_scores ORDER BY timestamp DESC")
    fun getAllScores(): Flow<List<PlayerScoreEntry>>

    @Query("DELETE FROM player_scores")
    suspend fun deleteAll()

    @Query("SELECT * FROM player_scores WHERE timestamp BETWEEN :start AND :end ORDER BY timestamp DESC")
    fun getScoresByTimeRange(start: Long, end: Long): Flow<List<PlayerScoreEntry>>

    @Upsert
    suspend fun upsertEvent(event: EventEntry)

    @Query("SELECT * FROM events ORDER BY startTimestamp ASC")
    fun getAllEvents(): Flow<List<EventEntry>>
    @androidx.room.Update
    suspend fun updateScore(score: PlayerScoreEntry)

    @Query("DELETE FROM player_scores WHERE timestamp = :timestamp")
    suspend fun deleteScoresByTimestamp(timestamp: Long)

    @Query("DELETE FROM events WHERE id = :eventId")
    suspend fun deleteEvent(eventId: Long)

    @Query("SELECT * FROM achievements WHERE playerName = :playerName")
    fun getAchievementsForPlayer(playerName: String): Flow<List<AchievementEntry>>

    @Query("SELECT * FROM achievements WHERE playerName = :playerName AND achievementId = :achievementId LIMIT 1")
    suspend fun getAchievement(playerName: String, achievementId: String): AchievementEntry?

    @Upsert
    suspend fun upsertAchievement(achievement: AchievementEntry)

    @Query("DELETE FROM achievements WHERE playerName = :playerName")
    suspend fun deleteAchievementsForPlayer(playerName: String)

    @Query("DELETE FROM achievements")
    suspend fun deleteAllAchievements()
}


@Database(entities = [PlayerScoreEntry::class, EventEntry::class, AchievementEntry::class], version = 13)
abstract class AppDatabase : RoomDatabase() {
    abstract fun playerScoreDao(): PlayerScoreDao

    companion object {
        val MIGRATION_12_13 = object : Migration(12, 13) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS `achievements` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `playerName` TEXT NOT NULL,
                        `achievementId` TEXT NOT NULL,
                        `progress` INTEGER NOT NULL,
                        `tier` INTEGER NOT NULL,
                        `timestamp` INTEGER NOT NULL
                    )
                """.trimIndent())
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_achievements_playerName_achievementId` ON `achievements` (`playerName`, `achievementId`)")
            }
        }

        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "alles_wiegen_database"
                )
                    .addMigrations(MIGRATION_12_13)
                    .fallbackToDestructiveMigration(true)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}


class PlayerScoreRepository(private val dao: PlayerScoreDao) {
    val allScores: Flow<List<PlayerScoreEntry>> = dao.getAllScores()
    //val allEvents: Flow<List<EventEntry>> = dao.getAllEvents()
    suspend fun upsertEvent(event: EventEntry) = dao.upsertEvent(event)
    suspend fun update(score: PlayerScoreEntry) = dao.updateScore(score)

    suspend fun insert(score: PlayerScoreEntry) {
        dao.insertScore(score)
    }

    suspend fun clearAll() {
        dao.deleteAll()
    }

    suspend fun deleteGame(timestamp: Long) {
        dao.deleteScoresByTimestamp(timestamp)
    }

    fun getAllEvents() = dao.getAllEvents()
    fun getScoresForRange(start: Long, end: Long) = dao.getScoresByTimeRange(start, end)

    fun getAchievementsForPlayer(playerName: String): Flow<List<AchievementEntry>> = dao.getAchievementsForPlayer(playerName)
    suspend fun getAchievement(playerName: String, achievementId: String): AchievementEntry? = dao.getAchievement(playerName, achievementId)
    suspend fun upsertAchievement(achievement: AchievementEntry) = dao.upsertAchievement(achievement)
    suspend fun deleteAchievementsForPlayer(playerName: String) = dao.deleteAchievementsForPlayer(playerName)
    suspend fun deleteAllAchievements() = dao.deleteAllAchievements()
}
/*
class ScoreViewModel(private val repository: PlayerScoreRepository) : ViewModel() {

    // Wandelt den Flow aus der DB in einen StateFlow für die UI um
    val allScores: StateFlow<List<PlayerScoreEntry>> = repository.allScores
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )
    val allEvents: StateFlow<List<EventEntry>> = repository.allEvents
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun addEvent(name: String, start: Int, end: Int) {
        viewModelScope.launch {
            repository.upsertEvent(
                EventEntry(
                    name = name,
                    startTimestamp = start,
                    endTimestamp = end
                )
            )
        }
    }


    fun saveScore(score: PlayerScoreEntry) {
        viewModelScope.launch {
            repository.insert(score)
        }
    }

    fun deleteHistory() {
        viewModelScope.launch {
            repository.clearAll()
        }
    }
}*/