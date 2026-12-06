package com.example.trackpoint;

import android.app.DownloadManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.view.View;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.WindowCompat;

import com.bumptech.glide.Glide;
import com.example.trackpoint.network.dto.DailyActivityDto;
import com.example.trackpoint.network.dto.StudentDto;
import com.example.trackpoint.repository.TrackPointRepository;

import java.net.URLEncoder;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class StaffFileViewer extends AppCompatActivity {

    ImageView btnBack, btnViewerDownload, imgFilePreview;
    WebView webViewPdfPreview;
    ProgressBar progressBarLoading;
    LinearLayout layoutNotesFallback;
    TextView txtViewerFileName, txtViewerStudent, txtViewerDocTitle, txtDocHeader, txtDocBody, txtDocFooter;

    TrackPointRepository cloudRepository;
    String currentPresignedUrl = "";
    String currentFileName = "daily_record.pdf";
    String currentStudentName = "";
    String activeRegId = "";
    String activeDateKey = "";
    String activeFileType = "PDF";
    String currentNotes = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        getWindow().setStatusBarColor(Color.parseColor("#4935B8"));
        WindowCompat.getInsetsController(
                getWindow(),
                getWindow().getDecorView()
        ).setAppearanceLightStatusBars(false);

        setContentView(R.layout.activity_staff_file_viewer);

        cloudRepository = TrackPointRepository.getInstance(this);

        btnBack = findViewById(R.id.btnBack);
        btnViewerDownload = findViewById(R.id.btnViewerDownload);
        txtViewerFileName = findViewById(R.id.txtViewerFileName);
        txtViewerStudent = findViewById(R.id.txtViewerStudent);
        txtViewerDocTitle = findViewById(R.id.txtViewerDocTitle);

        progressBarLoading = findViewById(R.id.progressBarLoading);
        imgFilePreview = findViewById(R.id.imgFilePreview);
        webViewPdfPreview = findViewById(R.id.webViewPdfPreview);
        layoutNotesFallback = findViewById(R.id.layoutNotesFallback);

        txtDocHeader = findViewById(R.id.txtDocHeader);
        txtDocBody = findViewById(R.id.txtDocBody);
        txtDocFooter = findViewById(R.id.txtDocFooter);

        btnBack.setOnClickListener(v -> finish());

        Intent intent = getIntent();
        if (intent != null) {
            currentStudentName = intent.getStringExtra("studentName") != null ? intent.getStringExtra("studentName") : "";
            activeRegId = intent.getStringExtra("regId") != null ? intent.getStringExtra("regId") : "";
            activeFileType = intent.getStringExtra("fileType") != null ? intent.getStringExtra("fileType") : "PDF";
            currentFileName = intent.getStringExtra("fileName") != null ? intent.getStringExtra("fileName") : "daily_record.pdf";
            currentNotes = intent.getStringExtra("notes") != null ? intent.getStringExtra("notes") : "";
            activeDateKey = intent.getStringExtra("dateKey") != null ? intent.getStringExtra("dateKey") : "";
            if (intent.getStringExtra("fileUrl") != null) {
                currentPresignedUrl = intent.getStringExtra("fileUrl");
            }
        }

        if (activeDateKey.isEmpty()) {
            SimpleDateFormat keyFmt = new SimpleDateFormat("yyyy_MM_dd", Locale.getDefault());
            activeDateKey = keyFmt.format(new Date());
        }

        if (txtViewerFileName != null) txtViewerFileName.setText("File Preview");
        if (txtViewerDocTitle != null) txtViewerDocTitle.setText("📄 " + currentFileName);
        updateStudentLabel(currentStudentName, activeRegId);

        // Render immediately if fileUrl was passed in Intent
        if (currentPresignedUrl != null && !currentPresignedUrl.trim().isEmpty()) {
            renderFileContent(currentFileName, activeFileType, currentPresignedUrl, currentNotes);
        }

        // 1. Query real Student details from Neon PostgreSQL Cloud Database
        if (!activeRegId.isEmpty()) {
            cloudRepository.getStudentByRegNo(activeRegId, new TrackPointRepository.RepositoryCallback<StudentDto>() {
                @Override
                public void onSuccess(StudentDto student) {
                    if (student != null) {
                        if (student.getName() != null && !student.getName().trim().isEmpty()) {
                            currentStudentName = student.getName().trim();
                        }
                        updateStudentLabel(currentStudentName, activeRegId);
                    }
                }

                @Override
                public void onError(Exception e) {}
            });
        }

        // 2. Query Daily Activity details & presigned URL from Neon PostgreSQL Cloud Database
        if (!activeRegId.isEmpty() && !activeDateKey.isEmpty()) {
            cloudRepository.getDailyActivity(activeRegId, activeDateKey, new TrackPointRepository.RepositoryCallback<DailyActivityDto>() {
                @Override
                public void onSuccess(DailyActivityDto activity) {
                    if (activity != null) {
                        if (activity.getFileName() != null && !activity.getFileName().trim().isEmpty()) {
                            currentFileName = activity.getFileName().trim();
                            if (txtViewerDocTitle != null) txtViewerDocTitle.setText("📄 " + currentFileName);
                        }
                        if (activity.getFileUrl() != null && !activity.getFileUrl().trim().isEmpty()) {
                            currentPresignedUrl = activity.getFileUrl().trim();
                        }
                        if (activity.getNotes() != null && !activity.getNotes().trim().isEmpty()) {
                            currentNotes = activity.getNotes().trim();
                        }

                        renderFileContent(currentFileName, activeFileType, currentPresignedUrl, currentNotes);
                    } else if (currentPresignedUrl.isEmpty()) {
                        renderFallbackNotes(currentFileName, activeFileType, currentNotes);
                    }
                }

                @Override
                public void onError(Exception e) {
                    if (currentPresignedUrl.isEmpty()) {
                        renderFallbackNotes(currentFileName, activeFileType, currentNotes);
                    }
                }
            });
        }

        // Download Button Click
        if (btnViewerDownload != null) {
            btnViewerDownload.setOnClickListener(v -> {
                if (currentPresignedUrl != null && !currentPresignedUrl.trim().isEmpty()) {
                    downloadFileDirectlyToDevice(currentPresignedUrl, currentFileName);
                } else if (!activeRegId.isEmpty() && !activeDateKey.isEmpty()) {
                    Toast.makeText(StaffFileViewer.this, "Retrieving download URL...", Toast.LENGTH_SHORT).show();
                    cloudRepository.getDailyActivity(activeRegId, activeDateKey, new TrackPointRepository.RepositoryCallback<DailyActivityDto>() {
                        @Override
                        public void onSuccess(DailyActivityDto activity) {
                            if (activity != null && activity.getFileUrl() != null && !activity.getFileUrl().trim().isEmpty()) {
                                currentPresignedUrl = activity.getFileUrl().trim();
                                downloadFileDirectlyToDevice(currentPresignedUrl, currentFileName);
                            } else {
                                Toast.makeText(StaffFileViewer.this, "File URL unavailable for download", Toast.LENGTH_SHORT).show();
                            }
                        }

                        @Override
                        public void onError(Exception e) {
                            Toast.makeText(StaffFileViewer.this, "Download failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                        }
                    });
                } else {
                    Toast.makeText(StaffFileViewer.this, "File URL unavailable for download", Toast.LENGTH_SHORT).show();
                }
            });
        }
    }

    private void updateStudentLabel(String name, String regId) {
        if (txtViewerStudent != null) {
            if (name != null && !name.trim().isEmpty()) {
                txtViewerStudent.setText("Student: " + name + " (" + regId + ")");
            } else {
                txtViewerStudent.setText("Student: (" + regId + ")");
            }
        }
    }

    private void renderFileContent(String fileName, String fileType, String url, String notes) {
        if (url == null || url.trim().isEmpty()) {
            renderFallbackNotes(fileName, fileType, notes);
            return;
        }

        String lowerName = fileName != null ? fileName.toLowerCase() : "";
        boolean isImage = lowerName.endsWith(".png") || lowerName.endsWith(".jpg") || lowerName.endsWith(".jpeg")
                || lowerName.endsWith(".webp") || lowerName.endsWith(".gif") || lowerName.endsWith(".bmp")
                || "Image".equalsIgnoreCase(fileType) || "IMG".equalsIgnoreCase(fileType);

        if (isImage) {
            if (imgFilePreview != null) {
                imgFilePreview.setVisibility(View.VISIBLE);
                if (webViewPdfPreview != null) webViewPdfPreview.setVisibility(View.GONE);
                if (layoutNotesFallback != null) layoutNotesFallback.setVisibility(View.GONE);

                if (progressBarLoading != null) progressBarLoading.setVisibility(View.VISIBLE);

                Glide.with(this)
                        .load(url)
                        .listener(new com.bumptech.glide.request.RequestListener<android.graphics.drawable.Drawable>() {
                            @Override
                            public boolean onLoadFailed(com.bumptech.glide.load.engine.GlideException e, Object model, com.bumptech.glide.request.target.Target<android.graphics.drawable.Drawable> target, boolean isFirstResource) {
                                if (progressBarLoading != null) progressBarLoading.setVisibility(View.GONE);
                                renderFallbackNotes(fileName, fileType, notes);
                                return false;
                            }

                            @Override
                            public boolean onResourceReady(android.graphics.drawable.Drawable resource, Object model, com.bumptech.glide.request.target.Target<android.graphics.drawable.Drawable> target, com.bumptech.glide.load.DataSource dataSource, boolean isFirstResource) {
                                if (progressBarLoading != null) progressBarLoading.setVisibility(View.GONE);
                                return false;
                            }
                        })
                        .into(imgFilePreview);
            }
        } else if (lowerName.endsWith(".pdf") || "PDF".equalsIgnoreCase(fileType)) {
            // PDF Document Preview via WebView
            if (webViewPdfPreview != null) {
                webViewPdfPreview.setVisibility(View.VISIBLE);
                if (imgFilePreview != null) imgFilePreview.setVisibility(View.GONE);
                if (layoutNotesFallback != null) layoutNotesFallback.setVisibility(View.GONE);

                try {
                    WebSettings settings = webViewPdfPreview.getSettings();
                    settings.setJavaScriptEnabled(true);
                    settings.setDomStorageEnabled(true);
                    settings.setAllowFileAccess(true);
                    settings.setBuiltInZoomControls(true);
                    settings.setDisplayZoomControls(false);
                    settings.setLoadWithOverviewMode(true);
                    settings.setUseWideViewPort(true);
                    settings.setSupportZoom(true);

                    // Allow vertical scrolling inside multi-page PDF WebView when embedded in ScrollView
                    webViewPdfPreview.setOnTouchListener((v, event) -> {
                        v.getParent().requestDisallowInterceptTouchEvent(true);
                        return false;
                    });

                    if (progressBarLoading != null) progressBarLoading.setVisibility(View.VISIBLE);

                    webViewPdfPreview.setWebViewClient(new WebViewClient() {
                        @Override
                        public void onPageFinished(WebView view, String finishedUrl) {
                            if (progressBarLoading != null) progressBarLoading.setVisibility(View.GONE);
                        }

                        @Override
                        public void onReceivedError(WebView view, int errorCode, String description, String failingUrl) {
                            if (progressBarLoading != null) progressBarLoading.setVisibility(View.GONE);
                            renderFallbackNotes(fileName, fileType, notes);
                        }
                    });

                    String googleDocsUrl = "https://docs.google.com/gview?embedded=true&url=" + URLEncoder.encode(url, "UTF-8");
                    webViewPdfPreview.loadUrl(googleDocsUrl);
                } catch (Exception e) {
                    renderFallbackNotes(fileName, fileType, notes);
                }
            } else {
                renderFallbackNotes(fileName, fileType, notes);
            }
        } else {
            renderFallbackNotes(fileName, fileType, notes);
        }
    }

    private void renderFallbackNotes(String fileName, String fileType, String notes) {
        if (progressBarLoading != null) progressBarLoading.setVisibility(View.GONE);
        if (imgFilePreview != null) imgFilePreview.setVisibility(View.GONE);
        if (webViewPdfPreview != null) webViewPdfPreview.setVisibility(View.GONE);

        if (layoutNotesFallback != null) {
            layoutNotesFallback.setVisibility(View.VISIBLE);
            if (txtDocHeader != null) txtDocHeader.setText("DOCUMENT SUBMISSION SUMMARY");
            if (txtDocBody != null) txtDocBody.setText("File: " + fileName + "\n\nNotes:\n" + (notes != null && !notes.isEmpty() ? notes : "No description provided") + "\n\nStatus: Logged in Neon PostgreSQL & Backblaze B2 S3 Storage.");
            if (txtDocFooter != null) txtDocFooter.setText("Document Signed • Backblaze B2 Active");
        }
    }

    private void downloadFileDirectlyToDevice(String fileUrl, String fileName) {
        if (fileUrl == null || fileUrl.trim().isEmpty()) {
            Toast.makeText(this, "File URL unavailable for download", Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            Uri uri = Uri.parse(fileUrl);
            DownloadManager.Request request = new DownloadManager.Request(uri);
            request.setTitle("Downloading " + fileName);
            request.setDescription("Downloading file from TrackPoint Storage...");
            request.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
            request.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName);
            request.setAllowedOverMetered(true);
            request.setAllowedOverRoaming(true);

            DownloadManager downloadManager = (DownloadManager) getSystemService(Context.DOWNLOAD_SERVICE);
            if (downloadManager != null) {
                downloadManager.enqueue(request);
                Toast.makeText(this, "Downloading " + fileName + " to Downloads folder...", Toast.LENGTH_LONG).show();
            } else {
                Intent browserIntent = new Intent(Intent.ACTION_VIEW, uri);
                startActivity(browserIntent);
            }
        } catch (Exception e) {
            try {
                Intent browserIntent = new Intent(Intent.ACTION_VIEW, Uri.parse(fileUrl));
                startActivity(browserIntent);
            } catch (Exception ex) {
                Toast.makeText(this, "Download failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            }
        }
    }
}
