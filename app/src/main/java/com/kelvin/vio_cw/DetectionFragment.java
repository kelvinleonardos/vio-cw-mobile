package com.kelvin.vio_cw;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.AssetFileDescriptor;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import org.tensorflow.lite.Interpreter;

import java.io.ByteArrayOutputStream;
import java.io.FileInputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.MappedByteBuffer;
import java.nio.channels.FileChannel;
import java.util.Arrays;
import java.util.Locale;
import java.util.UUID;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import okhttp3.logging.HttpLoggingInterceptor;

import org.json.JSONException;
import org.json.JSONObject;

public class DetectionFragment extends Fragment {

    private static final int REQUEST_IMAGE_PICK = 100;
    private static final int REQUEST_PERMISSION_CODE = 102;

    private ImageView imageView;
    private Button btnSelect, btnAnalyze;
    // table cells for local and server results
    private TextView textResultStatus;
    private TextView localLabel, localConf, localLat;
    private TextView serverLabel, serverConf, serverLat;
    private View rowServer;
    private ProgressBar progressEscalate;
    private Bitmap selectedBitmap;
    private Interpreter tflite;

    private static final int IMG_SIZE = 224;
    private static final float[] MEAN = {0.485f, 0.456f, 0.406f};
    private static final float[] STD = {0.229f, 0.224f, 0.225f};

    // Escalation config
    private static final float ESCALATION_THRESHOLD = 0.80f; // send to server when student confidence < threshold
    private OkHttpClient httpClient;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_detection, container, false);

        imageView = view.findViewById(R.id.imageView);
        btnSelect = view.findViewById(R.id.buttonSelectImage);
        btnAnalyze = view.findViewById(R.id.buttonAnalyze);
        // status above results
        textResultStatus = view.findViewById(R.id.textResultStatus);
        // local cells
        localLabel = view.findViewById(R.id.localLabel);
        localConf = view.findViewById(R.id.localConf);
        localLat = view.findViewById(R.id.localLat);
        // server cells
        serverLabel = view.findViewById(R.id.serverLabel);
        serverConf = view.findViewById(R.id.serverConf);
        serverLat = view.findViewById(R.id.serverLat);
        rowServer = view.findViewById(R.id.rowServer);
        progressEscalate = view.findViewById(R.id.progressEscalate);

        try {
            tflite = new Interpreter(loadModelFile("model_fp16.tflite"));
            textResultStatus.setText("Model ready.");
            rowServer.setVisibility(View.GONE);
        } catch (IOException e) {
            textResultStatus.setText("Model failed: " + e.getMessage());
        }

        // Initialize OkHttpClient with logging for debugging
        HttpLoggingInterceptor logging = new HttpLoggingInterceptor(message -> Log.d("HTTP", message));
        logging.setLevel(HttpLoggingInterceptor.Level.BODY);
        httpClient = new OkHttpClient.Builder().addInterceptor(logging).build();

        btnSelect.setOnClickListener(v -> {
            if (checkPermission()) openImagePicker();
            else requestPermission();
        });

        btnAnalyze.setOnClickListener(v -> {
            if (selectedBitmap != null) runInference(false);
            else Toast.makeText(getContext(), "Select an image first.", Toast.LENGTH_SHORT).show();
        });
        // Long-press analyze to force escalation to server (debug)
        btnAnalyze.setOnLongClickListener(v -> {
            if (selectedBitmap != null) {
                runInference(true);
            } else {
                Toast.makeText(getContext(), "Select an image first.", Toast.LENGTH_SHORT).show();
            }
            return true;
        });

        // Check Server button for debugging
        view.findViewById(R.id.buttonCheckServer).setOnClickListener(v -> {
            String healthUrl = getString(R.string.escalation_server_url) + "/health";
            Log.d("ESCALATE", "Manual health check -> " + healthUrl);
            Request req = new Request.Builder().url(healthUrl).get().build();
            httpClient.newCall(req).enqueue(new Callback() {
                @Override
                public void onFailure(Call call, IOException e) {
                    Log.w("ESCALATE", "manual health check failed: " + e.getMessage());
                    requireActivity().runOnUiThread(() -> Toast.makeText(getContext(), "Health check failed: " + e.getMessage(), Toast.LENGTH_LONG).show());
                }

                @Override
                public void onResponse(Call call, Response response) throws IOException {
                    String body = response.body() != null ? response.body().string() : "";
                    Log.d("ESCALATE", "manual health check response code=" + response.code() + " body=" + body);
                    requireActivity().runOnUiThread(() -> Toast.makeText(getContext(), "Health: " + response.code() + " body=" + body, Toast.LENGTH_LONG).show());
                }
            });
        });

        return view;
    }

    private boolean checkPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
            return ContextCompat.checkSelfPermission(requireContext(),
                    Manifest.permission.READ_MEDIA_IMAGES) == PackageManager.PERMISSION_GRANTED;
        else
            return ContextCompat.checkSelfPermission(requireContext(),
                    Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED;
    }

    private void requestPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
            ActivityCompat.requestPermissions(requireActivity(),
                    new String[]{Manifest.permission.READ_MEDIA_IMAGES}, REQUEST_PERMISSION_CODE);
        else
            ActivityCompat.requestPermissions(requireActivity(),
                    new String[]{Manifest.permission.READ_EXTERNAL_STORAGE}, REQUEST_PERMISSION_CODE);
    }

    private void openImagePicker() {
        Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        startActivityForResult(intent, REQUEST_IMAGE_PICK);
    }

    @Override
    public void onActivityResult(int req, int res, @Nullable Intent data) {
        super.onActivityResult(req, res, data);
        if (res == getActivity().RESULT_OK && data != null && req == REQUEST_IMAGE_PICK) {
            Uri uri = data.getData();
            try {
                selectedBitmap = MediaStore.Images.Media.getBitmap(requireActivity().getContentResolver(), uri);
                selectedBitmap = Bitmap.createScaledBitmap(selectedBitmap, IMG_SIZE, IMG_SIZE, true);
                imageView.setImageBitmap(selectedBitmap);
                btnAnalyze.setEnabled(true);
            } catch (IOException e) {
                Toast.makeText(getContext(), "Image load failed.", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private MappedByteBuffer loadModelFile(String filename) throws IOException {
        AssetFileDescriptor fd = requireContext().getAssets().openFd(filename);
        FileInputStream inputStream = new FileInputStream(fd.getFileDescriptor());
        FileChannel channel = inputStream.getChannel();
        long startOffset = fd.getStartOffset();
        long declaredLength = fd.getDeclaredLength();
        return channel.map(FileChannel.MapMode.READ_ONLY, startOffset, declaredLength);
    }

    private void runInference(boolean forceEscalate) {
        ByteBuffer input = preprocess(selectedBitmap);
        float[][] output = new float[1][2];
        long start = System.nanoTime();
        tflite.run(input, output);
        long end = System.nanoTime();

        float latencyMs = (end - start) / 1e6f;
        float[] logits = output[0];

        float exp0 = (float) Math.exp(logits[0]);
        float exp1 = (float) Math.exp(logits[1]);
        float safe = exp0 / (exp0 + exp1);
        float viol = exp1 / (exp0 + exp1);

        String label = viol > safe ? "Violence" : "Safe";
        float conf = Math.max(safe, viol);

        // Show immediate local prediction
        requireActivity().runOnUiThread(() -> {
            // clear status once a real local prediction is shown
            textResultStatus.setText("");
            localLabel.setText(label);
            // show probability of the detected class only
            localConf.setText(String.format(Locale.US, "%.2f", conf));
            localLat.setText(String.format(Locale.US, "%.0f", latencyMs));
            rowServer.setVisibility(View.GONE);
            progressEscalate.setVisibility(View.GONE);
        });

        Log.d("HASIL DETEKSI", Arrays.toString(logits));
        Log.d("ESCALATE_DECISION", "conf=" + conf + " force=" + forceEscalate + " threshold=" + ESCALATION_THRESHOLD);

        // Create a stable imageId for this analysis so we can match server result back
        String imageId = UUID.randomUUID().toString();

        // If confidence below threshold, escalate to teacher model server
        if (forceEscalate || conf < ESCALATION_THRESHOLD) {
            // Persist the local result immediately so the history shows both local and later server entries
            HistoryRepository.insertWithImageId(requireContext(), imageId, label, conf, latencyMs, safe, viol, "local");
            // notify history UI to refresh
            requireActivity().sendBroadcast(new Intent("com.kelvin.vio_cw.ACTION_HISTORY_UPDATED"));
            // show progress and keep local result visible
            requireActivity().runOnUiThread(() -> {
                progressEscalate.setVisibility(View.VISIBLE);
                rowServer.setVisibility(View.GONE);
                Toast.makeText(getContext(), "Escalating to server...", Toast.LENGTH_SHORT).show();
            });
            escalateToServer(selectedBitmap, imageId, label.equals("Violence") ? 1 : 0, conf, "student_model_local", latencyMs);
        } else {
            // Normal path: store student prediction in history
            HistoryRepository.insertWithImageId(requireContext(), imageId, label, conf, latencyMs, safe, viol, "local");
            // notify history UI to refresh
            requireActivity().sendBroadcast(new Intent("com.kelvin.vio_cw.ACTION_HISTORY_UPDATED"));
            requireActivity().runOnUiThread(() -> {
                progressEscalate.setVisibility(View.GONE);
                rowServer.setVisibility(View.GONE);
            });

            // Send local-only log to server /log so server can record the sample
            sendLocalLog(imageId, label.equals("Violence") ? 1 : 0, conf, latencyMs);
        }
    }

    private byte[] bitmapToJpegBytes(Bitmap bmp) {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        bmp.compress(Bitmap.CompressFormat.JPEG, 90, baos);
        return baos.toByteArray();
    }

    private void escalateToServer(Bitmap bmp, String imageId, int studentLabel, float studentProb, String studentModel, float clientTimeMs) {
        // Prepare server URLs
        String baseUrl = getString(R.string.escalation_server_url);
        String postUrl = baseUrl + "/escalate";
        String apiKey = getString(R.string.escalation_api_key);

        // Directly send POST to /escalate (avoid extra /health preflight on every escalation)
        byte[] imgBytes = bitmapToJpegBytes(bmp);
        RequestBody imgBody = RequestBody.create(MediaType.parse("image/jpeg"), imgBytes);

        MultipartBody.Builder mb = new MultipartBody.Builder().setType(MultipartBody.FORM)
                .addFormDataPart("image_id", imageId)
                .addFormDataPart("student_label", Integer.toString(studentLabel))
                .addFormDataPart("student_prob", Float.toString(studentProb))
                .addFormDataPart("student_model", studentModel)
                .addFormDataPart("client_time_ms", Float.toString(clientTimeMs))
                .addFormDataPart("image", "image.jpg", imgBody);

        RequestBody requestBody = mb.build();

        Request req = new Request.Builder()
                .url(postUrl)
                .addHeader("X-API-Key", apiKey)
                .post(requestBody)
                .build();

        Log.d("ESCALATE", "Sending escalate request to: " + postUrl + " image size=" + imgBytes.length);
        requireActivity().runOnUiThread(() -> Toast.makeText(getContext(), "Escalate request sent", Toast.LENGTH_SHORT).show());

        httpClient.newCall(req).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                Log.w("ESCALATE", "failed to contact server: " + e.getMessage());
                requireActivity().runOnUiThread(() -> Toast.makeText(getContext(), "Escalate failed: " + e.getMessage(), Toast.LENGTH_LONG).show());
                // fallback: we already saved the local result in runInference; just hide progress and keep local visible
                requireActivity().runOnUiThread(() -> {
                    progressEscalate.setVisibility(View.GONE);
                    rowServer.setVisibility(View.GONE);
                });
            }

            @Override
            public void onResponse(Call call, Response response) throws IOException {
                if (!response.isSuccessful()) {
                    Log.w("ESCALATE", "server returned error: " + response.code());
                    requireActivity().runOnUiThread(() -> {
                        progressEscalate.setVisibility(View.GONE);
                        rowServer.setVisibility(View.GONE);
                        // show error in status line
                        textResultStatus.setText(String.format("Server error: %s (code %d)", response.message(), response.code()));
                        localConf.setText(String.format(Locale.US, "%.2f", studentProb));
                        localLat.setText(String.format(Locale.US, "%.0f", clientTimeMs));
                    });
                    return;
                }

                String body = response.body() != null ? response.body().string() : "";
                try {
                    JSONObject o = new JSONObject(body);
                    int labelTeacher = o.optInt("label_teacher", -1);
                    float probTeacher = (float) o.optDouble("prob_teacher", 0.0);
                    float prob0 = (float) o.optDouble("prob_0", 0.0);
                    // server may not include prob_1; compute or read from prob_teacher
                    float prob1 = (float) o.optDouble("prob_1", o.optDouble("prob_teacher", 0.0));
                    // confidence for the teacher predicted class
                    float confidenceTeacher = (labelTeacher == 1) ? prob1 : prob0;
                    float latencyServerMs = (float) o.optDouble("latency_server_ms", 0.0);
                    String modelTeacher = o.optString("model_teacher", "");
                    String modelVersion = o.optString("model_version", "");
                    long totalInferenceMs = Math.round(o.optDouble("total_inference_ms", latencyServerMs));

                    // Update existing local history row with server (teacher) result
                    String teacherLabelStr = labelTeacher == 1 ? "Violence" : "Safe";
                    HistoryRepository.updateServerResult(requireContext(), imageId, teacherLabelStr, confidenceTeacher, prob0, prob1, latencyServerMs, modelTeacher, modelVersion, prob0, probTeacher, totalInferenceMs);
                    // notify history UI to refresh so updated server data appears in History screen
                    requireActivity().sendBroadcast(new Intent("com.kelvin.vio_cw.ACTION_HISTORY_UPDATED"));

                    requireActivity().runOnUiThread(() -> {
                        progressEscalate.setVisibility(View.GONE);
                        rowServer.setVisibility(View.VISIBLE);
                        serverLabel.setText(teacherLabelStr);
                        // show probability of the predicted class from teacher
                        serverConf.setText(String.format(Locale.US, "%.2f", confidenceTeacher));
                        serverLat.setText(String.format(Locale.US, "%.0f", latencyServerMs));
                        // clear status since we have a server result
                        textResultStatus.setText("");
                    });
                } catch (JSONException e) {
                    Log.w("ESCALATE", "bad json: " + e.getMessage());
                    requireActivity().runOnUiThread(() -> {
                        progressEscalate.setVisibility(View.GONE);
                        rowServer.setVisibility(View.GONE);
                        textResultStatus.setText("Bad server response");
                        localConf.setText(String.format(Locale.US, "%.2f", studentProb));
                        localLat.setText(String.format(Locale.US, "%.0f", clientTimeMs));
                    });
                }
            }
        });
    }

    // send a local-only log to the server /log endpoint (non-escalated predictions)
    private void sendLocalLog(String imageId, int studentLabel, float studentProb, float clientTimeMs) {
        String url = getString(R.string.escalation_server_url) + "/log";
        String apiKey = getString(R.string.escalation_api_key);
        JSONObject payload = new JSONObject();
        try {
            payload.put("image_id", imageId);
            payload.put("student_label", studentLabel);
            payload.put("student_prob", studentProb);
            payload.put("client_time_ms", clientTimeMs);
            payload.put("student_model", "student_model_local");
        } catch (JSONException e) {
            Log.w("ESCALATE", "failed to build local log json: " + e.getMessage());
            return;
        }

        RequestBody body = RequestBody.create(MediaType.parse("application/json; charset=utf-8"), payload.toString());
        Request req = new Request.Builder()
                .url(url)
                .addHeader("X-API-Key", apiKey)
                .post(body)
                .build();

        httpClient.newCall(req).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                Log.w("ESCALATE", "failed to send local log: " + e.getMessage());
            }

            @Override
            public void onResponse(Call call, Response response) throws IOException {
                String respBody = response.body() != null ? response.body().string() : "";
                Log.d("ESCALATE", "local log response code=" + response.code() + " body=" + respBody);
            }
        });
    }

    private ByteBuffer preprocess(Bitmap bitmap) {
        ByteBuffer buf = ByteBuffer.allocateDirect(4 * 3 * IMG_SIZE * IMG_SIZE);
        buf.order(ByteOrder.nativeOrder());
        int[] pixels = new int[IMG_SIZE * IMG_SIZE];
        bitmap.getPixels(pixels, 0, IMG_SIZE, 0, 0, IMG_SIZE, IMG_SIZE);

        // R
        for (int i = 0; i < IMG_SIZE * IMG_SIZE; i++) {
            int r = (pixels[i] >> 16) & 0xFF;
            buf.putFloat(((r / 255f) - MEAN[0]) / STD[0]);
        }
        // G
        for (int i = 0; i < IMG_SIZE * IMG_SIZE; i++) {
            int g = (pixels[i] >> 8) & 0xFF;
            buf.putFloat(((g / 255f) - MEAN[1]) / STD[1]);
        }
        // B
        for (int i = 0; i < IMG_SIZE * IMG_SIZE; i++) {
            int b = pixels[i] & 0xFF;
            buf.putFloat(((b / 255f) - MEAN[2]) / STD[2]);
        }

        return buf;
    }
}
