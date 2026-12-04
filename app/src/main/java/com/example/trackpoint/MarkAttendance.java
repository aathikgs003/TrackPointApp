package com.example.trackpoint;

import android.app.DatePickerDialog;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.trackpoint.network.dto.AttendanceDto;
import com.example.trackpoint.network.dto.StudentDto;
import com.example.trackpoint.repository.TrackPointRepository;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class MarkAttendance extends AppCompatActivity {

    ImageView btnBack, imgMarkedBannerIcon;
    TextView tvAttendanceDate, tvMarkedBannerTitle, tvMarkedBannerSub;
    Spinner spYear;
    Button btnAllPresent, btnAllAbsent, btnSubmitAttendance;
    LinearLayout layoutMarkedBanner, layoutMarkAllButtons;

    LinearLayout attendanceList;
    Calendar selectedCalendar;
    TrackPointRepository repository;
    String loggedInAdminName = "";

    boolean isAttendanceSubmittedToday = false;
    boolean isEditMode = false;

    static class AttendanceStudent {
        String name;
        String regNo;
        String year;

        AttendanceStudent(String name, String regNo, String year) {
            this.name = name;
            this.regNo = regNo;
            this.year = year;
        }
    }

    ArrayList<AttendanceStudent> allStudents = new ArrayList<>();
    ArrayList<AttendanceStudent> currentFilteredList = new ArrayList<>();
    ArrayList<Spinner> statusSpinners = new ArrayList<>();

    String[] attendanceOptions = {
            "Not Mentioned", "Present", "Absent"
    };

    private int renderRequestId = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_mark_attendance);

        repository = TrackPointRepository.getInstance(this);

        SharedPreferences sessionPrefs = getSharedPreferences("SessionPrefs", MODE_PRIVATE);
        loggedInAdminName = sessionPrefs.getString("logged_in_admin_name", "");

        btnBack = findViewById(R.id.btnBack);
        tvAttendanceDate = findViewById(R.id.tvAttendanceDate);
        spYear = findViewById(R.id.spYear);

        btnAllPresent = findViewById(R.id.btnAllPresent);
        btnAllAbsent = findViewById(R.id.btnAllAbsent);
        btnSubmitAttendance = findViewById(R.id.btnSubmitAttendance);

        layoutMarkedBanner = findViewById(R.id.layoutMarkedBanner);
        layoutMarkAllButtons = findViewById(R.id.layoutMarkAllButtons);
        tvMarkedBannerTitle = findViewById(R.id.tvMarkedBannerTitle);
        tvMarkedBannerSub = findViewById(R.id.tvMarkedBannerSub);
        imgMarkedBannerIcon = findViewById(R.id.imgMarkedBannerIcon);

        attendanceList = findViewById(R.id.attendanceList);

        setSpinner(spYear, new String[]{
                "All Years", "I Year", "II Year",
                "III Year", "IV Year"
        });

        selectedCalendar = Calendar.getInstance();
        updateDate(selectedCalendar);

        tvAttendanceDate.setOnClickListener(v -> {
            DatePickerDialog dialog = new DatePickerDialog(
                    this,
                    (view, year, month, day) -> {
                        isEditMode = false;
                        selectedCalendar.set(year, month, day);
                        updateDate(selectedCalendar);
                        filterStudents();
                    },
                    selectedCalendar.get(Calendar.YEAR),
                    selectedCalendar.get(Calendar.MONTH),
                    selectedCalendar.get(Calendar.DAY_OF_MONTH)
            );

            dialog.show();
        });

        spYear.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                filterStudents();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });

        btnAllPresent.setOnClickListener(v -> {
            for (Spinner spinner : statusSpinners) {
                spinner.setSelection(1); // Selection 1 is "Present"
            }
        });

        btnAllAbsent.setOnClickListener(v -> {
            for (Spinner spinner : statusSpinners) {
                spinner.setSelection(2); // Selection 2 is "Absent"
            }
        });

        btnBack.setOnClickListener(v -> finish());

        btnSubmitAttendance.setOnClickListener(v -> {
            if (isAttendanceSubmittedToday && !isEditMode) {
                isEditMode = true;
                applyAttendanceUiState();
            } else {
                submitAttendanceData();
            }
        });

        loadStudentsFromNeon();
    }

    private void loadStudentsFromNeon() {
        allStudents.clear();
        SharedPreferences sessionPrefs = getSharedPreferences("SessionPrefs", MODE_PRIVATE);
        String role = sessionPrefs.getString("logged_in_role", "STUDENT_ADMIN");
        String adminName = sessionPrefs.getString("logged_in_admin_name", "");

        repository.getAllStudents(new TrackPointRepository.RepositoryCallback<List<StudentDto>>() {
            @Override
            public void onSuccess(List<StudentDto> studentList) {
                allStudents.clear();
                Set<String> seenRegs = new HashSet<>();
                if (studentList != null) {
                    for (StudentDto s : studentList) {
                        String reg = s.getRegisterNumber();
                        if (reg != null && !seenRegs.contains(reg.toLowerCase())) {
                            boolean isAssigned = !"STUDENT_ADMIN".equalsIgnoreCase(role) ||
                                    (adminName.isEmpty() || s.getAssignedAdmin() == null || s.getAssignedAdmin().equalsIgnoreCase(adminName));

                            if (isAssigned) {
                                seenRegs.add(reg.toLowerCase());
                                allStudents.add(new AttendanceStudent(s.getName(), s.getRegisterNumber(), s.getYear()));
                            }
                        }
                    }
                }
                filterStudents();
            }

            @Override
            public void onError(Exception e) {
                allStudents.clear();
                filterStudents();
            }
        });
    }

    private void submitAttendanceData() {
        SimpleDateFormat keyFmt = new SimpleDateFormat("yyyy_MM_dd", Locale.US);
        String dateKey = keyFmt.format(selectedCalendar.getTime());
        SimpleDateFormat displayFmt = new SimpleDateFormat("MMM dd, yyyy", Locale.US);
        String dateDisplayStr = displayFmt.format(selectedCalendar.getTime());

        String title = isEditMode ? "Confirm Save Changes" : "Confirm Submit Attendance";
        String msg = isEditMode ? "Are you sure you want to update attendance records for " + dateDisplayStr + "?"
                               : "Are you sure you want to submit attendance records for " + dateDisplayStr + "?";
        String btnText = isEditMode ? "Save Changes" : "Submit Attendance";

        ConfirmationDialogHelper.showConfirmationDialog(
                this,
                ConfirmationDialogHelper.ActionType.UPDATE,
                title,
                msg,
                btnText,
                () -> {
                    SharedPreferences prefs = getSharedPreferences("AttendanceStore", MODE_PRIVATE);
                    SharedPreferences.Editor editor = prefs.edit();

                    ArrayList<AttendanceDto> batchList = new ArrayList<>();

                    for (int i = 0; i < statusSpinners.size(); i++) {
                        if (i < currentFilteredList.size()) {
                            AttendanceStudent s = currentFilteredList.get(i);
                            String selectedOption = statusSpinners.get(i).getSelectedItem() != null ?
                                    statusSpinners.get(i).getSelectedItem().toString() : "Not Mentioned";

                            String finalStatusVal = "Present".equalsIgnoreCase(selectedOption) ? "Present" :
                                    ("Absent".equalsIgnoreCase(selectedOption) ? "Absent" : "Not Mentioned");

                            editor.putString("status_" + s.regNo + "_" + dateKey, finalStatusVal);

                            batchList.add(new AttendanceDto(
                                    s.regNo,
                                    dateKey,
                                    finalStatusVal,
                                    loggedInAdminName != null ? loggedInAdminName : "Student Admin"
                            ));
                        }
                    }

                    editor.apply();

                    if (btnSubmitAttendance != null) btnSubmitAttendance.setEnabled(false);

                    repository.recordAttendanceBatch(batchList, new TrackPointRepository.RepositoryCallback<Void>() {
                        @Override
                        public void onSuccess(Void result) {
                            if (btnSubmitAttendance != null) btnSubmitAttendance.setEnabled(true);
                            Toast.makeText(MarkAttendance.this, "Today's attendance saved to Neon database!", Toast.LENGTH_SHORT).show();
                            isAttendanceSubmittedToday = true;
                            isEditMode = false;
                            loadStudentsFromNeon();
                        }

                        @Override
                        public void onError(Exception e) {
                            if (btnSubmitAttendance != null) btnSubmitAttendance.setEnabled(true);
                            Toast.makeText(MarkAttendance.this, "Failed to save attendance: " + (e != null ? e.getMessage() : "Server error"), Toast.LENGTH_SHORT).show();
                        }
                    });
                }
        );
    }

    private void applyAttendanceUiState() {
        if (isAttendanceSubmittedToday && !isEditMode) {
            // Mode A: Today's Attendance Marked (Read-Only)
            if (layoutMarkedBanner != null) {
                layoutMarkedBanner.setVisibility(View.VISIBLE);
                layoutMarkedBanner.setBackgroundResource(R.drawable.card_green);
            }
            if (imgMarkedBannerIcon != null) {
                imgMarkedBannerIcon.setImageResource(R.drawable.check_circle_symbol);
                imgMarkedBannerIcon.setColorFilter(android.graphics.Color.parseColor("#10B23E"));
            }
            if (tvMarkedBannerTitle != null) {
                tvMarkedBannerTitle.setText("Today's Attendance Marked");
                tvMarkedBannerTitle.setTextColor(android.graphics.Color.parseColor("#10B23E"));
            }
//            if (tvMarkedBannerSub != null) {
//                tvMarkedBannerSub.setText("Saved in Neon database. Tap Edit Attendance to make changes.");
//            }

            if (layoutMarkAllButtons != null) layoutMarkAllButtons.setVisibility(View.GONE);

            for (Spinner spinner : statusSpinners) {
                spinner.setEnabled(false);
            }

            if (btnSubmitAttendance != null) {
                btnSubmitAttendance.setText("Edit Attendance");
                btnSubmitAttendance.setEnabled(true);
            }

        } else if (isAttendanceSubmittedToday && isEditMode) {
            // Mode B: Editing Today's Attendance
            if (layoutMarkedBanner != null) {
                layoutMarkedBanner.setVisibility(View.VISIBLE);
                layoutMarkedBanner.setBackgroundResource(R.drawable.card_yellow);
            }
            if (imgMarkedBannerIcon != null) {
                imgMarkedBannerIcon.setImageResource(R.drawable.pending_symbol);
                imgMarkedBannerIcon.setColorFilter(android.graphics.Color.parseColor("#D97706"));
            }
            if (tvMarkedBannerTitle != null) {
                tvMarkedBannerTitle.setText("Editing Today's Attendance");
                tvMarkedBannerTitle.setTextColor(android.graphics.Color.parseColor("#D97706"));
            }
            if (tvMarkedBannerSub != null) {
                tvMarkedBannerSub.setText("Modify statuses below and tap Save Changes.");
            }

            if (layoutMarkAllButtons != null) layoutMarkAllButtons.setVisibility(View.VISIBLE);

            for (Spinner spinner : statusSpinners) {
                spinner.setEnabled(true);
            }

            if (btnSubmitAttendance != null) {
                btnSubmitAttendance.setText("Save Changes");
                btnSubmitAttendance.setEnabled(true);
            }

        } else {
            // Mode C: Attendance Not Marked Yet
            if (layoutMarkedBanner != null) layoutMarkedBanner.setVisibility(View.GONE);
            if (layoutMarkAllButtons != null) layoutMarkAllButtons.setVisibility(View.VISIBLE);

            for (Spinner spinner : statusSpinners) {
                spinner.setEnabled(true);
            }

            if (btnSubmitAttendance != null) {
                btnSubmitAttendance.setText("Submit Attendance");
                btnSubmitAttendance.setEnabled(true);
            }
        }
    }

    private void filterStudents() {
        if (spYear == null || spYear.getSelectedItem() == null) {
            return;
        }

        String selectedYear = spYear.getSelectedItem().toString();
        currentFilteredList.clear();

        for (AttendanceStudent s : allStudents) {
            boolean matchesYear = selectedYear.equals("Select Year") ||
                    selectedYear.equals("All Years") ||
                    s.year.equalsIgnoreCase(selectedYear);

            if (matchesYear) {
                currentFilteredList.add(s);
            }
        }

        displayStudents(currentFilteredList);
    }

    private void displayStudents(ArrayList<AttendanceStudent> list) {
        if (attendanceList == null) return;
        attendanceList.removeAllViews();
        statusSpinners.clear();

        final int activeReqId = ++renderRequestId;

        LayoutInflater inflater = LayoutInflater.from(this);

        if (list.isEmpty()) {
            TextView emptyView = new TextView(this);
            emptyView.setText("No students assigned to " + loggedInAdminName + " found in Neon database");
            emptyView.setPadding(16, 32, 16, 32);
            emptyView.setGravity(android.view.Gravity.CENTER);
            emptyView.setTextColor(android.graphics.Color.parseColor("#68738A"));
            attendanceList.addView(emptyView);

            isAttendanceSubmittedToday = false;
            applyAttendanceUiState();
            return;
        }

        SimpleDateFormat keyFmt = new SimpleDateFormat("yyyy_MM_dd", Locale.US);
        String dateKey = keyFmt.format(selectedCalendar.getTime());

        final int[] markedCount = {0};
        final int totalCount = list.size();
        final int[] processedCount = {0};

        for (AttendanceStudent student : list) {
            View row = inflater.inflate(
                    R.layout.item_attendance,
                    attendanceList,
                    false
            );

            TextView name = row.findViewById(R.id.tvStudentName);
            Spinner status = row.findViewById(R.id.spAttendanceStatus);

            name.setText(student.name);
            setSpinner(status, attendanceOptions);

            // Default to 0 ("Not Mentioned") for the newly selected date
            status.setSelection(0);

            // Query live status from Neon PostgreSQL attendance table for this student and selected date
            repository.getAttendanceStatus(student.regNo, dateKey, new TrackPointRepository.RepositoryCallback<AttendanceDto>() {
                @Override
                public void onSuccess(AttendanceDto attDto) {
                    if (activeReqId != renderRequestId) return;
                    if (attDto != null && attDto.getStatus() != null) {
                        if ("Present".equalsIgnoreCase(attDto.getStatus())) {
                            status.setSelection(1);
                            markedCount[0]++;
                        } else if ("Absent".equalsIgnoreCase(attDto.getStatus())) {
                            status.setSelection(2);
                            markedCount[0]++;
                        } else {
                            status.setSelection(0);
                        }
                    } else {
                        status.setSelection(0);
                    }

                    processedCount[0]++;
                    if (processedCount[0] == totalCount) {
                        isAttendanceSubmittedToday = markedCount[0] > 0;
                        applyAttendanceUiState();
                    }
                }

                @Override
                public void onError(Exception e) {
                    if (activeReqId != renderRequestId) return;
                    status.setSelection(0);
                    processedCount[0]++;
                    if (processedCount[0] == totalCount) {
                        isAttendanceSubmittedToday = markedCount[0] > 0;
                        applyAttendanceUiState();
                    }
                }
            });

            statusSpinners.add(status);
            attendanceList.addView(row);
        }
    }

    private void updateDate(Calendar calendar) {
        SimpleDateFormat format = new SimpleDateFormat("MMM dd, yyyy", Locale.getDefault());
        tvAttendanceDate.setText("📅   " + format.format(calendar.getTime()));
    }

    private void setSpinner(Spinner spinner, String[] items) {
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                R.layout.spinner_item,
                items
        );

        adapter.setDropDownViewResource(
                R.layout.spinner_dropdown_item
        );

        spinner.setAdapter(adapter);
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadStudentsFromNeon();
    }
}
