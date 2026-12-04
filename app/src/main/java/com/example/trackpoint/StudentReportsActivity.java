package com.example.trackpoint;

import android.app.DatePickerDialog;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.trackpoint.network.dto.DailyActivityDto;
import com.example.trackpoint.repository.TrackPointRepository;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class StudentReportsActivity extends AppCompatActivity {

    ImageView btnBack;
    TextView tvFilterDate, tvReportSectionTitle;
    Button btnFilterSelectedDate, btnShowAllHistory;
    LinearLayout layoutReportContent;

    Calendar filterCalendar;
    boolean isFilterBySingleDate = true;

    TrackPointRepository repository;
    String loggedInRegNo = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_student_reports);

        repository = TrackPointRepository.getInstance(this);

        SharedPreferences sessionPrefs = getSharedPreferences("SessionPrefs", MODE_PRIVATE);
        loggedInRegNo = sessionPrefs.getString("logged_in_reg_no", "");

        btnBack = findViewById(R.id.btnBack);
        tvFilterDate = findViewById(R.id.tvFilterDate);
        tvReportSectionTitle = findViewById(R.id.tvReportSectionTitle);

        btnFilterSelectedDate = findViewById(R.id.btnFilterSelectedDate);
        btnShowAllHistory = findViewById(R.id.btnShowAllHistory);

        layoutReportContent = findViewById(R.id.layoutReportContent);

        btnBack.setOnClickListener(v -> finish());

        filterCalendar = Calendar.getInstance();
        updateFilterDateDisplay();

        tvFilterDate.setOnClickListener(v -> showDatePicker());

        btnFilterSelectedDate.setOnClickListener(v -> {
            isFilterBySingleDate = true;
            btnFilterSelectedDate.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#4935B8")));
            btnFilterSelectedDate.setTextColor(Color.WHITE);

            btnShowAllHistory.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#EAE5FF")));
            btnShowAllHistory.setTextColor(Color.parseColor("#4935B8"));

            if (tvReportSectionTitle != null) {
                tvReportSectionTitle.setText("Uploaded Activity Details (Selected Date)");
            }

            renderReport();
        });

        btnShowAllHistory.setOnClickListener(v -> {
            isFilterBySingleDate = false;
            btnShowAllHistory.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#4935B8")));
            btnShowAllHistory.setTextColor(Color.WHITE);

            btnFilterSelectedDate.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#EAE5FF")));
            btnFilterSelectedDate.setTextColor(Color.parseColor("#4935B8"));

            if (tvReportSectionTitle != null) {
                tvReportSectionTitle.setText("Uploaded Activity Details (All Uploads)");
            }

            renderReport();
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        renderReport();
    }

    private void updateFilterDateDisplay() {
        SimpleDateFormat sdf = new SimpleDateFormat("MMM d, yyyy", Locale.getDefault());
        if (tvFilterDate != null) {
            tvFilterDate.setText("📅   " + sdf.format(filterCalendar.getTime()));
        }
    }

    private void showDatePicker() {
        DatePickerDialog dialog = new DatePickerDialog(
                this,
                (view, year, month, dayOfMonth) -> {
                    filterCalendar.set(Calendar.YEAR, year);
                    filterCalendar.set(Calendar.MONTH, month);
                    filterCalendar.set(Calendar.DAY_OF_MONTH, dayOfMonth);
                    updateFilterDateDisplay();
                    isFilterBySingleDate = true;

                    if (btnFilterSelectedDate != null) {
                        btnFilterSelectedDate.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#4935B8")));
                        btnFilterSelectedDate.setTextColor(Color.WHITE);
                    }
                    if (btnShowAllHistory != null) {
                        btnShowAllHistory.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#EAE5FF")));
                        btnShowAllHistory.setTextColor(Color.parseColor("#4935B8"));
                    }

                    renderReport();
                },
                filterCalendar.get(Calendar.YEAR),
                filterCalendar.get(Calendar.MONTH),
                filterCalendar.get(Calendar.DAY_OF_MONTH)
        );
        dialog.show();
    }

    private void renderReport() {
        if (layoutReportContent == null) return;
        layoutReportContent.removeAllViews();

        if (isFilterBySingleDate) {
            SimpleDateFormat keyFmt = new SimpleDateFormat("yyyy_MM_dd", Locale.getDefault());
            SimpleDateFormat displayFmt = new SimpleDateFormat("EEEE, MMMM d, yyyy", Locale.getDefault());

            String dateKey = keyFmt.format(filterCalendar.getTime());
            String dateDisplay = displayFmt.format(filterCalendar.getTime());

            // Query live record for single date from Neon PostgreSQL table daily_activities
            repository.getDailyActivity(loggedInRegNo, dateKey, new TrackPointRepository.RepositoryCallback<DailyActivityDto>() {
                @Override
                public void onSuccess(DailyActivityDto activity) {
                    if (activity != null && ((activity.getFileName() != null && !activity.getFileName().isEmpty()) || (activity.getNotes() != null && !activity.getNotes().isEmpty()))) {
                        String fileName = activity.getFileName() != null && !activity.getFileName().isEmpty() ? activity.getFileName() : "Document Uploaded";
                        String notes = activity.getNotes() != null ? activity.getNotes() : "No description provided";
                        String submitTime = activity.getSubmitTime() != null ? activity.getSubmitTime() : "Submitted Today";

                        String staffRemark = activity.getStaffRemark();
                        String studentAdminRemark = activity.getStudentAdminRemark();

                        layoutReportContent.removeAllViews();
                        layoutReportContent.addView(createReportCardView(dateDisplay, fileName, notes, submitTime, true, staffRemark, studentAdminRemark, activity));
                    } else {
                        layoutReportContent.removeAllViews();
                        layoutReportContent.addView(createReportCardView(dateDisplay, "No File Uploaded", "No activity document or description was submitted for this date.", "Not Submitted", false, "", "", null));
                    }
                }

                @Override
                public void onError(Exception e) {
                    layoutReportContent.removeAllViews();
                    layoutReportContent.addView(createReportCardView(dateDisplay, "No File Uploaded", "No activity document or description was submitted for this date.", "Not Submitted", false, "", "", null));
                }
            });
        } else {
            // Query all submission entries for logged-in student from Neon PostgreSQL table daily_activities
            repository.getDailyActivitiesForStudent(loggedInRegNo, new TrackPointRepository.RepositoryCallback<List<DailyActivityDto>>() {
                @Override
                public void onSuccess(List<DailyActivityDto> activities) {
                    layoutReportContent.removeAllViews();
                    if (activities != null && !activities.isEmpty()) {
                        for (DailyActivityDto act : activities) {
                            String dateStr = act.getDateKey() != null ? act.getDateKey().replace("_", "-") : "Activity Date";
                            String fileName = act.getFileName() != null && !act.getFileName().isEmpty() ? act.getFileName() : "Document Uploaded";
                            String notes = act.getNotes() != null ? act.getNotes() : "No description provided";
                            String submitTime = act.getSubmitTime() != null ? act.getSubmitTime() : "Submitted Today";
                            String staffRemark = act.getStaffRemark();
                            String studentAdminRemark = act.getStudentAdminRemark();

                            layoutReportContent.addView(createReportCardView(dateStr, fileName, notes, submitTime, true, staffRemark, studentAdminRemark, act));
                        }
                    } else {
                        layoutReportContent.addView(createReportCardView("All History", "No Submissions Found", "No activity documents have been submitted yet.", "No Data", false, "", "", null));
                    }
                }

                @Override
                public void onError(Exception e) {
                    layoutReportContent.removeAllViews();
                    layoutReportContent.addView(createReportCardView("All History", "No Submissions Found", "No activity documents have been submitted yet.", "No Data", false, "", "", null));
                }
            });
        }
    }

    private View createReportCardView(String dateStr, String fileName, String notesStr, String timeStr, boolean isVerified, String staffRemark, String studentAdminRemark, DailyActivityDto activity) {
        View card = LayoutInflater.from(this).inflate(R.layout.item_report_card, layoutReportContent, false);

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

        if (isVerified) {
            View.OnClickListener cardClickListener = v -> {
                android.util.Log.i("StudentReportsActivity", "Report card clicked for date: " + dateStr + " | act: " + (activity != null ? activity.getDateKey() : "null"));
                android.content.Intent intent = new android.content.Intent(StudentReportsActivity.this, StaffFileViewer.class);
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
