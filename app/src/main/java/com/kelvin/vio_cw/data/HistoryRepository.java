package com.kelvin.vio_cw.data;

import android.content.Context;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

public class HistoryRepository {
    private static final ExecutorService dbExecutor = Executors.newSingleThreadExecutor();

    private static AppDatabase db(Context ctx) {
        return AppDatabase.getInstance(ctx);
    }

    // Blocking call that must be used from background thread
    public static List<HistoryEntity> loadAll(Context ctx) {
        return db(ctx).historyDao().getAll();
    }

    // Async helper to insert without blocking UI
    public static Future<Long> insertAsync(Context ctx, HistoryEntity entity) {
        return dbExecutor.submit(() -> db(ctx).historyDao().insert(entity));
    }

    public static Future<Integer> updateAsync(Context ctx, HistoryEntity entity) {
        return dbExecutor.submit(() -> db(ctx).historyDao().update(entity));
    }

    public static Future<Integer> deleteAsync(Context ctx, HistoryEntity entity) {
        return dbExecutor.submit(() -> db(ctx).historyDao().delete(entity));
    }

    public static void clearAll(Context ctx) {
        db(ctx).historyDao().deleteAll();
    }

    // Convenience async insert with explicit source
    public static Future<Long> insertWithSourceAsync(Context ctx, String imageId, String label, float confidence, long latency, float safeScore, float violenceScore, long timestamp, String source) {
        HistoryEntity e = new HistoryEntity(imageId, label, confidence, latency, safeScore, violenceScore, timestamp, source);
        return insertAsync(ctx, e);
    }

    public static Future<HistoryEntity> findByImageIdAsync(Context ctx, String imageId) {
        return dbExecutor.submit(() -> db(ctx).historyDao().findByImageId(imageId));
    }

    public static void updateServerResultAsync(Context ctx, String imageId, String sLabel, float sConf, float sSafe, float sViol, float sLat, String sModel, String sVer, float p0, float pTeacher, long tMs) {
        dbExecutor.submit(() -> {
            db(ctx).historyDao().updateServerResult(imageId, sLabel, sConf, sSafe, sViol, sLat, sModel, sVer, p0, pTeacher, tMs);
            return null;
        });
    }
}
