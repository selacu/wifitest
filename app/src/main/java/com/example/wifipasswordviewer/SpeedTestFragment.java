package com.example.wifipasswordviewer;

import android.os.AsyncTask;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class SpeedTestFragment extends Fragment {

    private TextView tvDownloadSpeed;
    private TextView tvUploadSpeed;
    private TextView tvPing;
    private ProgressBar progressBar;
    private Button btnStartTest;
    private ExecutorService executorService;
    private Handler mainHandler;

    private static final String TEST_FILE_URL = "https://speed.cloudflare.com/__down?bytes=10000000";
    private static final String PING_TEST_URL = "https://www.google.com";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_speed_test, container, false);
        
        tvDownloadSpeed = view.findViewById(R.id.tvDownloadSpeed);
        tvUploadSpeed = view.findViewById(R.id.tvUploadSpeed);
        tvPing = view.findViewById(R.id.tvPing);
        progressBar = view.findViewById(R.id.progressBar);
        btnStartTest = view.findViewById(R.id.btnStartTest);

        executorService = Executors.newSingleThreadExecutor();
        mainHandler = new Handler(Looper.getMainLooper());

        btnStartTest.setOnClickListener(v -> startSpeedTest());
        
        return view;
    }

    private void startSpeedTest() {
        btnStartTest.setEnabled(false);
        progressBar.setVisibility(View.VISIBLE);
        tvDownloadSpeed.setText(getString(R.string.download_speed) + ": 测试中...");
        tvUploadSpeed.setText(getString(R.string.upload_speed) + ": 测试中...");
        tvPing.setText(getString(R.string.ping) + ": 测试中...");

        executorService.execute(() -> {
            try {
                // 测试延迟
                final long pingTime = testPing();
                mainHandler.post(() -> tvPing.setText(getString(R.string.ping) + ": " + pingTime + " ms"));

                // 测试下载速度
                final double downloadSpeed = testDownloadSpeed();
                mainHandler.post(() -> tvDownloadSpeed.setText(getString(R.string.download_speed) + ": " + String.format("%.2f", downloadSpeed) + " Mbps"));

                // 上传速度测试（简化版，实际项目中需要服务器支持）
                mainHandler.post(() -> tvUploadSpeed.setText(getString(R.string.upload_speed) + ": 需要服务器支持"));

            } catch (Exception e) {
                mainHandler.post(() -> {
                    tvDownloadSpeed.setText(getString(R.string.download_speed) + ": 测试失败");
                    tvUploadSpeed.setText(getString(R.string.upload_speed) + ": 测试失败");
                    tvPing.setText(getString(R.string.ping) + ": 测试失败");
                });
            } finally {
                mainHandler.post(() -> {
                    progressBar.setVisibility(View.GONE);
                    btnStartTest.setEnabled(true);
                });
            }
        });
    }

    private long testPing() {
        long startTime = System.currentTimeMillis();
        try {
            URL url = new URL(PING_TEST_URL);
            HttpURLConnection connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("HEAD");
            connection.setConnectTimeout(5000);
            connection.setReadTimeout(5000);
            connection.connect();
            int responseCode = connection.getResponseCode();
            connection.disconnect();
            return System.currentTimeMillis() - startTime;
        } catch (IOException e) {
            return -1;
        }
    }

    private double testDownloadSpeed() {
        try {
            URL url = new URL(TEST_FILE_URL);
            HttpURLConnection connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("GET");
            connection.setConnectTimeout(10000);
            connection.setReadTimeout(30000);
            
            long startTime = System.currentTimeMillis();
            InputStream inputStream = connection.getInputStream();
            byte[] buffer = new byte[8192];
            int bytesRead;
            long totalBytesRead = 0;
            
            while ((bytesRead = inputStream.read(buffer)) != -1) {
                totalBytesRead += bytesRead;
            }
            
            inputStream.close();
            connection.disconnect();
            
            long endTime = System.currentTimeMillis();
            long timeTaken = endTime - startTime;
            
            if (timeTaken == 0) return 0;
            
            // 计算Mbps (Megabits per second)
            double speedMbps = (totalBytesRead * 8.0) / (timeTaken * 1000.0);
            return speedMbps;
            
        } catch (IOException e) {
            return -1;
        }
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        if (executorService != null) {
            executorService.shutdown();
        }
    }
}
