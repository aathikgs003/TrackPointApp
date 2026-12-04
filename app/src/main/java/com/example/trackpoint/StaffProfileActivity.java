package com.example.trackpoint;

import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.WindowCompat;

import com.example.trackpoint.network.TokenManager;
import com.example.trackpoint.network.dto.StaffAdminDto;
import com.example.trackpoint.repository.TrackPointRepository;

import java.util.List;

public class StaffProfileActivity extends AppCompatActivity {

    ImageView btnBack;
    Button btnLogout, btnChangePassword;
    TextView tvStaffName, tvStaffRole, tvStaffFullName, tvStaffId, tvStaffEmail, tvStaffDepartment, tvStaffPhone;
    TrackPointRepository repository;
    TokenManager tokenManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        getWindow().setStatusBarColor(Color.parseColor("#4935B8"));
        WindowCompat.getInsetsController(
                getWindow(),
                getWindow().getDecorView()
        ).setAppearanceLightStatusBars(false);

        setContentView(R.layout.activity_staff_profile);

        repository = TrackPointRepository.getInstance(this);
        tokenManager = TokenManager.getInstance(this);

        btnBack = findViewById(R.id.btnBack);
        btnLogout = findViewById(R.id.btnLogout);
        btnChangePassword = findViewById(R.id.btnChangePassword);

        tvStaffName = findViewById(R.id.tvStaffName);
        tvStaffRole = findViewById(R.id.tvStaffRole);
        tvStaffFullName = findViewById(R.id.tvStaffFullName);
        tvStaffId = findViewById(R.id.tvStaffId);
        tvStaffEmail = findViewById(R.id.tvStaffEmail);
        tvStaffDepartment = findViewById(R.id.tvStaffDepartment);
        tvStaffPhone = findViewById(R.id.tvStaffPhone);

        btnBack.setOnClickListener(v -> finish());

        if (btnChangePassword != null) {
            btnChangePassword.setOnClickListener(v -> ChangePasswordDialogHelper.showChangePasswordDialog(this));
        }

        if (btnLogout != null) {
            btnLogout.setOnClickListener(v -> showLogoutDialog());
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadStaffProfile();
    }

    private void loadStaffProfile() {
        SharedPreferences sessionPrefs = getSharedPreferences("SessionPrefs", MODE_PRIVATE);
        String staffId = tokenManager.getUserId();
        if (staffId == null || staffId.isEmpty()) {
            staffId = sessionPrefs.getString("logged_in_staff_id", sessionPrefs.getString("logged_in_email", ""));
        }

        final String targetIdOrEmail = staffId;

        // Query Staff Admin directly from Neon PostgreSQL Database
        repository.getStaffAdmin(targetIdOrEmail, new TrackPointRepository.RepositoryCallback<StaffAdminDto>() {
            @Override
            public void onSuccess(StaffAdminDto staff) {
                if (staff != null) {
                    updateUI(staff);
                } else {
                    fetchAllStaffAdminsFallback(targetIdOrEmail);
                }
            }

            @Override
            public void onError(Exception e) {
                fetchAllStaffAdminsFallback(targetIdOrEmail);
            }
        });
    }

    private void fetchAllStaffAdminsFallback(final String targetIdOrEmail) {
        repository.getAllStaffAdmins(new TrackPointRepository.RepositoryCallback<List<StaffAdminDto>>() {
            @Override
            public void onSuccess(List<StaffAdminDto> staffList) {
                if (staffList != null && !staffList.isEmpty()) {
                    for (StaffAdminDto st : staffList) {
                        if (targetIdOrEmail.equalsIgnoreCase(st.getStaffId()) || targetIdOrEmail.equalsIgnoreCase(st.getEmail())) {
                            updateUI(st);
                            return;
                        }
                    }
                    updateUI(staffList.get(0));
                }
            }

            @Override
            public void onError(Exception e) {
                // Keep current UI state if offline
            }
        });
    }

    private void updateUI(StaffAdminDto staff) {
        if (staff == null) return;
        if (tvStaffName != null) tvStaffName.setText(staff.getName());
        if (tvStaffFullName != null) tvStaffFullName.setText(staff.getName());
        if (tvStaffId != null) tvStaffId.setText(staff.getStaffId());
        if (tvStaffEmail != null) tvStaffEmail.setText(staff.getEmail());
        if (tvStaffDepartment != null) tvStaffDepartment.setText(staff.getDepartment());
        if (tvStaffPhone != null) tvStaffPhone.setText(staff.getPhone());
    }

    private void showLogoutDialog() {
        new AlertDialog.Builder(this)
                .setTitle("Logout Confirmation")
                .setMessage("Are you sure you want to logout?")
                .setPositiveButton("Yes", (dialog, which) -> performLogout())
                .setNegativeButton("No", (dialog, which) -> dialog.dismiss())
                .show();
    }

    private void performLogout() {
        String refreshToken = tokenManager.getRefreshToken();
        repository.logout(refreshToken, null);
        tokenManager.clearSession(this);
        com.example.trackpoint.network.ApiClient.resetInstance();

        Intent intent = new Intent(StaffProfileActivity.this, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
