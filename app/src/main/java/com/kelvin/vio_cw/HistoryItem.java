package com.kelvin.vio_cw;

public class HistoryItem {
    String label;
    float conf, latency, safe, viol;
    String serverLabel;
    float serverConf, serverSafe, serverViol, serverLatency;
    long time;
    String source; // "local" or "server"
    String imageId;

    // new server metadata
    String serverModel;
    String serverModelVersion;
    float serverProb0;
    float serverProbTeacher;
    long totalInferenceMs;

    public HistoryItem(String label, float conf, float latency, float safe, float viol, long time, String source, String imageId,
                       String serverLabel, float serverConf, float serverSafe, float serverViol, float serverLatency,
                       String serverModel, String serverModelVersion, float serverProb0, float serverProbTeacher, long totalInferenceMs) {
        this.label = label;
        this.conf = conf;
        this.latency = latency;
        this.safe = safe;
        this.viol = viol;
        this.serverLabel = serverLabel;
        this.serverConf = serverConf;
        this.serverSafe = serverSafe;
        this.serverViol = serverViol;
        this.serverLatency = serverLatency;
        this.time = time;
        this.source = source;
        this.imageId = imageId;
        this.serverModel = serverModel;
        this.serverModelVersion = serverModelVersion;
        this.serverProb0 = serverProb0;
        this.serverProbTeacher = serverProbTeacher;
        this.totalInferenceMs = totalInferenceMs;
    }
}
