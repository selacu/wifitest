package com.example.wifipasswordviewer;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.provider.MediaStore;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.zxing.BinaryBitmap;
import com.google.zxing.ChecksumException;
import com.google.zxing.FormatException;
import com.google.zxing.LuminanceSource;
import com.google.zxing.NotFoundException;
import com.google.zxing.RGBLuminanceSource;
import com.google.zxing.Reader;
import com.google.zxing.Result;
import com.google.zxing.common.HybridBinarizer;
import com.google.zxing.qrcode.QRCodeReader;

import java.io.InputStream;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class PasswordFragment extends Fragment {

    private TextView tvWifiName;
    private TextView tvWifiPassword;
    private ActivityResultLauncher<Intent> pickImageLauncher;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_password, container, false);
        
        Button btnSelectImage = view.findViewById(R.id.btnSelectImage);
        tvWifiName = view.findViewById(R.id.tvWifiName);
        tvWifiPassword = view.findViewById(R.id.tvWifiPassword);

        pickImageLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                        try {
                            InputStream inputStream = requireActivity().getContentResolver().openInputStream(result.getData().getData());
                            Bitmap bitmap = BitmapFactory.decodeStream(inputStream);
                            parseQRCode(bitmap);
                        } catch (Exception e) {
                            Toast.makeText(requireContext(), "读取图片失败: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                        }
                    }
                }
        );

        btnSelectImage.setOnClickListener(v -> openGallery());
        
        return view;
    }

    private void openGallery() {
        Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        intent.setType("image/*");
        pickImageLauncher.launch(intent);
    }

    private void parseQRCode(Bitmap bitmap) {
        int[] intArray = new int[bitmap.getWidth() * bitmap.getHeight()];
        bitmap.getPixels(intArray, 0, bitmap.getWidth(), 0, 0, bitmap.getWidth(), bitmap.getHeight());

        LuminanceSource source = new RGBLuminanceSource(bitmap.getWidth(), bitmap.getHeight(), intArray);
        BinaryBitmap binaryBitmap = new BinaryBitmap(new HybridBinarizer(source));

        Reader reader = new QRCodeReader();
        try {
            Result result = reader.decode(binaryBitmap);
            String qrContent = result.getText();
            parseWiFiQRCode(qrContent);
        } catch (NotFoundException e) {
            Toast.makeText(requireContext(), "未找到二维码", Toast.LENGTH_SHORT).show();
        } catch (ChecksumException e) {
            Toast.makeText(requireContext(), "二维码校验失败", Toast.LENGTH_SHORT).show();
        } catch (FormatException e) {
            Toast.makeText(requireContext(), "二维码格式错误", Toast.LENGTH_SHORT).show();
        }
    }

    private void parseWiFiQRCode(String qrContent) {
        if (!qrContent.startsWith("WIFI:")) {
            Toast.makeText(requireContext(), "不是有效的WiFi二维码", Toast.LENGTH_SHORT).show();
            return;
        }

        String ssid = extractValue(qrContent, "S:");
        String password = extractValue(qrContent, "P:");

        tvWifiName.setText(getString(R.string.wifi_name) + ": " + ssid);
        tvWifiPassword.setText(getString(R.string.wifi_password) + ": " + password);
    }

    private String extractValue(String content, String prefix) {
        Pattern pattern = Pattern.compile(prefix + "([^;]*)");
        Matcher matcher = pattern.matcher(content);
        if (matcher.find()) {
            return matcher.group(1);
        }
        return "";
    }
}
