package com.example.trackpoint;

import android.content.res.ColorStateList;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.WindowCompat;

import com.example.trackpoint.network.dto.LeaveRequestDto;
import com.example.trackpoint.repository.TrackPointRepository;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class StudentAdminLeaveRequestsActivity extends AppCompatActivity {

    ImageView btnBack;
    Button btnFilterAll, btnFilterPending, btnFilterApproved, btnFilterRejected;
    LinearLayout layoutAdminLeaveContainer;

    TrackPointRepository repository;
    List<LeaveRequestDto> allRequests = new ArrayList<>();
    String activeFilter = "ALL";

    int colorActiveText = Color.WHITE;
    int colorInactiveText = Color.parseColor("#4935B8");

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        getWindow().setStatusBarColor(Color.parseColor("#4935B8"));
        WindowCompat.getInsetsController(
                getWindow(),
                getWindow().getDecorView()
        ).setAppearanceLightStatusBars(false);

        setContentView(R.layout.activity_student_admin_leave_requests);

        repository = TrackPointRepository.getInstance(this);

        btnBack = findViewById(R.id.btnBack);
        btnFilterAll = findViewById(R.id.btnFilterAll);
        btnFilterPending = findViewById(R.id.btnFilterPending);
        btnFilterApproved = findViewById(R.id.btnFilterApproved);
        btnFilterRejected = findViewById(R.id.btnFilterRejected);
        layoutAdminLeaveContainer = findViewById(R.id.layoutAdminLeaveContainer);

        btnBack.setOnClickListener(v -> finish());

        btnFilterAll.setOnClickListener(v -> setFilter("ALL"));
        btnFilterPending.setOnClickListener(v -> setFilter("PENDING"));
        btnFilterApproved.setOnClickListener(v -> setFilter("APPROVED"));
        btnFilterRejected.setOnClickListener(v -> setFilter("REJECTED"));

        loadLeaveRequests();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadLeaveRequests();
    }

    private void setFilter(String filter) {
        activeFilter = filter;
        updateTabStyles();
        applyFilterAndRender();
    }

    private void updateTabStyles() {
        int colorActiveBg = Color.parseColor("#4935B8");
        int colorInactiveBg = Color.parseColor("#EAE5FF");

        btnFilterAll.setBackgroundTintList(ColorStateList.valueOf("ALL".equals(activeFilter) ? colorActiveBg : colorInactiveBg));
        btnFilterAll.setTextColor("ALL".equals(activeFilter) ? colorActiveText : colorInactiveText);

        btnFilterPending.setBackgroundTintList(ColorStateList.valueOf("PENDING".equals(activeFilter) ? colorActiveBg : colorInactiveBg));
        btnFilterPending.setTextColor("PENDING".equals(activeFilter) ? colorActiveText : colorInactiveText);

        btnFilterApproved.setBackgroundTintList(ColorStateList.valueOf("APPROVED".equals(activeFilter) ? colorActiveBg : colorInactiveBg));
        btnFilterApproved.setTextColor("APPROVED".equals(activeFilter) ? colorActiveText : colorInactiveText);

        btnFilterRejected.setBackgroundTintList(ColorStateList.valueOf("REJECTED".equals(activeFilter) ? colorActiveBg : colorInactiveBg));
        btnFilterRejected.setTextColor("REJECTED".equals(activeFilter) ? colorActiveText : colorInactiveText);
    }

    private void loadLeaveRequests() {
        repository.getStudentAdminLeaveRequests(new TrackPointRepository.RepositoryCallback<List<LeaveRequestDto>>() {
            @Override
            public void onSuccess(List<LeaveRequestDto> requestList) {
                allRequests.clear();
                if (requestList != null) {
                    allRequests.addAll(requestList);
                }
                applyFilterAndRender();
            }

            @Override
            public void onError(Exception e) {
                allRequests.clear();
                showEmptyView("Failed to load leave requests from server");
            }
        });
    }

    private void applyFilterAndRender() {
        if (layoutAdminLeaveContainer == null) return;
        layoutAdminLeaveContainer.removeAllViews();

        int cardCount = 0;

        for (LeaveRequestDto item : allRequests) {
            String status = item.getStatus().toUpperCase();
            if ("ALL".equals(activeFilter) || status.equals(activeFilter)) {
                addRequestCard(item);
                cardCount++;
            }
        }

        if (cardCount == 0) {
            String msg = "PENDING".equals(activeFilter) ? "No pending leave requests" :
                    ("APPROVED".equals(activeFilter) ? "No approved leave requests" :
                    ("REJECTED".equals(activeFilter) ? "No rejected leave requests" : "No student leave requests found"));
            showEmptyView(msg);
        }
    }

    private void showEmptyView(String message) {
        if (layoutAdminLeaveContainer == null) return;
        layoutAdminLeaveContainer.removeAllViews();
        TextView emptyView = new TextView(this);
        emptyView.setText(message);
        emptyView.setPadding(16, 32, 16, 32);
        emptyView.setGravity(Gravity.CENTER);
        emptyView.setTextColor(Color.parseColor("#68738A"));
        layoutAdminLeaveContainer.addView(emptyView);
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

        // Top Row: Student Name & Reg No + Status Badge
        LinearLayout topRow = new LinearLayout(this);
        topRow.setOrientation(LinearLayout.HORIZONTAL);
        topRow.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout studentInfoCol = new LinearLayout(this);
        studentInfoCol.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams infoParams = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        studentInfoCol.setLayoutParams(infoParams);

        TextView tvName = new TextView(this);
        tvName.setText("👤 " + (item.getStudentName() != null ? item.getStudentName() : "Student"));
        tvName.setTypeface(null, android.graphics.Typeface.BOLD);
        tvName.setTextSize(15);
        tvName.setTextColor(Color.parseColor("#18233F"));

        TextView tvSub = new TextView(this);
        tvSub.setText("Reg No: " + item.getRegisterNumber());
        tvSub.setTextSize(12);
        tvSub.setTextColor(Color.parseColor("#68738A"));

        studentInfoCol.addView(tvName);
        studentInfoCol.addView(tvSub);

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

        topRow.addView(studentInfoCol);
        topRow.addView(tvBadge);

        TextView tvLeaveDate = new TextView(this);
        tvLeaveDate.setText("📅 Leave Date: " + formatDisplayDate(item.getLeaveDate()));
        tvLeaveDate.setTextSize(13);
        tvLeaveDate.setTypeface(null, android.graphics.Typeface.BOLD);
        tvLeaveDate.setTextColor(Color.parseColor("#4935B8"));
        tvLeaveDate.setPadding(0, dpToPx(8), 0, dpToPx(4));

        TextView tvReason = new TextView(this);
        tvReason.setText("Reason: " + item.getReason());
        tvReason.setTextSize(13);
        tvReason.setTextColor(Color.parseColor("#18233F"));

        card.addView(topRow);
        card.addView(tvLeaveDate);
        card.addView(tvReason);

        if (item.getAdminRemark() != null && !item.getAdminRemark().trim().isEmpty()) {
            TextView tvRemarkLbl = new TextView(this);
            tvRemarkLbl.setText("Admin Remark: " + item.getAdminRemark().trim());
            tvRemarkLbl.setTextSize(12);
            tvRemarkLbl.setTextColor(Color.parseColor("#68738A"));
            tvRemarkLbl.setPadding(0, dpToPx(6), 0, 0);
            card.addView(tvRemarkLbl);
        }

        // Action Buttons for PENDING requests
        if ("PENDING".equals(status)) {
            LinearLayout actionRow = new LinearLayout(this);
            actionRow.setOrientation(LinearLayout.HORIZONTAL);
            actionRow.setPadding(0, dpToPx(12), 0, 0);

            Button btnApprove = new Button(this);
            LinearLayout.LayoutParams btnParams1 = new LinearLayout.LayoutParams(0, dpToPx(42), 1f);
            btnParams1.setMargins(0, 0, dpToPx(6), 0);
            btnApprove.setLayoutParams(btnParams1);
            btnApprove.setText("Approve");
            btnApprove.setAllCaps(false);
            btnApprove.setTypeface(null, android.graphics.Typeface.BOLD);
            btnApprove.setTextColor(Color.WHITE);
            btnApprove.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#10B23E")));

            Button btnReject = new Button(this);
            LinearLayout.LayoutParams btnParams2 = new LinearLayout.LayoutParams(0, dpToPx(42), 1f);
            btnParams2.setMargins(dpToPx(6), 0, 0, 0);
            btnReject.setLayoutParams(btnParams2);
            btnReject.setText("Reject");
            btnReject.setAllCaps(false);
            btnReject.setTypeface(null, android.graphics.Typeface.BOLD);
            btnReject.setTextColor(Color.WHITE);
            btnReject.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#D94343")));

            btnApprove.setOnClickListener(v -> decideRequest(item, "APPROVED", ""));
            btnReject.setOnClickListener(v -> promptRejectRemarkDialog(item));

            actionRow.addView(btnApprove);
            actionRow.addView(btnReject);
            card.addView(actionRow);
        }

        layoutAdminLeaveContainer.addView(card);
    }

    private void decideRequest(LeaveRequestDto item, String newStatus, String remark) {
        String actionTitle = "APPROVED".equals(newStatus) ? "Confirm Approval" : "Confirm Rejection";
        String actionMsg = "APPROVED".equals(newStatus) ?
                "Are you sure you want to approve leave for " + item.getStudentName() + "?" :
                "Are you sure you want to reject leave for " + item.getStudentName() + "?";
        String btnText = "APPROVED".equals(newStatus) ? "Approve Leave" : "Reject Leave";

        ConfirmationDialogHelper.showConfirmationDialog(
                this,
                ConfirmationDialogHelper.ActionType.UPDATE,
                actionTitle,
                actionMsg,
                btnText,
                () -> {
                    repository.updateLeaveRequestStatus(item.getId(), newStatus, remark, new TrackPointRepository.RepositoryCallback<LeaveRequestDto>() {
                        @Override
                        public void onSuccess(LeaveRequestDto updated) {
                            Toast.makeText(StudentAdminLeaveRequestsActivity.this, "Leave request " + newStatus.toLowerCase() + " successfully!", Toast.LENGTH_SHORT).show();
                            loadLeaveRequests();
                        }

                        @Override
                        public void onError(Exception e) {
                            Toast.makeText(StudentAdminLeaveRequestsActivity.this, e != null && e.getMessage() != null ? e.getMessage() : "Failed to update leave request", Toast.LENGTH_LONG).show();
                        }
                    });
                }
        );
    }

    private void promptRejectRemarkDialog(LeaveRequestDto item) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Reject Leave Request");
        builder.setMessage("Enter an optional remark for rejecting " + item.getStudentName() + "'s leave request:");

        final EditText input = new EditText(this);
        input.setHint("Optional remark...");
        input.setPadding(dpToPx(16), dpToPx(12), dpToPx(16), dpToPx(12));
        builder.setView(input);

        builder.setPositiveButton("Reject Request", (dialog, which) -> {
            String remark = input.getText().toString().trim();
            decideRequest(item, "REJECTED", remark);
        });
        builder.setNegativeButton("Cancel", (dialog, which) -> dialog.dismiss());
        builder.show();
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
