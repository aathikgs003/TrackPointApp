package com.example.trackpoint;

import android.app.DatePickerDialog;
import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.trackpoint.network.dto.LeaveRequestDto;
import com.example.trackpoint.repository.TrackPointRepository;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class StudentRequestLeaveActivity extends AppCompatActivity {

    private LinearLayout layoutSelectDate;
    private TextView tvSelectedDate;
    private EditText etReason;
    private Button btnSubmitRequest;
    private RecyclerView rvMyLeaveRequests;
    private TextView tvEmptyState;

    private TrackPointRepository repository;
    private LeaveAdapter adapter;
    private List<LeaveRequestDto> leaveList = new ArrayList<>();

    private Calendar selectedCalendar = Calendar.getInstance();
    private String selectedApiDate = ""; // YYYY-MM-DD

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        getWindow().setStatusBarColor(Color.parseColor("#4935B8"));
        androidx.core.view.WindowCompat.getInsetsController(
                getWindow(),
                getWindow().getDecorView()
        ).setAppearanceLightStatusBars(false);

        setContentView(R.layout.activity_student_request_leave);

        repository = TrackPointRepository.getInstance(this);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        layoutSelectDate = findViewById(R.id.layoutSelectDate);
        tvSelectedDate = findViewById(R.id.tvSelectedDate);
        etReason = findViewById(R.id.etReason);
        btnSubmitRequest = findViewById(R.id.btnSubmitRequest);
        rvMyLeaveRequests = findViewById(R.id.rvMyLeaveRequests);
        tvEmptyState = findViewById(R.id.tvEmptyState);

        rvMyLeaveRequests.setLayoutManager(new LinearLayoutManager(this));
        adapter = new LeaveAdapter(leaveList);
        rvMyLeaveRequests.setAdapter(adapter);

        // Set default date to today
        updateSelectedDateDisplay();

        layoutSelectDate.setOnClickListener(v -> showDatePicker());

        btnSubmitRequest.setOnClickListener(v -> submitLeaveRequest());
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadLeaveRequests();
    }

    private void showDatePicker() {
        int year = selectedCalendar.get(Calendar.YEAR);
        int month = selectedCalendar.get(Calendar.MONTH);
        int day = selectedCalendar.get(Calendar.DAY_OF_MONTH);

        DatePickerDialog dialog = new DatePickerDialog(this, (view, year1, month1, dayOfMonth) -> {
            selectedCalendar.set(Calendar.YEAR, year1);
            selectedCalendar.set(Calendar.MONTH, month1);
            selectedCalendar.set(Calendar.DAY_OF_MONTH, dayOfMonth);
            updateSelectedDateDisplay();
        }, year, month, day);

        dialog.show();
    }

    private void updateSelectedDateDisplay() {
        SimpleDateFormat displayFmt = new SimpleDateFormat("MMM d, yyyy", Locale.getDefault());
        SimpleDateFormat apiFmt = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());

        tvSelectedDate.setText(displayFmt.format(selectedCalendar.getTime()));
        selectedApiDate = apiFmt.format(selectedCalendar.getTime());
    }

    private void submitLeaveRequest() {
        String reason = etReason.getText().toString().trim();
        if (selectedApiDate.isEmpty()) {
            Toast.makeText(this, "Please select a leave date", Toast.LENGTH_SHORT).show();
            return;
        }
        if (reason.isEmpty()) {
            Toast.makeText(this, "Please enter a reason for leave", Toast.LENGTH_SHORT).show();
            return;
        }

        btnSubmitRequest.setEnabled(false);
        repository.submitLeaveRequest(selectedApiDate, reason, new TrackPointRepository.RepositoryCallback<LeaveRequestDto>() {
            @Override
            public void onSuccess(LeaveRequestDto result) {
                btnSubmitRequest.setEnabled(true);
                Toast.makeText(StudentRequestLeaveActivity.this, "Leave request submitted successfully", Toast.LENGTH_SHORT).show();
                etReason.setText("");
                loadLeaveRequests();
            }

            @Override
            public void onError(Exception e) {
                btnSubmitRequest.setEnabled(true);
                Toast.makeText(StudentRequestLeaveActivity.this, e.getMessage(), Toast.LENGTH_LONG).show();
            }
        });
    }

    private void loadLeaveRequests() {
        repository.getStudentLeaveRequests(new TrackPointRepository.RepositoryCallback<List<LeaveRequestDto>>() {
            @Override
            public void onSuccess(List<LeaveRequestDto> result) {
                leaveList.clear();
                if (result != null) {
                    leaveList.addAll(result);
                }
                adapter.notifyDataSetChanged();

                if (leaveList.isEmpty()) {
                    tvEmptyState.setVisibility(View.VISIBLE);
                    rvMyLeaveRequests.setVisibility(View.GONE);
                } else {
                    tvEmptyState.setVisibility(View.GONE);
                    rvMyLeaveRequests.setVisibility(View.VISIBLE);
                }
            }

            @Override
            public void onError(Exception e) {
                if (leaveList.isEmpty()) {
                    tvEmptyState.setVisibility(View.VISIBLE);
                    rvMyLeaveRequests.setVisibility(View.GONE);
                }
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

    private class LeaveAdapter extends RecyclerView.Adapter<LeaveAdapter.ViewHolder> {
        private final List<LeaveRequestDto> list;

        LeaveAdapter(List<LeaveRequestDto> list) {
            this.list = list;
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_student_leave_request, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            LeaveRequestDto item = list.get(position);

            holder.tvLeaveDate.setText("Leave Date: " + formatDateForDisplay(item.getLeaveDate()));
            holder.tvReason.setText("Reason: " + (item.getReason() != null ? item.getReason() : ""));

            String status = item.getStatus() != null ? item.getStatus().toUpperCase() : "PENDING";
            holder.tvStatusBadge.setText(status);

            if ("APPROVED".equals(status)) {
                holder.tvStatusBadge.setBackgroundResource(R.drawable.bg_status_approved);
                holder.tvStatusBadge.setTextColor(Color.parseColor("#10B23E"));
                holder.tvAdminRemark.setVisibility(View.GONE);
            } else if ("REJECTED".equals(status)) {
                holder.tvStatusBadge.setBackgroundResource(R.drawable.bg_status_rejected);
                holder.tvStatusBadge.setTextColor(Color.parseColor("#DC3545"));
                if (item.getAdminRemark() != null && !item.getAdminRemark().trim().isEmpty()) {
                    holder.tvAdminRemark.setText("Admin Remark: " + item.getAdminRemark());
                    holder.tvAdminRemark.setVisibility(View.VISIBLE);
                } else {
                    holder.tvAdminRemark.setVisibility(View.GONE);
                }
            } else { // PENDING
                holder.tvStatusBadge.setBackgroundResource(R.drawable.bg_status_pending);
                holder.tvStatusBadge.setTextColor(Color.parseColor("#D97706"));
                holder.tvAdminRemark.setVisibility(View.GONE);
            }
        }

        @Override
        public int getItemCount() {
            return list.size();
        }

        class ViewHolder extends RecyclerView.ViewHolder {
            TextView tvLeaveDate, tvStatusBadge, tvReason, tvAdminRemark;

            ViewHolder(@NonNull View itemView) {
                super(itemView);
                tvLeaveDate = itemView.findViewById(R.id.tvLeaveDate);
                tvStatusBadge = itemView.findViewById(R.id.tvStatusBadge);
                tvReason = itemView.findViewById(R.id.tvReason);
                tvAdminRemark = itemView.findViewById(R.id.tvAdminRemark);
            }
        }
    }
}
