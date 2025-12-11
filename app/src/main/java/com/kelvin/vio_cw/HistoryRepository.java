package com.kelvin.vio_cw;

import android.content.Context;
import com.kelvin.vio_cw.data.AppDatabase;

import java.util.List;
import java.util.UUID;

public class HistoryRepository {
    public static void insert(Context ctx, String label, float conf, float latency, float safe, float viol) {
        insert(ctx, label, conf, latency, safe, viol, "local");
    }

    public static void insert(Context ctx, String label, float conf, float latency, float safe, float viol, String source) {
        // Backward-compatible simple insert without imageId. Create a random imageId.
        String imageId = UUID.randomUUID().toString();
        insertWithImageId(ctx, imageId, label, conf, latency, safe, viol, source);
    }

    public static void insertWithImageId(Context ctx, String imageId, String label, float conf, float latency, float safe, float viol, String source) {
        // convert latency (ms float) to rounded long to match DB schema
        long latencyMs = Math.round(latency);
        long ts = System.currentTimeMillis();
        com.kelvin.vio_cw.data.HistoryRepository.insertWithSourceAsync(ctx, imageId, label, conf, latencyMs, safe, viol, ts, source);
    }

    public static List<com.kelvin.vio_cw.data.HistoryEntity> loadAll(Context ctx) {
        return com.kelvin.vio_cw.data.HistoryRepository.loadAll(ctx);
    }

    public static void clearAll(Context ctx) {
        // run delete on background thread
        new Thread(() -> AppDatabase.getInstance(ctx).historyDao().deleteAll()).start();
    }

    // Expose update and delete wrappers for full CRUD. These accept a data-layer entity.
    public static void update(Context ctx, com.kelvin.vio_cw.data.HistoryEntity entity) {
        com.kelvin.vio_cw.data.HistoryRepository.updateAsync(ctx, entity);
    }

    public static void delete(Context ctx, com.kelvin.vio_cw.data.HistoryEntity entity) {
        com.kelvin.vio_cw.data.HistoryRepository.deleteAsync(ctx, entity);
    }

    public static void updateServerResult(Context ctx, String imageId, String sLabel, float sConf, float sSafe, float sViol, float sLat, String sModel, String sModelVersion, float p0, float pTeacher, long totalMs) {
        com.kelvin.vio_cw.data.HistoryRepository.updateServerResultAsync(ctx, imageId, sLabel, sConf, sSafe, sViol, sLat, sModel, sModelVersion, p0, pTeacher, totalMs);
    }
}
