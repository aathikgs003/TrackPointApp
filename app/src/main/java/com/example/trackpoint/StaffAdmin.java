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

        // Top Header - Notification Bell Listener
        if (findViewById(R.id.layoutStaffNotificationBell) != null) {
            findViewById(R.id.layoutStaffNotificationBell).setOnClickListener(v -> {
                startActivity(new Intent(StaffAdmin.this, NotificationHistoryActivity.class));
            });
        }

        setupNotificationReceiver();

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

    @Override
    protected void onResume() {
        super.onResume();
        loadDashboardMetrics();
        loadUnreadCount();
        try {
            if (notificationReceiver != null) {
                androidx.core.content.ContextCompat.registerReceiver(this, notificationReceiver, new android.content.IntentFilter("com.example.trackpoint.NEW_NOTIFICATION"), androidx.core.content.ContextCompat.RECEIVER_NOT_EXPORTED);
            }
        } catch (Exception ignored) {}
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
                        int assignedStudentCount = 0;
                        List<String> assignedStudentRegNos = new ArrayList<>();

                        if (students != null) {
                            for (StudentDto s : students) {
                                String studentAdmin = s.getAssignedAdmin();
                                if (studentAdmin != null && !studentAdmin.trim().isEmpty()) {
                                    if (assignedSaNamesAndIds.contains(studentAdmin.trim().toLowerCase())) {
                                        assignedStudentCount++;
                                        if (s.getRegisterNumber() != null && !s.getRegisterNumber().trim().isEmpty()) {
                                            assignedStudentRegNos.add(s.getRegisterNumber().trim());
                                        }
                                    }
                                }
                            }
                        }

                        if (tvStaffStudentsCount != null) {
                            tvStaffStudentsCount.setText(String.valueOf(assignedStudentCount));
                        }
                        
                        SimpleDateFormat keyFmt = new SimpleDateFormat("yyyy_MM_dd", Locale.US);
                        String todayKeyStr = keyFmt.format(new Date());

                        // Fetch overall attendance percentage matching StaffAttendanceReport.java logic
                        if (tvStaffAttendanceRate != null) {
                            tvStaffAttendanceRate.setText("...");
                        }

                        if (assignedStudentRegNos.isEmpty()) {
                            if (tvStaffAttendanceRate != null) {
                                tvStaffAttendanceRate.setText("100%");
                            }
                        } else {
                            final int[] totalDaysSum = {0};
                            final int[] presentDaysSum = {0};
                            final int[] attProcessedCount = {0};
                            final int totalStudentsToProcess = assignedStudentRegNos.size();

                            for (String regNo : assignedStudentRegNos) {
                                cloudRepo.getAttendanceForStudent(regNo, new TrackPointRepository.RepositoryCallback<List<com.example.trackpoint.network.dto.AttendanceDto>>() {
                                    @Override
                                    public void onSuccess(List<com.example.trackpoint.network.dto.AttendanceDto> attList) {
                                        int present = 0;
                                        int total = 0;
                                        if (attList != null) {
                                            for (com.example.trackpoint.network.dto.AttendanceDto att : attList) {
                                                if ("Present".equalsIgnoreCase(att.getStatus())) {
                                                    present++;
                                                    total++;
                                                } else if ("Absent".equalsIgnoreCase(att.getStatus())) {
                                                    total++;
                                                }
                                            }
                                        }
                                        totalDaysSum[0] += total;
                                        presentDaysSum[0] += present;

                                        attProcessedCount[0]++;
                                        if (attProcessedCount[0] == totalStudentsToProcess) {
                                            int avg = totalDaysSum[0] > 0 ? (presentDaysSum[0] * 100 / totalDaysSum[0]) : 100;
                                            if (tvStaffAttendanceRate != null) {
                                                tvStaffAttendanceRate.setText(avg + "%");
                                            }
                                        }
                                    }

                                    @Override
                                    public void onError(Exception e) {
                                        attProcessedCount[0]++;
                                        if (attProcessedCount[0] == totalStudentsToProcess) {
                                            int avg = totalDaysSum[0] > 0 ? (presentDaysSum[0] * 100 / totalDaysSum[0]) : 100;
                                            if (tvStaffAttendanceRate != null) {
                                                tvStaffAttendanceRate.setText(avg + "%");
                                            }
                                        }
                                    }
                                });
                            }
                        }

                        // Calculate actual submissions count for today's date
                        if (assignedStudentRegNos.isEmpty()) {
                            if (tvStaffSubmissionsCount != null) {
                                tvStaffSubmissionsCount.setText("0");
                            }
                        } else {
                            final int[] submittedTodayCount = {0};
                            final int[] processedCount = {0};
                            final int totalAssigned = assignedStudentRegNos.size();

                            for (String regNo : assignedStudentRegNos) {
                                cloudRepo.getDailyActivity(regNo, todayKeyStr, new TrackPointRepository.RepositoryCallback<com.example.trackpoint.network.dto.DailyActivityDto>() {
                                    @Override
                                    public void onSuccess(com.example.trackpoint.network.dto.DailyActivityDto activity) {
                                        if (activity != null && ((activity.getFileName() != null && !activity.getFileName().trim().isEmpty())
                                                || (activity.getNotes() != null && !activity.getNotes().trim().isEmpty()))) {
                                            submittedTodayCount[0]++;
                                        }
                                        processedCount[0]++;
                                        if (processedCount[0] == totalAssigned) {
                                            if (tvStaffSubmissionsCount != null) {
                                                tvStaffSubmissionsCount.setText(String.valueOf(submittedTodayCount[0]));
                                            }
                                        }
                                    }

                                    @Override
                                    public void onError(Exception e) {
                                        processedCount[0]++;
                                        if (processedCount[0] == totalAssigned) {
                                            if (tvStaffSubmissionsCount != null) {
                                                tvStaffSubmissionsCount.setText(String.valueOf(submittedTodayCount[0]));
                                            }
                                        }
                                    }
                                });
                            }
                        }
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

    private android.content.BroadcastReceiver notificationReceiver;

    private void setupNotificationReceiver() {
        notificationReceiver = new android.content.BroadcastReceiver() {
            @Override
            public void onReceive(android.content.Context context, Intent intent) {
                loadUnreadCount();
            }
        };
    }

    @Override
    protected void onPause() {
        super.onPause();
        try {
            if (notificationReceiver != null) {
                unregisterReceiver(notificationReceiver);
            }
        } catch (Exception ignored) {}
    }

    private void loadUnreadCount() {
        TextView tvBadge = findViewById(R.id.tvStaffUnreadBadge);
        if (tvBadge == null) return;

        com.example.trackpoint.repository.TrackPointRepository.getInstance(this).getUnreadNotificationCount(new com.example.trackpoint.repository.TrackPointRepository.RepositoryCallback<Integer>() {
            @Override
            public void onSuccess(Integer count) {
                if (count != null && count > 0) {
                    tvBadge.setText(count > 99 ? "99+" : String.valueOf(count));
                    tvBadge.setVisibility(View.VISIBLE);
                } else {
                    tvBadge.setVisibility(View.GONE);
                }
            }

            @Override
            public void onError(Exception e) {
                tvBadge.setVisibility(View.GONE);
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
