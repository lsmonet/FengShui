package com.fengshui.yinzhai.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "grave_site")
data class GraveSiteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val facingAngle: Double? = null,
    val waterExitAngle: Double? = null,
    val waterInAngle: Double? = null,
    /** List<PeakAngle> 的 JSON,PeakAngle 为 core-rule 类型 */
    val peaksJson: String = "",
    val buriedYear: Int? = null,
    val deceasedName: String? = null,
    val deceasedBirthYear: Int? = null,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "measurement")
data class MeasurementEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val siteId: Long,
    /** FACING / WATER_EXIT / WATER_IN / PEAK */
    val type: String,
    val angle: Double,
    val label: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "checklist_answer")
data class ChecklistAnswerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val siteId: Long,
    val ruleId: String,
    val checked: Boolean,
    val note: String? = null,
)

@Entity(tableName = "report_record")
data class ReportRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val siteId: Long,
    val generatedAt: Long = System.currentTimeMillis(),
    val score: Int,
    val grade: String,
    val gradeLabel: String,
    /** core-rule AnalysisResult 的 JSON */
    val findingsJson: String,
)

@Dao
interface GraveSiteDao {

    @Insert
    suspend fun insertSite(site: GraveSiteEntity): Long

    @Update
    suspend fun updateSite(site: GraveSiteEntity)

    @Delete
    suspend fun deleteSite(site: GraveSiteEntity)

    @Query("SELECT * FROM grave_site ORDER BY createdAt DESC")
    fun allSites(): Flow<List<GraveSiteEntity>>

    @Query("SELECT * FROM grave_site WHERE id = :id")
    suspend fun site(id: Long): GraveSiteEntity?

    @Insert
    suspend fun insertMeasurement(m: MeasurementEntity)

    @Query("SELECT * FROM measurement WHERE siteId = :siteId ORDER BY createdAt DESC")
    fun measurements(siteId: Long): Flow<List<MeasurementEntity>>

    @Query("SELECT * FROM measurement WHERE siteId = :siteId ORDER BY createdAt DESC")
    suspend fun measurementsOnce(siteId: Long): List<MeasurementEntity>

    @Insert
    suspend fun insertAnswers(list: List<ChecklistAnswerEntity>)

    @Query("DELETE FROM checklist_answer WHERE siteId = :siteId")
    suspend fun clearAnswers(siteId: Long)

    @Query("SELECT * FROM checklist_answer WHERE siteId = :siteId AND checked = 1")
    suspend fun checkedAnswers(siteId: Long): List<ChecklistAnswerEntity>

    @Insert
    suspend fun insertReport(r: ReportRecordEntity): Long

    @Query("SELECT * FROM report_record WHERE siteId = :siteId ORDER BY generatedAt DESC LIMIT 1")
    suspend fun latestReport(siteId: Long): ReportRecordEntity?
}

@Database(
    entities = [GraveSiteEntity::class, MeasurementEntity::class, ChecklistAnswerEntity::class, ReportRecordEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun dao(): GraveSiteDao

    companion object {
        fun build(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "fengshui.db")
                .fallbackToDestructiveMigration()
                .build()
    }
}
