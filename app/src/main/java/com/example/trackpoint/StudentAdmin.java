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

import com.example.trackpoint.network.dto.DailyActivityDto;
import com.example.trackpoint.network.dto.StudentAdminDto;
import com.example.trackpoint.network.dto.StudentDto;
import com.example.trackpoint.repository.TrackPointRepository;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class StudentAdmin extends AppCompatActivity {

    TextView tvStudentCount, tvAttendance, tvProgressCount, tvPending;
    TextView tvAdminGreeting, tvAdminSubDept;
    TrackPointRepository repository;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_student_admin_dashboard);

        repository = TrackPointRepository.getInstance(this);

        tvStudentCount = findViewById(R.id.tvStudentCount);
        tvAttendance = findViewById(R.id.tvAttendance);
        tvProgressCount = findViewById(R.id.tvProgressCount);
        tvPending = findViewById(R.id.tvPending);
        tvAdminGreeting = findViewById(R.id.tvAdminGreeting);
        tvAdminSubDept = findViewById(R.id.tvAdminSubDept);

        // Quick Action Buttons
        findViewById(R.id.btnProgressHistory).setOnClickListener(v -> {
            startActivity(new Intent(StudentAdmin.this, ProgressHistory.class));
        });

        findViewById(R.id.btnReports).setOnClickListener(v -> {
            startActivity(new Intent(StudentAdmin.this, Reports.class));
        });

        // Header Logout Button
        if (findViewById(R.id.notificationButton) != null) {
            findViewById(R.id.notificationButton).setOnClickListener(v -> showLogoutDialog());
        }

        // Notification Bell Listener
        if (findViewById(R.id.layoutNotificationBell) != null) {
            findViewById(R.id.layoutNotificationBell).setOnClickListener(v -> {
                startActivity(new Intent(StudentAdmin.this, NotificationHistoryActivity.class));
            });
        }

        // Sidebar Navigation
        View menuButton = findViewById(R.id.moreButton);
        if (menuButton != null) {
            menuButton.setOnClickListener(v -> showSidebar());
        }

        setupNotificationReceiver();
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
    protected void onResume() {
        super.onResume();
        loadDynamicDashboardData();
        loadUnreadCount();
        try {
            if (notificationReceiver != null) {
                androidx.core.content.ContextCompat.registerReceiver(this, notificationReceiver, new android.content.IntentFilter("com.example.trackpoint.NEW_NOTIFICATION"), androidx.core.content.ContextCompat.RECEIVER_NOT_EXPORTED);
            }
        } catch (Exception ignored) {}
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
        TextView tvBadge = findViewById(R.id.tvUnreadBadge);
        if (tvBadge == null) return;

        repository.getUnreadNotificationCount(new TrackPointRepository.RepositoryCallback<Integer>() {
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

    private void loadDynamicDashboardData() {
        SharedPreferences sessionPrefs = getSharedPreferences("SessionPrefs", MODE_PRIVATE);
        String loggedInAdminName = sessionPrefs.getString("logged_in_admin_name", "");
        String loggedInAdminId = sessionPrefs.getString("logged_in_admin_id", "");

        final String adminName = loggedInAdminName;

        if (tvAdminGreeting != null) {
            tvAdminGreeting.setText(adminName);
        }

        // Fetch Student Admin details from Neon PostgreSQL
        repository.getAllStudentAdmins(new TrackPointRepository.RepositoryCallback<List<StudentAdminDto>>() {
            @Override
            public void onSuccess(List<StudentAdminDto> admins) {
                if (admins != null) {
                    for (StudentAdminDto sa : admins) {
                        if (loggedInAdminId.equalsIgnoreCase(sa.getAdminId()) || adminName.equalsIgnoreCase(sa.getName())) {
                            if (tvAdminSubDept != null) {
                                tvAdminSubDept.setText(sa.getDepartment() + " Department");
                            }
                            break;
                        }
                    }
                }
            }

            @Override
            public void onError(Exception e) {
                if (tvAdminSubDept != null) tvAdminSubDept.setText("CSE Department");
            }
        });

        // Fetch Assigned Students Count and Daily Activities from Neon PostgreSQL
        repository.getAllStudents(new TrackPointRepository.RepositoryCallback<List<StudentDto>>() {
            @Override
            public void onSuccess(List<StudentDto> studentList) {
                int assignedCount = 0;
                if (studentList != null) {
                    for (StudentDto s : studentList) {
                        if (adminName.isEmpty() || s.getAssignedAdmin() == null || s.getAssignedAdmin().equalsIgnoreCase(adminName)) {
                            assignedCount++;
                        }
                    }
                }

                if (tvStudentCount != null) {
                    tvStudentCount.setText(String.valueOf(assignedCount));
                }

                SimpleDateFormat dateKeyFmt = new SimpleDateFormat("yyyy_MM_dd", Locale.US);
                String todayKeyStr = dateKeyFmt.format(new Date());

                SimpleDateFormat monthFmt = new SimpleDateFormat("yyyy_MM", Locale.US);
                String currentMonthPrefix = monthFmt.format(new Date());

                // Fetch monthly attendance percentage matching AttendanceReport.java logic
                if (tvAttendance != null) {
                    tvAttendance.setText("...");
                }

                List<StudentDto> assignedStudentsList = new ArrayList<>();
                if (studentList != null) {
                    for (StudentDto s : studentList) {
                        if (adminName.isEmpty() || s.getAssignedAdmin() == null || s.getAssignedAdmin().equalsIgnoreCase(adminName)) {
                            assignedStudentsList.add(s);
                        }
                    }
                }

                if (assignedStudentsList.isEmpty()) {
                    if (tvAttendance != null) {
                        tvAttendance.setText("100%");
                    }
                } else {
                    final int[] totalPresentSum = {0};
                    final int[] totalAbsentSum = {0};
                    final int[] attProcessedCount = {0};
                    final int totalAssignedStudents = assignedStudentsList.size();

                    for (StudentDto s : assignedStudentsList) {
                        repository.getAttendanceForStudent(s.getRegisterNumber(), new TrackPointRepository.RepositoryCallback<List<com.example.trackpoint.network.dto.AttendanceDto>>() {
                            @Override
                            public void onSuccess(List<com.example.trackpoint.network.dto.AttendanceDto> attendanceList) {
                                int stPresent = 0;
                                int stAbsent = 0;

                                if (attendanceList != null) {
                                    for (com.example.trackpoint.network.dto.AttendanceDto att : attendanceList) {
                                        if (att.getDateKey() != null && att.getDateKey().startsWith(currentMonthPrefix)) {
                                            if ("Present".equalsIgnoreCase(att.getStatus())) {
                                                stPresent++;
                                            } else if ("Absent".equalsIgnoreCase(att.getStatus())) {
                                                stAbsent++;
                                            }
                                        }
                                    }
                                }

                                totalPresentSum[0] += stPresent;
                                totalAbsentSum[0] += stAbsent;

                                attProcessedCount[0]++;
                                if (attProcessedCount[0] == totalAssignedStudents) {
                                    int overallTotal = totalPresentSum[0] + totalAbsentSum[0];
                                    int overallPerc = overallTotal > 0 ? (int) Math.round(((double) totalPresentSum[0] / overallTotal) * 100) : 100;
                                    if (tvAttendance != null) {
                                        tvAttendance.setText(overallPerc + "%");
                                    }
                                }
                            }

                            @Override
                            public void onError(Exception e) {
                                attProcessedCount[0]++;
                                if (attProcessedCount[0] == totalAssignedStudents) {
                                    int overallTotal = totalPresentSum[0] + totalAbsentSum[0];
                                    int overallPerc = overallTotal > 0 ? (int) Math.round(((double) totalPresentSum[0] / overallTotal) * 100) : 100;
                                    if (tvAttendance != null) {
                                        tvAttendance.setText(overallPerc + "%");
                                    }
                                }
                            }
                        });
                    }
                }

                int finalAssignedCount = assignedCount;

                fetchTodayActivitiesCount(studentList, adminName, todayKeyStr, finalAssignedCount);
            }

            @Override
            public void onError(Exception e) {
                if (tvStudentCount != null) tvStudentCount.setText("0");
            }
        });
    }

    private void fetchTodayActivitiesCount(List<StudentDto> studentList, String adminName, String todayKeyStr, int assignedCount) {
        if (studentList == null || studentList.isEmpty()) {
            if (tvPending != null) tvPending.setText("0");
            return;
        }

        final int[] submittedToday = {0};

        for (StudentDto s : studentList) {
            if (adminName.isEmpty() || s.getAssignedAdmin() == null || s.getAssignedAdmin().equalsIgnoreCase(adminName)) {
                repository.getDailyActivity(s.getRegisterNumber(), todayKeyStr, new TrackPointRepository.RepositoryCallback<DailyActivityDto>() {
                    @Override
                    public void onSuccess(DailyActivityDto activity) {
                        if (activity != null && ((activity.getFileName() != null && !activity.getFileName().isEmpty()) || (activity.getNotes() != null && !activity.getNotes().isEmpty()))) {
                            submittedToday[0]++;
                        }
                        updateMetrics(submittedToday[0], assignedCount);
                    }

                    @Override
                    public void onError(Exception e) {
                        updateMetrics(submittedToday[0], assignedCount);
                    }
                });
            }
        }
    }

    private void updateMetrics(int submittedToday, int totalAssigned) {
        int pending = totalAssigned > 0 ? (totalAssigned - submittedToday) : 0;
        if (pending < 0) pending = 0;

        if (tvProgressCount != null) tvProgressCount.setText(String.valueOf(submittedToday));
        if (tvPending != null) tvPending.setText(String.valueOf(pending));
    }

    private void showSidebar() {
        View sidebarView = LayoutInflater.from(StudentAdmin.this)
                .inflate(R.layout.layout_student_sidebar, null);

        SharedPreferences sessionPrefs = getSharedPreferences("SessionPrefs", MODE_PRIVATE);
        String loggedInAdminName = sessionPrefs.getString("logged_in_admin_name", "");

        TextView tvSidebarAdminName = sidebarView.findViewById(R.id.tvSidebarAdminName);
        if (tvSidebarAdminName != null) tvSidebarAdminName.setText(loggedInAdminName);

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
                getWindow().getDecorView(),
                Gravity.START | Gravity.TOP,
                0,
                0
        );

        sidebarView.findViewById(R.id.menuDashboard).setOnClickListener(item -> sidebar.dismiss());
        sidebarView.findViewById(R.id.menuStudents).setOnClickListener(item -> {
            startActivity(new Intent(StudentAdmin.this, MyStudents.class));
            sidebar.dismiss();
        });

        sidebarView.findViewById(R.id.menuAttendance).setOnClickListener(item -> {
            startActivity(new Intent(StudentAdmin.this, MarkAttendance.class));
            sidebar.dismiss();
        });

        if (sidebarView.findViewById(R.id.menuProgressHistory) != null) {
            sidebarView.findViewById(R.id.menuProgressHistory).setOnClickListener(item -> {
                startActivity(new Intent(StudentAdmin.this, ProgressHistory.class));
                sidebar.dismiss();
            });
        }

        sidebarView.findViewById(R.id.menuReports).setOnClickListener(item -> {
            startActivity(new Intent(StudentAdmin.this, Reports.class));
            sidebar.dismiss();
        });

        if (sidebarView.findViewById(R.id.menuLeaveRequests) != null) {
            sidebarView.findViewById(R.id.menuLeaveRequests).setOnClickListener(item -> {
                startActivity(new Intent(StudentAdmin.this, StudentAdminLeaveRequestsActivity.class));
                sidebar.dismiss();
            });
        }

        sidebarView.findViewById(R.id.menuProfile).setOnClickListener(item -> {
            startActivity(new Intent(StudentAdmin.this, MyProfile.class));
            sidebar.dismiss();
        });

        sidebarView.findViewById(R.id.menuLogout).setOnClickListener(item -> {
            sidebar.dismiss();
            showLogoutDialog();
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

        Intent intent = new Intent(StudentAdmin.this, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
