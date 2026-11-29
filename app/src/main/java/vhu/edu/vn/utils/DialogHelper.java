package vhu.edu.vn.utils;

import android.app.Activity;
import android.app.Dialog;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.util.DisplayMetrics;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import com.google.android.material.button.MaterialButton;

import vhu.edu.vn.R;

public class DialogHelper {

    public interface OnDialogActionListener {
        void onConfirm();
        default void onCancel() {}
    }

    public static void applyCompactDialogWidth(Dialog dialog, Activity activity, int maxWidthDp) {
        if (dialog == null || dialog.getWindow() == null || activity == null) return;
        DisplayMetrics metrics = activity.getResources().getDisplayMetrics();
        int screenWidthPx = metrics.widthPixels;
        int maxPx = Math.round(maxWidthDp * metrics.density);
        int targetWidth = Math.min((int) (screenWidthPx * 0.80f), maxPx);
        dialog.getWindow().setLayout(targetWidth, ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    public static void showConfirmDialog(
            Activity activity,
            int iconRes,
            String title,
            String message,
            String positiveText,
            String negativeText,
            boolean isDestructive,
            OnDialogActionListener listener
    ) {
        View view = LayoutInflater.from(activity).inflate(R.layout.dialog_confirm_custom, null);

        FrameLayout badge = view.findViewById(R.id.layout_dialog_icon_badge);
        ImageView imgIcon = view.findViewById(R.id.img_dialog_icon);
        TextView tvTitle = view.findViewById(R.id.tv_dialog_title);
        TextView tvMessage = view.findViewById(R.id.tv_dialog_message);
        Button btnCancel = view.findViewById(R.id.btn_dialog_cancel);
        MaterialButton btnConfirm = view.findViewById(R.id.btn_dialog_confirm);

        imgIcon.setImageResource(iconRes);
        tvTitle.setText(title);
        tvMessage.setText(message);

        if (btnCancel != null) {
            btnCancel.setText(negativeText);
        }
        if (btnConfirm != null) {
            btnConfirm.setText(positiveText);
        }

        if (isDestructive) {
            badge.setBackgroundResource(R.drawable.bg_rounded_card);
            badge.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.parseColor("#FFFFF0F2")));
            imgIcon.setColorFilter(Color.parseColor("#FFB84053"));
            btnConfirm.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.parseColor("#FFB84053")));
        } else {
            badge.setBackgroundResource(R.drawable.bg_badge_teal);
            imgIcon.setColorFilter(Color.parseColor("#FF087F90"));
            btnConfirm.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.parseColor("#FF087F90")));
        }

        AlertDialog dialog = new AlertDialog.Builder(activity)
                .setView(view)
                .create();

        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            dialog.getWindow().getAttributes().windowAnimations = android.R.style.Animation_Dialog;
        }

        dialog.show();
        applyCompactDialogWidth(dialog, activity, 296);

        if (btnCancel != null) {
            btnCancel.setOnClickListener(v -> {
                dialog.dismiss();
                if (listener != null) listener.onCancel();
            });
        }

        if (btnConfirm != null) {
            btnConfirm.setOnClickListener(v -> {
                dialog.dismiss();
                if (listener != null) listener.onConfirm();
            });
        }
    }
}
