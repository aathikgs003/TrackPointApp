package com.example.trackpoint;

import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.trackpoint.network.dto.DailyActivityDto;
import com.example.trackpoint.repository.TrackPointRepository;

import java.util.ArrayList;
import java.util.List;

public class StudentProgressHistoryActivity extends AppCompatActivity {

    ImageView btnBack;
    TextView tabAll, tabCompleted, tabInProgress;
    LinearLayout layoutStudentProgressContent;

    TrackPointRepository repository;
    String loggedInRegNo = "";
    String currentTab = "ALL";
    List<DailyActivityDto> loadedActivities = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_student_progress_history);

        repository = TrackPointRepository.getInstance(this);

        SharedPreferences sessionPrefs = getSharedPreferences("SessionPrefs", MODE_PRIVATE);
        loggedInRegNo = sessionPrefs.getString("logged_in_reg_no", "");

        btnBack = findViewById(R.id.btnBack);
        tabAll = findViewById(R.id.tabAll);
        tabCompleted = findViewById(R.id.tabCompleted);
        tabInProgress = findViewById(R.id.tabInProgress);
        layoutStudentProgressContent = findViewById(R.id.layoutStudentProgressContent);

        btnBack.setOnClickListener(v -> finish());

        tabAll.setOnClickListener(v -> selectTab("ALL"));
        tabCompleted.setOnClickListener(v -> selectTab("COMPLETED"));
        tabInProgress.setOnClickListener(v -> selectTab("IN_PROGRESS"));
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadStudentActivities();
    }

    private void loadStudentActivities() {
        if (loggedInRegNo == null || loggedInRegNo.trim().isEmpty()) {
            SharedPreferences sessionPrefs = getSharedPreferences("SessionPrefs", MODE_PRIVATE);
            loggedInRegNo = sessionPrefs.getString("logged_in_reg_no", "");
        }

        repository.getDailyActivitiesForStudent(loggedInRegNo, new TrackPointRepository.RepositoryCallback<List<DailyActivityDto>>() {
            @Override
            public void onSuccess(List<DailyActivityDto> activities) {
                loadedActivities = activities != null ? activities : new ArrayList<>();
                renderFilteredActivities();
            }

            @Override
            public void onError(Exception e) {
                loadedActivities = new ArrayList<>();
                renderFilteredActivities();
            }
        });
    }

    private void selectTab(String tab) {
        currentTab = tab;

        tabAll.setBackgroundResource(R.drawable.action_card);
        tabAll.setTextColor(Color.parseColor("#52627A"));

        tabCompleted.setBackgroundResource(R.drawable.action_card);
        tabCompleted.setTextColor(Color.parseColor("#52627A"));

        tabInProgress.setBackgroundResource(R.drawable.action_card);
        tabInProgress.setTextColor(Color.parseColor("#52627A"));

        if (tab.equals("ALL")) {
            tabAll.setBackgroundResource(R.drawable.add_button);
            tabAll.setTextColor(Color.WHITE);
        } else if (tab.equals("COMPLETED")) {
            tabCompleted.setBackgroundResource(R.drawable.add_button);
            tabCompleted.setTextColor(Color.WHITE);
        } else {
            tabInProgress.setBackgroundResource(R.drawable.add_button);
            tabInProgress.setTextColor(Color.WHITE);
        }

        renderFilteredActivities();
    }

    private void renderFilteredActivities() {
        if (layoutStudentProgressContent == null) return;
        layoutStudentProgressContent.removeAllViews();

        int count = 0;
        for (DailyActivityDto act : loadedActivities) {
            boolean isSubmitted = (act.getFileName() != null && !act.getFileName().trim().isEmpty()) || (act.getNotes() != null && !act.getNotes().trim().isEmpty());

            if ("COMPLETED".equals(currentTab) && !isSubmitted) {
                continue;
            }
            if ("IN_PROGRESS".equals(currentTab) && isSubmitted) {
                continue;
            }

            String dateStr = act.getDateKey() != null ? act.getDateKey().replace("_", "-") : "Activity Date";
            String fileName = act.getFileName() != null && !act.getFileName().isEmpty() ? act.getFileName() : "No File Uploaded";
            String notes = act.getNotes() != null && !act.getNotes().isEmpty() ? act.getNotes() : "No description provided";
            String submitTime = act.getSubmitTime() != null && !act.getSubmitTime().isEmpty() ? act.getSubmitTime() : "Submitted";
            String staffRemark = act.getStaffRemark();
            String studentAdminRemark = act.getStudentAdminRemark();

            layoutStudentProgressContent.addView(createReportCardView(dateStr, fileName, notes, submitTime, isSubmitted, staffRemark, studentAdminRemark, act));
            count++;
        }

        if (count == 0) {
            TextView emptyView = new TextView(this);
            emptyView.setText("No submissions found for " + currentTab.toLowerCase().replace("_", " "));
            emptyView.setPadding(16, 32, 16, 32);
            emptyView.setGravity(android.view.Gravity.CENTER);
            emptyView.setTextColor(Color.parseColor("#68738A"));
            layoutStudentProgressContent.addView(emptyView);
        }
    }

    private View createReportCardView(String dateStr, String fileName, String notesStr, String timeStr, boolean isVerified, String staffRemark, String studentAdminRemark, DailyActivityDto activity) {
        View card = LayoutInflater.from(this).inflate(R.layout.item_report_card, layoutStudentProgressContent, false);

        TextView tvDate = card.findViewById(R.id.tvReportCardDate);
        TextView tvTime = card.findViewById(R.id.tvReportCardTime);

        LinearLayout layoutBadge = card.findViewById(R.id.layoutReportBadge);
        ImageView imgBadgeIcon = card.findViewById(R.id.imgReportBadgeIcon);
        TextView tvBadgeText = card.findViewById(R.id.tvReportBadgeText);

        TextView tvDocName = card.findViewById(R.id.tvReportDocName);
        TextView tvNotes = card.findViewById(R.id.tvReportNotes);

        LinearLayout layoutStaffRemark = card.findViewById(R.id.layoutStaffRemarkSection);
        TextView tvStaffRemark = card.findViewById(R.id.tvStaffRemark);

        LinearLayout layoutStudentAdminRemark = card.findViewById(R.id.layoutStudentAdminRemarkSection);
        TextView tvStudentAdminRemark = card.findViewById(R.id.tvStudentAdminRemark);

        if (tvDate != null) tvDate.setText(dateStr);
        if (tvTime != null) tvTime.setText(timeStr);

        if (isVerified) {
            if (layoutBadge != null) layoutBadge.setBackgroundResource(R.drawable.card_green);
            if (imgBadgeIcon != null) {
                imgBadgeIcon.setImageResource(R.drawable.check_circle_symbol);
                imgBadgeIcon.setColorFilter(Color.parseColor("#10B23E"));
            }
            if (tvBadgeText != null) {
                tvBadgeText.setText("Submitted");
                tvBadgeText.setTextColor(Color.parseColor("#10B23E"));
            }
            if (tvDocName != null) {
                tvDocName.setText("📄 " + fileName);
                tvDocName.setTextColor(Color.parseColor("#18233F"));
                tvDocName.setVisibility(View.VISIBLE);
            }
        } else {
            if (layoutBadge != null) layoutBadge.setBackgroundResource(R.drawable.card_yellow);
            if (imgBadgeIcon != null) {
                imgBadgeIcon.setImageResource(R.drawable.pending_symbol);
                imgBadgeIcon.setColorFilter(Color.parseColor("#D97706"));
            }
            if (tvBadgeText != null) {
                tvBadgeText.setText("Not Submitted");
                tvBadgeText.setTextColor(Color.parseColor("#D97706"));
            }
            if (tvDocName != null) {
                tvDocName.setText("⚠️ " + fileName);
                tvDocName.setTextColor(Color.parseColor("#68738A"));
                tvDocName.setVisibility(View.VISIBLE);
            }
        }

        if (tvNotes != null) {
            tvNotes.setText(notesStr.isEmpty() ? "No description provided" : notesStr);
            tvNotes.setVisibility(View.VISIBLE);
        }

        // Remarks display
        if (staffRemark != null && !staffRemark.trim().isEmpty()) {
            if (layoutStaffRemark != null) layoutStaffRemark.setVisibility(View.VISIBLE);
            if (tvStaffRemark != null) tvStaffRemark.setText(staffRemark.trim());
        } else {
            if (layoutStaffRemark != null) layoutStaffRemark.setVisibility(View.GONE);
        }

        if (studentAdminRemark != null && !studentAdminRemark.trim().isEmpty()) {
            if (layoutStudentAdminRemark != null) layoutStudentAdminRemark.setVisibility(View.VISIBLE);
            if (tvStudentAdminRemark != null) tvStudentAdminRemark.setText(studentAdminRemark.trim());
        } else {
            if (layoutStudentAdminRemark != null) layoutStudentAdminRemark.setVisibility(View.GONE);
        }

        // Open detailed view screen on card click
        if (isVerified) {
            View.OnClickListener cardClickListener = v -> {
                android.content.Intent intent = new android.content.Intent(StudentProgressHistoryActivity.this, StaffFileViewer.class);
                intent.putExtra("regId", loggedInRegNo);
                if (activity != null) {
                    intent.putExtra("dateKey", activity.getDateKey());
                    intent.putExtra("fileName", activity.getFileName());
                    intent.putExtra("fileUrl", activity.getFileUrl());
                    intent.putExtra("notes", activity.getNotes());
                    intent.putExtra("fileType", (activity.getFileName() != null && activity.getFileName().toLowerCase().endsWith(".pdf")) ? "PDF" : "Image");
                } else {
                    intent.putExtra("fileName", fileName);
                    intent.putExtra("notes", notesStr);
                    intent.putExtra("fileType", (fileName != null && fileName.toLowerCase().endsWith(".pdf")) ? "PDF" : "Image");
                }
                startActivity(intent);
            };

            setClickListenerRecursively(card, cardClickListener);
        }

        return card;
    }

    private void setClickListenerRecursively(View view, View.OnClickListener listener) {
        if (view == null) return;
        view.setOnClickListener(listener);
        if (view instanceof android.view.ViewGroup) {
            android.view.ViewGroup group = (android.view.ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                setClickListenerRecursively(group.getChildAt(i), listener);
            }
        }
    }
}