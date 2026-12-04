package com.example.trackpoint;

import android.app.DatePickerDialog;
import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.WindowCompat;

import com.example.trackpoint.network.dto.LeaveRequestDto;
import com.example.trackpoint.repository.TrackPointRepository;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class StudentRequestLeaveActivity extends AppCompatActivity {

    ImageView btnBack;
    TextView tvLeaveDate;
    EditText etLeaveReason;
    Button btnSubmitLeave;
    LinearLayout layoutStudentLeaveContainer;

    Calendar selectedCalendar = Calendar.getInstance();
    SimpleDateFormat sdfDisplay = new SimpleDateFormat("MMM d, yyyy", Locale.US);
    SimpleDateFormat sdfKey = new SimpleDateFormat("yyyy_MM_dd", Locale.US);

    TrackPointRepository repository;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        getWindow().setStatusBarColor(Color.parseColor("#4935B8"));
        WindowCompat.getInsetsController(
                getWindow(),
                getWindow().getDecorView()
        ).setAppearanceLightStatusBars(false);

        setContentView(R.layout.activity_student_request_leave);

        repository = TrackPointRepository.getInstance(this);

        btnBack = findViewById(R.id.btnBack);
        tvLeaveDate = findViewById(R.id.tvLeaveDate);
        etLeaveReason = findViewById(R.id.etLeaveReason);
        btnSubmitLeave = findViewById(R.id.btnSubmitLeave);
        layoutStudentLeaveContainer = findViewById(R.id.layoutStudentLeaveContainer);

        btnBack.setOnClickListener(v -> finish());

        tvLeaveDate.setText(sdfDisplay.format(selectedCalendar.getTime()));

        tvLeaveDate.setOnClickListener(v -> showDatePicker());

        btnSubmitLeave.setOnClickListener(v -> submitRequest());
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadMyLeaveRequests();
    }

    private void showDatePicker() {
        DatePickerDialog dialog = new DatePickerDialog(
                this,
                (view, year, month, dayOfMonth) -> {
                    selectedCalendar.set(Calendar.YEAR, year);
                    selectedCalendar.set(Calendar.MONTH, month);
                    selectedCalendar.set(Calendar.DAY_OF_MONTH, dayOfMonth);
                    tvLeaveDate.setText(sdfDisplay.format(selectedCalendar.getTime()));
                },
                selectedCalendar.get(Calendar.YEAR),
                selectedCalendar.get(Calendar.MONTH),
                selectedCalendar.get(Calendar.DAY_OF_MONTH)
        );
        dialog.getDatePicker().setMinDate(System.currentTimeMillis() - 24 * 60 * 60 * 1000);
        dialog.show();
    }

    private void submitRequest() {
        String leaveDateStr = sdfKey.format(selectedCalendar.getTime());
        String leaveDisplayStr = sdfDisplay.format(selectedCalendar.getTime());
        String reason = etLeaveReason != null ? etLeaveReason.getText().toString().trim() : "";

        if (reason.isEmpty()) {
            if (etLeaveReason != null) etLeaveReason.setError("Please enter reason for leave");
            return;
        }

        ConfirmationDialogHelper.showConfirmationDialog(
                this,
                ConfirmationDialogHelper.ActionType.CREATE,
                "Confirm Leave Request",
                "Are you sure you want to request leave for " + leaveDisplayStr + "?",
                "Submit Request",
                () -> {
                    btnSubmitLeave.setEnabled(false);
                    LeaveRequestDto dto = new LeaveRequestDto(leaveDateStr, reason);

                    repository.submitLeaveRequest(dto, new TrackPointRepository.RepositoryCallback<LeaveRequestDto>() {
                        @Override
                        public void onSuccess(LeaveRequestDto result) {
                            btnSubmitLeave.setEnabled(true);
                            Toast.makeText(StudentRequestLeaveActivity.this, "Leave request submitted successfully!", Toast.LENGTH_SHORT).show();
                            if (etLeaveReason != null) etLeaveReason.setText("");
                            loadMyLeaveRequests();
                        }

                        @Override
                        public void onError(Exception e) {
                            btnSubmitLeave.setEnabled(true);
                            Toast.makeText(StudentRequestLeaveActivity.this, e != null && e.getMessage() != null ? e.getMessage() : "Failed to submit request", Toast.LENGTH_LONG).show();
                        }
                    });
                }
        );
    }

    private void loadMyLeaveRequests() {
        if (layoutStudentLeaveContainer == null) return;

        repository.getStudentLeaveRequests(new TrackPointRepository.RepositoryCallback<List<LeaveRequestDto>>() {
            @Override
            public void onSuccess(List<LeaveRequestDto> requestList) {
                if (layoutStudentLeaveContainer == null) return;
                layoutStudentLeaveContainer.removeAllViews();

                if (requestList == null || requestList.isEmpty()) {
                    showEmptyView("No leave requests submitted yet");
                    return;
                }

                for (LeaveRequestDto item : requestList) {
                    addRequestCard(item);
                }
            }

            @Override
            public void onError(Exception e) {
                if (layoutStudentLeaveContainer == null) return;
                layoutStudentLeaveContainer.removeAllViews();
                showEmptyView("Failed to load leave requests");
            }
        });
    }

    private void showEmptyView(String message) {
        if (layoutStudentLeaveContainer == null) return;
        layoutStudentLeaveContainer.removeAllViews();
        TextView emptyView = new TextView(this);
        emptyView.setText(message);
        emptyView.setPadding(16, 32, 16, 32);
        emptyView.setGravity(android.view.Gravity.CENTER);
        emptyView.setTextColor(Color.parseColor("#68738A"));
        layoutStudentLeaveContainer.addView(emptyView);
    }

    private void addRequestCard(LeaveRequestDto item) {
        LinearLayout card = new LinearLayout(this);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        params.setMargins(0, 0, 0, dpToPx(12));
        card.setLayoutParams(params);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundResource(R.drawable.action_card);
        card.setElevation(dpToPx(2));
        card.setPadding(dpToPx(14), dpToPx(14), dpToPx(14), dpToPx(14));

        LinearLayout topRow = new LinearLayout(this);
        topRow.setOrientation(LinearLayout.HORIZONTAL);
        topRow.setGravity(android.view.Gravity.CENTER_VERTICAL);

        TextView tvDate = new TextView(this);
        tvDate.setText("📅 Leave Date: " + formatDisplayDate(item.getLeaveDate()));
        tvDate.setTypeface(null, android.graphics.Typeface.BOLD);
        tvDate.setTextSize(14);
        tvDate.setTextColor(Color.parseColor("#18233F"));

        LinearLayout.LayoutParams dateParams = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        tvDate.setLayoutParams(dateParams);

        TextView tvBadge = new TextView(this);
        String status = item.getStatus().toUpperCase();
        tvBadge.setText(status);
        tvBadge.setTextSize(12);
        tvBadge.setTypeface(null, android.graphics.Typeface.BOLD);
        tvBadge.setPadding(dpToPx(10), dpToPx(4), dpToPx(10), dpToPx(4));

        if ("APPROVED".equals(status)) {
            tvBadge.setTextColor(Color.parseColor("#10B23E"));
            tvBadge.setBackgroundResource(R.drawable.card_green);
        } else if ("REJECTED".equals(status)) {
            tvBadge.setTextColor(Color.parseColor("#D94343"));
            tvBadge.setBackgroundResource(R.drawable.card_yellow);
        } else {
            tvBadge.setTextColor(Color.parseColor("#D97706"));
            tvBadge.setBackgroundResource(R.drawable.card_yellow);
        }

        topRow.addView(tvDate);
        topRow.addView(tvBadge);

        TextView tvReason = new TextView(this);
        tvReason.setText("Reason: " + item.getReason());
        tvReason.setTextSize(13);
        tvReason.setTextColor(Color.parseColor("#18233F"));
        tvReason.setPadding(0, dpToPx(8), 0, dpToPx(4));

        card.addView(topRow);
        card.addView(tvReason);

        if (item.getAdminRemark() != null && !item.getAdminRemark().trim().isEmpty()) {
            TextView tvRemarkLbl = new TextView(this);
            tvRemarkLbl.setText("Admin Remark: " + item.getAdminRemark().trim());
            tvRemarkLbl.setTextSize(12);
            tvRemarkLbl.setTextColor(Color.parseColor("#4935B8"));
            tvRemarkLbl.setPadding(0, dpToPx(4), 0, 0);
            card.addView(tvRemarkLbl);
        }

        layoutStudentLeaveContainer.addView(card);
    }

    private String formatDisplayDate(String dateStr) {
        if (dateStr == null || dateStr.isEmpty()) return "";
        try {
            String clean = dateStr.replace("_", "-");
            SimpleDateFormat inFmt = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
            Date d = inFmt.parse(clean);
            if (d != null) {
                return new SimpleDateFormat("MMM d, yyyy", Locale.US).format(d);
            }
        } catch (Exception ignored) {}
        return dateStr;
    }

    private int dpToPx(int dp) {
        return Math.round(dp * getResources().getDisplayMetrics().density);
    }
}
