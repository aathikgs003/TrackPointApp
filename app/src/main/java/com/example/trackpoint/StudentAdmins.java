package com.example.trackpoint;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.WindowCompat;

import com.example.trackpoint.network.dto.StudentAdminDto;
import com.example.trackpoint.network.dto.StudentDto;
import com.example.trackpoint.repository.TrackPointRepository;

import java.util.ArrayList;
import java.util.List;

public class StudentAdmins extends AppCompatActivity {

    ImageView btnBack;
    EditText searchAdmin;
    LinearLayout adminListContainer;
    Button btnAddAdmin;

    StudentRepository repository;
    int purple = Color.parseColor("#4935B8");

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        getWindow().setStatusBarColor(Color.parseColor("#4935B8"));
        WindowCompat.getInsetsController(
                getWindow(),
                getWindow().getDecorView()
        ).setAppearanceLightStatusBars(false);

        setContentView(R.layout.activity_student_admins);

        repository = new StudentRepository(this);

        btnBack = findViewById(R.id.btnBack);
        searchAdmin = findViewById(R.id.searchAdmin);
        adminListContainer = findViewById(R.id.adminListContainer);
        btnAddAdmin = findViewById(R.id.btnAddAdmin);

        btnBack.setOnClickListener(v -> finish());

        // Live Search Filter
        searchAdmin.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                renderAdminCards(s.toString().trim());
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        // Open Add Student Admin Form
        btnAddAdmin.setOnClickListener(v -> {
            Intent intent = new Intent(StudentAdmins.this, AddStudentAdmin.class);
            startActivity(intent);
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        renderAdminCards(searchAdmin.getText().toString().trim());
    }

    private void renderAdminCards(String query) {
        if (adminListContainer == null) return;

        android.content.SharedPreferences sessionPrefs = getSharedPreferences("SessionPrefs", MODE_PRIVATE);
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
        final boolean isStaffAdmin = "STAFF_ADMIN".equalsIgnoreCase(userRole) || !staffName.isEmpty();

        final String q = query.toLowerCase();

        TrackPointRepository cloudRepo = TrackPointRepository.getInstance(this);
        cloudRepo.getAllStudentAdmins(new TrackPointRepository.RepositoryCallback<List<StudentAdminDto>>() {
            @Override
            public void onSuccess(List<StudentAdminDto> dbList) {
                List<StudentAdminDto> filteredList = new ArrayList<>();
                if (dbList != null) {
                    for (StudentAdminDto sa : dbList) {
                        if (isStaffAdmin) {
                            String assignedStaff = sa.getAssignedStaffAdmin();
                            boolean matchesStaff = assignedStaff != null &&
                                    ((!staffName.isEmpty() && assignedStaff.equalsIgnoreCase(staffName))
                                     || (!staffId.isEmpty() && assignedStaff.equalsIgnoreCase(staffId)));
                            if (!matchesStaff) continue;
                        }
                        filteredList.add(sa);
                    }
                }

                if (filteredList.isEmpty()) {
                    adminListContainer.removeAllViews();
                    TextView emptyView = new TextView(StudentAdmins.this);
                    if (isStaffAdmin && !staffName.isEmpty()) {
                        emptyView.setText("No Student Admins assigned to " + staffName + " in Neon database");
                    } else {
                        emptyView.setText("No Student Admins found in Neon database");
                    }
                    emptyView.setPadding(16, 32, 16, 32);
                    emptyView.setGravity(Gravity.CENTER);
                    emptyView.setTextColor(Color.parseColor("#68738A"));
                    adminListContainer.addView(emptyView);
                    return;
                }

                cloudRepo.getAllStudents(new TrackPointRepository.RepositoryCallback<List<StudentDto>>() {
                    @Override
                    public void onSuccess(List<StudentDto> studentList) {
                        displayAdminCards(filteredList, studentList, q);
                    }

                    @Override
                    public void onError(Exception e) {
                        displayAdminCards(filteredList, null, q);
                    }
                });
            }

            @Override
            public void onError(Exception e) {
                adminListContainer.removeAllViews();
                TextView emptyView = new TextView(StudentAdmins.this);
                emptyView.setText("Failed to load Student Admins from Neon database");
                emptyView.setPadding(16, 32, 16, 32);
                emptyView.setGravity(Gravity.CENTER);
                emptyView.setTextColor(Color.parseColor("#68738A"));
                adminListContainer.addView(emptyView);
            }
        });
    }

    private void displayAdminCards(List<StudentAdminDto> dbList, List<StudentDto> studentList, String q) {
        adminListContainer.removeAllViews();

        int count = 0;
        for (StudentAdminDto admin : dbList) {
            if (admin.getName() == null) continue;
            if (!q.isEmpty()
                    && !admin.getName().toLowerCase().contains(q)
                    && (admin.getAdminId() != null && !admin.getAdminId().toLowerCase().contains(q))
                    && (admin.getDepartment() != null && !admin.getDepartment().toLowerCase().contains(q))) {
                continue;
            }

            int assignedCount = 0;
            if (studentList != null) {
                for (StudentDto s : studentList) {
                    if (s.getAssignedAdmin() != null &&
                            (s.getAssignedAdmin().equalsIgnoreCase(admin.getName()) ||
                             (admin.getAdminId() != null && s.getAssignedAdmin().equalsIgnoreCase(admin.getAdminId())))) {
                        assignedCount++;
                    }
                }
            }
            if (assignedCount == 0 && admin.getStudentsAssignedCount() != null) {
                assignedCount = admin.getStudentsAssignedCount();
            }

            LinearLayout card = new LinearLayout(StudentAdmins.this);
            LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            );
            cardParams.setMargins(0, 0, 0, dpToPx(10));
            card.setLayoutParams(cardParams);
            card.setOrientation(LinearLayout.HORIZONTAL);
            card.setGravity(Gravity.CENTER_VERTICAL);
            card.setPadding(dpToPx(14), dpToPx(14), dpToPx(14), dpToPx(14));
            card.setBackgroundResource(R.drawable.action_card);
            card.setElevation(dpToPx(2));

            ImageView avatar = new ImageView(StudentAdmins.this);
            LinearLayout.LayoutParams avatarParams = new LinearLayout.LayoutParams(dpToPx(45), dpToPx(45));
            avatar.setLayoutParams(avatarParams);
            avatar.setPadding(dpToPx(8), dpToPx(8), dpToPx(8), dpToPx(8));
            avatar.setImageResource(R.drawable.profile_symbol);
            avatar.setColorFilter(purple);
            avatar.setBackgroundResource(R.drawable.card_purple);

            LinearLayout infoCol = new LinearLayout(StudentAdmins.this);
            LinearLayout.LayoutParams infoParams = new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f
            );
            infoCol.setLayoutParams(infoParams);
            infoCol.setOrientation(LinearLayout.VERTICAL);
            infoCol.setPadding(dpToPx(12), 0, 0, 0);

            TextView tvName = new TextView(StudentAdmins.this);
            tvName.setText(admin.getName());
            tvName.setTypeface(null, Typeface.BOLD);
            tvName.setTextSize(16);
            tvName.setTextColor(Color.parseColor("#18233F"));

            TextView tvId = new TextView(StudentAdmins.this);
            String dept = admin.getDepartment() != null ? admin.getDepartment() : "CSE";
            String aId = admin.getAdminId() != null ? admin.getAdminId() : "SADM";
            tvId.setText(aId + " • " + dept + " • Students: " + assignedCount);
            tvId.setTextSize(13);
            tvId.setTextColor(Color.parseColor("#68738A"));

            infoCol.addView(tvName);
            infoCol.addView(tvId);

            TextView arrow = new TextView(StudentAdmins.this);
            arrow.setText("›");
            arrow.setTextSize(26);
            arrow.setTextColor(Color.parseColor("#68738A"));

            card.addView(avatar);
            card.addView(infoCol);
            card.addView(arrow);

            final int finalAssignedCount = assignedCount;
            card.setOnClickListener(v -> {
                Intent intent = new Intent(StudentAdmins.this, StudentAdminDetails.class);
                intent.putExtra("adminName", admin.getName());
                intent.putExtra("adminId", admin.getAdminId());
                intent.putExtra("department", admin.getDepartment());
                intent.putExtra("year", admin.getYear());
                intent.putExtra("phone", admin.getPhone());
                intent.putExtra("email", admin.getEmail());
                intent.putExtra("assignedStaffAdmin", admin.getAssignedStaffAdmin());
                intent.putExtra("studentsAssigned", String.valueOf(finalAssignedCount));
                startActivity(intent);
            });

            adminListContainer.addView(card);
            count++;
        }

        if (count == 0) {
            TextView emptyView = new TextView(StudentAdmins.this);
            emptyView.setText("No Student Admins match query");
            emptyView.setPadding(16, 32, 16, 32);
            emptyView.setGravity(Gravity.CENTER);
            emptyView.setTextColor(Color.parseColor("#68738A"));
            adminListContainer.addView(emptyView);
        }
    }

    private int dpToPx(int dp) {
        return Math.round(dp * getResources().getDisplayMetrics().density);
    }
}
