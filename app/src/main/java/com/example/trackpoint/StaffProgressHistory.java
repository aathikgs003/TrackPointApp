package com.example.trackpoint;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.WindowCompat;

import com.example.trackpoint.network.dto.DailyActivityDto;
import com.example.trackpoint.network.dto.StudentAdminDto;
import com.example.trackpoint.network.dto.StudentDto;
import com.example.trackpoint.repository.TrackPointRepository;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class StaffProgressHistory extends AppCompatActivity {

    ImageView btnBack;
    TextView txtHeaderTitle;
    EditText searchSubmission;
    Spinner spHistAdmin;
    TextView btnCustomDate;
    LinearLayout historyListContainer;

    int purple = Color.parseColor("#4935B8");

    Calendar filterCalendar = Calendar.getInstance();
    SimpleDateFormat sdf = new SimpleDateFormat("MMM dd, yyyy", Locale.US);
    String selectedDateStr = "";
    String preFilterStudentId = null;
    String preFilterStudentName = null;
    String filterAdminName = null;
    private int historyReqId = 0;

    static class SubmissionModel {
        String studentName, regId, dept, year, assignedAdmin;
        String formattedDate, dateLabel, notes, fileType, fileName, fileSize, fileUrl;
        String staffRemark, studentAdminRemark;
        boolean isSubmitted;

        SubmissionModel(String studentName, String regId, String dept, String year,
                        String assignedAdmin, String formattedDate, String dateLabel,
                        String notes, String fileType, String fileName, String fileSize,
                        String fileUrl, boolean isSubmitted, String staffRemark, String studentAdminRemark) {
            this.studentName = studentName;
            this.regId = regId;
            this.dept = dept;
            this.year = year;
            this.assignedAdmin = assignedAdmin;
            this.formattedDate = formattedDate;
            this.dateLabel = dateLabel;
            this.notes = notes;
            this.fileType = fileType;
            this.fileName = fileName;
            this.fileSize = fileSize;
            this.fileUrl = fileUrl != null ? fileUrl : "";
            this.isSubmitted = isSubmitted;
            this.staffRemark = staffRemark != null ? staffRemark : "";
            this.studentAdminRemark = studentAdminRemark != null ? studentAdminRemark : "";
        }
    }

    ArrayList<SubmissionModel> allSubmissions = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        getWindow().setStatusBarColor(purple);
        WindowCompat.getInsetsController(
                getWindow(),
                getWindow().getDecorView()
        ).setAppearanceLightStatusBars(false);

        setContentView(R.layout.activity_staff_progress_history);

        btnBack = findViewById(R.id.btnBack);
        txtHeaderTitle = findViewById(R.id.txtHeaderTitle);
        searchSubmission = findViewById(R.id.searchSubmission);
        spHistAdmin = findViewById(R.id.spHistAdmin);
        btnCustomDate = findViewById(R.id.btnCustomDate);
        historyListContainer = findViewById(R.id.historyListContainer);

        btnBack.setOnClickListener(v -> finish());

        SharedPreferences sessionPrefs = getSharedPreferences("SessionPrefs", MODE_PRIVATE);
        String userRole = sessionPrefs.getString("logged_in_role", "");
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

        // Setup Student Admin Spinner from Neon DB filtered for assigned Staff Admin
        TrackPointRepository.getInstance(this).getAllStudentAdmins(new TrackPointRepository.RepositoryCallback<List<StudentAdminDto>>() {
            @Override
            public void onSuccess(List<StudentAdminDto> adminList) {
                ArrayList<String> adminNames = new ArrayList<>();
                adminNames.add("All Student Admins");
                if (adminList != null) {
                    for (StudentAdminDto sa : adminList) {
                        if (sa.getName() != null && !sa.getName().trim().isEmpty()) {
                            String assignedStaff = sa.getAssignedStaffAdmin();
                            boolean matchesStaff = assignedStaff != null &&
                                    ((!staffName.isEmpty() && assignedStaff.equalsIgnoreCase(staffName))
                                     || (!staffId.isEmpty() && assignedStaff.equalsIgnoreCase(staffId)));

                            if ("STAFF_ADMIN".equalsIgnoreCase(userRole) || !staffName.isEmpty()) {
                                if (!matchesStaff) continue;
                            }

                            if (!adminNames.contains(sa.getName().trim())) {
                                adminNames.add(sa.getName().trim());
                            }
                        }
                    }
                }
                setupSpinner(spHistAdmin, adminNames.toArray(new String[0]));
            }

            @Override
            public void onError(Exception e) {
                setupSpinner(spHistAdmin, new String[]{"All Admins"});
            }
        });

        // Check for Intent Extras
        boolean weeklyOnly = getIntent().getBooleanExtra("weeklyOnly", false);
        boolean dailyAdminMode = getIntent().getBooleanExtra("dailyAdminMode", false);
        filterAdminName = getIntent().getStringExtra("adminName");
        preFilterStudentId = getIntent().getStringExtra("studentId");
        preFilterStudentName = getIntent().getStringExtra("studentName");

        String todayFormatted = sdf.format(filterCalendar.getTime());

        if (dailyAdminMode && filterAdminName != null && !filterAdminName.isEmpty()) {
            txtHeaderTitle.setText(filterAdminName + " • Daily Progress");
            spHistAdmin.setVisibility(View.GONE);
            selectedDateStr = todayFormatted;
            btnCustomDate.setText(todayFormatted);
        } else if (weeklyOnly && preFilterStudentName != null && !preFilterStudentName.isEmpty()) {
            txtHeaderTitle.setText(preFilterStudentName + " • This Week");
            spHistAdmin.setVisibility(View.GONE);
            btnCustomDate.setText("This Week (Last 7 Days)");
            selectedDateStr = "";
        } else if (preFilterStudentName != null && !preFilterStudentName.isEmpty()) {
            txtHeaderTitle.setText(preFilterStudentName + " - History");
            spHistAdmin.setVisibility(View.GONE);
            selectedDateStr = todayFormatted;
            btnCustomDate.setText(todayFormatted);
        } else {
            selectedDateStr = todayFormatted;
            btnCustomDate.setText(todayFormatted);
        }

        spHistAdmin.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                applyFilters();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });

        searchSubmission.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                applyFilters();
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        btnCustomDate.setOnClickListener(v -> {
            DatePickerDialog dialog = new DatePickerDialog(
                    this,
                    (view, year, month, dayOfMonth) -> {
                        filterCalendar.set(Calendar.YEAR, year);
                        filterCalendar.set(Calendar.MONTH, month);
                        filterCalendar.set(Calendar.DAY_OF_MONTH, dayOfMonth);

                        selectedDateStr = sdf.format(filterCalendar.getTime());
                        btnCustomDate.setText(selectedDateStr);
                        loadSubmissionsFromDatabase();
                    },
                    filterCalendar.get(Calendar.YEAR),
                    filterCalendar.get(Calendar.MONTH),
                    filterCalendar.get(Calendar.DAY_OF_MONTH)
            );
            dialog.getDatePicker().setMaxDate(System.currentTimeMillis());
            dialog.show();
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadSubmissionsFromDatabase();
    }

    private void loadSubmissionsFromDatabase() {
        allSubmissions.clear();
        final int activeReqId = ++historyReqId;

        SimpleDateFormat keyFmt = new SimpleDateFormat("yyyy_MM_dd", Locale.getDefault());
        String todayKeyStr = keyFmt.format(filterCalendar.getTime());
        String todayFormatted = sdf.format(filterCalendar.getTime());

        SharedPreferences sessionPrefs = getSharedPreferences("SessionPrefs", MODE_PRIVATE);
        String userRole = sessionPrefs.getString("logged_in_role", "");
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
                if (activeReqId != historyReqId) return;

                List<String> assignedSaNamesAndIds = new ArrayList<>();
                if (!staffName.isEmpty()) assignedSaNamesAndIds.add(staffName.toLowerCase());
                if (!staffId.isEmpty()) assignedSaNamesAndIds.add(staffId.toLowerCase());

                if (studentAdmins != null) {
                    for (StudentAdminDto sa : studentAdmins) {
                        String assignedStaff = sa.getAssignedStaffAdmin();
                        if (assignedStaff != null && !assignedStaff.trim().isEmpty()) {
                            if ((!staffName.isEmpty() && assignedStaff.equalsIgnoreCase(staffName))
                                    || (!staffId.isEmpty() && assignedStaff.equalsIgnoreCase(staffId))) {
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

                cloudRepo.getAllStudents(new TrackPointRepository.RepositoryCallback<List<StudentDto>>() {
                    @Override
                    public void onSuccess(List<StudentDto> studentList) {
                        if (activeReqId != historyReqId) return;

                        if (studentList == null || studentList.isEmpty()) {
                            applyFilters();
                            return;
                        }

                        List<StudentDto> targetStudents = new ArrayList<>();
                        for (StudentDto s : studentList) {
                            if (s.getName() == null) continue;

                            if (preFilterStudentId != null && !preFilterStudentId.isEmpty()) {
                                if (s.getRegisterNumber() != null && s.getRegisterNumber().equalsIgnoreCase(preFilterStudentId)) {
                                    targetStudents.add(s);
                                    break;
                                }
                            } else if (preFilterStudentName != null && !preFilterStudentName.isEmpty()) {
                                if (s.getName().equalsIgnoreCase(preFilterStudentName)) {
                                    targetStudents.add(s);
                                    break;
                                }
                            } else if (filterAdminName != null && !filterAdminName.isEmpty()) {
                                if (s.getAssignedAdmin() != null && s.getAssignedAdmin().equalsIgnoreCase(filterAdminName)) {
                                    targetStudents.add(s);
                                }
                            } else if (!staffName.isEmpty()) {
                                String assignedAdmin = s.getAssignedAdmin();
                                boolean belongsToStaff = assignedAdmin != null && !assignedAdmin.trim().isEmpty()
                                        && assignedSaNamesAndIds.contains(assignedAdmin.trim().toLowerCase());
                                if (belongsToStaff) {
                                    targetStudents.add(s);
                                }
                            } else {
                                targetStudents.add(s);
                            }
                        }

                        if (targetStudents.isEmpty()) {
                            applyFilters();
                            return;
                        }

                        final int[] processed = {0};

                        for (StudentDto s : targetStudents) {
                            final String regNo = s.getRegisterNumber() != null ? s.getRegisterNumber() : "REG";
                            final String dept = s.getDepartment() != null ? s.getDepartment() : "CSE";
                            final String yr = s.getYear() != null ? s.getYear() : "III Year";
                            final String admin = s.getAssignedAdmin() != null ? s.getAssignedAdmin() : "";

                            cloudRepo.getDailyActivity(regNo, todayKeyStr, new TrackPointRepository.RepositoryCallback<DailyActivityDto>() {
                                @Override
                                public void onSuccess(DailyActivityDto dbModel) {
                                    if (activeReqId != historyReqId) return;

                                    boolean isSub = (dbModel != null && ((dbModel.getFileName() != null && !dbModel.getFileName().isEmpty()) || (dbModel.getNotes() != null && !dbModel.getNotes().isEmpty())));
                                    String notes = (dbModel != null && dbModel.getNotes() != null && !dbModel.getNotes().isEmpty()) ?
                                            dbModel.getNotes() : "No activity document or description submitted for this date.";
                                    String fileName = (dbModel != null && dbModel.getFileName() != null && !dbModel.getFileName().isEmpty()) ?
                                            dbModel.getFileName() : "No File Uploaded";
                                    String submitTime = (dbModel != null && dbModel.getSubmitTime() != null && !dbModel.getSubmitTime().isEmpty()) ?
                                            dbModel.getSubmitTime() : "Not Submitted";
                                    String fileUrl = (dbModel != null && dbModel.getFileUrl() != null) ? dbModel.getFileUrl() : "";
                                    String staffRemark = dbModel != null ? dbModel.getStaffRemark() : "";
                                    String studentAdminRemark = dbModel != null ? dbModel.getStudentAdminRemark() : "";

                                    String fileType = isSub && !fileName.equals("No File Uploaded") ?
                                            (fileName.endsWith(".png") || fileName.endsWith(".jpg") ? "Image" : "PDF") : "None";

                                    allSubmissions.add(new SubmissionModel(
                                            s.getName(), regNo, dept, yr, admin,
                                            todayKeyStr, isSub ? submitTime : "Not Submitted",
                                            notes, fileType, fileName, "1.2 MB", fileUrl, isSub,
                                            staffRemark, studentAdminRemark
                                    ));

                                    processed[0]++;
                                    if (processed[0] == targetStudents.size()) {
                                        applyFilters();
                                    }
                                }

                                @Override
                                public void onError(Exception e) {
                                    if (activeReqId != historyReqId) return;

                                    allSubmissions.add(new SubmissionModel(
                                            s.getName(), regNo, dept, yr, admin,
                                            todayKeyStr, "Not Submitted",
                                            "No activity document or description submitted for this date.",
                                            "None", "No File Uploaded", "0 KB", "", false,
                                            "", ""
                                    ));

                                    processed[0]++;
                                    if (processed[0] == targetStudents.size()) {
                                        applyFilters();
                                    }
                                }
                            });
                        }
                    }

                    @Override
                    public void onError(Exception e) {
                        applyFilters();
                    }
                });
            }

            @Override
            public void onError(Exception e) {
                applyFilters();
            }
        });
    }

    private void setupSpinner(Spinner spinner, String[] items) {
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, R.layout.spinner_item, items);
        adapter.setDropDownViewResource(R.layout.spinner_dropdown_item);
        spinner.setAdapter(adapter);
    }

    private void applyFilters() {
        if (historyListContainer == null) return;
        historyListContainer.removeAllViews();

        String query = searchSubmission.getText().toString().toLowerCase().trim();
        String selectedAdmin = (spHistAdmin != null && spHistAdmin.getVisibility() == View.VISIBLE && spHistAdmin.getSelectedItem() != null)
                ? spHistAdmin.getSelectedItem().toString() : "All Student Admins";

        int cardCount = 0;

        for (SubmissionModel sub : allSubmissions) {
            if (preFilterStudentId != null && !preFilterStudentId.isEmpty() && !sub.regId.equalsIgnoreCase(preFilterStudentId)) {
                continue;
            }

            if (preFilterStudentName != null && !preFilterStudentName.isEmpty() && !sub.studentName.equalsIgnoreCase(preFilterStudentName)) {
                continue;
            }

            if (!selectedAdmin.equalsIgnoreCase("All Student Admins") && !selectedAdmin.equalsIgnoreCase("All Admins") && !sub.assignedAdmin.equalsIgnoreCase(selectedAdmin)) {
                continue;
            }

            if (!query.isEmpty()
                    && !sub.studentName.toLowerCase().contains(query)
                    && !sub.regId.toLowerCase().contains(query)) {
                continue;
            }

            addSubmissionCard(sub);
            cardCount++;
        }

        if (cardCount == 0) {
            TextView emptyView = new TextView(this);
            String displayDate = selectedDateStr.isEmpty() ? "selected date" : selectedDateStr;
            if (preFilterStudentName != null && !preFilterStudentName.isEmpty()) {
                emptyView.setText("No activity found for " + preFilterStudentName + " on " + displayDate);
            } else if (filterAdminName != null && !filterAdminName.isEmpty()) {
                emptyView.setText("No activity found for " + filterAdminName + "'s assigned students on " + displayDate);
            } else {
                emptyView.setText("No activity found for " + displayDate);
            }
            emptyView.setPadding(dpToPx(16), dpToPx(32), dpToPx(16), dpToPx(32));
            emptyView.setGravity(Gravity.CENTER);
            emptyView.setTextSize(14);
            emptyView.setTextColor(Color.parseColor("#68738A"));
            historyListContainer.addView(emptyView);
        }
    }

    private void addSubmissionCard(SubmissionModel sub) {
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

        LinearLayout headerRow = new LinearLayout(this);
        headerRow.setOrientation(LinearLayout.HORIZONTAL);
        headerRow.setGravity(Gravity.CENTER_VERTICAL);

        ImageView avatar = new ImageView(this);
        LinearLayout.LayoutParams avatarParams = new LinearLayout.LayoutParams(dpToPx(40), dpToPx(40));
        avatar.setLayoutParams(avatarParams);
        avatar.setPadding(dpToPx(8), dpToPx(8), dpToPx(8), dpToPx(8));
        avatar.setImageResource(R.drawable.profile_symbol);
        avatar.setColorFilter(purple);
        avatar.setBackgroundResource(R.drawable.card_purple);

        LinearLayout infoCol = new LinearLayout(this);
        LinearLayout.LayoutParams infoParams = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        infoCol.setLayoutParams(infoParams);
        infoCol.setOrientation(LinearLayout.VERTICAL);
        infoCol.setPadding(dpToPx(10), 0, 0, 0);

        TextView tvName = new TextView(this);
        tvName.setText(sub.studentName);
        tvName.setTypeface(null, Typeface.BOLD);
        tvName.setTextSize(15);
        tvName.setTextColor(Color.parseColor("#18233F"));

        TextView tvSub = new TextView(this);
        tvSub.setText(sub.regId + " • " + sub.dept + " (" + sub.year + ")");
        tvSub.setTextSize(12);
        tvSub.setTextColor(Color.parseColor("#68738A"));

        infoCol.addView(tvName);
        infoCol.addView(tvSub);

        TextView tvDate = new TextView(this);
        tvDate.setText(sub.dateLabel);
        tvDate.setTextSize(11);
        tvDate.setTextColor(Color.parseColor("#68738A"));

        headerRow.addView(avatar);
        headerRow.addView(infoCol);
        headerRow.addView(tvDate);

        TextView tvNotes = new TextView(this);
        tvNotes.setText(sub.notes);
        tvNotes.setTextSize(13);
        tvNotes.setTextColor(Color.parseColor("#18233F"));
        tvNotes.setPadding(0, dpToPx(10), 0, dpToPx(10));

        card.addView(headerRow);
        card.addView(tvNotes);

        if (sub.staffRemark != null && !sub.staffRemark.trim().isEmpty()) {
            TextView tvStaffLbl = new TextView(this);
            tvStaffLbl.setText("Staff Admin Remarks");
            tvStaffLbl.setTextSize(11);
            tvStaffLbl.setTextColor(Color.parseColor("#68738A"));

            TextView tvStaffVal = new TextView(this);
            tvStaffVal.setText(sub.staffRemark.trim());
            tvStaffVal.setTextSize(13);
            tvStaffVal.setTextColor(Color.parseColor("#18233F"));
            tvStaffVal.setBackgroundColor(Color.parseColor("#F5F3FF"));
            tvStaffVal.setPadding(dpToPx(8), dpToPx(8), dpToPx(8), dpToPx(8));

            card.addView(tvStaffLbl);
            card.addView(tvStaffVal);
        }

        if (sub.studentAdminRemark != null && !sub.studentAdminRemark.trim().isEmpty()) {
            TextView tvSaLbl = new TextView(this);
            tvSaLbl.setText("Student Admin Remarks");
            tvSaLbl.setTextSize(11);
            tvSaLbl.setTextColor(Color.parseColor("#68738A"));
            tvSaLbl.setPadding(0, dpToPx(6), 0, 0);

            TextView tvSaVal = new TextView(this);
            tvSaVal.setText(sub.studentAdminRemark.trim());
            tvSaVal.setTextSize(13);
            tvSaVal.setTextColor(Color.parseColor("#18233F"));
            tvSaVal.setBackgroundColor(Color.parseColor("#F5F3FF"));
            tvSaVal.setPadding(dpToPx(8), dpToPx(8), dpToPx(8), dpToPx(8));

            card.addView(tvSaLbl);
            card.addView(tvSaVal);
        }

        card.setOnClickListener(v -> {
            Intent intent = new Intent(StaffProgressHistory.this, StaffSubmissionDetails.class);
            intent.putExtra("studentName", sub.studentName);
            intent.putExtra("studentId", sub.regId);
            intent.putExtra("department", sub.dept);
            intent.putExtra("year", sub.year);
            intent.putExtra("assignedAdmin", sub.assignedAdmin);
            intent.putExtra("submittedDate", sub.dateLabel);
            intent.putExtra("dateKey", sub.formattedDate);
            intent.putExtra("fileUrl", sub.fileUrl);
            intent.putExtra("notes", sub.notes);
            intent.putExtra("fileName", sub.fileName);
            intent.putExtra("fileSize", sub.fileSize);
            intent.putExtra("fileType", sub.fileType);
            intent.putExtra("isSubmitted", sub.isSubmitted);
            startActivity(intent);
        });

        historyListContainer.addView(card);
    }

    private int dpToPx(int dp) {
        return Math.round(dp * getResources().getDisplayMetrics().density);
    }
}
