package com.tronx.liveupdatelab.data

import android.content.Context
import android.content.Intent
import android.util.Log
import android.widget.Toast
import androidx.core.content.FileProvider
import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.tronx.liveupdatelab.LabApp
import com.tronx.liveupdatelab.gen.ScenarioCatalog
import com.tronx.liveupdatelab.model.ExtraStyle
import com.tronx.liveupdatelab.model.LabParams
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import java.io.File

@Entity(tableName = "results")
data class ResultEntity(
    @PrimaryKey(autoGenerate = true) val rowId: Long = 0,
    val id: String,
    val template: String,
    val expected: Boolean,
    val actual: Boolean?,
    val timestamp: Long,
)

@Dao
interface ResultDao {
    @Insert
    suspend fun insert(entity: ResultEntity)

    @Query("SELECT * FROM results ORDER BY timestamp ASC, rowId ASC")
    suspend fun all(): List<ResultEntity>

    @Query("DELETE FROM results")
    suspend fun clear()
}

object ResultSchema {
    val MIGRATION_1_2 = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `results` (
                    `rowId` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `id` TEXT NOT NULL,
                    `template` TEXT NOT NULL,
                    `expected` INTEGER NOT NULL,
                    `actual` INTEGER,
                    `timestamp` INTEGER NOT NULL
                )
                """.trimIndent(),
            )
        }
    }
}

object ResultsLog {
    const val FILE_NAME = "results.csv"

    fun record(
        context: Context,
        id: String,
        params: LabParams,
        extra: ExtraStyle,
        actual: Boolean?,
    ) {
        val app = context.applicationContext as? LabApp ?: return
        val row = ResultEntity(
            id = id,
            template = params.kind.name,
            expected = ScenarioCatalog.expectsPromotion(params, extra),
            actual = actual,
            timestamp = System.currentTimeMillis(),
        )
        runBlocking(Dispatchers.IO) { app.database.results().insert(row) }
    }

    fun export(context: Context) {
        val app = context.applicationContext as? LabApp ?: return
        val rows = runBlocking(Dispatchers.IO) { app.database.results().all() }
        val dir = context.getExternalFilesDir(null)
        if (dir == null) {
            Toast.makeText(context, "No external files directory", Toast.LENGTH_SHORT).show()
            return
        }
        val file = File(dir, FILE_NAME)
        file.writeText(csv(rows))
        Log.i("LULab", file.absolutePath)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            clipData = android.content.ClipData.newRawUri("results", uri)
        }
        val chooser = Intent.createChooser(send, "Export results")
        if (context !is android.app.Activity) chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    }

    fun clear(context: Context) {
        val app = context.applicationContext as? LabApp ?: return
        runBlocking(Dispatchers.IO) { app.database.results().clear() }
        Toast.makeText(context, "Results cleared", Toast.LENGTH_SHORT).show()
    }

    fun csv(rows: List<ResultEntity>): String = buildString {
        appendLine("id,template,expected,actual,timestamp")
        rows.forEach { row ->
            append(cell(row.id))
            append(',')
            append(cell(row.template))
            append(',')
            append(row.expected)
            append(',')
            append(row.actual?.toString().orEmpty())
            append(',')
            append(row.timestamp)
            appendLine()
        }
    }

    private fun cell(value: String): String {
        if (value.none { it == ',' || it == '"' || it == '\n' }) return value
        return "\"" + value.replace("\"", "\"\"") + "\""
    }
}
