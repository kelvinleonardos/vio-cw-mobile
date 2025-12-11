package com.kelvin.vio_cw;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.kelvin.vio_cw.data.HistoryEntity;

import java.util.ArrayList;
import java.util.List;

public class HistoryFragment extends Fragment {

    private static final String TAG = "HistoryFragment";

    private RecyclerView recyclerView;
    private HistoryAdapter adapter;
    private Button btnClear;
    private BroadcastReceiver updateReceiver;
    private boolean receiverRegistered = false;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View v = inflater.inflate(R.layout.fragment_history, container, false);

        recyclerView = v.findViewById(R.id.recyclerHistory);
        btnClear = v.findViewById(R.id.buttonClear);

        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        adapter = new HistoryAdapter(new ArrayList<>());
        recyclerView.setAdapter(adapter);

        btnClear.setOnClickListener(view -> clearHistoryAsync());

        loadHistoryAsync();

        // register receiver to refresh when detection fragment broadcasts updates
        updateReceiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                loadHistoryAsync();
            }
        };
        try {
            if (getActivity() != null) {
                getActivity().registerReceiver(updateReceiver, new IntentFilter("com.kelvin.vio_cw.ACTION_HISTORY_UPDATED"));
                receiverRegistered = true;
            }
        } catch (Exception ex) {
            Log.w(TAG, "failed to register receiver", ex);
        }

        return v;
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        try {
            if (receiverRegistered && getActivity() != null) {
                getActivity().unregisterReceiver(updateReceiver);
                receiverRegistered = false;
            }
        } catch (Exception ignored) {
            Log.w(TAG, "failed to unregister receiver", ignored);
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        // setiap kali fragment kembali tampil, muat ulang history
        loadHistoryAsync();
    }

    private void loadHistoryAsync() {
        new Thread(() -> {
            try {
                List<HistoryEntity> rows = com.kelvin.vio_cw.data.HistoryRepository.loadAll(requireContext());
                if (rows == null) rows = new ArrayList<>();
                List<HistoryItem> items = new ArrayList<>();
                for (HistoryEntity e : rows) {
                    items.add(new HistoryItem(
                            e.label,
                            e.confidence,
                            e.latency,
                            e.safeScore,
                            e.violenceScore,
                            e.timestamp,
                            e.source == null ? "local" : e.source,
                            e.imageId,
                            e.serverLabel,
                            e.serverConfidence,
                            e.serverSafe,
                            e.serverViol,
                            e.serverLatency,
                            e.serverModel,
                            e.serverModelVersion,
                            e.serverProb0,
                            e.serverProbTeacher,
                            e.totalInferenceMs
                    ));
                }
                requireActivity().runOnUiThread(() -> {
                    try {
                        adapter = new HistoryAdapter(items);
                        recyclerView.setAdapter(adapter);
                    } catch (Exception ex) {
                        Log.e(TAG, "failed to set adapter", ex);
                        Toast.makeText(getContext(), "Failed to load history", Toast.LENGTH_SHORT).show();
                    }
                });
            } catch (Exception ex) {
                Log.e(TAG, "error loading history", ex);
                requireActivity().runOnUiThread(() -> Toast.makeText(getContext(), "Error loading history: " + ex.getMessage(), Toast.LENGTH_LONG).show());
            }
        }).start();
    }

    private void clearHistoryAsync() {
        new Thread(() -> {
            try {
                com.kelvin.vio_cw.data.HistoryRepository.clearAll(requireContext());
                requireActivity().runOnUiThread(() -> {
                    adapter = new HistoryAdapter(new ArrayList<>());
                    recyclerView.setAdapter(adapter);
                });
            } catch (Exception ex) {
                Log.e(TAG, "failed to clear history", ex);
                requireActivity().runOnUiThread(() -> Toast.makeText(getContext(), "Failed to clear history", Toast.LENGTH_SHORT).show());
            }
        }).start();
    }
}
