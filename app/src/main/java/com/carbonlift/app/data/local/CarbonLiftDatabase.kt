package com.carbonlift.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.room.withTransaction
import androidx.sqlite.db.SupportSQLiteDatabase
import com.carbonlift.app.data.model.Equipment
import com.carbonlift.app.data.model.ExerciseType
import com.carbonlift.app.data.model.MuscleGroup
import com.carbonlift.app.data.model.SetType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class CarbonLiftConverters {
    @TypeConverter
    fun fromEquipment(v: Equipment): String = v.name
    @TypeConverter
    fun toEquipment(v: String): Equipment = Equipment.valueOf(v)

    @TypeConverter
    fun fromExerciseType(v: ExerciseType): String = v.name
    @TypeConverter
    fun toExerciseType(v: String): ExerciseType = ExerciseType.valueOf(v)

    @TypeConverter
    fun fromMuscleGroup(v: MuscleGroup): String = v.name
    @TypeConverter
    fun toMuscleGroup(v: String): MuscleGroup = MuscleGroup.valueOf(v)

    @TypeConverter
    fun fromSetType(v: SetType): String = v.name
    @TypeConverter
    fun toSetType(v: String): SetType = SetType.valueOf(v)
}

@Database(
    entities = [
        ExerciseEntity::class,
        RoutineFolderEntity::class,
        RoutineEntity::class,
        RoutineExerciseEntity::class,
        RoutineSetEntity::class,
        WorkoutEntity::class,
        WorkoutExerciseEntity::class,
        WorkoutSetEntity::class,
        BodyMeasurementEntity::class
    ],
    version = 10,
    exportSchema = false
)
@TypeConverters(CarbonLiftConverters::class)
abstract class CarbonLiftDatabase : RoomDatabase() {
    abstract fun exerciseDao(): ExerciseDao
    abstract fun routineDao(): RoutineDao
    abstract fun workoutDao(): WorkoutDao
    abstract fun measurementDao(): MeasurementDao

    companion object {
        const val DEFAULT_FOLDER_ID = 1L

        @Volatile
        private var INSTANCE: CarbonLiftDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    DELETE FROM exercises
                    WHERE isCustom = 0
                      AND id NOT IN (SELECT DISTINCT exerciseId FROM routine_exercises)
                      AND id NOT IN (SELECT DISTINCT exerciseId FROM workout_exercises)
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    DELETE FROM exercises
                    WHERE isCustom = 0
                      AND id NOT IN (SELECT DISTINCT exerciseId FROM routine_exercises)
                      AND id NOT IN (SELECT DISTINCT exerciseId FROM workout_exercises)
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Force syncBuiltInCatalog on open to assign updated 3D SceneKit GIF paths
                db.execSQL("UPDATE exercises SET imageUri = NULL WHERE isCustom = 0")
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE exercises ADD COLUMN isDeleted INTEGER NOT NULL DEFAULT 0")
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Force full refresh of built-in catalog with new CarbonLift exercises & ecorche GIFs
                db.execSQL("UPDATE exercises SET imageUri = NULL WHERE isCustom = 0")
            }
        }

        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    DELETE FROM exercises
                    WHERE isCustom = 0
                      AND id NOT IN (SELECT DISTINCT exerciseId FROM routine_exercises)
                      AND id NOT IN (SELECT DISTINCT exerciseId FROM workout_exercises)
                    """.trimIndent()
                )
                db.execSQL("UPDATE exercises SET imageUri = NULL WHERE isCustom = 0")
            }
        }

        private val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    DELETE FROM exercises
                    WHERE isCustom = 0
                      AND id NOT IN (SELECT DISTINCT exerciseId FROM routine_exercises)
                      AND id NOT IN (SELECT DISTINCT exerciseId FROM workout_exercises)
                    """.trimIndent()
                )
                db.execSQL("UPDATE exercises SET imageUri = NULL WHERE isCustom = 0")
            }
        }

        private val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Older imports have no source flag. Limit the repair to the minute-precision
                // timestamps and empty metadata written by the Hevy importer.
                val imported = """
                    SELECT id FROM workouts
                    WHERE routineId IS NULL AND mediaUrisJson = '[]'
                      AND startedAtMillis % 60000 = 0 AND endedAtMillis % 60000 = 0
                """.trimIndent()
                val importedExercises = """
                    workoutId IN ($imported) AND restTimerSeconds = 0 AND routineNoteSnapshot = ''
                """.trimIndent()

                fun repair(table: String, column: String, condition: String) {
                    db.execSQL(
                        """
                        UPDATE $table
                        SET $column = replace(replace($column, '\r\n', char(10)), '\n', char(10))
                        WHERE instr($column, '\n') > 0 AND $condition
                        """.trimIndent()
                    )
                }

                // Match the carried-over note to its source before changing the history.
                repair("exercises", "lastWorkoutNote", """
                    EXISTS (SELECT 1 FROM workout_exercises
                            WHERE exerciseId = exercises.id AND workoutNote = exercises.lastWorkoutNote
                              AND $importedExercises)
                """.trimIndent())
                repair("workout_exercises", "workoutNote", importedExercises)
                repair("workouts", "description", "id IN ($imported)")
            }
        }

        private val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE exercises ADD COLUMN weightPerSide INTEGER NOT NULL DEFAULT 0")
            }
        }

        fun getInstance(context: Context): CarbonLiftDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: buildDatabase(context).also { INSTANCE = it }
            }
        }

        private fun buildDatabase(context: Context): CarbonLiftDatabase {
            lateinit var db: CarbonLiftDatabase
            db = Room.databaseBuilder(
                context.applicationContext,
                CarbonLiftDatabase::class.java,
                "carbonlift.db"
            )
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9, MIGRATION_9_10)
                .addCallback(object : Callback() {
                    override fun onCreate(sqliteDb: SupportSQLiteDatabase) {
                        super.onCreate(sqliteDb)
                        CoroutineScope(Dispatchers.IO).launch {
                            seedInitialData(db)
                        }
                    }

                    override fun onOpen(sqliteDb: SupportSQLiteDatabase) {
                        super.onOpen(sqliteDb)
                        CoroutineScope(Dispatchers.IO).launch {
                            ensureDefaults(db)
                        }
                    }
                })
                .build()
            return db
        }

        suspend fun seedInitialData(db: CarbonLiftDatabase) {
            if (db.routineDao().folderCount() == 0) {
                db.routineDao().insertFolder(
                    RoutineFolderEntity(
                        id = DEFAULT_FOLDER_ID,
                        name = "My Routines",
                        sortOrder = 0,
                        isDefault = true,
                        isExpanded = true
                    )
                )
            }
            syncBuiltInCatalog(db)
        }

        suspend fun ensureDefaults(db: CarbonLiftDatabase) {
            seedInitialData(db)
        }

        private suspend fun syncBuiltInCatalog(db: CarbonLiftDatabase) {
            val dao = db.exerciseDao()
            val seeds = SeedCatalog.defaultExercises
            val seedByName = seeds.associateBy { it.name.lowercase() }
            val renames = SeedCatalog.legacyNameToHevyName

            db.withTransaction {
                val existing = dao.getAllOnce().toMutableList()
                val existingByName = existing.associateBy { it.name.lowercase() }.toMutableMap()

                // Rename pre-migration built-in rows in place so logged workouts & PRs keep their exercise ID
                val pendingRenames = mutableListOf<ExerciseEntity>()
                for (i in existing.indices) {
                    val ex = existing[i]
                    if (ex.isCustom) continue
                    val targetHevyName = renames[ex.name.lowercase()] ?: continue
                    val targetLower = targetHevyName.lowercase()
                    if (targetLower !in existingByName) {
                        val renamed = ex.copy(name = targetHevyName)
                        existingByName.remove(ex.name.lowercase())
                        existingByName[targetLower] = renamed
                        existing[i] = renamed
                        pendingRenames.add(renamed)
                    }
                }
                if (pendingRenames.isNotEmpty()) {
                    dao.updateAll(pendingRenames)
                }

                for (ex in existing) {
                    if (!ex.isCustom && ex.name.lowercase() !in seedByName) {
                        if (dao.referenceCount(ex.id) == 0) {
                            dao.deleteById(ex.id)
                        } else if (!ex.isDeleted) {
                            dao.softDeleteById(ex.id)
                        }
                    }
                }

                val toInsert = mutableListOf<ExerciseEntity>()
                val toUpdate = mutableListOf<ExerciseEntity>()
                for (seed in seeds) {
                    val match = existingByName[seed.name.lowercase()]
                    if (match == null) {
                        toInsert.add(seed)
                    } else if (!match.isCustom) {
                        val updated = match.copy(
                            name = seed.name,
                            equipment = seed.equipment,
                            primaryMuscle = seed.primaryMuscle,
                            secondaryMusclesJson = seed.secondaryMusclesJson,
                            exerciseType = seed.exerciseType,
                            imageUri = seed.imageUri,
                            isDeleted = false
                        )
                        if (updated != match) {
                            toUpdate.add(updated)
                        }
                    }
                }
                if (toUpdate.isNotEmpty()) {
                    dao.updateAll(toUpdate)
                }
                if (toInsert.isNotEmpty()) {
                    dao.insertAll(toInsert)
                }
            }
        }
    }
}
