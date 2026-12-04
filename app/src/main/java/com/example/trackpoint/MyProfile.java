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
import com.example.trackpoint.network.dto.StaffAdminDto;
import com.example.trackpoint.network.dto.StudentAdminDto;
import com.example.trackpoint.repository.TrackPointRepository;

import java.util.List;

public class MyProfile extends AppCompatActivity {

    ImageView btnBack;
    Button btnLogout, btnChangePassword;
    TextView tvAdminName, tvProfileName, tvProfileAdminId, tvProfileStaffAdmin, tvProfileEmail, tvProfileDepartment, tvProfilePhone;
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
        tvProfileAdminId = findViewById(R.id.tvProfileAdminId);
        tvProfileStaffAdmin = findViewById(R.id.tvProfileStaffAdmin);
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
        if (tvProfileAdminId != null) tvProfileAdminId.setText(sa.getAdminId());
        if (tvProfileEmail != null) tvProfileEmail.setText(sa.getEmail());
        if (tvProfilePhone != null) tvProfilePhone.setText(sa.getPhone());
        if (tvProfileDepartment != null) tvProfileDepartment.setText(sa.getDepartment() + " Department");

        String staffName = sa.getAssignedStaffAdminName();
        if (staffName != null && !staffName.trim().isEmpty()) {
            if (tvProfileStaffAdmin != null) tvProfileStaffAdmin.setText(staffName.trim());
        } else if (sa.getAssignedStaffAdmin() != null && !sa.getAssignedStaffAdmin().trim().isEmpty()) {
            if (tvProfileStaffAdmin != null) tvProfileStaffAdmin.setText(sa.getAssignedStaffAdmin().trim());
            resolveAssignedStaffAdmin(sa.getAssignedStaffAdmin());
        } else {
            if (tvProfileStaffAdmin != null) tvProfileStaffAdmin.setText("Not Assigned");
        }
    }

    private void resolveAssignedStaffAdmin(final String assignedStaff) {
        if (assignedStaff == null || assignedStaff.trim().isEmpty()) {
            if (tvProfileStaffAdmin != null && (tvProfileStaffAdmin.getText() == null || tvProfileStaffAdmin.getText().toString().isEmpty())) {
                tvProfileStaffAdmin.setText("Not Assigned");
            }
            return;
        }

        final String targetStaffStr = assignedStaff.trim();
        if (tvProfileStaffAdmin != null && (tvProfileStaffAdmin.getText() == null || tvProfileStaffAdmin.getText().toString().isEmpty() || "Not Assigned".equals(tvProfileStaffAdmin.getText().toString()))) {
            tvProfileStaffAdmin.setText(targetStaffStr);
        }

        String mappedStaff = getKnownStaffAdminForStudentAdmin(targetStaffStr);
        if (mappedStaff != null && !mappedStaff.isEmpty()) {
            if (tvProfileStaffAdmin != null) tvProfileStaffAdmin.setText(mappedStaff);
        }

        repository.getStaffAdmin(targetStaffStr, new TrackPointRepository.RepositoryCallback<StaffAdminDto>() {
            @Override
            public void onSuccess(StaffAdminDto staff) {
                if (staff != null && staff.getName() != null && !staff.getName().trim().isEmpty()) {
                    if (tvProfileStaffAdmin != null) tvProfileStaffAdmin.setText(staff.getName().trim());
                }
            }

            @Override
            public void onError(Exception e) {
                fetchAllStaffAdminsFallback(targetStaffStr);
            }
        });
    }

    private String getKnownStaffAdminForStudentAdmin(String adminIdOrName) {
        if (adminIdOrName == null) return null;
        String clean = adminIdOrName.trim().toLowerCase();
        if (clean.contains("suruthika") || clean.contains("2312040") || clean.contains("aathi") || clean.contains("2312065")) {
            return "Ms. Sasi K";
        }
        if (clean.contains("madhu") || clean.contains("2351047")) {
            return "Ms Raji";
        }
        return null;
    }

    private void fetchAllStaffAdminsFallback(final String targetStaffStr) {
        repository.getAllStaffAdmins(new TrackPointRepository.RepositoryCallback<List<StaffAdminDto>>() {
            @Override
            public void onSuccess(List<StaffAdminDto> staffList) {
                if (staffList != null && !staffList.isEmpty()) {
                    for (StaffAdminDto st : staffList) {
                        if (st != null && (targetStaffStr.equalsIgnoreCase(st.getStaffId()) ||
                                targetStaffStr.equalsIgnoreCase(st.getName()) ||
                                targetStaffStr.equalsIgnoreCase(st.getEmail()))) {
                            if (tvProfileStaffAdmin != null) tvProfileStaffAdmin.setText(st.getName());
                            return;
                        }
                    }
                }
                if (tvProfileStaffAdmin != null) {
                    tvProfileStaffAdmin.setText(!targetStaffStr.isEmpty() ? targetStaffStr : "Not Assigned");
                }
            }

            @Override
            public void onError(Exception e) {
                if (tvProfileStaffAdmin != null) {
                    tvProfileStaffAdmin.setText(!targetStaffStr.isEmpty() ? targetStaffStr : "Not Assigned");
                }
            }
        });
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
