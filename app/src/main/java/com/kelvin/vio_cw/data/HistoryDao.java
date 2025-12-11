package com.kelvin.vio_cw.data;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Delete;
import androidx.room.Update;

import java.util.List;

@Dao
public interface HistoryDao {
    @Query("SELECT * FROM history ORDER BY timestamp DESC")
    List<HistoryEntity> getAll();

    @Insert
    long insert(HistoryEntity entry);

    @Update
    int update(HistoryEntity entry);

    @Delete
    int delete(HistoryEntity entry);

    @Query("DELETE FROM history")
    void deleteAll();

    @Query("SELECT * FROM history WHERE imageId = :imageId LIMIT 1")
    HistoryEntity findByImageId(String imageId);

    @Query("UPDATE history SET serverLabel = :sLabel, serverConfidence = :sConf, serverSafe = :sSafe, serverViol = :sViol, serverLatency = :sLat, serverModel = :sModel, serverModelVersion = :sVer, serverProb0 = :p0, serverProbTeacher = :pTeacher, totalInferenceMs = :tMs, source = 'server' WHERE imageId = :imageId")
    void updateServerResult(String imageId, String sLabel, float sConf, float sSafe, float sViol, float sLat, String sModel, String sVer, float p0, float pTeacher, long tMs);
}
