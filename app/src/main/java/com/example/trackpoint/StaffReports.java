package com.example.trackpoint;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.widget.ImageView;
import android.widget.LinearLayout;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.WindowCompat;

public class StaffReports extends AppCompatActivity {

    private ImageView btnBack;
    private LinearLayout cardAttendanceReport;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        getWindow().setStatusBarColor(Color.parseColor("#4935B8"));
        WindowCompat.getInsetsController(
                getWindow(),
                getWindow().getDecorView()
        ).setAppearanceLightStatusBars(false);

        setContentView(R.layout.activity_staff_reports);

        btnBack = findViewById(R.id.btnBack);
        cardAttendanceReport = findViewById(R.id.cardAttendanceReport);

        btnBack.setOnClickListener(v -> finish());

        cardAttendanceReport.setOnClickListener(v -> {
            startActivity(new Intent(StaffReports.this, StaffAttendanceReport.class));
        });
    }
}
