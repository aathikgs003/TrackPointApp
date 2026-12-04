package com.example.trackpoint;

import android.app.DownloadManager;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.pdf.PdfDocument;
import android.os.Bundle;
import android.os.Environment;
import android.view.Gravity;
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
import androidx.core.view.WindowCompat;

import com.example.trackpoint.network.dto.AttendanceDto;
import com.example.trackpoint.network.dto.StudentAdminDto;
import com.example.trackpoint.network.dto.StudentDto;
import com.example.trackpoint.repository.TrackPointRepository;

import java.io.File;
import java.io.FileOutputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class StaffAttendanceReport extends AppCompatActivity {

    ImageView btnBack;
    Spinner spAttDepartment, spAttYear;
    TextView txtOverallAttendance, txtLowAttendanceCount;
    LinearLayout attendanceListContainer;
    Button btnDownloadPdf;

    String filterAdminName = null;

    static class AttendanceReportItem {
        String studentName, regNo, dept, year;
        int presentCount, totalCount, percentage;

        AttendanceReportItem(String studentName, String regNo, String dept, String year, int presentCount, int totalCount) {
            this.studentName = studentName;
            this.regNo = regNo;
            this.dept = dept;
            this.year = year;
            this.presentCount = presentCount;
            this.totalCount = totalCount;
            this.percentage = totalCount > 0 ? (presentCount * 100 / totalCount) : 100;
        }
    }

    private final List<AttendanceReportItem> currentAttendanceList = new ArrayList<>();
    private int attendanceReqId = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        getWindow().setStatusBarColor(Color.parseColor("#4935B8"));
        WindowCompat.getInsetsController(
                getWindow(),
                getWindow().getDecorView()
        ).setAppearanceLightStatusBars(false);

        setContentView(R.layout.activity_staff_attendance_report);

        btnBack = findViewById(R.id.btnBack);
        spAttDepartment = findViewById(R.id.spAttDepartment);
        spAttYear = findViewById(R.id.spAttYear);
        txtOverallAttendance = findViewById(R.id.txtOverallAttendance);
        txtLowAttendanceCount = findViewById(R.id.txtLowAttendanceCount);
        attendanceListContainer = findViewById(R.id.attendanceListContainer);
        btnDownloadPdf = findViewById(R.id.btnDownloadPdf);

        filterAdminName = getIntent().getStringExtra("adminName");

        btnBack.setOnClickListener(v -> finish());

        setupSpinner(spAttDepartment, new String[]{"All Departments", "CSE", "AI & DS", "ECE", "IT"});
        setupSpinner(spAttYear, new String[]{"All Years", "I Year", "II Year", "III Year", "IV Year"});

        AdapterView.OnItemSelectedListener listener = new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                renderAttendance();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        };

        spAttDepartment.setOnItemSelectedListener(listener);
        spAttYear.setOnItemSelectedListener(listener);

        btnDownloadPdf.setOnClickListener(v -> generateAndDownloadPdf());
    }

    @Override
    protected void onResume() {
        super.onResume();
        renderAttendance();
    }

    private void setupSpinner(Spinner spinner, String[] items) {
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, R.layout.spinner_item, items);
        adapter.setDropDownViewResource(R.layout.spinner_dropdown_item);
        spinner.setAdapter(adapter);
    }

    private void renderAttendance() {
        if (attendanceListContainer == null) return;
        attendanceListContainer.removeAllViews();
        currentAttendanceList.clear();

        final int activeReqId = ++attendanceReqId;

        android.content.SharedPreferences sessionPrefs = getSharedPreferences("SessionPrefs", MODE_PRIVATE);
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

        final String dept = spAttDepartment.getSelectedItem() != null ? spAttDepartment.getSelectedItem().toString() : "All Departments";
        final String year = spAttYear.getSelectedItem() != null ? spAttYear.getSelectedItem().toString() : "All Years";

        TrackPointRepository cloudRepo = TrackPointRepository.getInstance(this);

        cloudRepo.getAllStudentAdmins(new TrackPointRepository.RepositoryCallback<List<StudentAdminDto>>() {
            @Override
            public void onSuccess(List<StudentAdminDto> studentAdmins) {
                if (activeReqId != attendanceReqId) return;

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
                    public void onSuccess(List<StudentDto> allStudents) {
                        if (activeReqId != attendanceReqId) return;

                        if (allStudents == null || allStudents.isEmpty()) {
                            showEmptyView(!staffName.isEmpty() ? "No students assigned to " + staffName + " in Neon database" : "No students found in Neon database");
                            return;
                        }

                        List<StudentDto> filteredStudents = new ArrayList<>();
                        for (StudentDto s : allStudents) {
                            if (s.getName() == null) continue;

                            if (filterAdminName != null && !filterAdminName.isEmpty()) {
                                if (s.getAssignedAdmin() != null && !s.getAssignedAdmin().equalsIgnoreCase(filterAdminName)) {
                                    continue;
                                }
                            } else if (!staffName.isEmpty()) {
                                String assignedAdmin = s.getAssignedAdmin();
                                boolean belongsToStaff = assignedAdmin != null && !assignedAdmin.trim().isEmpty()
                                        && assignedSaNamesAndIds.contains(assignedAdmin.trim().toLowerCase());
                                if (!belongsToStaff) continue;
                            }

                            if (!dept.equals("All Departments") && s.getDepartment() != null && !s.getDepartment().equalsIgnoreCase(dept)) {
                                continue;
                            }

                            if (!year.equals("All Years") && s.getYear() != null && !s.getYear().equalsIgnoreCase(year)) {
                                continue;
                            }

                            filteredStudents.add(s);
                        }

                        if (filteredStudents.isEmpty()) {
                            showEmptyView(filterAdminName != null && !filterAdminName.isEmpty() ?
                                    "No students assigned to " + filterAdminName + " in Neon database" :
                                    (!staffName.isEmpty() ? "No students assigned to " + staffName + " in Neon database" : "No attendance records match filters"));
                            return;
                        }

                        final int[] processed = {0};
                        final int[] totalDaysSum = {0};
                        final int[] presentDaysSum = {0};
                        final int[] lowCount = {0};

                        for (StudentDto s : filteredStudents) {
                            cloudRepo.getAttendanceForStudent(s.getRegisterNumber(), new TrackPointRepository.RepositoryCallback<List<AttendanceDto>>() {
                                @Override
                                public void onSuccess(List<AttendanceDto> attList) {
                                    if (activeReqId != attendanceReqId) return;

                                    int present = 0;
                                    int total = 0;
                                    if (attList != null) {
                                        for (AttendanceDto att : attList) {
                                            if ("Present".equalsIgnoreCase(att.getStatus())) {
                                                present++;
                                                total++;
                                            } else if ("Absent".equalsIgnoreCase(att.getStatus())) {
                                                total++;
                                            }
                                        }
                                    }

                                    AttendanceReportItem item = new AttendanceReportItem(
                                            s.getName(),
                                            s.getRegisterNumber() != null ? s.getRegisterNumber() : "REG",
                                            s.getDepartment() != null ? s.getDepartment() : "CSE",
                                            s.getYear() != null ? s.getYear() : "III Year",
                                            present,
                                            total
                                    );

                                    currentAttendanceList.add(item);
                                    totalDaysSum[0] += total;
                                    presentDaysSum[0] += present;
                                    if (item.percentage < 75) lowCount[0]++;

                                    processed[0]++;
                                    if (processed[0] == filteredStudents.size()) {
                                        updateAttendanceUI(totalDaysSum[0], presentDaysSum[0], lowCount[0]);
                                    }
                                }

                                @Override
                                public void onError(Exception e) {
                                    if (activeReqId != attendanceReqId) return;

                                    AttendanceReportItem item = new AttendanceReportItem(
                                            s.getName(),
                                            s.getRegisterNumber() != null ? s.getRegisterNumber() : "REG",
                                            s.getDepartment() != null ? s.getDepartment() : "CSE",
                                            s.getYear() != null ? s.getYear() : "III Year",
                                            0,
                                            0
                                    );

                                    currentAttendanceList.add(item);
                                    processed[0]++;
                                    if (processed[0] == filteredStudents.size()) {
                                        updateAttendanceUI(totalDaysSum[0], presentDaysSum[0], lowCount[0]);
                                    }
                                }
                            });
                        }
                    }

                    @Override
                    public void onError(Exception e) {
                        showEmptyView("Failed to load attendance records from Neon database");
                    }
                });
            }

            @Override
            public void onError(Exception e) {
                showEmptyView("Failed to load attendance records from Neon database");
            }
        });
    }

    private void showEmptyView(String message) {
        if (attendanceListContainer == null) return;
        attendanceListContainer.removeAllViews();
        TextView emptyView = new TextView(this);
        emptyView.setText(message);
        emptyView.setPadding(16, 32, 16, 32);
        emptyView.setGravity(Gravity.CENTER);
        emptyView.setTextColor(Color.parseColor("#68738A"));
        attendanceListContainer.addView(emptyView);

        if (txtOverallAttendance != null) txtOverallAttendance.setText("0%");
        if (txtLowAttendanceCount != null) txtLowAttendanceCount.setText("Below 75%: 0 Students");
    }

    private void updateAttendanceUI(int totalDaysSum, int presentDaysSum, int lowCount) {
        if (attendanceListContainer == null) return;
        attendanceListContainer.removeAllViews();

        for (AttendanceReportItem item : currentAttendanceList) {
            LinearLayout card = new LinearLayout(this);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            );
            params.setMargins(0, 0, 0, dpToPx(10));
            card.setLayoutParams(params);
            card.setOrientation(LinearLayout.HORIZONTAL);
            card.setGravity(Gravity.CENTER_VERTICAL);
            card.setPadding(dpToPx(14), dpToPx(14), dpToPx(14), dpToPx(14));
            card.setBackgroundResource(R.drawable.action_card);
            card.setElevation(dpToPx(2));

            LinearLayout col = new LinearLayout(this);
            col.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            col.setOrientation(LinearLayout.VERTICAL);

            TextView tvName = new TextView(this);
            tvName.setText(item.studentName);
            tvName.setTypeface(null, Typeface.BOLD);
            tvName.setTextSize(15);
            tvName.setTextColor(Color.parseColor("#18233F"));

            TextView tvSub = new TextView(this);
            tvSub.setText(item.regNo + "  •  " + item.dept + " (" + item.year + ")" + (item.totalCount > 0 ? "  •  " + item.presentCount + "/" + item.totalCount + " Days" : "  •  No Logs"));
            tvSub.setTextSize(12);
            tvSub.setTextColor(Color.parseColor("#68738A"));

            col.addView(tvName);
            col.addView(tvSub);

            TextView badge = new TextView(this);
            badge.setText(item.percentage + "%");
            badge.setTypeface(null, Typeface.BOLD);
            badge.setTextSize(14);
            badge.setPadding(dpToPx(12), dpToPx(6), dpToPx(12), dpToPx(6));

            if (item.percentage < 75) {
                badge.setTextColor(Color.parseColor("#D94343"));
                badge.setBackgroundResource(R.drawable.card_yellow);
            } else {
                badge.setTextColor(Color.parseColor("#10B23E"));
                badge.setBackgroundResource(R.drawable.card_green);
            }

            card.addView(col);
            card.addView(badge);
            attendanceListContainer.addView(card);
        }

        int avg = totalDaysSum > 0 ? (presentDaysSum * 100 / totalDaysSum) : 100;
        if (txtOverallAttendance != null) txtOverallAttendance.setText(avg + "%");
        if (txtLowAttendanceCount != null) txtLowAttendanceCount.setText("Below 75%: " + lowCount + (lowCount == 1 ? " Student" : " Students"));
    }

    private void generateAndDownloadPdf() {
        if (currentAttendanceList.isEmpty()) {
            Toast.makeText(this, "No attendance data available to download.", Toast.LENGTH_SHORT).show();
            return;
        }

        String dateStr = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(new Date());
        String adminLabel = filterAdminName != null ? filterAdminName.replaceAll("[^a-zA-Z0-9_-]", "_") : "StaffAdmin";
        String fileName = "Attendance_Report_" + adminLabel + "_" + dateStr + ".pdf";

        PdfDocument document = new PdfDocument();
        PdfDocument.PageInfo pageInfo = new PdfDocument.PageInfo.Builder(595, 842, 1).create();
        PdfDocument.Page page = document.startPage(pageInfo);

        Canvas canvas = page.getCanvas();
        Paint paint = new Paint();

        // Header Background
        paint.setColor(Color.parseColor("#4935B8"));
        canvas.drawRect(0, 0, 595, 75, paint);

        // Header Title
        paint.setColor(Color.WHITE);
        paint.setTextSize(20);
        paint.setFakeBoldText(true);
        canvas.drawText("TrackPoint - Attendance Report", 30, 45, paint);

        // Subtitle Filters
        paint.setColor(Color.parseColor("#18233F"));
        paint.setTextSize(13);
        paint.setFakeBoldText(true);
        String deptStr = spAttDepartment.getSelectedItem() != null ? spAttDepartment.getSelectedItem().toString() : "All";
        String yearStr = spAttYear.getSelectedItem() != null ? spAttYear.getSelectedItem().toString() : "All";
        canvas.drawText("Department: " + deptStr + "   |   Year: " + yearStr, 30, 105, paint);
        canvas.drawText("Generated Date: " + new SimpleDateFormat("MMM dd, yyyy", Locale.US).format(new Date()), 30, 125, paint);

        // Summary Stats Box
        paint.setColor(Color.parseColor("#F5F6FC"));
        canvas.drawRect(30, 145, 565, 200, paint);

        paint.setColor(Color.parseColor("#18233F"));
        paint.setTextSize(12);
        paint.setFakeBoldText(false);

        String overallPerc = txtOverallAttendance != null ? txtOverallAttendance.getText().toString() : "100%";
        String lowText = txtLowAttendanceCount != null ? txtLowAttendanceCount.getText().toString() : "";

        canvas.drawText("Overall Attendance: " + overallPerc + "   |   " + lowText, 45, 175, paint);

        // Student Table Header
        paint.setColor(Color.parseColor("#4935B8"));
        paint.setTextSize(13);
        paint.setFakeBoldText(true);
        canvas.drawText("Student Name & ID", 30, 230, paint);
        canvas.drawText("Dept / Year", 300, 230, paint);
        canvas.drawText("Attendance", 480, 230, paint);

        paint.setColor(Color.parseColor("#EEEEF3"));
        paint.setStrokeWidth(1.5f);
        canvas.drawLine(30, 240, 565, 240, paint);

        // Student Table Rows
        int y = 265;
        paint.setColor(Color.parseColor("#18233F"));
        paint.setTextSize(12);
        paint.setFakeBoldText(false);

        for (AttendanceReportItem item : currentAttendanceList) {
            if (y > 800) break;
            canvas.drawText(item.studentName + " (" + item.regNo + ")", 30, y, paint);
            canvas.drawText(item.dept + " - " + item.year, 300, y, paint);

            if (item.percentage < 75) {
                paint.setColor(Color.parseColor("#D94343"));
            } else {
                paint.setColor(Color.parseColor("#10B23E"));
            }
            canvas.drawText(item.percentage + "% (" + item.presentCount + "/" + item.totalCount + ")", 480, y, paint);

            paint.setColor(Color.parseColor("#18233F"));
            y += 24;
        }

        document.finishPage(page);

        File downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
        if (!downloadsDir.exists()) {
            downloadsDir.mkdirs();
        }

        File pdfFile = new File(downloadsDir, fileName);

        try {
            FileOutputStream fos = new FileOutputStream(pdfFile);
            document.writeTo(fos);
            fos.flush();
            fos.close();

            DownloadManager downloadManager = (DownloadManager) getSystemService(Context.DOWNLOAD_SERVICE);
            if (downloadManager != null) {
                downloadManager.addCompletedDownload(
                        fileName,
                        "TrackPoint Staff Attendance Report PDF",
                        true,
                        "application/pdf",
                        pdfFile.getAbsolutePath(),
                        pdfFile.length(),
                        true
                );
            }

            Toast.makeText(this, "📄 PDF downloaded to Downloads: " + fileName, Toast.LENGTH_LONG).show();

        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(this, "Failed to download PDF: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        } finally {
            document.close();
        }
    }

    private int dpToPx(int dp) {
        return Math.round(dp * getResources().getDisplayMetrics().density);
    }
}
