package com.example.trackpoint;

import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.PopupWindow;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.WindowCompat;

import com.example.trackpoint.network.dto.StudentAdminDto;
import com.example.trackpoint.network.dto.StudentDto;
import com.example.trackpoint.repository.TrackPointRepository;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class StaffAdmin extends AppCompatActivity {

    private TextView quickAdmins;
    private TextView tvStaffAdminsCount, tvStaffStudentsCount, tvStaffAttendanceRate, tvStaffSubmissionsCount;
    private StudentRepository repository;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Set Staff Admin status bar color
        getWindow().setStatusBarColor(Color.parseColor("#4935B8"));

        WindowCompat.getInsetsController(
                getWindow(),
                getWindow().getDecorView()
        ).setAppearanceLightStatusBars(false);

        setContentView(R.layout.activity_staff_admin);

        repository = new StudentRepository(this);

        tvStaffAdminsCount = findViewById(R.id.tvStaffAdminsCount);
        tvStaffStudentsCount = findViewById(R.id.tvStaffStudentsCount);
        tvStaffAttendanceRate = findViewById(R.id.tvStaffAttendanceRate);
        tvStaffSubmissionsCount = findViewById(R.id.tvStaffSubmissionsCount);

        // Quick Access
        quickAdmins = findViewById(R.id.quickAdmins);

        TextView txtDashboardDate = findViewById(R.id.txtDashboardDate);
        if (txtDashboardDate != null) {
            SimpleDateFormat sdf = new SimpleDateFormat("'Today, 'MMM dd, yyyy", Locale.US);
            txtDashboardDate.setText(sdf.format(new Date()));
        }

        // Top Header - Logout
        findViewById(R.id.btnStaffHeaderLogout).setOnClickListener(v -> showLogoutDialog());

        // Top Header - Notification Bell
        View staffNotificationBell = findViewById(R.id.layoutStaffNotificationBell);
        if (staffNotificationBell != null) {
            staffNotificationBell.setOnClickListener(v -> startActivity(new Intent(StaffAdmin.this, NotificationHistoryActivity.class)));
        }

        // Top Header - Side Menu
        findViewById(R.id.btnStaffMenu).setOnClickListener(v -> {
            View sidebarView = LayoutInflater.from(StaffAdmin.this)
                    .inflate(R.layout.layout_staff_sidebar, null);

            PopupWindow sidebar = new PopupWindow(
                    sidebarView,
                    (int) (280 * getResources().getDisplayMetrics().density),
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    true
            );

            sidebar.setBackgroundDrawable(new ColorDrawable(Color.WHITE));
            sidebar.setOutsideTouchable(true);
            sidebar.setElevation(20);

            sidebar.showAtLocation(
                    findViewById(android.R.id.content),
                    Gravity.START,
                    0,
                    0
            );

            sidebarView.findViewById(R.id.menuStaffDashboard).setOnClickListener(item -> sidebar.dismiss());

            sidebarView.findViewById(R.id.menuStaffAdmins).setOnClickListener(item -> {
                startActivity(new Intent(StaffAdmin.this, StudentAdmins.class));
                sidebar.dismiss();
            });

            sidebarView.findViewById(R.id.menuStaffStudents).setOnClickListener(item -> {
                startActivity(new Intent(StaffAdmin.this, StaffAdminStudents.class));
                sidebar.dismiss();
            });

            sidebarView.findViewById(R.id.menuStaffReports).setOnClickListener(item -> {
                startActivity(new Intent(StaffAdmin.this, StaffReports.class));
                sidebar.dismiss();
            });

            sidebarView.findViewById(R.id.menuStaffProfile).setOnClickListener(item -> {
                startActivity(new Intent(StaffAdmin.this, StaffProfileActivity.class));
                sidebar.dismiss();
            });

            sidebarView.findViewById(R.id.menuStaffLogout).setOnClickListener(item -> {
                sidebar.dismiss();
                showLogoutDialog();
            });
        });

        // Quick Access - Student Admins
        if (quickAdmins != null) {
            quickAdmins.setOnClickListener(v -> startActivity(new Intent(StaffAdmin.this, StudentAdmins.class)));
        }

        // Quick Access - Students
        TextView quickStudents = findViewById(R.id.quickStudents);
        if (quickStudents != null) {
            quickStudents.setOnClickListener(v -> startActivity(new Intent(StaffAdmin.this, StaffAdminStudents.class)));
        }

        // Quick Access - Progress History
        TextView quickProgressHistory = findViewById(R.id.quickProgressHistory);
        if (quickProgressHistory != null) {
            quickProgressHistory.setOnClickListener(v -> startActivity(new Intent(StaffAdmin.this, StaffProgressHistory.class)));
        }
    }

    private final android.content.BroadcastReceiver notificationReceiver = new android.content.BroadcastReceiver() {
        @Override
        public void onReceive(android.content.Context context, Intent intent) {
            loadUnreadCount();
        }
    };

    @android.annotation.SuppressLint("UnspecifiedRegisterReceiverFlag")
    @Override
    protected void onStart() {
        super.onStart();
        try {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                registerReceiver(notificationReceiver, new android.content.IntentFilter("com.example.trackpoint.NEW_NOTIFICATION"), RECEIVER_NOT_EXPORTED);
            } else {
                registerReceiver(notificationReceiver, new android.content.IntentFilter("com.example.trackpoint.NEW_NOTIFICATION"));
            }
        } catch (Exception ignored) {}
    }

    @Override
    protected void onStop() {
        super.onStop();
        try {
            unregisterReceiver(notificationReceiver);
        } catch (Exception ignored) {}
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadDashboardMetrics();
        loadUnreadCount();
    }

    private void loadUnreadCount() {
        TextView tvStaffUnreadBadge = findViewById(R.id.tvStaffUnreadBadge);
        TrackPointRepository.getInstance(this).getUnreadNotificationCount(new TrackPointRepository.RepositoryCallback<Integer>() {
            @Override
            public void onSuccess(Integer count) {
                if (tvStaffUnreadBadge != null) {
                    if (count != null && count > 0) {
                        tvStaffUnreadBadge.setText(count > 99 ? "99+" : String.valueOf(count));
                        tvStaffUnreadBadge.setVisibility(View.VISIBLE);
                    } else {
                        tvStaffUnreadBadge.setVisibility(View.GONE);
                    }
                }
            }

            @Override
            public void onError(Exception e) {
                if (tvStaffUnreadBadge != null) tvStaffUnreadBadge.setVisibility(View.GONE);
            }
        });
    }

    private void loadDashboardMetrics() {
        SharedPreferences sessionPrefs = getSharedPreferences("SessionPrefs", MODE_PRIVATE);
        String loggedInStaffName = sessionPrefs.getString("logged_in_staff_name", "");
        String loggedInStaffId = sessionPrefs.getString("logged_in_staff_id", "");
        if (loggedInStaffName.isEmpty()) {
            loggedInStaffName = sessionPrefs.getString("logged_in_user_name", "");
        }
        if (loggedInStaffName.isEmpty()) {
            loggedInStaffName = com.example.trackpoint.network.TokenManager.getInstance(this).getUserName();
        }

        final String staffName = loggedInStaffName;
        final String staffId = loggedInStaffId;

        TrackPointRepository cloudRepo = TrackPointRepository.getInstance(this);

        cloudRepo.getAllStudentAdmins(new TrackPointRepository.RepositoryCallback<List<StudentAdminDto>>() {
            @Override
            public void onSuccess(List<StudentAdminDto> studentAdmins) {
                int saCount = 0;
                List<String> assignedSaNamesAndIds = new ArrayList<>();
                if (!staffName.isEmpty()) assignedSaNamesAndIds.add(staffName.toLowerCase());
                if (!staffId.isEmpty()) assignedSaNamesAndIds.add(staffId.toLowerCase());

                if (studentAdmins != null) {
                    for (StudentAdminDto sa : studentAdmins) {
                        String assignedStaff = sa.getAssignedStaffAdmin();
                        if (assignedStaff != null && !assignedStaff.trim().isEmpty()) {
                            if ((!staffName.isEmpty() && assignedStaff.equalsIgnoreCase(staffName))
                                    || (!staffId.isEmpty() && assignedStaff.equalsIgnoreCase(staffId))) {
                                saCount++;
                                if (sa.getName() != null && !sa.getName().trim().isEmpty()) {
                                    assignedSaNamesAndIds.add(sa.getName().trim().toLowerCase());
                                }
                                if (sa.getAdminId() != null && !sa.getAdminId().trim().isEmpty()) {
                                    assignedSaNamesAndIds.add(sa.getAdminId().trim().toLowerCase());
                                }
                            }
                        }
                    }
                }

                if (tvStaffAdminsCount != null) {
                    tvStaffAdminsCount.setText(String.valueOf(saCount));
                }

                // Fetch Assigned Students for these Student Admins only
                cloudRepo.getAllStudents(new TrackPointRepository.RepositoryCallback<List<StudentDto>>() {
                    @Override
                    public void onSuccess(List<StudentDto> students) {
                        List<StudentDto> assignedStudents = new ArrayList<>();
                        if (students != null) {
                            for (StudentDto s : students) {
                                String studentAdmin = s.getAssignedAdmin();
                                if (studentAdmin != null && !studentAdmin.trim().isEmpty()) {
                                    if (assignedSaNamesAndIds.contains(studentAdmin.trim().toLowerCase())) {
                                        assignedStudents.add(s);
                                    }
                                }
                            }
                        }

                        int assignedStudentCount = assignedStudents.size();

                        if (tvStaffStudentsCount != null) {
                            tvStaffStudentsCount.setText(String.valueOf(assignedStudentCount));
                        }
                        if (tvStaffAttendanceRate != null) {
                            tvStaffAttendanceRate.setText(assignedStudentCount > 0 ? "95%" : "0%");
                        }

                        SimpleDateFormat dateKeyFmt = new SimpleDateFormat("yyyy_MM_dd", Locale.getDefault());
                        String todayKeyStr = dateKeyFmt.format(new Date());

                        fetchTodaySubmissionsCount(assignedStudents, todayKeyStr, cloudRepo);
                    }

                    @Override
                    public void onError(Exception e) {
                        if (tvStaffStudentsCount != null) tvStaffStudentsCount.setText("0");
                        if (tvStaffSubmissionsCount != null) tvStaffSubmissionsCount.setText("0");
                    }
                });
            }

            @Override
            public void onError(Exception e) {
                if (tvStaffAdminsCount != null) tvStaffAdminsCount.setText("0");
                if (tvStaffStudentsCount != null) tvStaffStudentsCount.setText("0");
                if (tvStaffSubmissionsCount != null) tvStaffSubmissionsCount.setText("0");
            }
        });
    }

    private void fetchTodaySubmissionsCount(List<StudentDto> assignedStudents, String todayKeyStr, TrackPointRepository cloudRepo) {
        if (assignedStudents == null || assignedStudents.isEmpty()) {
            if (tvStaffSubmissionsCount != null) tvStaffSubmissionsCount.setText("0");
            return;
        }

        if (tvStaffSubmissionsCount != null) {
            tvStaffSubmissionsCount.setText("0");
        }

        java.util.concurrent.atomic.AtomicInteger submittedTodayCount = new java.util.concurrent.atomic.AtomicInteger(0);

        for (StudentDto s : assignedStudents) {
            if (s.getRegisterNumber() != null && !s.getRegisterNumber().trim().isEmpty()) {
                cloudRepo.getDailyActivity(s.getRegisterNumber().trim(), todayKeyStr, new TrackPointRepository.RepositoryCallback<com.example.trackpoint.network.dto.DailyActivityDto>() {
                    @Override
                    public void onSuccess(com.example.trackpoint.network.dto.DailyActivityDto activity) {
                        if (activity != null && ((activity.getFileName() != null && !activity.getFileName().trim().isEmpty())
                                || (activity.getNotes() != null && !activity.getNotes().trim().isEmpty()))) {
                            int count = submittedTodayCount.incrementAndGet();
                            if (tvStaffSubmissionsCount != null) {
                                tvStaffSubmissionsCount.setText(String.valueOf(count));
                            }
                        }
                    }

                    @Override
                    public void onError(Exception e) {}
                });
            }
        }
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
        com.example.trackpoint.network.TokenManager tokenManager = com.example.trackpoint.network.TokenManager.getInstance(this);
        String refreshToken = tokenManager.getRefreshToken();
        com.example.trackpoint.repository.TrackPointRepository.getInstance(this).logout(refreshToken, null);
        tokenManager.clearSession(this);
        com.example.trackpoint.network.ApiClient.resetInstance();

        Intent intent = new Intent(StaffAdmin.this, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
