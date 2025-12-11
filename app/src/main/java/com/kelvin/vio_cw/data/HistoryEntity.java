package com.kelvin.vio_cw.data;

import androidx.room.Entity;
import androidx.room.PrimaryKey;
import androidx.room.Ignore;

@Entity(tableName = "history")
public class HistoryEntity {
    @PrimaryKey(autoGenerate = true)
    public long id;

    // client/local fields
    public String imageId; // correlation id for local <-> server
    public String label;
    public float confidence;
    public long latency;
    public float safeScore;
    public float violenceScore;

    // server/teacher fields (nullable defaults)
    public String serverLabel;
    public float serverConfidence;
    public float serverSafe;
    public float serverViol;
    public float serverLatency;
    // new fields from server
    public String serverModel;
    public String serverModelVersion;
    public float serverProb0;
    public float serverProbTeacher;
    public long totalInferenceMs;

    public long timestamp;
    public String source; // "local" or "server" -- indicates origin of primary row

    @Ignore
    public HistoryEntity(String imageId, String label, float confidence, long latency,
                         float safeScore, float violenceScore, long timestamp) {
        this(imageId, label, confidence, latency, safeScore, violenceScore, timestamp, "local");
    }

    @Ignore
    public HistoryEntity(String imageId, String label, float confidence, long latency,
                         float safeScore, float violenceScore, long timestamp, String source) {
        this.imageId = imageId;
        this.label = label;
        this.confidence = confidence;
        this.latency = latency;
        this.safeScore = safeScore;
        this.violenceScore = violenceScore;
        this.timestamp = timestamp;
        this.source = source;
        this.serverLabel = null;
        this.serverConfidence = 0f;
        this.serverSafe = 0f;
        this.serverViol = 0f;
        this.serverLatency = 0f;
        this.serverModel = null;
        this.serverModelVersion = null;
        this.serverProb0 = 0f;
        this.serverProbTeacher = 0f;
        this.totalInferenceMs = 0L;
    }

    // Public no-arg constructor for Room
    public HistoryEntity() {
        // initialize defaults
        this.imageId = null;
        this.label = "";
        this.confidence = 0f;
        this.latency = 0L;
        this.safeScore = 0f;
        this.violenceScore = 0f;
        this.serverLabel = null;
        this.serverConfidence = 0f;
        this.serverSafe = 0f;
        this.serverViol = 0f;
        this.serverLatency = 0f;
        this.serverModel = null;
        this.serverModelVersion = null;
        this.serverProb0 = 0f;
        this.serverProbTeacher = 0f;
        this.totalInferenceMs = 0L;
        this.timestamp = System.currentTimeMillis();
        this.source = "local";
    }
}
