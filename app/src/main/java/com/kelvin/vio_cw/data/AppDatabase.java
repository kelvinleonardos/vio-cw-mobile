package com.kelvin.vio_cw.data;

import android.content.Context;

import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import androidx.room.migration.Migration;
import androidx.sqlite.db.SupportSQLiteDatabase;

@Database(entities = {HistoryEntity.class}, version = 4, exportSchema = false)
public abstract class AppDatabase extends RoomDatabase {
    private static final String DB_NAME = "app_history.db";
    private static volatile AppDatabase INSTANCE;

    public abstract HistoryDao historyDao();

    // Migration from version 3 -> 4: add new columns that were introduced in v4
    private static final Migration MIGRATION_3_4 = new Migration(3, 4) {
        @Override
        public void migrate(SupportSQLiteDatabase database) {
            // Add new nullable columns with default values
            database.execSQL("ALTER TABLE history ADD COLUMN serverModel TEXT");
            database.execSQL("ALTER TABLE history ADD COLUMN serverModelVersion TEXT");
            database.execSQL("ALTER TABLE history ADD COLUMN serverProb0 REAL NOT NULL DEFAULT 0");
            database.execSQL("ALTER TABLE history ADD COLUMN serverProbTeacher REAL NOT NULL DEFAULT 0");
            database.execSQL("ALTER TABLE history ADD COLUMN totalInferenceMs INTEGER NOT NULL DEFAULT 0");
        }
    };

    public static AppDatabase getInstance(Context context) {
        if (INSTANCE == null) {
            synchronized (AppDatabase.class) {
                if (INSTANCE == null) {
                    INSTANCE = Room.databaseBuilder(context.getApplicationContext(),
                            AppDatabase.class, DB_NAME)
                            .addMigrations(MIGRATION_3_4)
                            // keep fallback as a last resort for dev; migration above handles 3->4
                            .fallbackToDestructiveMigration()
                            .build();
                }
            }
        }
        return INSTANCE;
    }
}
