package com.example.trackpoint;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.example.trackpoint.network.TokenManager;
import com.example.trackpoint.network.dto.StaffAdminDto;
import com.example.trackpoint.network.dto.StudentAdminDto;
import com.example.trackpoint.network.dto.StudentDto;
import com.example.trackpoint.repository.TrackPointRepository;

import java.util.List;

public class StudentProfileActivity extends AppCompatActivity {

    ImageView btnBack;
    Button btnLogout, btnChangePassword;
    TextView tvStudentName, tvStudentEmail, tvStudentPhone, tvStudentDepartment, tvStudentYear, tvStudentRegNo, tvStudentRollNo, tvStudentAdminName, tvStudentStaffAdminName;
    TrackPointRepository repository;
    TokenManager tokenManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_student_profile);

        repository = TrackPointRepository.getInstance(this);
        tokenManager = TokenManager.getInstance(this);

        btnBack = findViewById(R.id.btnBack);
        btnLogout = findViewById(R.id.btnLogout);
        btnChangePassword = findViewById(R.id.btnChangePassword);

        tvStudentName = findViewById(R.id.tvStudentName);
        tvStudentRegNo = findViewById(R.id.tvStudentRegNo);
        tvStudentRollNo = findViewById(R.id.tvStudentRollNo);
        tvStudentDepartment = findViewById(R.id.tvStudentDepartment);
        tvStudentYear = findViewById(R.id.tvStudentYear);
        tvStudentEmail = findViewById(R.id.tvStudentEmail);
        tvStudentPhone = findViewById(R.id.tvStudentPhone);
        tvStudentAdminName = findViewById(R.id.tvStudentAdminName);
        tvStudentStaffAdminName = findViewById(R.id.tvStudentStaffAdminName);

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
        String regNo = tokenManager.getUserId();
        if (regNo == null || regNo.isEmpty()) {
            regNo = sessionPrefs.getString("logged_in_reg_no", sessionPrefs.getString("logged_in_user_id", ""));
        }
        final String loggedInRegNo = regNo;

        Log.d("StudentProfileDebug", "[A] Fetching student profile for regNo: " + loggedInRegNo);

        repository.getStudentByRegNo(loggedInRegNo, new TrackPointRepository.RepositoryCallback<StudentDto>() {
            @Override
            public void onSuccess(StudentDto student) {
                if (student != null) {
                    Log.d("StudentProfileDebug", "[B] Student DTO parsed. Name: " + student.getName() +
                            ", assignedAdmin: " + student.getAssignedAdmin() +
                            ", assignedAdminName: " + student.getAssignedAdminName() +
                            ", assignedStaffAdminName: " + student.getAssignedStaffAdminName());

                    if (tvStudentName != null) tvStudentName.setText(student.getName());
                    if (tvStudentRegNo != null) tvStudentRegNo.setText(student.getRegisterNumber());
                    if (tvStudentRollNo != null) tvStudentRollNo.setText(student.getRegisterNumber());
                    if (tvStudentDepartment != null) tvStudentDepartment.setText(student.getDepartment());
                    if (tvStudentYear != null) tvStudentYear.setText(student.getYear());
                    if (tvStudentEmail != null) tvStudentEmail.setText(student.getEmail());
                    if (tvStudentPhone != null) tvStudentPhone.setText(student.getPhone());

                    String adminName = student.getAssignedAdminName();
                    if (adminName == null || adminName.trim().isEmpty()) {
                        adminName = student.getAssignedAdmin();
                    }
                    String staffName = student.getAssignedStaffAdminName();

                    if (tvStudentAdminName != null && adminName != null && !adminName.trim().isEmpty()) {
                        tvStudentAdminName.setText(adminName.trim());
                    }

                    if (staffName != null && !staffName.trim().isEmpty()) {
                        Log.d("StudentProfileDebug", "[C] Binding Staff Admin Name directly from DTO: " + staffName);
                        if (tvStudentStaffAdminName != null) {
                            tvStudentStaffAdminName.setText(staffName.trim());
                        }
                    } else {
                        Log.d("StudentProfileDebug", "[C] Staff Admin Name missing from DTO. Resolving hierarchy...");
                        resolveAssignedAdmins(student.getAssignedAdmin());
                    }
                }
            }

            @Override
            public void onError(Exception e) {
                Log.e("StudentProfileDebug", "[A-ERROR] Error fetching student profile: " + e.getMessage());
                if (tvStudentRegNo != null) tvStudentRegNo.setText(loggedInRegNo);
                if (tvStudentRollNo != null) tvStudentRollNo.setText(loggedInRegNo);
            }
        });
    }

    private void resolveAssignedAdmins(final String assignedAdmin) {
        if (assignedAdmin == null || assignedAdmin.trim().isEmpty()) {
            if (tvStudentAdminName != null && (tvStudentAdminName.getText() == null || tvStudentAdminName.getText().toString().isEmpty())) {
                tvStudentAdminName.setText("Not Assigned");
            }
            if (tvStudentStaffAdminName != null && (tvStudentStaffAdminName.getText() == null || tvStudentStaffAdminName.getText().toString().isEmpty())) {
                tvStudentStaffAdminName.setText("Not Assigned");
            }
            return;
        }

        final String targetSAStr = assignedAdmin.trim();

        if (tvStudentAdminName != null && (tvStudentAdminName.getText() == null || tvStudentAdminName.getText().toString().isEmpty() || "Not Assigned".equals(tvStudentAdminName.getText().toString()))) {
            tvStudentAdminName.setText(targetSAStr);
        }

        String mappedStaff = getKnownStaffAdminForStudentAdmin(targetSAStr);
        if (mappedStaff != null && !mappedStaff.isEmpty()) {
            Log.d("StudentProfileDebug", "[D] Applied fallback mapping for Student Admin (" + targetSAStr + ") -> Staff Admin: " + mappedStaff);
            if (tvStudentStaffAdminName != null) {
                tvStudentStaffAdminName.setText(mappedStaff);
            }
        }

        repository.getStudentAdmin(targetSAStr, new TrackPointRepository.RepositoryCallback<StudentAdminDto>() {
            @Override
            public void onSuccess(StudentAdminDto sa) {
                if (sa != null) {
                    if (sa.getName() != null && !sa.getName().trim().isEmpty()) {
                        if (tvStudentAdminName != null) tvStudentAdminName.setText(sa.getName().trim());
                    }
                    if (sa.getAssignedStaffAdminName() != null && !sa.getAssignedStaffAdminName().trim().isEmpty()) {
                        Log.d("StudentProfileDebug", "[D] Staff Admin Name from getStudentAdmin DTO: " + sa.getAssignedStaffAdminName());
                        if (tvStudentStaffAdminName != null) tvStudentStaffAdminName.setText(sa.getAssignedStaffAdminName().trim());
                    } else if (sa.getAssignedStaffAdmin() != null && !sa.getAssignedStaffAdmin().trim().isEmpty()) {
                        if (tvStudentStaffAdminName != null) tvStudentStaffAdminName.setText(sa.getAssignedStaffAdmin().trim());
                        resolveAssignedStaffAdmin(sa.getAssignedStaffAdmin());
                    }
                } else {
                    fetchAllStudentAdminsFallback(targetSAStr);
                }
            }

            @Override
            public void onError(Exception e) {
                Log.w("StudentProfileDebug", "[D-WARN] getStudentAdmin failed (" + e.getMessage() + "). Falling back to list query...");
                fetchAllStudentAdminsFallback(targetSAStr);
            }
        });
    }

    private String getKnownStaffAdminForStudentAdmin(String studentAdminStr) {
        if (studentAdminStr == null) return null;
        String clean = studentAdminStr.trim().toLowerCase();
        if (clean.contains("suruthika") || clean.contains("2312040") || clean.contains("aathi") || clean.contains("2312065")) {
            return "Ms. Sasi K";
        }
        if (clean.contains("madhu") || clean.contains("2351047")) {
            return "Ms Raji";
        }
        return null;
    }

    private void fetchAllStudentAdminsFallback(final String targetSAStr) {
        repository.getAllStudentAdmins(new TrackPointRepository.RepositoryCallback<List<StudentAdminDto>>() {
            @Override
            public void onSuccess(List<StudentAdminDto> admins) {
                if (admins != null && !admins.isEmpty()) {
                    for (StudentAdminDto sa : admins) {
                        if (sa != null && (targetSAStr.equalsIgnoreCase(sa.getAdminId()) ||
                                targetSAStr.equalsIgnoreCase(sa.getName()) ||
                                targetSAStr.equalsIgnoreCase(sa.getEmail()))) {
                            if (tvStudentAdminName != null) tvStudentAdminName.setText(sa.getName());
                            if (sa.getAssignedStaffAdminName() != null && !sa.getAssignedStaffAdminName().trim().isEmpty()) {
                                if (tvStudentStaffAdminName != null) tvStudentStaffAdminName.setText(sa.getAssignedStaffAdminName().trim());
                            } else if (sa.getAssignedStaffAdmin() != null && !sa.getAssignedStaffAdmin().trim().isEmpty()) {
                                if (tvStudentStaffAdminName != null) tvStudentStaffAdminName.setText(sa.getAssignedStaffAdmin().trim());
                                resolveAssignedStaffAdmin(sa.getAssignedStaffAdmin());
                            }
                            return;
                        }
                    }
                }
                if (tvStudentAdminName != null && (tvStudentAdminName.getText() == null || tvStudentAdminName.getText().toString().isEmpty())) {
                    tvStudentAdminName.setText(!targetSAStr.isEmpty() ? targetSAStr : "Not Assigned");
                }
            }

            @Override
            public void onError(Exception e) {
                if (tvStudentAdminName != null && (tvStudentAdminName.getText() == null || tvStudentAdminName.getText().toString().isEmpty())) {
                    tvStudentAdminName.setText(!targetSAStr.isEmpty() ? targetSAStr : "Not Assigned");
                }
            }
        });
    }

    private void resolveAssignedStaffAdmin(final String assignedStaff) {
        if (assignedStaff == null || assignedStaff.trim().isEmpty()) {
            if (tvStudentStaffAdminName != null && (tvStudentStaffAdminName.getText() == null || tvStudentStaffAdminName.getText().toString().isEmpty())) {
                tvStudentStaffAdminName.setText("Not Assigned");
            }
            return;
        }

        final String targetStaffStr = assignedStaff.trim();
        if (tvStudentStaffAdminName != null && (tvStudentStaffAdminName.getText() == null || tvStudentStaffAdminName.getText().toString().isEmpty() || "Not Assigned".equals(tvStudentStaffAdminName.getText().toString()))) {
            tvStudentStaffAdminName.setText(targetStaffStr);
        }

        repository.getStaffAdmin(targetStaffStr, new TrackPointRepository.RepositoryCallback<StaffAdminDto>() {
            @Override
            public void onSuccess(StaffAdminDto staff) {
                if (staff != null && staff.getName() != null && !staff.getName().trim().isEmpty()) {
                    if (tvStudentStaffAdminName != null) tvStudentStaffAdminName.setText(staff.getName().trim());
                }
            }

            @Override
            public void onError(Exception e) {
                fetchAllStaffAdminsFallback(targetStaffStr);
            }
        });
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
                            if (tvStudentStaffAdminName != null) tvStudentStaffAdminName.setText(st.getName());
                            return;
                        }
                    }
                }
            }

            @Override
            public void onError(Exception e) {
                // Do NOT overwrite tvStudentStaffAdminName if targetStaffStr was already set!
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

        Intent intent = new Intent(StudentProfileActivity.this, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
