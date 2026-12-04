package com.example.trackpoint;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;

public class ConfirmationDialogHelper {

    public enum ActionType {
        CREATE,
        UPDATE,
        DELETE,
        CUSTOM
    }

    public static void showConfirmationDialog(
            final Activity activity,
            final ActionType actionType,
            final String title,
            final String message,
            final String positiveButtonText,
            final Runnable onConfirm
    ) {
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
        int iconRes = actionType == ActionType.DELETE ? R.drawable.ic_trash : R.drawable.check_circle_symbol;
        headerIcon.setImageResource(iconRes);
        headerIcon.setColorFilter(Color.WHITE);
        LinearLayout.LayoutParams iconParams = new LinearLayout.LayoutParams(dpToPx(activity, 22), dpToPx(activity, 22));
        iconParams.setMarginEnd(dpToPx(activity, 12));
        headerIcon.setLayoutParams(iconParams);

        TextView tvTitle = new TextView(activity);
        tvTitle.setText(title != null && !title.isEmpty() ? title : "Confirm Action");
        tvTitle.setTextColor(Color.WHITE);
        tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
        tvTitle.setTypeface(null, Typeface.BOLD);

        header.addView(headerIcon);
        header.addView(tvTitle);

        // Body
        LinearLayout bodyLayout = new LinearLayout(activity);
        bodyLayout.setOrientation(LinearLayout.VERTICAL);
        bodyLayout.setBackgroundColor(Color.WHITE);
        int padding = dpToPx(activity, 20);
        bodyLayout.setPadding(padding, dpToPx(activity, 20), padding, dpToPx(activity, 20));

        TextView tvMessage = new TextView(activity);
        tvMessage.setText(message);
        tvMessage.setTextColor(Color.parseColor("#18233F"));
        tvMessage.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        bodyLayout.addView(tvMessage);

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

        Button btnConfirm = new Button(activity);
        String posText = positiveButtonText;
        if (posText == null || posText.isEmpty()) {
            if (actionType == ActionType.DELETE) posText = "Delete";
            else if (actionType == ActionType.UPDATE) posText = "Update";
            else posText = "Confirm";
        }
        btnConfirm.setText(posText);
        btnConfirm.setTextColor(Color.WHITE);
        btnConfirm.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        btnConfirm.setTypeface(null, Typeface.BOLD);
        btnConfirm.setAllCaps(false);

        if (actionType == ActionType.DELETE) {
            btnConfirm.setBackgroundResource(R.drawable.action_card);
            btnConfirm.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.parseColor("#DC3545"))); // Red
        } else {
            btnConfirm.setBackgroundResource(R.drawable.action_card);
            btnConfirm.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.parseColor("#4935B8"))); // Purple
        }
        LinearLayout.LayoutParams confirmParams = new LinearLayout.LayoutParams(0, dpToPx(activity, 48), 1f);
        confirmParams.setMarginStart(dpToPx(activity, 8));
        btnConfirm.setLayoutParams(confirmParams);

        footer.addView(btnCancel);
        footer.addView(btnConfirm);

        dialogCard.addView(header);
        dialogCard.addView(bodyLayout);
        dialogCard.addView(footer);

        final AlertDialog dialog = new AlertDialog.Builder(activity)
                .setView(dialogCard)
                .setCancelable(true)
                .create();

        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }

        btnCancel.setOnClickListener(v -> dialog.dismiss());
        btnConfirm.setOnClickListener(v -> {
            dialog.dismiss();
            if (onConfirm != null) {
                onConfirm.run();
            }
        });

        dialog.show();
    }

    private static int dpToPx(Activity activity, int dp) {
        return Math.round(dp * activity.getResources().getDisplayMetrics().density);
    }
}
