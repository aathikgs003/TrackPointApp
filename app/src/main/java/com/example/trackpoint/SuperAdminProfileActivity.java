package com.example.trackpoint;

import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.text.InputType;
import android.util.Patterns;
import android.view.Gravity;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.WindowCompat;

import com.example.trackpoint.network.TokenManager;
import com.example.trackpoint.network.dto.SuperAdminDto;
import com.example.trackpoint.repository.TrackPointRepository;

import java.util.List;

public class SuperAdminProfileActivity extends AppCompatActivity {

    private ImageView btnBack;
    private TextView tvSuperAdminName, tvSuperAdminSubtitle;
    private TextView tvSuperAdminInfoName, tvSuperAdminEmail, tvSuperAdminPhone, tvSuperAdminRole, tvSuperAdminId;
    private Button btnEditProfile, btnChangePassword;

    private TrackPointRepository repository;
    private TokenManager tokenManager;
    private SuperAdminDto currentSuperAdmin;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        getWindow().setStatusBarColor(Color.parseColor("#4935B8"));
        WindowCompat.getInsetsController(
                getWindow(),
                getWindow().getDecorView()
        ).setAppearanceLightStatusBars(false);

        setContentView(R.layout.activity_super_admin_profile);

        repository = TrackPointRepository.getInstance(this);
        tokenManager = TokenManager.getInstance(this);

        btnBack = findViewById(R.id.btnBack);
        tvSuperAdminName = findViewById(R.id.tvSuperAdminName);
        tvSuperAdminSubtitle = findViewById(R.id.tvSuperAdminSubtitle);
        tvSuperAdminInfoName = findViewById(R.id.tvSuperAdminInfoName);
        tvSuperAdminId = findViewById(R.id.tvSuperAdminId);
        tvSuperAdminEmail = findViewById(R.id.tvSuperAdminEmail);
        tvSuperAdminPhone = findViewById(R.id.tvSuperAdminPhone);
        tvSuperAdminRole = findViewById(R.id.tvSuperAdminRole);
        btnEditProfile = findViewById(R.id.btnEditProfile);
        btnChangePassword = findViewById(R.id.btnChangePassword);

        btnBack.setOnClickListener(v -> finish());

        btnEditProfile.setOnClickListener(v -> showEditProfileDialog());
        if (btnChangePassword != null) {
            btnChangePassword.setOnClickListener(v -> ChangePasswordDialogHelper.showChangePasswordDialog(this));
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadProfileData();
    }

    private void loadProfileData() {
        SharedPreferences sessionPrefs = getSharedPreferences("SessionPrefs", MODE_PRIVATE);
        final String loggedInUserId = tokenManager.getUserId() != null ? tokenManager.getUserId() : sessionPrefs.getString("logged_in_admin_id", "SPADM001");

        // Fetch Super Admin record directly from Neon PostgreSQL Database
        repository.getSuperAdmin(loggedInUserId, new TrackPointRepository.RepositoryCallback<SuperAdminDto>() {
            @Override
            public void onSuccess(SuperAdminDto superAdmin) {
                if (superAdmin != null) {
                    currentSuperAdmin = superAdmin;
                    updateUI(superAdmin);
                } else {
                    fetchAllSuperAdminsFallback(loggedInUserId);
                }
            }

            @Override
            public void onError(Exception e) {
                fetchAllSuperAdminsFallback(loggedInUserId);
            }
        });
    }

    private void fetchAllSuperAdminsFallback(final String targetId) {
        repository.getAllSuperAdmins(new TrackPointRepository.RepositoryCallback<List<SuperAdminDto>>() {
            @Override
            public void onSuccess(List<SuperAdminDto> superAdmins) {
                if (superAdmins != null && !superAdmins.isEmpty()) {
                    for (SuperAdminDto sa : superAdmins) {
                        if (targetId.equalsIgnoreCase(sa.getAdminId()) || targetId.equalsIgnoreCase(sa.getEmail())) {
                            currentSuperAdmin = sa;
                            updateUI(sa);
                            return;
                        }
                    }
                    // Default to first record if specific ID match is not found
                    currentSuperAdmin = superAdmins.get(0);
                    updateUI(superAdmins.get(0));
                }
            }

            @Override
            public void onError(Exception e) {
                // Keep current UI state if offline
            }
        });
    }

    private void updateUI(SuperAdminDto superAdmin) {
        if (superAdmin == null) return;
        String name = superAdmin.getName() != null ? superAdmin.getName() : "Super Admin";
        String adminId = superAdmin.getAdminId() != null ? superAdmin.getAdminId() : "SPADM001";
        String email = superAdmin.getEmail() != null ? superAdmin.getEmail() : "admin@college.edu";
        String phone = superAdmin.getPhone() != null ? superAdmin.getPhone() : "98765 43210";

        if (tvSuperAdminName != null) tvSuperAdminName.setText(name);
        if (tvSuperAdminInfoName != null) tvSuperAdminInfoName.setText(name);
        if (tvSuperAdminId != null) tvSuperAdminId.setText(adminId);
        if (tvSuperAdminEmail != null) tvSuperAdminEmail.setText(email);
        if (tvSuperAdminPhone != null) tvSuperAdminPhone.setText(phone);
        if (tvSuperAdminRole != null) tvSuperAdminRole.setText("Super Admin");
        if (tvSuperAdminSubtitle != null) tvSuperAdminSubtitle.setText("College Administrator");
    }

    private void showEditProfileDialog() {
        String currentName = currentSuperAdmin != null && currentSuperAdmin.getName() != null ? currentSuperAdmin.getName() : tvSuperAdminName.getText().toString();
        String currentEmail = currentSuperAdmin != null && currentSuperAdmin.getEmail() != null ? currentSuperAdmin.getEmail() : tvSuperAdminEmail.getText().toString();
        String currentPhone = currentSuperAdmin != null && currentSuperAdmin.getPhone() != null ? currentSuperAdmin.getPhone() : tvSuperAdminPhone.getText().toString();

        LinearLayout dialogCard = new LinearLayout(this);
        dialogCard.setOrientation(LinearLayout.VERTICAL);
        dialogCard.setBackgroundResource(R.drawable.bg_dialog_card);

        // Header
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setBackgroundResource(R.drawable.bg_dialog_header);
        header.setPadding(dpToPx(20), dpToPx(16), dpToPx(20), dpToPx(16));

        ImageView headerIcon = new ImageView(this);
        headerIcon.setImageResource(R.drawable.edit_symbol);
        headerIcon.setColorFilter(Color.WHITE);
        LinearLayout.LayoutParams iconParams = new LinearLayout.LayoutParams(dpToPx(22), dpToPx(22));
        iconParams.setMarginEnd(dpToPx(12));
        headerIcon.setLayoutParams(iconParams);

        TextView tvTitle = new TextView(this);
        tvTitle.setText("Edit Profile");
        tvTitle.setTextColor(Color.WHITE);
        tvTitle.setTextSize(18);
        tvTitle.setTypeface(null, Typeface.BOLD);

        header.addView(headerIcon);
        header.addView(tvTitle);

        // Body
        ScrollView scrollView = new ScrollView(this);
        scrollView.setBackgroundColor(Color.WHITE);
        LinearLayout bodyLayout = new LinearLayout(this);
        bodyLayout.setOrientation(LinearLayout.VERTICAL);
        bodyLayout.setBackgroundColor(Color.WHITE);
        int padding = dpToPx(20);
        bodyLayout.setPadding(padding, dpToPx(16), padding, dpToPx(16));
        scrollView.addView(bodyLayout);

        bodyLayout.addView(createFieldLabel("Full Name *"));
        final EditText edtName = createStyledEditText("Enter name", currentName, InputType.TYPE_TEXT_VARIATION_PERSON_NAME);
        bodyLayout.addView(edtName);

        bodyLayout.addView(createFieldLabel("Email Address *"));
        final EditText edtEmail = createStyledEditText("Enter email", currentEmail, InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        bodyLayout.addView(edtEmail);

        bodyLayout.addView(createFieldLabel("Phone Number *"));
        final EditText edtPhone = createStyledEditText("Enter phone number", currentPhone, InputType.TYPE_CLASS_PHONE);
        bodyLayout.addView(edtPhone);

        // Footer
        LinearLayout footer = new LinearLayout(this);
        footer.setOrientation(LinearLayout.HORIZONTAL);
        footer.setBackgroundColor(Color.WHITE);
        footer.setPadding(dpToPx(20), dpToPx(8), dpToPx(20), dpToPx(16));

        Button btnCancel = new Button(this);
        btnCancel.setText("Cancel");
        btnCancel.setTextColor(Color.parseColor("#68738A"));
        btnCancel.setTextSize(14);
        btnCancel.setTypeface(null, Typeface.BOLD);
        btnCancel.setAllCaps(false);
        btnCancel.setBackgroundResource(R.drawable.bg_dialog_btn_cancel);
        LinearLayout.LayoutParams cancelParams = new LinearLayout.LayoutParams(0, dpToPx(48), 1f);
        cancelParams.setMarginEnd(dpToPx(8));
        btnCancel.setLayoutParams(cancelParams);

        final Button btnSave = new Button(this);
        btnSave.setText("Save Changes");
        btnSave.setTextColor(Color.WHITE);
        btnSave.setTextSize(14);
        btnSave.setTypeface(null, Typeface.BOLD);
        btnSave.setAllCaps(false);
        btnSave.setBackgroundResource(R.drawable.action_card);
        btnSave.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#4935B8")));
        LinearLayout.LayoutParams saveParams = new LinearLayout.LayoutParams(0, dpToPx(48), 1f);
        saveParams.setMarginStart(dpToPx(8));
        btnSave.setLayoutParams(saveParams);

        footer.addView(btnCancel);
        footer.addView(btnSave);

        dialogCard.addView(header);
        dialogCard.addView(scrollView, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        dialogCard.addView(footer);

        final AlertDialog dialog = new AlertDialog.Builder(this)
                .setView(dialogCard)
                .create();

        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }

        btnCancel.setOnClickListener(v -> dialog.dismiss());
        btnSave.setOnClickListener(v -> {
            String newName = edtName.getText().toString().trim();
            String newEmail = edtEmail.getText().toString().trim();
            String newPhone = edtPhone.getText().toString().trim();

            if (newName.isEmpty() || newEmail.isEmpty() || newPhone.isEmpty()) {
                Toast.makeText(SuperAdminProfileActivity.this, "Fields cannot be empty", Toast.LENGTH_SHORT).show();
                return;
            }

            if (!Patterns.EMAIL_ADDRESS.matcher(newEmail).matches()) {
                Toast.makeText(SuperAdminProfileActivity.this, "Enter valid email address", Toast.LENGTH_SHORT).show();
                return;
            }

            String adminId = currentSuperAdmin != null && currentSuperAdmin.getAdminId() != null ? currentSuperAdmin.getAdminId() : "SPADM001";
            SuperAdminDto updateDto = new SuperAdminDto();
            updateDto.setAdminId(adminId);
            updateDto.setName(newName);
            updateDto.setEmail(newEmail);
            updateDto.setPhone(newPhone);

            ConfirmationDialogHelper.showConfirmationDialog(
                    SuperAdminProfileActivity.this,
                    ConfirmationDialogHelper.ActionType.UPDATE,
                    "Confirm Profile Update",
                    "Are you sure you want to save your profile changes?",
                    "Save Changes",
                    () -> {
                        btnSave.setEnabled(false);
                        btnSave.setText("Saving...");

                        // Update profile record directly in Neon PostgreSQL Database
                        repository.updateSuperAdmin(adminId, updateDto, new TrackPointRepository.RepositoryCallback<SuperAdminDto>() {
                            @Override
                            public void onSuccess(SuperAdminDto updatedAdmin) {
                                btnSave.setEnabled(true);
                                btnSave.setText("Save Changes");
                                currentSuperAdmin = updatedAdmin;
                                updateUI(updatedAdmin);
                                Toast.makeText(SuperAdminProfileActivity.this, "Profile updated in Neon database", Toast.LENGTH_SHORT).show();
                                dialog.dismiss();
                            }

                            @Override
                            public void onError(Exception e) {
                                btnSave.setEnabled(true);
                                btnSave.setText("Save Changes");
                                Toast.makeText(SuperAdminProfileActivity.this, "Failed to update profile: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                            }
                        });
                    }
            );
        });

        dialog.show();
    }

    private TextView createFieldLabel(String labelText) {
        TextView tv = new TextView(this);
        tv.setText(labelText);
        tv.setTextColor(Color.parseColor("#26334D"));
        tv.setTypeface(null, Typeface.BOLD);
        tv.setTextSize(13);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        params.setMargins(0, dpToPx(8), 0, dpToPx(4));
        tv.setLayoutParams(params);
        return tv;
    }

    private EditText createStyledEditText(String hint, String text, int inputType) {
        EditText edt = new EditText(this);
        edt.setHint(hint);
        if (text != null) edt.setText(text);
        if (inputType != 0) edt.setInputType(inputType);
        edt.setTextColor(Color.parseColor("#18233F"));
        edt.setHintTextColor(Color.parseColor("#9299AA"));
        edt.setTextSize(14);
        edt.setBackgroundResource(R.drawable.input_box);
        int pLR = dpToPx(14);
        int pTB = dpToPx(10);
        edt.setPadding(pLR, pTB, pLR, pTB);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dpToPx(48)
        );
        params.setMargins(0, 0, 0, dpToPx(12));
        edt.setLayoutParams(params);
        return edt;
    }

    private int dpToPx(int dp) {
        return Math.round(dp * getResources().getDisplayMetrics().density);
    }
}
