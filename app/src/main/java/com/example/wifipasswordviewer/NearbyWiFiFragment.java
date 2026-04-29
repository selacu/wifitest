package com.example.wifipasswordviewer;

import android.Manifest;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.net.wifi.ScanResult;
import android.net.wifi.WifiManager;
import android.os.Build;
import android.os.Bundle;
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
    private boolean isReceiverRegistered = false;

    private static final int PERMISSION_REQUEST_CODE = 1002;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_nearby_wifi, container, false);
        
        recyclerView = view.findViewById(R.id.recyclerView);
        progressBar = view.findViewById(R.id.progressBar);
        tvStatus = view.findViewById(R.id.tvStatus);

        Context context = getContext();
        if (context != null) {
            wifiManager = (WifiManager) context.getApplicationContext().getSystemService(Context.WIFI_SERVICE);
        }
        
        wifiList = new ArrayList<>();
        adapter = new WiFiAdapter(wifiList);

        if (context != null) {
            recyclerView.setLayoutManager(new LinearLayoutManager(context));
        }
        recyclerView.setAdapter(adapter);

        setupWifiScanReceiver();
        
        return view;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        checkPermissionsAndStartScan();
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
        Context context = getContext();
        if (context == null) {
            return;
        }

        if (ActivityCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED ||
            ActivityCompat.checkSelfPermission(context, Manifest.permission.ACCESS_WIFI_STATE) != PackageManager.PERMISSION_GRANTED ||
            ActivityCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            
            requestPermissions(new String[]{
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION,
                Manifest.permission.ACCESS_WIFI_STATE
            }, PERMISSION_REQUEST_CODE);
        } else {
            startWifiScan();
        }
    }

    private void startWifiScan() {
        Context context = getContext();
        if (context == null || wifiManager == null) {
            return;
        }

        progressBar.setVisibility(View.VISIBLE);
        tvStatus.setText(R.string.scanning);
        tvStatus.setVisibility(View.VISIBLE);

        try {
            if (!wifiManager.isWifiEnabled()) {
                Toast.makeText(context, "请先开启WiFi", Toast.LENGTH_SHORT).show();
                progressBar.setVisibility(View.GONE);
                tvStatus.setText("请先开启WiFi");
                return;
            }

            IntentFilter intentFilter = new IntentFilter();
            intentFilter.addAction(WifiManager.SCAN_RESULTS_AVAILABLE_ACTION);
            
            if (!isReceiverRegistered) {
                context.registerReceiver(wifiScanReceiver, intentFilter);
                isReceiverRegistered = true;
            }

            boolean success = wifiManager.startScan();
            if (!success) {
                scanFailure();
            }
        } catch (Exception e) {
            e.printStackTrace();
            scanFailure();
        }
    }

    private void scanSuccess() {
        Context context = getContext();
        if (context == null || wifiManager == null) {
            return;
        }

        if (ActivityCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            return;
        }

        try {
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
        } catch (Exception e) {
            e.printStackTrace();
            tvStatus.setText("获取WiFi列表失败");
            tvStatus.setVisibility(View.VISIBLE);
        } finally {
            progressBar.setVisibility(View.GONE);
            unregisterReceiver();
        }
    }

    private void scanFailure() {
        progressBar.setVisibility(View.GONE);
        tvStatus.setText("扫描失败，请重试");
        tvStatus.setVisibility(View.VISIBLE);
        unregisterReceiver();
    }

    private void unregisterReceiver() {
        Context context = getContext();
        if (context != null && isReceiverRegistered && wifiScanReceiver != null) {
            try {
                context.unregisterReceiver(wifiScanReceiver);
                isReceiverRegistered = false;
            } catch (Exception e) {
                e.printStackTrace();
            }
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
                Context context = getContext();
                if (context != null) {
                    Toast.makeText(context, R.string.permission_denied, Toast.LENGTH_SHORT).show();
                }
                tvStatus.setText(R.string.permission_denied);
                tvStatus.setVisibility(View.VISIBLE);
            }
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        unregisterReceiver();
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
            try {
                ScanResult result = wifiList.get(position);
                if (result != null) {
                    String ssid = result.SSID;
                    holder.tvSsid.setText((ssid != null && !ssid.isEmpty()) ? ssid : "隐藏网络");
                    holder.tvSignal.setText(getString(R.string.signal_strength) + ": " + calculateSignalStrength(result.level));
                    holder.tvSecurity.setText(getSecurityType(result));
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }

        @Override
        public int getItemCount() {
            return wifiList != null ? wifiList.size() : 0;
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
            if (result == null || result.capabilities == null) {
                return "未知";
            }
            
            String capabilities = result.capabilities;
            if (capabilities.contains("WPA3")) {
                return "WPA3 (安全)";
            } else if (capabilities.contains("WPA2")) {
                return "WPA2 (安全)";
            } else if (capabilities.contains("WPA")) {
                return "WPA (较安全)";
            } else if (capabilities.contains("WEP")) {
                return "WEP (不安全)";
            } else {
                return "开放式 (不安全)";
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
