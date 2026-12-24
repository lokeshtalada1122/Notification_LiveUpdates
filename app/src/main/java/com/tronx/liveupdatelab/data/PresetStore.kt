package com.tronx.liveupdatelab.data

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Update
import com.tronx.liveupdatelab.model.LabParams
import com.tronx.liveupdatelab.model.PresetJson
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "presets")
data class PresetEntity(
    @PrimaryKey(autoGenerate = true) val rowId: Long = 0,
    val name: String,
    val template: String,
    val paramsJson: String,
    val updatedAt: Long,
)

@Dao
interface PresetDao {
    @Query("SELECT * FROM presets ORDER BY name COLLATE NOCASE")
    fun observe(): Flow<List<PresetEntity>>

    @Query("SELECT * FROM presets WHERE name = :name LIMIT 1")
    suspend fun byName(name: String): PresetEntity?

    @Insert
    suspend fun insert(entity: PresetEntity): Long

    @Update
    suspend fun update(entity: PresetEntity)

    @Delete
    suspend fun delete(entity: PresetEntity)
}

suspend fun PresetDao.save(name: String, params: LabParams) {
    val json = PresetJson.encodeParams(params)
    val existing = byName(name)
    val now = System.currentTimeMillis()
    if (existing == null) {
        insert(
            PresetEntity(
                name = name,
                template = params.kind.name,
                paramsJson = json,
                updatedAt = now,
            ),
        )
    } else {
        update(existing.copy(template = params.kind.name, paramsJson = json, updatedAt = now))
    }
}

fun PresetEntity.paramsOrNull(): LabParams? =
    runCatching { PresetJson.decodeParams(paramsJson) }.getOrNull()

@Database(entities = [PresetEntity::class, ResultEntity::class], version = 2, exportSchema = false)
abstract class LabDatabase : RoomDatabase() {
    abstract fun presets(): PresetDao
    abstract fun results(): ResultDao
}
