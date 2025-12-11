package com.kelvin.vio_cw;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class HistoryAdapter extends RecyclerView.Adapter<HistoryAdapter.ViewHolder> {
    private final List<HistoryItem> list;

    public HistoryAdapter(List<HistoryItem> list) {
        this.list = list;
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView textLabel, textDate, textSourceBadge;
        TextView textLocalLabel, textLocalProb, textLocalLat;
        View serverCard;
        TextView textServerLabel, textServerProb, textServerLat;
        TextView textTotalTime;

        ViewHolder(View v) {
            super(v);
            textLabel = v.findViewById(R.id.textLabel);
            textDate = v.findViewById(R.id.textDate);
            textSourceBadge = v.findViewById(R.id.textSourceBadge);

            textLocalLabel = v.findViewById(R.id.textLocalLabel);
            textLocalProb = v.findViewById(R.id.textLocalProb);
            textLocalLat = v.findViewById(R.id.textLocalLat);

            serverCard = v.findViewById(R.id.serverCard);
            textServerLabel = v.findViewById(R.id.textServerLabel);
            textServerProb = v.findViewById(R.id.textServerProb);
            textServerLat = v.findViewById(R.id.textServerLat);

            textTotalTime = v.findViewById(R.id.textTotalTime);
        }
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup p, int viewType) {
        return new ViewHolder(LayoutInflater.from(p.getContext())
                .inflate(R.layout.item_history, p, false));
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder h, int pos) {
        HistoryItem it = list.get(pos);
        String shortId = "";
        if (it.imageId != null) {
            try {
                shortId = it.imageId.length() >= 6 ? it.imageId.substring(0, 6) : it.imageId;
            } catch (Exception ignored) {
                shortId = it.imageId;
            }
        }
        // final label: prefer serverLabel if available
        String finalLabel = (it.serverLabel != null && !it.serverLabel.isEmpty()) ? it.serverLabel : it.label;
        // Defensive sanitization: ensure no control/zero-width chars and trim whitespace
        if (finalLabel == null) finalLabel = "-";
        finalLabel = finalLabel.trim().replaceAll("\\p{C}", ""); // remove control chars
        // Do NOT append shortId to avoid stray characters shown after label
        h.textLabel.setText(finalLabel);

        // Local fields
        h.textLocalLabel.setText(it.label);
        h.textLocalProb.setText(String.format(Locale.US, "%.2f", it.conf));
        h.textLocalLat.setText(String.format(Locale.US, "%.0f", it.latency));

        // Server fields
        if (it.serverLabel != null && !it.serverLabel.isEmpty()) {
            h.serverCard.setVisibility(View.VISIBLE);
            h.textServerLabel.setText(it.serverLabel);
            h.textServerProb.setText(String.format(Locale.US, "%.2f", it.serverConf));
            h.textServerLat.setText(String.format(Locale.US, "%.0f", it.serverLatency));
        } else {
            h.serverCard.setVisibility(View.GONE);
            h.textServerLabel.setText("");
            h.textServerProb.setText("");
            h.textServerLat.setText("");
        }

        // Total time: prefer server-provided totalInferenceMs if set (non-zero), else sum local+server
        long totalMs = (it.totalInferenceMs > 0L) ? it.totalInferenceMs : Math.round(it.latency + (it.serverLatency > 0.0f ? it.serverLatency : 0.0f));
        h.textTotalTime.setText(String.format(Locale.US, "%.0f", (float) totalMs));

        h.textDate.setText(new SimpleDateFormat("dd/MM HH:mm", Locale.US)
                .format(new Date(it.time)));

        String src = it.source == null ? "local" : it.source;
        h.textSourceBadge.setText(src.equals("server") ? "SERVER" : "LOCAL");
        if (src.equals("server")) {
            h.textSourceBadge.setBackgroundColor(Color.parseColor("#FF7043")); // orange/red
            h.textSourceBadge.setTextColor(Color.WHITE);
        } else {
            h.textSourceBadge.setBackgroundColor(Color.parseColor("#4CAF50")); // green
            h.textSourceBadge.setTextColor(Color.WHITE);
        }
    }

    @Override
    public int getItemCount() {
        return list.size();
    }
}
