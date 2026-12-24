package com.tronx.liveupdatelab

import android.app.Application
import androidx.room.Room
import com.tronx.liveupdatelab.data.LabDatabase
import com.tronx.liveupdatelab.data.ResultSchema

class LabApp : Application() {
    val database: LabDatabase by lazy {
        Room.databaseBuilder(this, LabDatabase::class.java, "lab.db")
            .addMigrations(ResultSchema.MIGRATION_1_2)
            .build()
    }
}
