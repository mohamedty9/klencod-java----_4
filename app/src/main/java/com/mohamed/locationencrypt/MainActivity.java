package com.mohamed.locationencrypt;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.widget.Button;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    private static final int PERMISSION_REQUEST_CODE = 100;

    private TextView tvStatus;
    private TextView tvEncrypted;
    private Button btnStart;
    private Button btnStop;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        tvStatus    = findViewById(R.id.tvStatus);
        tvEncrypted = findViewById(R.id.tvEncrypted);
        btnStart    = findViewById(R.id.btnStart);
        btnStop     = findViewById(R.id.btnStop);

        btnStart.setOnClickListener(v -> checkAndRequestPermissions());

        btnStop.setOnClickListener(v -> {
            stopService(new Intent(this, LocationEncryptorService.class));
            tvStatus.setText("الحالة: متوقف");
            tvEncrypted.setText("—");
            btnStart.setEnabled(true);
            btnStop.setEnabled(false);
        });

        // استقبال الموقع المشفر من الخدمة
        LocationEncryptorService.setCallback((layer, encrypted) ->
            runOnUiThread(() -> {
                tvStatus.setText("الحالة: يعمل ✓  |  الطبقة: " + layer + "/30");
                tvEncrypted.setText(encrypted);
            })
        );
    }

    // ─── طلب الصلاحيات ───────────────────────────────────────────────────────

    private void checkAndRequestPermissions() {
        List<String> needed = new ArrayList<>();

        // موقع دقيق
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED)
            needed.add(Manifest.permission.ACCESS_FINE_LOCATION);

        // موقع تقريبي
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION)
                != PackageManager.PERMISSION_GRANTED)
            needed.add(Manifest.permission.ACCESS_COARSE_LOCATION);

        // إشعارات (Android 13+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED)
                needed.add(Manifest.permission.POST_NOTIFICATIONS);
        }

        if (!needed.isEmpty()) {
            ActivityCompat.requestPermissions(this,
                    needed.toArray(new String[0]),
                    PERMISSION_REQUEST_CODE);
        } else {
            requestBackgroundLocationIfNeeded();
        }
    }

    private void requestBackgroundLocationIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            if (ContextCompat.checkSelfPermission(this,
                    Manifest.permission.ACCESS_BACKGROUND_LOCATION)
                    != PackageManager.PERMISSION_GRANTED) {

                Toast.makeText(this,
                        "اختر 'السماح دائماً' للموقع في الخلفية",
                        Toast.LENGTH_LONG).show();

                ActivityCompat.requestPermissions(this,
                        new String[]{Manifest.permission.ACCESS_BACKGROUND_LOCATION},
                        PERMISSION_REQUEST_CODE + 1);
                return;
            }
        }
        startEncryptorService();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode,
                                           @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);

        if (requestCode == PERMISSION_REQUEST_CODE) {
            boolean allGranted = true;
            for (int r : grantResults)
                if (r != PackageManager.PERMISSION_GRANTED) { allGranted = false; break; }

            if (allGranted)
                requestBackgroundLocationIfNeeded();
            else
                Toast.makeText(this, "بعض الصلاحيات مرفوضة — قد يتأثر الأداء", Toast.LENGTH_LONG).show();

        } else if (requestCode == PERMISSION_REQUEST_CODE + 1) {
            startEncryptorService();
        }
    }

    // ─── تشغيل الخدمة ────────────────────────────────────────────────────────

    private void startEncryptorService() {
        Intent intent = new Intent(this, LocationEncryptorService.class);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            startForegroundService(intent);
        else
            startService(intent);

        tvStatus.setText("الحالة: يعمل...");
        btnStart.setEnabled(false);
        btnStop.setEnabled(true);
    }
}
