package com.example.trackpoint;

import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.trackpoint.network.dto.LeaveRequestDto;
import com.example.trackpoint.repository.TrackPointRepository;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class StudentAdminLeaveRequestsActivity extends AppCompatActivity {

    private TextView chipAll, chipPending, chipApproved, chipRejected;
    private RecyclerView rvLeaveRequests;
    private TextView tvEmptyState;

    private TrackPointRepository repository;
    private AdminLeaveAdapter adapter;

    private List<LeaveRequestDto> allRequests = new ArrayList<>();
    private List<LeaveRequestDto> filteredRequests = new ArrayList<>();

    private String currentFilter = "ALL"; // ALL, PENDING, APPROVED, REJECTED

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        getWindow().setStatusBarColor(Color.parseColor("#4935B8"));
        androidx.core.view.WindowCompat.getInsetsController(
                getWindow(),
                getWindow().getDecorView()
        ).setAppearanceLightStatusBars(false);

        setContentView(R.layout.activity_student_admin_leave_requests);

        repository = TrackPointRepository.getInstance(this);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        chipAll = findViewById(R.id.chipAll);
        chipPending = findViewById(R.id.chipPending);
        chipApproved = findViewById(R.id.chipApproved);
        chipRejected = findViewById(R.id.chipRejected);
        rvLeaveRequests = findViewById(R.id.rvLeaveRequests);
        tvEmptyState = findViewById(R.id.tvEmptyState);

        rvLeaveRequests.setLayoutManager(new LinearLayoutManager(this));
        adapter = new AdminLeaveAdapter(filteredRequests);
        rvLeaveRequests.setAdapter(adapter);

        chipAll.setOnClickListener(v -> setFilter("ALL"));
        chipPending.setOnClickListener(v -> setFilter("PENDING"));
        chipApproved.setOnClickListener(v -> setFilter("APPROVED"));
        chipRejected.setOnClickListener(v -> setFilter("REJECTED"));

        updateChipStyles();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadLeaveRequests();
    }

    private void setFilter(String filter) {
        currentFilter = filter;
        updateChipStyles();
        applyFilter();
    }

    private void updateChipStyles() {
        chipAll.setBackgroundResource("ALL".equals(currentFilter) ? R.drawable.bg_chip_selected : R.drawable.bg_chip_unselected);
        chipAll.setTextColor("ALL".equals(currentFilter) ? Color.WHITE : Color.parseColor("#4935B8"));

        chipPending.setBackgroundResource("PENDING".equals(currentFilter) ? R.drawable.bg_chip_selected : R.drawable.bg_chip_unselected);
        chipPending.setTextColor("PENDING".equals(currentFilter) ? Color.WHITE : Color.parseColor("#4935B8"));

        chipApproved.setBackgroundResource("APPROVED".equals(currentFilter) ? R.drawable.bg_chip_selected : R.drawable.bg_chip_unselected);
        chipApproved.setTextColor("APPROVED".equals(currentFilter) ? Color.WHITE : Color.parseColor("#4935B8"));

        chipRejected.setBackgroundResource("REJECTED".equals(currentFilter) ? R.drawable.bg_chip_selected : R.drawable.bg_chip_unselected);
        chipRejected.setTextColor("REJECTED".equals(currentFilter) ? Color.WHITE : Color.parseColor("#4935B8"));
    }

    private void loadLeaveRequests() {
        repository.getStudentAdminLeaveRequests(new TrackPointRepository.RepositoryCallback<List<LeaveRequestDto>>() {
            @Override
            public void onSuccess(List<LeaveRequestDto> result) {
                allRequests.clear();
                if (result != null) {
                    allRequests.addAll(result);
                }
                applyFilter();
            }

            @Override
            public void onError(Exception e) {
                allRequests.clear();
                applyFilter();
                Toast.makeText(StudentAdminLeaveRequestsActivity.this, "Failed to load requests", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void applyFilter() {
        filteredRequests.clear();

        for (LeaveRequestDto dto : allRequests) {
            String status = dto.getStatus() != null ? dto.getStatus().toUpperCase() : "PENDING";
            if ("ALL".equals(currentFilter)) {
                filteredRequests.add(dto);
            } else if (currentFilter.equals(status)) {
                filteredRequests.add(dto);
            }
        }

        // Sort: PENDING first, then by date/id descending
        java.util.Collections.sort(filteredRequests, (a, b) -> {
            boolean aPending = "PENDING".equalsIgnoreCase(a.getStatus());
            boolean bPending = "PENDING".equalsIgnoreCase(b.getStatus());
            if (aPending && !bPending) return -1;
            if (!aPending && bPending) return 1;
            return 0;
        });

        adapter.notifyDataSetChanged();

        if (filteredRequests.isEmpty()) {
            tvEmptyState.setVisibility(View.VISIBLE);
            rvLeaveRequests.setVisibility(View.GONE);
        } else {
            tvEmptyState.setVisibility(View.GONE);
            rvLeaveRequests.setVisibility(View.VISIBLE);
        }
    }

    private void showDecisionDialog(LeaveRequestDto item, String newStatus) {
        boolean isApprove = "APPROVED".equalsIgnoreCase(newStatus);

        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_leave_decision, null);

        LinearLayout layoutDialogHeader = dialogView.findViewById(R.id.layoutDialogHeader);
        ImageView imgDialogHeaderIcon = dialogView.findViewById(R.id.imgDialogHeaderIcon);
        TextView tvDialogTitle = dialogView.findViewById(R.id.tvDialogTitle);
        TextView tvDialogStudentSub = dialogView.findViewById(R.id.tvDialogStudentSub);

        TextView tvDialogLeaveDate = dialogView.findViewById(R.id.tvDialogLeaveDate);
        TextView tvDialogReason = dialogView.findViewById(R.id.tvDialogReason);
        EditText etDialogRemark = dialogView.findViewById(R.id.etDialogRemark);

        Button btnDialogCancel = dialogView.findViewById(R.id.btnDialogCancel);
        Button btnDialogConfirm = dialogView.findViewById(R.id.btnDialogConfirm);

        if (isApprove) {
            layoutDialogHeader.setBackgroundColor(Color.parseColor("#10B23E"));
            imgDialogHeaderIcon.setImageResource(R.drawable.check_circle_symbol);
            tvDialogTitle.setText("Approve Leave Request");
            tvDialogStudentSub.setTextColor(Color.parseColor("#E8F8EE"));

            btnDialogConfirm.setBackgroundResource(R.drawable.bg_btn_approve);
            btnDialogConfirm.setText("Confirm Approve");
        } else {
            layoutDialogHeader.setBackgroundColor(Color.parseColor("#DC3545"));
            imgDialogHeaderIcon.setImageResource(R.drawable.pending_symbol);
            tvDialogTitle.setText("Reject Leave Request");
            tvDialogStudentSub.setTextColor(Color.parseColor("#FEE2E2"));

            btnDialogConfirm.setBackgroundResource(R.drawable.bg_btn_reject);
            btnDialogConfirm.setText("Confirm Reject");
        }

        String studentName = item.getStudentName() != null ? item.getStudentName() : "Student";
        String regNo = item.getRegisterNumber() != null ? item.getRegisterNumber() : "";
        tvDialogStudentSub.setText("Student: " + studentName + (regNo.isEmpty() ? "" : " (" + regNo + ")"));

        tvDialogLeaveDate.setText("Leave Date: " + formatDateForDisplay(item.getLeaveDate()));
        tvDialogReason.setText("Reason: " + (item.getReason() != null ? item.getReason() : ""));

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setView(dialogView)
                .setCancelable(true)
                .create();

        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT));
        }

        btnDialogCancel.setOnClickListener(v -> dialog.dismiss());

        btnDialogConfirm.setOnClickListener(v -> {
            String remark = etDialogRemark.getText().toString().trim();
            btnDialogConfirm.setEnabled(false);
            updateRequestStatus(item.getId(), newStatus, remark);
            dialog.dismiss();
        });

        dialog.show();
    }

    private void updateRequestStatus(long id, String status, String remark) {
        repository.updateLeaveRequestStatus(id, status, remark, new TrackPointRepository.RepositoryCallback<LeaveRequestDto>() {
            @Override
            public void onSuccess(LeaveRequestDto result) {
                Toast.makeText(StudentAdminLeaveRequestsActivity.this, "Leave request updated successfully", Toast.LENGTH_SHORT).show();
                loadLeaveRequests();
            }

            @Override
            public void onError(Exception e) {
                Toast.makeText(StudentAdminLeaveRequestsActivity.this, e.getMessage(), Toast.LENGTH_LONG).show();
            }
        });
    }

    private static String formatDateForDisplay(String dateStr) {
        if (dateStr == null || dateStr.isEmpty()) return "";
        try {
            if (dateStr.contains("T")) {
                dateStr = dateStr.substring(0, dateStr.indexOf("T"));
            }
            SimpleDateFormat sdfInput = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
            Date date = sdfInput.parse(dateStr);
            if (date != null) {
                SimpleDateFormat sdfOutput = new SimpleDateFormat("MMM d, yyyy", Locale.getDefault());
                return sdfOutput.format(date);
            }
        } catch (Exception e) {
            return dateStr;
        }
        return dateStr;
    }

    private class AdminLeaveAdapter extends RecyclerView.Adapter<AdminLeaveAdapter.ViewHolder> {
        private final List<LeaveRequestDto> list;

        AdminLeaveAdapter(List<LeaveRequestDto> list) {
            this.list = list;
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_admin_leave_request, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            LeaveRequestDto item = list.get(position);

            holder.tvStudentName.setText(item.getStudentName() != null ? item.getStudentName() : "Student");
            holder.tvRegNo.setText("Reg No: " + (item.getRegisterNumber() != null ? item.getRegisterNumber() : ""));
            holder.tvLeaveDate.setText("Leave Date: " + formatDateForDisplay(item.getLeaveDate()));
            holder.tvReason.setText("Reason: " + (item.getReason() != null ? item.getReason() : ""));

            String status = item.getStatus() != null ? item.getStatus().toUpperCase() : "PENDING";
            holder.tvStatusBadge.setText(status);

            if ("APPROVED".equals(status)) {
                holder.tvStatusBadge.setBackgroundResource(R.drawable.bg_status_approved);
                holder.tvStatusBadge.setTextColor(Color.parseColor("#10B23E"));
                holder.layoutActionButtons.setVisibility(View.GONE);
                if (item.getAdminRemark() != null && !item.getAdminRemark().trim().isEmpty()) {
                    holder.tvAdminRemark.setText("Remark: " + item.getAdminRemark());
                    holder.tvAdminRemark.setVisibility(View.VISIBLE);
                } else {
                    holder.tvAdminRemark.setVisibility(View.GONE);
                }
            } else if ("REJECTED".equals(status)) {
                holder.tvStatusBadge.setBackgroundResource(R.drawable.bg_status_rejected);
                holder.tvStatusBadge.setTextColor(Color.parseColor("#DC3545"));
                holder.layoutActionButtons.setVisibility(View.GONE);
                if (item.getAdminRemark() != null && !item.getAdminRemark().trim().isEmpty()) {
                    holder.tvAdminRemark.setText("Remark: " + item.getAdminRemark());
                    holder.tvAdminRemark.setVisibility(View.VISIBLE);
                } else {
                    holder.tvAdminRemark.setVisibility(View.GONE);
                }
            } else { // PENDING
                holder.tvStatusBadge.setBackgroundResource(R.drawable.bg_status_pending);
                holder.tvStatusBadge.setTextColor(Color.parseColor("#D97706"));
                holder.layoutActionButtons.setVisibility(View.VISIBLE);
                holder.tvAdminRemark.setVisibility(View.GONE);

                holder.btnApprove.setOnClickListener(v -> showDecisionDialog(item, "APPROVED"));
                holder.btnReject.setOnClickListener(v -> showDecisionDialog(item, "REJECTED"));
            }
        }

        @Override
        public int getItemCount() {
            return list.size();
        }

        class ViewHolder extends RecyclerView.ViewHolder {
            TextView tvStudentName, tvRegNo, tvLeaveDate, tvStatusBadge, tvReason, tvAdminRemark;
            LinearLayout layoutActionButtons;
            Button btnApprove, btnReject;

            ViewHolder(@NonNull View itemView) {
                super(itemView);
                tvStudentName = itemView.findViewById(R.id.tvStudentName);
                tvRegNo = itemView.findViewById(R.id.tvRegNo);
                tvLeaveDate = itemView.findViewById(R.id.tvLeaveDate);
                tvStatusBadge = itemView.findViewById(R.id.tvStatusBadge);
                tvReason = itemView.findViewById(R.id.tvReason);
                tvAdminRemark = itemView.findViewById(R.id.tvAdminRemark);
                layoutActionButtons = itemView.findViewById(R.id.layoutActionButtons);
                btnApprove = itemView.findViewById(R.id.btnApprove);
                btnReject = itemView.findViewById(R.id.btnReject);
            }
        }
    }
}
