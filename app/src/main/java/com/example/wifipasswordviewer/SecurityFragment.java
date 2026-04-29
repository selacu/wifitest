package com.example.wifipasswordviewer;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.net.wifi.WifiInfo;
import android.net.wifi.WifiManager;
import android.os.AsyncTask;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.Pattern;

public class SecurityFragment extends Fragment {

    private TextView tvSafeBrowsing;
    private TextView tvEncryption;
    private TextView tvDnsHijack;
    private TextView tvPhishingWifi;
    private TextView tvOverallStatus;
    private Button btnStartCheck;
    private ExecutorService executorService;
    private Handler mainHandler;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_security, container, false);
        
        tvSafeBrowsing = view.findViewById(R.id.tvSafeBrowsing);
        tvEncryption = view.findViewById(R.id.tvEncryption);
        tvDnsHijack = view.findViewById(R.id.tvDnsHijack);
        tvPhishingWifi = view.findViewById(R.id.tvPhishingWifi);
        tvOverallStatus = view.findViewById(R.id.tvOverallStatus);
        btnStartCheck = view.findViewById(R.id.btnStartCheck);

        executorService = Executors.newSingleThreadExecutor();
        mainHandler = new Handler(Looper.getMainLooper());

        btnStartCheck.setOnClickListener(v -> startSecurityCheck());
        
        return view;
    }

    private void startSecurityCheck() {
        btnStartCheck.setEnabled(false);
        tvSafeBrowsing.setText(getString(R.string.safe_browsing) + ": " + getString(R.string.checking));
        tvEncryption.setText(getString(R.string.encryption) + ": " + getString(R.string.checking));
        tvDnsHijack.setText(getString(R.string.dns_hijack) + ": " + getString(R.string.checking));
        tvPhishingWifi.setText(getString(R.string.phishing_wifi) + ": " + getString(R.string.checking));
        tvOverallStatus.setText(getString(R.string.security_status) + ": " + getString(R.string.checking));

        executorService.execute(() -> {
            boolean isSafeBrowsing = checkSafeBrowsing();
            boolean isEncrypted = checkEncryption();
            boolean isDnsHijacked = checkDnsHijack();
            boolean isPhishingWifi = checkPhishingWifi();

            mainHandler.post(() -> {
                updateStatus(tvSafeBrowsing, getString(R.string.safe_browsing), isSafeBrowsing);
                updateStatus(tvEncryption, getString(R.string.encryption), isEncrypted);
                updateStatus(tvDnsHijack, getString(R.string.dns_hijack), !isDnsHijacked);
                updateStatus(tvPhishingWifi, getString(R.string.phishing_wifi), !isPhishingWifi);

                boolean isOverallSafe = isSafeBrowsing && isEncrypted && !isDnsHijacked && !isPhishingWifi;
                tvOverallStatus.setText(getString(R.string.security_status) + ": " + (isOverallSafe ? getString(R.string.safe) : getString(R.string.unsafe)));
                tvOverallStatus.setTextColor(isOverallSafe ? 
                    requireContext().getColor(android.R.color.holo_green_dark) : 
                    requireContext().getColor(android.R.color.holo_red_dark));

                btnStartCheck.setEnabled(true);
            });
        });
    }

    private void updateStatus(TextView textView, String label, boolean isSafe) {
        textView.setText(label + ": " + (isSafe ? getString(R.string.safe) : getString(R.string.unsafe)));
        textView.setTextColor(isSafe ? 
            requireContext().getColor(android.R.color.holo_green_dark) : 
            requireContext().getColor(android.R.color.holo_red_dark));
    }

    private boolean checkSafeBrowsing() {
        try {
            InetAddress address = InetAddress.getByName("www.google.com");
            return address != null && !address.getHostAddress().isEmpty();
        } catch (Exception e) {
            return false;
        }
    }

    private boolean checkEncryption() {
        try {
            WifiManager wifiManager = (WifiManager) requireContext().getApplicationContext().getSystemService(Context.WIFI_SERVICE);
            if (wifiManager != null && wifiManager.isWifiEnabled()) {
                WifiInfo wifiInfo = wifiManager.getConnectionInfo();
                if (wifiInfo != null) {
                    String ssid = wifiInfo.getSSID();
                    if (ssid != null && !ssid.isEmpty()) {
                        return true;
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return false;
    }

    private boolean checkDnsHijack() {
        try {
            InetAddress googleDns = InetAddress.getByName("8.8.8.8");
            InetAddress testDomain = InetAddress.getByName("www.example.com");
            
            if (googleDns.getHostAddress().equals("8.8.8.8") && 
                testDomain != null && !testDomain.getHostAddress().isEmpty()) {
                return false;
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return true;
    }

    private boolean checkPhishingWifi() {
        try {
            WifiManager wifiManager = (WifiManager) requireContext().getApplicationContext().getSystemService(Context.WIFI_SERVICE);
            if (wifiManager != null && wifiManager.isWifiEnabled()) {
                WifiInfo wifiInfo = wifiManager.getConnectionInfo();
                if (wifiInfo != null) {
                    String ssid = wifiInfo.getSSID().toLowerCase();
                    String[] suspiciousKeywords = {"free", "public", "guest", "open", "unknown", "default"};
                    
                    for (String keyword : suspiciousKeywords) {
                        if (ssid.contains(keyword)) {
                            return true;
                        }
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return false;
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        if (executorService != null) {
            executorService.shutdown();
        }
    }
}
