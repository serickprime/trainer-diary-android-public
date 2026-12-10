package com.serick.trainerdiary.data.local

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.serick.trainerdiary.data.local.dao.ClientDao
import com.serick.trainerdiary.data.local.dao.ClientNoteDao
import com.serick.trainerdiary.data.local.dao.MeasurementDao
import com.serick.trainerdiary.data.local.dao.MaxWeightDao
import com.serick.trainerdiary.data.local.dao.ExerciseDao
import com.serick.trainerdiary.data.local.dao.ExerciseGroupDao
import com.serick.trainerdiary.data.local.dao.ExerciseImageDao
import com.serick.trainerdiary.data.local.dao.WorkoutDao
import com.serick.trainerdiary.data.local.dao.WorkoutCopyDao
import com.serick.trainerdiary.data.local.dao.WorkoutExerciseDao
import com.serick.trainerdiary.data.local.dao.WorkoutPreviousWeightsDao
import com.serick.trainerdiary.data.local.dao.WorkoutSetDao
import com.serick.trainerdiary.data.local.dao.WorkoutTemplateDao
import com.serick.trainerdiary.data.local.dao.WorkoutTemplateExerciseDao
import com.serick.trainerdiary.data.local.dao.WorkoutTemplateWriteDao
import com.serick.trainerdiary.data.local.dao.WorkoutTemplateApplyDao
import com.serick.trainerdiary.data.local.entity.ClientEntity
import com.serick.trainerdiary.data.local.entity.ClientNoteEntity
import com.serick.trainerdiary.data.local.entity.ExerciseEntity
import com.serick.trainerdiary.data.local.entity.ExerciseGroupEntity
import com.serick.trainerdiary.data.local.entity.ExerciseGroupMembershipEntity
import com.serick.trainerdiary.data.local.entity.ExerciseImageEntity
import com.serick.trainerdiary.data.local.entity.MaxWeightOverrideEntity
import com.serick.trainerdiary.data.local.entity.MeasurementEntity
import com.serick.trainerdiary.data.local.entity.WorkoutEntity
import com.serick.trainerdiary.data.local.entity.WorkoutExerciseEntity
import com.serick.trainerdiary.data.local.entity.WorkoutSetEntity
import com.serick.trainerdiary.data.local.entity.WorkoutTemplateEntity
import com.serick.trainerdiary.data.local.entity.WorkoutTemplateExerciseEntity

@Database(
    entities = [
        ClientEntity::class,
        MeasurementEntity::class,
        ClientNoteEntity::class,
        ExerciseGroupEntity::class,
        ExerciseGroupMembershipEntity::class,
        ExerciseEntity::class,
        ExerciseImageEntity::class,
        WorkoutEntity::class,
        WorkoutExerciseEntity::class,
        WorkoutSetEntity::class,
        MaxWeightOverrideEntity::class,
        WorkoutTemplateEntity::class,
        WorkoutTemplateExerciseEntity::class,
    ],
    version = 4,
    exportSchema = true,
)
abstract class TrainerDiaryDatabase : RoomDatabase() {
    abstract fun clientDao(): ClientDao

    abstract fun clientNoteDao(): ClientNoteDao

    abstract fun measurementDao(): MeasurementDao

    abstract fun maxWeightDao(): MaxWeightDao

    abstract fun exerciseGroupDao(): ExerciseGroupDao

    abstract fun exerciseDao(): ExerciseDao

    abstract fun exerciseImageDao(): ExerciseImageDao

    abstract fun workoutDao(): WorkoutDao

    abstract fun workoutCopyDao(): WorkoutCopyDao

    abstract fun workoutExerciseDao(): WorkoutExerciseDao

    abstract fun workoutPreviousWeightsDao(): WorkoutPreviousWeightsDao

    abstract fun workoutSetDao(): WorkoutSetDao

    abstract fun workoutTemplateDao(): WorkoutTemplateDao

    abstract fun workoutTemplateExerciseDao(): WorkoutTemplateExerciseDao

    abstract fun workoutTemplateWriteDao(): WorkoutTemplateWriteDao

    abstract fun workoutTemplateApplyDao(): WorkoutTemplateApplyDao

    companion object {
        const val DATABASE_NAME = "trainer_diary.db"

        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE clients ADD COLUMN height_cm REAL")
                database.execSQL(
                    """
                    UPDATE clients
                    SET height_cm = (
                        SELECT height_cm
                        FROM measurements
                        WHERE measurements.client_id = clients.id
                          AND measurements.height_cm IS NOT NULL
                        ORDER BY measurements.date_epoch_day DESC, measurements.id DESC
                        LIMIT 1
                    )
                    """.trimIndent(),
                )
                database.execSQL(
                    """
                    CREATE TABLE measurements_new (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        client_id INTEGER NOT NULL,
                        date_epoch_day INTEGER NOT NULL,
                        weight_kg REAL,
                        shoulders_cm REAL,
                        chest_cm REAL,
                        chest_circumference_cm REAL,
                        waist_cm REAL,
                        glutes_cm REAL,
                        thigh_cm REAL,
                        created_at_epoch_ms INTEGER NOT NULL,
                        updated_at_epoch_ms INTEGER NOT NULL,
                        FOREIGN KEY(client_id) REFERENCES clients(id) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent(),
                )
                database.execSQL(
                    """
                    INSERT INTO measurements_new (
                        id, client_id, date_epoch_day, weight_kg, shoulders_cm,
                        chest_cm, chest_circumference_cm, waist_cm, glutes_cm,
                        thigh_cm, created_at_epoch_ms, updated_at_epoch_ms
                    )
                    SELECT id, client_id, date_epoch_day, weight_kg, shoulders_cm,
                        chest_cm, chest_circumference_cm, waist_cm, glutes_cm,
                        thigh_cm, created_at_epoch_ms, updated_at_epoch_ms
                    FROM measurements
                    """.trimIndent(),
                )
                database.execSQL("DROP TABLE measurements")
                database.execSQL("ALTER TABLE measurements_new RENAME TO measurements")
                database.execSQL("CREATE INDEX index_measurements_client_id ON measurements(client_id)")
            }
        }

        val MIGRATION_2_3: Migration = object : Migration(2, 3) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS workout_templates (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        title TEXT NOT NULL,
                        created_at_epoch_ms INTEGER NOT NULL,
                        updated_at_epoch_ms INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
                database.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS workout_template_exercises (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        template_id INTEGER NOT NULL,
                        exercise_id INTEGER NOT NULL,
                        sort_order INTEGER NOT NULL,
                        FOREIGN KEY(template_id) REFERENCES workout_templates(id) ON UPDATE NO ACTION ON DELETE CASCADE,
                        FOREIGN KEY(exercise_id) REFERENCES exercises(id) ON UPDATE NO ACTION ON DELETE RESTRICT
                    )
                    """.trimIndent(),
                )
                database.execSQL("CREATE INDEX IF NOT EXISTS index_workout_template_exercises_template_id ON workout_template_exercises(template_id)")
                database.execSQL("CREATE INDEX IF NOT EXISTS index_workout_template_exercises_exercise_id ON workout_template_exercises(exercise_id)")
                database.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_workout_template_exercises_template_id_exercise_id ON workout_template_exercises(template_id, exercise_id)")
            }
        }

        val MIGRATION_3_4: Migration = object : Migration(3, 4) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE exercises RENAME TO exercises_old")
                database.execSQL(
                    """
                    CREATE TABLE exercises (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        description TEXT,
                        equipment_type TEXT NOT NULL,
                        created_at_epoch_ms INTEGER NOT NULL,
                        updated_at_epoch_ms INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
                database.execSQL(
                    """
                    INSERT INTO exercises (id, name, description, equipment_type, created_at_epoch_ms, updated_at_epoch_ms)
                    SELECT id, name, description, equipment_type, created_at_epoch_ms, updated_at_epoch_ms
                    FROM exercises_old
                    """.trimIndent(),
                )
                database.execSQL(
                    """
                    CREATE TABLE exercise_group_memberships (
                        exercise_id INTEGER NOT NULL,
                        group_id INTEGER NOT NULL,
                        PRIMARY KEY(exercise_id, group_id),
                        FOREIGN KEY(exercise_id) REFERENCES exercises(id) ON UPDATE NO ACTION ON DELETE CASCADE,
                        FOREIGN KEY(group_id) REFERENCES exercise_groups(id) ON UPDATE NO ACTION ON DELETE RESTRICT
                    )
                    """.trimIndent(),
                )
                database.execSQL("CREATE INDEX index_exercise_group_memberships_group_id ON exercise_group_memberships(group_id)")
                database.execSQL(
                    """
                    INSERT INTO exercise_group_memberships (exercise_id, group_id)
                    SELECT id, group_id FROM exercises_old
                    """.trimIndent(),
                )

                database.execSQL("ALTER TABLE workout_exercises RENAME TO workout_exercises_old")
                database.execSQL("ALTER TABLE workout_sets RENAME TO workout_sets_old")
                database.execSQL("DROP INDEX index_workout_sets_workout_exercise_id")
                database.execSQL("DROP INDEX index_workout_exercises_workout_id")
                database.execSQL("DROP INDEX index_workout_exercises_exercise_id")
                database.execSQL(
                    """
                    CREATE TABLE workout_exercises (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        workout_id INTEGER NOT NULL,
                        exercise_id INTEGER NOT NULL,
                        sort_order INTEGER NOT NULL,
                        comment TEXT,
                        FOREIGN KEY(workout_id) REFERENCES workouts(id) ON UPDATE NO ACTION ON DELETE CASCADE,
                        FOREIGN KEY(exercise_id) REFERENCES exercises(id) ON UPDATE NO ACTION ON DELETE RESTRICT
                    )
                    """.trimIndent(),
                )
                database.execSQL("CREATE INDEX index_workout_exercises_workout_id ON workout_exercises(workout_id)")
                database.execSQL("CREATE INDEX index_workout_exercises_exercise_id ON workout_exercises(exercise_id)")
                database.execSQL(
                    """
                    INSERT INTO workout_exercises (id, workout_id, exercise_id, sort_order, comment)
                    SELECT id, workout_id, exercise_id, sort_order, comment FROM workout_exercises_old
                    """.trimIndent(),
                )
                database.execSQL(
                    """
                    CREATE TABLE workout_sets (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        workout_exercise_id INTEGER NOT NULL,
                        set_number INTEGER NOT NULL,
                        repetitions INTEGER,
                        weight_kg REAL,
                        is_completed INTEGER NOT NULL,
                        FOREIGN KEY(workout_exercise_id) REFERENCES workout_exercises(id) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent(),
                )
                database.execSQL("CREATE INDEX index_workout_sets_workout_exercise_id ON workout_sets(workout_exercise_id)")
                database.execSQL(
                    """
                    INSERT INTO workout_sets (id, workout_exercise_id, set_number, repetitions, weight_kg, is_completed)
                    SELECT id, workout_exercise_id, set_number, repetitions, weight_kg, is_completed FROM workout_sets_old
                    """.trimIndent(),
                )
                database.execSQL("DROP TABLE workout_sets_old")
                database.execSQL("DROP TABLE workout_exercises_old")

                database.execSQL("ALTER TABLE exercise_images RENAME TO exercise_images_old")
                database.execSQL("DROP INDEX index_exercise_images_exercise_id")
                database.execSQL(
                    """
                    CREATE TABLE exercise_images (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        exercise_id INTEGER NOT NULL,
                        file_path TEXT NOT NULL,
                        sort_order INTEGER NOT NULL,
                        FOREIGN KEY(exercise_id) REFERENCES exercises(id) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent(),
                )
                database.execSQL("CREATE INDEX index_exercise_images_exercise_id ON exercise_images(exercise_id)")
                database.execSQL(
                    """
                    INSERT INTO exercise_images (id, exercise_id, file_path, sort_order)
                    SELECT id, exercise_id, file_path, sort_order FROM exercise_images_old
                    """.trimIndent(),
                )
                database.execSQL("DROP TABLE exercise_images_old")

                database.execSQL("ALTER TABLE max_weight_overrides RENAME TO max_weight_overrides_old")
                database.execSQL("DROP INDEX index_max_weight_overrides_client_id_exercise_id")
                database.execSQL("DROP INDEX index_max_weight_overrides_exercise_id")
                database.execSQL(
                    """
                    CREATE TABLE max_weight_overrides (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        client_id INTEGER NOT NULL,
                        exercise_id INTEGER NOT NULL,
                        weight_kg REAL NOT NULL,
                        updated_at_epoch_ms INTEGER NOT NULL,
                        FOREIGN KEY(client_id) REFERENCES clients(id) ON UPDATE NO ACTION ON DELETE CASCADE,
                        FOREIGN KEY(exercise_id) REFERENCES exercises(id) ON UPDATE NO ACTION ON DELETE RESTRICT
                    )
                    """.trimIndent(),
                )
                database.execSQL("CREATE UNIQUE INDEX index_max_weight_overrides_client_id_exercise_id ON max_weight_overrides(client_id, exercise_id)")
                database.execSQL("CREATE INDEX index_max_weight_overrides_exercise_id ON max_weight_overrides(exercise_id)")
                database.execSQL(
                    """
                    INSERT INTO max_weight_overrides (id, client_id, exercise_id, weight_kg, updated_at_epoch_ms)
                    SELECT id, client_id, exercise_id, weight_kg, updated_at_epoch_ms FROM max_weight_overrides_old
                    """.trimIndent(),
                )
                database.execSQL("DROP TABLE max_weight_overrides_old")

                database.execSQL("ALTER TABLE workout_template_exercises RENAME TO workout_template_exercises_old")
                database.execSQL("DROP INDEX index_workout_template_exercises_template_id")
                database.execSQL("DROP INDEX index_workout_template_exercises_exercise_id")
                database.execSQL("DROP INDEX index_workout_template_exercises_template_id_exercise_id")
                database.execSQL(
                    """
                    CREATE TABLE workout_template_exercises (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        template_id INTEGER NOT NULL,
                        exercise_id INTEGER NOT NULL,
                        sort_order INTEGER NOT NULL,
                        FOREIGN KEY(template_id) REFERENCES workout_templates(id) ON UPDATE NO ACTION ON DELETE CASCADE,
                        FOREIGN KEY(exercise_id) REFERENCES exercises(id) ON UPDATE NO ACTION ON DELETE RESTRICT
                    )
                    """.trimIndent(),
                )
                database.execSQL("CREATE INDEX index_workout_template_exercises_template_id ON workout_template_exercises(template_id)")
                database.execSQL("CREATE INDEX index_workout_template_exercises_exercise_id ON workout_template_exercises(exercise_id)")
                database.execSQL("CREATE UNIQUE INDEX index_workout_template_exercises_template_id_exercise_id ON workout_template_exercises(template_id, exercise_id)")
                database.execSQL(
                    """
                    INSERT INTO workout_template_exercises (id, template_id, exercise_id, sort_order)
                    SELECT id, template_id, exercise_id, sort_order FROM workout_template_exercises_old
                    """.trimIndent(),
                )
                database.execSQL("DROP TABLE workout_template_exercises_old")
                database.execSQL("DROP TABLE exercises_old")
            }
        }

        @Volatile
        private var instance: TrainerDiaryDatabase? = null

        fun getInstance(context: Context): TrainerDiaryDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    TrainerDiaryDatabase::class.java,
                    DATABASE_NAME,
                ).addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .addCallback(SEED_DEFAULT_GROUPS_CALLBACK)
                    .build().also { database ->
                    instance = database
                }
            }

        private val SEED_DEFAULT_GROUPS_CALLBACK = object : RoomDatabase.Callback() {
            override fun onCreate(database: SupportSQLiteDatabase) {
                super.onCreate(database)
                database.beginTransaction()
                try {
                    ExerciseGroupDefaults.entities().forEach { group ->
                        database.insert(
                            "exercise_groups",
                            SQLiteDatabase.CONFLICT_IGNORE,
                            ContentValues().apply {
                                put("name", group.name)
                                put("is_system", if (group.isSystem) 1 else 0)
                                put("sort_order", group.sortOrder)
                            },
                        )
                    }
                    database.setTransactionSuccessful()
                } finally {
                    database.endTransaction()
                }
            }
        }

        internal fun closeInstanceForTest() {
            synchronized(this) {
                instance?.close()
                instance = null
            }
        }
    }
}
