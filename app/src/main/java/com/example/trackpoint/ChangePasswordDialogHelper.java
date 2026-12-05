package com.example.trackpoint;

import android.app.Activity;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;

import com.example.trackpoint.network.ApiClient;
import com.example.trackpoint.network.TokenManager;
import com.example.trackpoint.network.dto.GenericResponseDto;
import com.example.trackpoint.repository.TrackPointRepository;

import java.util.regex.Pattern;

public class ChangePasswordDialogHelper {

    // Strong password pattern: min 8 characters, at least 1 uppercase, 1 lowercase, 1 digit, 1 special char
    private static final Pattern STRONG_PASSWORD_PATTERN = Pattern.compile(
            "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[@$!%*?&^#\\-_=+~`|<>,./:;'\"\\\\]).{8,}$"
    );

    public static void showChangePasswordDialog(final Activity activity) {
        if (activity == null || activity.isFinishing()) return;

        LinearLayout dialogCard = new LinearLayout(activity);
        dialogCard.setOrientation(LinearLayout.VERTICAL);
        dialogCard.setBackgroundResource(R.drawable.bg_dialog_card);

        // Header
        LinearLayout header = new LinearLayout(activity);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setBackgroundResource(R.drawable.bg_dialog_header);
        header.setPadding(dpToPx(activity, 20), dpToPx(activity, 16), dpToPx(activity, 20), dpToPx(activity, 16));

        ImageView headerIcon = new ImageView(activity);
        headerIcon.setImageResource(R.drawable.edit_symbol);
        headerIcon.setColorFilter(Color.WHITE);
        LinearLayout.LayoutParams iconParams = new LinearLayout.LayoutParams(dpToPx(activity, 22), dpToPx(activity, 22));
        iconParams.setMarginEnd(dpToPx(activity, 12));
        headerIcon.setLayoutParams(iconParams);

        TextView tvTitle = new TextView(activity);
        tvTitle.setText("Change Password");
        tvTitle.setTextColor(Color.WHITE);
        tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
        tvTitle.setTypeface(null, Typeface.BOLD);

        header.addView(headerIcon);
        header.addView(tvTitle);

        // Body
        ScrollView scrollView = new ScrollView(activity);
        scrollView.setBackgroundColor(Color.WHITE);

        LinearLayout bodyLayout = new LinearLayout(activity);
        bodyLayout.setOrientation(LinearLayout.VERTICAL);
        bodyLayout.setBackgroundColor(Color.WHITE);
        int padding = dpToPx(activity, 20);
        bodyLayout.setPadding(padding, dpToPx(activity, 16), padding, dpToPx(activity, 16));
        scrollView.addView(bodyLayout);

        // 1. Current Password
        bodyLayout.addView(createFieldLabel(activity, "Current Password *"));
        final EditText edtCurrentPassword = createStyledPasswordEditText(activity, "Enter current password");
        bodyLayout.addView(edtCurrentPassword);

        // 2. New Password
        bodyLayout.addView(createFieldLabel(activity, "New Password *"));
        final EditText edtNewPassword = createStyledPasswordEditText(activity, "Enter new password");
        bodyLayout.addView(edtNewPassword);

        // 3. Confirm New Password
        bodyLayout.addView(createFieldLabel(activity, "Confirm New Password *"));
        final EditText edtConfirmPassword = createStyledPasswordEditText(activity, "Confirm new password");
        bodyLayout.addView(edtConfirmPassword);

        // 4. Show / Hide Passwords CheckBox
        final CheckBox cbShowPassword = new CheckBox(activity);
        cbShowPassword.setText("Show Passwords");
        cbShowPassword.setTextColor(Color.parseColor("#4B5563"));
        cbShowPassword.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        LinearLayout.LayoutParams cbParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        cbParams.setMargins(0, dpToPx(activity, 4), 0, dpToPx(activity, 8));
        cbShowPassword.setLayoutParams(cbParams);
        bodyLayout.addView(cbShowPassword);

        // Password requirement helper text
        TextView tvHelper = new TextView(activity);
        tvHelper.setText("Must be at least 8 characters long and contain uppercase, lowercase, number, and special character.");
        tvHelper.setTextColor(Color.parseColor("#6B7280"));
        tvHelper.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        LinearLayout.LayoutParams helperParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        helperParams.setMargins(0, 0, 0, dpToPx(activity, 12));
        tvHelper.setLayoutParams(helperParams);
        bodyLayout.addView(tvHelper);

        // Toggle Password Visibility
        cbShowPassword.setOnCheckedChangeListener((buttonView, isChecked) -> {
            togglePasswordVisibility(edtCurrentPassword, isChecked);
            togglePasswordVisibility(edtNewPassword, isChecked);
            togglePasswordVisibility(edtConfirmPassword, isChecked);
        });

        // Footer
        LinearLayout footer = new LinearLayout(activity);
        footer.setOrientation(LinearLayout.HORIZONTAL);
        footer.setBackgroundColor(Color.WHITE);
        footer.setPadding(dpToPx(activity, 20), dpToPx(activity, 8), dpToPx(activity, 20), dpToPx(activity, 16));

        Button btnCancel = new Button(activity);
        btnCancel.setText("Cancel");
        btnCancel.setTextColor(Color.parseColor("#68738A"));
        btnCancel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        btnCancel.setTypeface(null, Typeface.BOLD);
        btnCancel.setAllCaps(false);
        btnCancel.setBackgroundResource(R.drawable.bg_dialog_btn_cancel);
        LinearLayout.LayoutParams cancelParams = new LinearLayout.LayoutParams(0, dpToPx(activity, 48), 1f);
        cancelParams.setMarginEnd(dpToPx(activity, 8));
        btnCancel.setLayoutParams(cancelParams);

        final Button btnSubmit = new Button(activity);
        btnSubmit.setText("Submit");
        btnSubmit.setTextColor(Color.WHITE);
        btnSubmit.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        btnSubmit.setTypeface(null, Typeface.BOLD);
        btnSubmit.setAllCaps(false);
        btnSubmit.setBackgroundResource(R.drawable.action_card);
        btnSubmit.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#4935B8")));
        LinearLayout.LayoutParams submitParams = new LinearLayout.LayoutParams(0, dpToPx(activity, 48), 1f);
        submitParams.setMarginStart(dpToPx(activity, 8));
        btnSubmit.setLayoutParams(submitParams);

        footer.addView(btnCancel);
        footer.addView(btnSubmit);

        dialogCard.addView(header);
        dialogCard.addView(scrollView, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        dialogCard.addView(footer);

        final AlertDialog dialog = new AlertDialog.Builder(activity)
                .setView(dialogCard)
                .create();

        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }

        btnCancel.setOnClickListener(v -> dialog.dismiss());

        btnSubmit.setOnClickListener(v -> {
            String currentPassword = edtCurrentPassword.getText().toString().trim();
            String newPassword = edtNewPassword.getText().toString().trim();
            String confirmPassword = edtConfirmPassword.getText().toString().trim();

            if (currentPassword.isEmpty()) {
                Toast.makeText(activity, "Please enter your current password", Toast.LENGTH_SHORT).show();
                edtCurrentPassword.requestFocus();
                return;
            }

            if (newPassword.isEmpty()) {
                Toast.makeText(activity, "Please enter your new password", Toast.LENGTH_SHORT).show();
                edtNewPassword.requestFocus();
                return;
            }

            if (confirmPassword.isEmpty()) {
                Toast.makeText(activity, "Please confirm your new password", Toast.LENGTH_SHORT).show();
                edtConfirmPassword.requestFocus();
                return;
            }

            if (!newPassword.equals(confirmPassword)) {
                Toast.makeText(activity, "New passwords do not match", Toast.LENGTH_SHORT).show();
                edtConfirmPassword.requestFocus();
                return;
            }

            if (newPassword.equals(currentPassword)) {
                Toast.makeText(activity, "New password must be different from current password", Toast.LENGTH_SHORT).show();
                edtNewPassword.requestFocus();
                return;
            }

            if (!STRONG_PASSWORD_PATTERN.matcher(newPassword).matches()) {
                Toast.makeText(activity, "Password must be at least 8 characters long and contain uppercase, lowercase, digit, and special character", Toast.LENGTH_LONG).show();
                edtNewPassword.requestFocus();
                return;
            }

            // Disable submit button during network request
            btnSubmit.setEnabled(false);
            btnSubmit.setText("Updating...");

            TrackPointRepository.getInstance(activity).changePassword(currentPassword, newPassword, new TrackPointRepository.RepositoryCallback<GenericResponseDto>() {
                @Override
                public void onSuccess(GenericResponseDto response) {
                    if (activity.isFinishing()) return;

                    btnSubmit.setEnabled(true);
                    btnSubmit.setText("Submit");

                    if (response != null && response.isSuccess()) {
                        Toast.makeText(activity, response.getMessage() != null ? response.getMessage() : "Password changed successfully! Please log in again.", Toast.LENGTH_LONG).show();
                        dialog.dismiss();

                        // Session invalidation & redirect to Login
                        TokenManager.getInstance(activity).clearSession();
                        ApiClient.resetInstance();

                        Intent intent = new Intent(activity, MainActivity.class);
                        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                        activity.startActivity(intent);
                        activity.finish();
                    } else {
                        String errMsg = (response != null && response.getMessage() != null) ? response.getMessage() : "Failed to change password";
                        Toast.makeText(activity, errMsg, Toast.LENGTH_LONG).show();
                    }
                }

                @Override
                public void onError(Exception e) {
                    if (activity.isFinishing()) return;

                    btnSubmit.setEnabled(true);
                    btnSubmit.setText("Submit");

                    String message = (e != null && e.getMessage() != null) ? e.getMessage() : "An unexpected error occurred";
                    Toast.makeText(activity, message, Toast.LENGTH_LONG).show();
                }
            });
        });

        dialog.show();
    }

    private static void togglePasswordVisibility(EditText editText, boolean isVisible) {
        int selectionStart = editText.getSelectionStart();
        int selectionEnd = editText.getSelectionEnd();
        if (isVisible) {
            editText.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD);
        } else {
            editText.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        }
        editText.setTypeface(Typeface.DEFAULT);
        editText.setSelection(selectionStart, selectionEnd);
    }

    private static TextView createFieldLabel(Activity activity, String labelText) {
        TextView tv = new TextView(activity);
        tv.setText(labelText);
        tv.setTextColor(Color.parseColor("#26334D"));
        tv.setTypeface(null, Typeface.BOLD);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        params.setMargins(0, dpToPx(activity, 8), 0, dpToPx(activity, 4));
        tv.setLayoutParams(params);
        return tv;
    }

    private static EditText createStyledPasswordEditText(Activity activity, String hint) {
        EditText edt = new EditText(activity);
        edt.setHint(hint);
        edt.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        edt.setTextColor(Color.parseColor("#18233F"));
        edt.setHintTextColor(Color.parseColor("#9299AA"));
        edt.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        edt.setBackgroundResource(R.drawable.input_box);
        int pLR = dpToPx(activity, 14);
        int pTB = dpToPx(activity, 10);
        edt.setPadding(pLR, pTB, pLR, pTB);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dpToPx(activity, 48)
        );
        params.setMargins(0, 0, 0, dpToPx(activity, 10));
        edt.setLayoutParams(params);
        return edt;
    }

    private static int dpToPx(Activity activity, int dp) {
        return Math.round(dp * activity.getResources().getDisplayMetrics().density);
    }
}
