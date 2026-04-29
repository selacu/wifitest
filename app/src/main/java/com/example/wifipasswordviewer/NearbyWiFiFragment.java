package com.example.wifipasswordviewer;

import android.Manifest;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.net.wifi.ScanResult;
import android.net.wifi.WifiManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.ActivityCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class NearbyWiFiFragment extends Fragment {

    private RecyclerView recyclerView;
    private WiFiAdapter adapter;
    private List<ScanResult> wifiList;
    private WifiManager wifiManager;
    private ProgressBar progressBar;
    private TextView tvStatus;
    private BroadcastReceiver wifiScanReceiver;
    private Handler handler;

    private static final int PERMISSION_REQUEST_CODE = 1002;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_nearby_wifi, container, false);
        
        recyclerView = view.findViewById(R.id.recyclerView);
        progressBar = view.findViewById(R.id.progressBar);
        tvStatus = view.findViewById(R.id.tvStatus);

        wifiManager = (WifiManager) requireContext().getApplicationContext().getSystemService(Context.WIFI_SERVICE);
        wifiList = new ArrayList<>();
        adapter = new WiFiAdapter(wifiList);
        handler = new Handler(Looper.getMainLooper());

        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        recyclerView.setAdapter(adapter);

        setupWifiScanReceiver();
        checkPermissionsAndStartScan();
        
        return view;
    }

    private void setupWifiScanReceiver() {
        wifiScanReceiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                boolean success = intent.getBooleanExtra(WifiManager.EXTRA_RESULTS_UPDATED, false);
                if (success) {
                    scanSuccess();
                } else {
                    scanFailure();
                }
            }
        };
    }

    private void checkPermissionsAndStartScan() {
        if (ActivityCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED ||
            ActivityCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_WIFI_STATE) != PackageManager.PERMISSION_GRANTED) {
            
            requestPermissions(new String[]{
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_WIFI_STATE
            }, PERMISSION_REQUEST_CODE);
        } else {
            startWifiScan();
        }
    }

    private void startWifiScan() {
        progressBar.setVisibility(View.VISIBLE);
        tvStatus.setText(R.string.scanning);

        if (!wifiManager.isWifiEnabled()) {
            wifiManager.setWifiEnabled(true);
        }

        IntentFilter intentFilter = new IntentFilter();
        intentFilter.addAction(WifiManager.SCAN_RESULTS_AVAILABLE_ACTION);
        requireContext().registerReceiver(wifiScanReceiver, intentFilter);

        boolean success = wifiManager.startScan();
        if (!success) {
            scanFailure();
        }
    }

    private void scanSuccess() {
        if (ActivityCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            return;
        }

        List<ScanResult> results = wifiManager.getScanResults();
        wifiList.clear();
        
        if (results != null && !results.isEmpty()) {
            wifiList.addAll(results);
            tvStatus.setVisibility(View.GONE);
        } else {
            tvStatus.setText(R.string.no_wifi_found);
            tvStatus.setVisibility(View.VISIBLE);
        }

        adapter.notifyDataSetChanged();
        progressBar.setVisibility(View.GONE);

        try {
            requireContext().unregisterReceiver(wifiScanReceiver);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void scanFailure() {
        progressBar.setVisibility(View.GONE);
        tvStatus.setText("扫描失败，请重试");
        tvStatus.setVisibility(View.VISIBLE);

        try {
            requireContext().unregisterReceiver(wifiScanReceiver);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == PERMISSION_REQUEST_CODE) {
            boolean allGranted = true;
            for (int result : grantResults) {
                if (result != PackageManager.PERMISSION_GRANTED) {
                    allGranted = false;
                    break;
                }
            }
            if (allGranted) {
                startWifiScan();
            } else {
                Toast.makeText(requireContext(), R.string.permission_denied, Toast.LENGTH_SHORT).show();
                tvStatus.setText(R.string.permission_denied);
            }
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        try {
            requireContext().unregisterReceiver(wifiScanReceiver);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private class WiFiAdapter extends RecyclerView.Adapter<WiFiAdapter.ViewHolder> {

        private List<ScanResult> wifiList;

        public WiFiAdapter(List<ScanResult> wifiList) {
            this.wifiList = wifiList;
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_wifi, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            ScanResult result = wifiList.get(position);
            holder.tvSsid.setText(result.SSID != null ? result.SSID : "未知网络");
            holder.tvSignal.setText(getString(R.string.signal_strength) + ": " + calculateSignalStrength(result.level));
            holder.tvSecurity.setText(getSecurityType(result));
        }

        @Override
        public int getItemCount() {
            return wifiList.size();
        }

        private String calculateSignalStrength(int level) {
            if (level > -50) {
                return "极强";
            } else if (level > -60) {
                return "强";
            } else if (level > -70) {
                return "中";
            } else if (level > -80) {
                return "弱";
            } else {
                return "极弱";
            }
        }

        private String getSecurityType(ScanResult result) {
            String capabilities = result.capabilities;
            if (capabilities.contains("WPA3")) {
                return "WPA3";
            } else if (capabilities.contains("WPA2")) {
                return "WPA2";
            } else if (capabilities.contains("WPA")) {
                return "WPA";
            } else if (capabilities.contains("WEP")) {
                return "WEP";
            } else {
                return "开放式（不安全）";
            }
        }

        public class ViewHolder extends RecyclerView.ViewHolder {
            TextView tvSsid;
            TextView tvSignal;
            TextView tvSecurity;

            public ViewHolder(@NonNull View itemView) {
                super(itemView);
                tvSsid = itemView.findViewById(R.id.tvSsid);
                tvSignal = itemView.findViewById(R.id.tvSignal);
                tvSecurity = itemView.findViewById(R.id.tvSecurity);
            }
        }
    }
}
