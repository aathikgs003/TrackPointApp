package com.example.trackpoint;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.example.trackpoint.network.TokenManager;
import com.example.trackpoint.network.dto.StudentAdminDto;
import com.example.trackpoint.repository.TrackPointRepository;

import java.util.List;

public class MyProfile extends AppCompatActivity {

    ImageView btnBack;
    Button btnLogout, btnChangePassword;
    TextView tvAdminName, tvProfileName, tvProfileEmail, tvProfileDepartment, tvProfilePhone;
    TrackPointRepository repository;
    TokenManager tokenManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_my_profile);

        repository = TrackPointRepository.getInstance(this);
        tokenManager = TokenManager.getInstance(this);

        btnBack = findViewById(R.id.btnBack);
        btnLogout = findViewById(R.id.btnLogout);
        btnChangePassword = findViewById(R.id.btnChangePassword);

        tvAdminName = findViewById(R.id.tvAdminName);
        tvProfileName = findViewById(R.id.tvProfileName);
        tvProfileEmail = findViewById(R.id.tvProfileEmail);
        tvProfileDepartment = findViewById(R.id.tvProfileDepartment);
        tvProfilePhone = findViewById(R.id.tvProfilePhone);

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
        loadProfileData();
    }

    private void loadProfileData() {
        SharedPreferences sessionPrefs = getSharedPreferences("SessionPrefs", MODE_PRIVATE);
        String adminId = tokenManager.getUserId();
        if (adminId == null || adminId.isEmpty()) {
            adminId = sessionPrefs.getString("logged_in_admin_id", sessionPrefs.getString("logged_in_user_id", ""));
        }
        final String targetAdminId = adminId;
        final String targetAdminName = tokenManager.getUserName() != null ? tokenManager.getUserName() : sessionPrefs.getString("logged_in_admin_name", "");

        // Fetch Student Admin profile directly from Neon PostgreSQL Database
        repository.getStudentAdmin(targetAdminId, new TrackPointRepository.RepositoryCallback<StudentAdminDto>() {
            @Override
            public void onSuccess(StudentAdminDto sa) {
                if (sa != null) {
                    updateUI(sa);
                } else {
                    fetchAllStudentAdminsFallback(targetAdminId, targetAdminName);
                }
            }

            @Override
            public void onError(Exception e) {
                fetchAllStudentAdminsFallback(targetAdminId, targetAdminName);
            }
        });
    }

    private void fetchAllStudentAdminsFallback(final String targetId, final String targetName) {
        repository.getAllStudentAdmins(new TrackPointRepository.RepositoryCallback<List<StudentAdminDto>>() {
            @Override
            public void onSuccess(List<StudentAdminDto> admins) {
                if (admins != null && !admins.isEmpty()) {
                    for (StudentAdminDto sa : admins) {
                        if (targetId.equalsIgnoreCase(sa.getAdminId()) || targetName.equalsIgnoreCase(sa.getName()) || targetId.equalsIgnoreCase(sa.getEmail())) {
                            updateUI(sa);
                            return;
                        }
                    }
                    updateUI(admins.get(0));
                }
            }

            @Override
            public void onError(Exception e) {
                // Keep current UI state if offline
            }
        });
    }

    private void updateUI(StudentAdminDto sa) {
        if (sa == null) return;
        if (tvAdminName != null) tvAdminName.setText(sa.getName());
        if (tvProfileName != null) tvProfileName.setText(sa.getName());
        if (tvProfileEmail != null) tvProfileEmail.setText(sa.getEmail());
        if (tvProfilePhone != null) tvProfilePhone.setText(sa.getPhone());
        if (tvProfileDepartment != null) tvProfileDepartment.setText(sa.getDepartment() + " Department");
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

        Intent intent = new Intent(MyProfile.this, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
