package com.example.data.local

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
import androidx.room.Transaction
import com.example.data.model.ErrorGuideItem

/**
 * [파일 역할]
 * `assets/sample_errors.json`(또는 향후 원격 JSON)에서 읽어온 에러코드를 기기 내부 Room DB에 캐시합니다.
 * 덕분에 검색 시 네트워크나 AI API를 부르지 않고도 오프라인에서 즉시 조회됩니다.
 *
 * [수정할 때 건드려야 할 곳]
 * 에러코드 필드가 추가되면 `ErrorCacheEntity`와 변환 함수(`toEntity`, `toDomain`)를 함께 수정하세요.
 * (현재 fallbackToDestructiveMigration이 켜져 있어 캐시 구조가 바뀌어도 안전하게 재생성됩니다.)
 */
private const val STEPS_DELIMITER = "\n|||\n"

@Entity(tableName = "error_guides")
data class ErrorCacheEntity(
    @PrimaryKey val id: String,
    val model: String,
    val errorCode: String,
    val title: String,
    val summary: String,
    val stepsSerialized: String,
    val imageUrl: String,
    val videoUrl: String,
    val updatedAt: String
)

fun ErrorGuideItem.toEntity(): ErrorCacheEntity = ErrorCacheEntity(
    id = id,
    model = model,
    errorCode = errorCode,
    title = title,
    summary = summary,
    stepsSerialized = steps.joinToString(STEPS_DELIMITER),
    imageUrl = imageUrl,
    videoUrl = videoUrl,
    updatedAt = updatedAt
)

fun ErrorCacheEntity.toDomain(): ErrorGuideItem = ErrorGuideItem(
    id = id,
    model = model,
    errorCode = errorCode,
    title = title,
    summary = summary,
    steps = if (stepsSerialized.isBlank()) emptyList() else stepsSerialized.split(STEPS_DELIMITER),
    imageUrl = imageUrl,
    videoUrl = videoUrl,
    updatedAt = updatedAt
)

@Dao
interface ErrorCacheDao {
    @Query("SELECT * FROM error_guides ORDER BY updatedAt DESC, errorCode ASC")
    suspend fun getAll(): List<ErrorCacheEntity>

    @Query("SELECT * FROM error_guides WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): ErrorCacheEntity?

    @Query("SELECT COUNT(*) FROM error_guides")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<ErrorCacheEntity>)

    @Query("DELETE FROM error_guides")
    suspend fun clearAll()

    @Transaction
    suspend fun replaceAll(items: List<ErrorCacheEntity>) {
        clearAll()
        insertAll(items)
    }
}

@Database(
    entities = [ErrorCacheEntity::class],
    version = 1,
    exportSchema = false
)
abstract class ErrorCacheDatabase : RoomDatabase() {
    abstract fun errorDao(): ErrorCacheDao

    companion object {
        @Volatile
        private var INSTANCE: ErrorCacheDatabase? = null

        fun getInstance(context: Context): ErrorCacheDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ErrorCacheDatabase::class.java,
                    "dialysis_error_cache.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
