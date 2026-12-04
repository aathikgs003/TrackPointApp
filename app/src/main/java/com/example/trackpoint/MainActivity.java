package com.example.trackpoint;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.trackpoint.network.TokenManager;
import com.example.trackpoint.network.dto.LoginResponseDto;
import com.example.trackpoint.repository.TrackPointRepository;

public class MainActivity extends AppCompatActivity {

    private static final String TAG = "MainActivity";
    private EditText edtEmail;
    private EditText edtPassword;
    private Button btnLogin;
    private StudentRepository repository;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Request POST_NOTIFICATIONS permission on Android 13+ (API 33+)
        requestNotificationPermission();

        // Retrieve and verify FCM Registration Token on app start
        FcmManager.initializeFcmToken(this);

        // Check if user is already logged in with a valid active session
        TokenManager tokenManager = TokenManager.getInstance(this);
        if (tokenManager.isLoggedIn()) {
            String role = tokenManager.getRole();
            Log.i(TAG, "Active session detected for role: " + role + ". Directing to dashboard...");
            navigateToDashboard(role);
            finish();
            return;
        }

        setContentView(R.layout.activity_main);

        repository = new StudentRepository(this);

        edtEmail = findViewById(R.id.username);
        edtPassword = findViewById(R.id.password);
        btnLogin = findViewById(R.id.login);

        btnLogin.setOnClickListener(v -> {
            String email = edtEmail.getText().toString().trim();
            String password = edtPassword.getText().toString();

            if (email.isEmpty()) {
                edtEmail.setError("Email or ID is required");
                return;
            }

            if (password.isEmpty()) {
                edtPassword.setError("Password is required");
                return;
            }

            btnLogin.setEnabled(false);

            Log.i(TAG, "Attempting login for email: " + email);

            // Cloud Authentication via TrackPointRepository & Neon Database
            repository.getCloudRepository().login(email, password, "ANY", new TrackPointRepository.RepositoryCallback<LoginResponseDto>() {
                @Override
                public void onSuccess(LoginResponseDto response) {
                    btnLogin.setEnabled(true);
                    if (response != null && response.isSuccess()) {
                        Toast.makeText(MainActivity.this, "Welcome " + response.getUserName(), Toast.LENGTH_SHORT).show();
                        tokenManager.saveSession(response);
                        FcmManager.registerTokenWithBackend(MainActivity.this);
                        handleLoginSuccess(response.getRole(), response.getUserId(), response.getUserName(), response.getDepartment(), email);
                    } else {
                        String msg = response != null && response.getMessage() != null ? response.getMessage() : "Invalid credentials";
                        Toast.makeText(MainActivity.this, msg, Toast.LENGTH_SHORT).show();
                    }
                }

                @Override
                public void onError(Exception e) {
                    btnLogin.setEnabled(true);
                    Log.e(TAG, "Cloud login error: " + e.getMessage(), e);
                    Toast.makeText(MainActivity.this, "Authentication failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                }
            });
        });
    }

    private void navigateToDashboard(String role) {
        if ("SUPER_ADMIN".equalsIgnoreCase(role)) {
            startActivity(new Intent(MainActivity.this, SuperAdminDashboard.class));
        } else if ("STAFF_ADMIN".equalsIgnoreCase(role)) {
            startActivity(new Intent(MainActivity.this, StaffAdmin.class));
        } else if ("STUDENT_ADMIN".equalsIgnoreCase(role)) {
            startActivity(new Intent(MainActivity.this, StudentAdmin.class));
        } else if ("STUDENT".equalsIgnoreCase(role)) {
            startActivity(new Intent(MainActivity.this, StudentDashboardActivity.class));
        }
    }

    private void handleLoginSuccess(String role, String userId, String userName, String department, String email) {
        SharedPreferences sessionPrefs = getSharedPreferences("SessionPrefs", MODE_PRIVATE);
        SharedPreferences.Editor editor = sessionPrefs.edit();
        editor.putString("logged_in_role", role);

        if ("SUPER_ADMIN".equalsIgnoreCase(role)) {
            editor.apply();
            startActivity(new Intent(MainActivity.this, SuperAdminDashboard.class));
        } else if ("STAFF_ADMIN".equalsIgnoreCase(role)) {
            editor.putString("logged_in_staff_id", userId != null ? userId : "")
                  .putString("logged_in_staff_name", userName != null ? userName : "")
                  .putString("logged_in_staff_dept", department != null ? department : "")
                  .putString("logged_in_staff_email", email).apply();
            startActivity(new Intent(MainActivity.this, StaffAdmin.class));
        } else if ("STUDENT_ADMIN".equalsIgnoreCase(role)) {
            editor.putString("logged_in_admin_id", userId != null ? userId : "")
                  .putString("logged_in_admin_name", userName != null ? userName : "").apply();
            startActivity(new Intent(MainActivity.this, StudentAdmin.class));
        } else if ("STUDENT".equalsIgnoreCase(role)) {
            editor.putString("logged_in_reg_no", userId != null ? userId : "").apply();
            startActivity(new Intent(MainActivity.this, StudentDashboardActivity.class));
        }

        edtEmail.setText("");
        edtPassword.setText("");
    }

    private void requestNotificationPermission() {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            if (androidx.core.content.ContextCompat.checkSelfPermission(this, android.Manifest.permission.POST_NOTIFICATIONS)
                    != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                androidx.core.app.ActivityCompat.requestPermissions(
                        this,
                        new String[]{android.Manifest.permission.POST_NOTIFICATIONS},
                        101
                );
            }
        }
    }
}
