package com.example.trackpoint;

import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.WindowCompat;

import com.example.trackpoint.network.dto.DailyActivityDto;
import com.example.trackpoint.network.dto.StudentDto;
import com.example.trackpoint.repository.TrackPointRepository;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class StaffSubmissionDetails extends AppCompatActivity {

    ImageView btnBack, btnHeaderDownload;
    TextView txtSubStudentName, txtSubRegDept, txtSubAdmin, txtSubDate, txtSubNotes;
    TextView txtAttachmentHeading, txtFileBadge, txtFileName, txtFileSize;
    LinearLayout cardAttachment;
    EditText edtStaffRemark;
    Button btnSaveRemark;

    TrackPointRepository cloudRepository;
    String currentRegId = "";
    String activeDateKey = "";

    String currentStudentName = "";
    String currentDept = "";
    String currentYear = "";
    String currentAssignedAdmin = "";

    String currentFileName = "";
    String currentFileType = "PDF";
    String currentNotes = "";
    String currentPresignedUrl = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        getWindow().setStatusBarColor(Color.parseColor("#4935B8"));
        WindowCompat.getInsetsController(
                getWindow(),
                getWindow().getDecorView()
        ).setAppearanceLightStatusBars(false);

        setContentView(R.layout.activity_staff_submission_details);

        cloudRepository = TrackPointRepository.getInstance(this);

        btnBack = findViewById(R.id.btnBack);
        btnHeaderDownload = findViewById(R.id.btnHeaderDownload);
        txtSubStudentName = findViewById(R.id.txtSubStudentName);
        txtSubRegDept = findViewById(R.id.txtSubRegDept);
        txtSubAdmin = findViewById(R.id.txtSubAdmin);
        txtSubDate = findViewById(R.id.txtSubDate);
        txtSubNotes = findViewById(R.id.txtSubNotes);
        txtAttachmentHeading = findViewById(R.id.txtAttachmentHeading);
        txtFileBadge = findViewById(R.id.txtFileBadge);
        txtFileName = findViewById(R.id.txtFileName);
        txtFileSize = findViewById(R.id.txtFileSize);
        cardAttachment = findViewById(R.id.cardAttachment);
        edtStaffRemark = findViewById(R.id.edtStaffRemark);
        btnSaveRemark = findViewById(R.id.btnSaveRemark);

        btnBack.setOnClickListener(v -> finish());

        Intent intent = getIntent();
        if (intent != null) {
            currentStudentName = intent.getStringExtra("studentName") != null ? intent.getStringExtra("studentName") : "";
            currentRegId = intent.getStringExtra("studentId") != null ? intent.getStringExtra("studentId") : "";
            if (currentRegId == null || currentRegId.isEmpty()) {
                currentRegId = intent.getStringExtra("regId") != null ? intent.getStringExtra("regId") : "";
            }
            currentDept = intent.getStringExtra("department") != null ? intent.getStringExtra("department") : "";
            currentYear = intent.getStringExtra("year") != null ? intent.getStringExtra("year") : "";
            currentAssignedAdmin = intent.getStringExtra("assignedAdmin") != null ? intent.getStringExtra("assignedAdmin") : "";

            activeDateKey = intent.getStringExtra("dateKey") != null ? intent.getStringExtra("dateKey") : "";
            String dateLabel = intent.getStringExtra("submittedDate") != null ? intent.getStringExtra("submittedDate") : "";
            if (!dateLabel.isEmpty() && txtSubDate != null) {
                txtSubDate.setText(dateLabel);
            }

            currentNotes = intent.getStringExtra("notes") != null ? intent.getStringExtra("notes") : "";
            currentFileType = intent.getStringExtra("fileType") != null ? intent.getStringExtra("fileType") : "PDF";
            currentFileName = intent.getStringExtra("fileName") != null ? intent.getStringExtra("fileName") : "";
            if (intent.getStringExtra("fileUrl") != null) {
                currentPresignedUrl = intent.getStringExtra("fileUrl");
            }
        }

        if (activeDateKey.isEmpty()) {
            SimpleDateFormat keyFmt = new SimpleDateFormat("yyyy_MM_dd", Locale.getDefault());
            activeDateKey = keyFmt.format(new Date());
        }

        // Set initial header view from Intent params
        updateStudentHeader(currentStudentName, currentRegId, currentDept, currentYear, currentAssignedAdmin);

        if (txtSubNotes != null && !currentNotes.isEmpty()) {
            txtSubNotes.setText(currentNotes);
        }

        // Configure initial attachment UI if fileName is present
        updateAttachmentUi(currentFileName, currentFileType, currentPresignedUrl);

        // 1. Fetch real student details from Neon PostgreSQL Cloud Database
        if (!currentRegId.isEmpty()) {
            cloudRepository.getStudentByRegNo(currentRegId, new TrackPointRepository.RepositoryCallback<StudentDto>() {
                @Override
                public void onSuccess(StudentDto student) {
                    if (student != null) {
                        if (student.getName() != null && !student.getName().trim().isEmpty()) {
                            currentStudentName = student.getName().trim();
                        }
                        if (student.getDepartment() != null && !student.getDepartment().trim().isEmpty()) {
                            currentDept = student.getDepartment().trim();
                        }
                        if (student.getYear() != null && !student.getYear().trim().isEmpty()) {
                            currentYear = student.getYear().trim();
                        }
                        if (student.getAssignedAdmin() != null && !student.getAssignedAdmin().trim().isEmpty()) {
                            currentAssignedAdmin = student.getAssignedAdmin().trim();
                        }
                        updateStudentHeader(currentStudentName, currentRegId, currentDept, currentYear, currentAssignedAdmin);
                    }
                }

                @Override
                public void onError(Exception e) {}
            });
        }

        // 2. Fetch Daily Activity details from Neon PostgreSQL Cloud Database
        if (!currentRegId.isEmpty() && !activeDateKey.isEmpty()) {
            cloudRepository.getDailyActivity(currentRegId, activeDateKey, new TrackPointRepository.RepositoryCallback<DailyActivityDto>() {
                @Override
                public void onSuccess(DailyActivityDto activity) {
                    if (activity != null) {
                        if (activity.getFileName() != null && !activity.getFileName().trim().isEmpty()) {
                            currentFileName = activity.getFileName().trim();
                        }
                        if (activity.getFileUrl() != null && !activity.getFileUrl().trim().isEmpty()) {
                            currentPresignedUrl = activity.getFileUrl().trim();
                        }
                        if (activity.getNotes() != null && !activity.getNotes().trim().isEmpty()) {
                            currentNotes = activity.getNotes().trim();
                            if (txtSubNotes != null) txtSubNotes.setText(currentNotes);
                        }
                        if (activity.getSubmitTime() != null && !activity.getSubmitTime().trim().isEmpty()) {
                            if (txtSubDate != null) txtSubDate.setText(activity.getSubmitTime().trim());
                        }

                        android.content.SharedPreferences sessionPrefs = getSharedPreferences("SessionPrefs", MODE_PRIVATE);
                        String role = sessionPrefs.getString("logged_in_role", "STAFF_ADMIN");

                        if ("STUDENT_ADMIN".equalsIgnoreCase(role)) {
                            if (activity.getStudentAdminRemark() != null && !activity.getStudentAdminRemark().trim().isEmpty()) {
                                if (edtStaffRemark != null) edtStaffRemark.setText(activity.getStudentAdminRemark().trim());
                            }
                        } else {
                            if (activity.getStaffRemark() != null && !activity.getStaffRemark().trim().isEmpty()) {
                                if (edtStaffRemark != null) edtStaffRemark.setText(activity.getStaffRemark().trim());
                            }
                        }

                        updateAttachmentUi(currentFileName, currentFileType, currentPresignedUrl);
                    }
                }

                @Override
                public void onError(Exception e) {}
            });
        }

        // Attachment Card Click -> Open StaffFileViewer
        if (cardAttachment != null) {
            cardAttachment.setOnClickListener(v -> {
                Intent viewerIntent = new Intent(StaffSubmissionDetails.this, StaffFileViewer.class);
                viewerIntent.putExtra("studentName", currentStudentName);
                viewerIntent.putExtra("regId", currentRegId);
                viewerIntent.putExtra("fileType", currentFileType);
                viewerIntent.putExtra("fileName", currentFileName);
                viewerIntent.putExtra("fileUrl", currentPresignedUrl);
                viewerIntent.putExtra("notes", currentNotes);
                viewerIntent.putExtra("dateKey", activeDateKey);
                startActivity(viewerIntent);
            });
        }

        // Download Header Button Click
        if (btnHeaderDownload != null) {
            btnHeaderDownload.setOnClickListener(v -> {
                if (currentPresignedUrl != null && !currentPresignedUrl.trim().isEmpty()) {
                    downloadFileDirectlyToDevice(currentPresignedUrl, currentFileName);
                } else if (!currentRegId.isEmpty() && !activeDateKey.isEmpty()) {
                    Toast.makeText(StaffSubmissionDetails.this, "Retrieving download URL...", Toast.LENGTH_SHORT).show();
                    cloudRepository.getDailyActivity(currentRegId, activeDateKey, new TrackPointRepository.RepositoryCallback<DailyActivityDto>() {
                        @Override
                        public void onSuccess(DailyActivityDto activity) {
                            if (activity != null && activity.getFileUrl() != null && !activity.getFileUrl().trim().isEmpty()) {
                                currentPresignedUrl = activity.getFileUrl().trim();
                                downloadFileDirectlyToDevice(currentPresignedUrl, currentFileName);
                            } else {
                                Toast.makeText(StaffSubmissionDetails.this, "File URL unavailable for download", Toast.LENGTH_SHORT).show();
                            }
                        }

                        @Override
                        public void onError(Exception e) {
                            Toast.makeText(StaffSubmissionDetails.this, "Download failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                        }
                    });
                } else {
                    Toast.makeText(StaffSubmissionDetails.this, "File URL unavailable for download", Toast.LENGTH_SHORT).show();
                }
            });
        }

        // Save Remark Button Click
        if (btnSaveRemark != null) {
            btnSaveRemark.setOnClickListener(v -> {
                String remark = edtStaffRemark != null ? edtStaffRemark.getText().toString().trim() : "";
                if (remark.isEmpty()) {
                    if (edtStaffRemark != null) edtStaffRemark.setError("Enter a remark first");
                    return;
                }

                android.content.SharedPreferences sessionPrefs = getSharedPreferences("SessionPrefs", MODE_PRIVATE);
                String role = sessionPrefs.getString("logged_in_role", "STAFF_ADMIN");

                ConfirmationDialogHelper.showConfirmationDialog(
                        this,
                        ConfirmationDialogHelper.ActionType.UPDATE,
                        "Confirm Save Remark",
                        "Are you sure you want to save this remark?",
                        "Save Remark",
                        () -> {
                            btnSaveRemark.setEnabled(false);

                            TrackPointRepository.RepositoryCallback<DailyActivityDto> repoCallback = new TrackPointRepository.RepositoryCallback<DailyActivityDto>() {
                                @Override
                                public void onSuccess(DailyActivityDto result) {
                                    btnSaveRemark.setEnabled(true);
                                    Toast.makeText(StaffSubmissionDetails.this, "Remark saved successfully in Neon database!", Toast.LENGTH_SHORT).show();
                                }

                                @Override
                                public void onError(Exception e) {
                                    btnSaveRemark.setEnabled(true);
                                    Toast.makeText(StaffSubmissionDetails.this, "Failed to save remark: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                                }
                            };

                            if ("STUDENT_ADMIN".equalsIgnoreCase(role)) {
                                cloudRepository.updateStudentAdminRemark(currentRegId, activeDateKey, remark, repoCallback);
                            } else {
                                cloudRepository.updateStaffRemark(currentRegId, activeDateKey, remark, repoCallback);
                            }
                        }
                );
            });
        }
    }

    private void updateStudentHeader(String name, String regId, String dept, String year, String admin) {
        if (txtSubStudentName != null) {
            txtSubStudentName.setText(name != null && !name.trim().isEmpty() ? name : "Student (" + regId + ")");
        }

        StringBuilder sb = new StringBuilder();
        if (regId != null && !regId.trim().isEmpty()) sb.append(regId);
        if (dept != null && !dept.trim().isEmpty()) {
            if (sb.length() > 0) sb.append("  •  ");
            sb.append(dept);
        }
        if (year != null && !year.trim().isEmpty()) {
            if (sb.length() > 0) sb.append("  •  ");
            sb.append(year);
        }

        if (txtSubRegDept != null) {
            txtSubRegDept.setText(sb.toString());
        }

        if (txtSubAdmin != null) {
            txtSubAdmin.setText(admin != null && !admin.trim().isEmpty() ? admin : "Unassigned");
        }
    }

    private void updateAttachmentUi(String fileName, String fileType, String fileUrl) {
        boolean hasFile = fileName != null && !fileName.trim().isEmpty() && !fileName.equalsIgnoreCase("No File Uploaded") && !fileName.equalsIgnoreCase("None");

        if (!hasFile) {
            if (txtAttachmentHeading != null) txtAttachmentHeading.setVisibility(View.GONE);
            if (cardAttachment != null) cardAttachment.setVisibility(View.GONE);
            if (btnHeaderDownload != null) btnHeaderDownload.setVisibility(View.INVISIBLE);
        } else {
            if (txtAttachmentHeading != null) txtAttachmentHeading.setVisibility(View.VISIBLE);
            if (cardAttachment != null) cardAttachment.setVisibility(View.VISIBLE);
            if (btnHeaderDownload != null) btnHeaderDownload.setVisibility(View.VISIBLE);

            if (txtFileName != null) txtFileName.setText(fileName);

            String lowerName = fileName.toLowerCase();
            boolean isImage = lowerName.endsWith(".png") || lowerName.endsWith(".jpg") || lowerName.endsWith(".jpeg") || lowerName.endsWith(".webp") || lowerName.endsWith(".gif") || "Image".equalsIgnoreCase(fileType);

            if (txtFileBadge != null) {
                if (isImage) {
                    txtFileBadge.setText("IMG");
                    txtFileBadge.setBackgroundColor(Color.parseColor("#1565C0"));
                } else {
                    txtFileBadge.setText("PDF");
                    txtFileBadge.setBackgroundColor(Color.parseColor("#D32F2F"));
                }
            }

            if (txtFileSize != null) {
                txtFileSize.setText((isImage ? "Image Document" : "PDF Document") + " • Tap to View Fullscreen");
            }
        }
    }

    private void downloadFileDirectlyToDevice(String fileUrl, String fileName) {
        if (fileUrl == null || fileUrl.trim().isEmpty()) {
            Toast.makeText(this, "File URL unavailable for download", Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            android.app.DownloadManager.Request request = new android.app.DownloadManager.Request(Uri.parse(fileUrl));
            request.setTitle("Downloading " + fileName);
            request.setDescription("Downloading file from TrackPoint Storage...");
            request.setNotificationVisibility(android.app.DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
            request.setDestinationInExternalPublicDir(android.os.Environment.DIRECTORY_DOWNLOADS, fileName);
            request.setAllowedOverMetered(true);
            request.setAllowedOverRoaming(true);

            android.app.DownloadManager downloadManager = (android.app.DownloadManager) getSystemService(Context.DOWNLOAD_SERVICE);
            if (downloadManager != null) {
                downloadManager.enqueue(request);
                Toast.makeText(this, "Downloading " + fileName + " to Downloads folder...", Toast.LENGTH_LONG).show();
            } else {
                Toast.makeText(this, "Download Manager unavailable", Toast.LENGTH_SHORT).show();
            }
        } catch (Exception e) {
            Toast.makeText(this, "Download failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }
}
