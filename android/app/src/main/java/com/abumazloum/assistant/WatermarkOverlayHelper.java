package com.abumazloum.assistant;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.TextView;

public final class WatermarkOverlayHelper {
    public static void attach(final Activity activity) {
        final ViewGroup rootView = activity.findViewById(android.R.id.content);
        if (rootView == null || rootView.findViewWithTag("abomzlom_watermark_badge") != null) return;
        final TextView badge = new TextView(activity);
        badge.setTag("abomzlom_watermark_badge");
        badge.setText("أبو مظلوم");
        badge.setTextSize(8f);
        badge.setTextColor(Color.WHITE);
        float density = activity.getResources().getDisplayMetrics().density;
        badge.setPadding((int)(6 * density), (int)(3 * density), (int)(6 * density), (int)(3 * density));
        badge.setAlpha(0.88f);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.parseColor("#CC0F172A"));
        bg.setCornerRadius(32f);
        bg.setStroke(2, Color.parseColor("#10B981"));
        badge.setBackground(bg);
        badge.setOnClickListener(v -> new AlertDialog.Builder(activity)
            .setTitle("إعلان المطور")
            .setMessage("تم بناء هذا التطبيق عبر منصة مدير البناء - تطوير محمد جميل سالم علي مجمل اللقب أبو مظلوم.")
            .setPositiveButton("حسناً", null)
            .show());
        final FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.WRAP_CONTENT,
            FrameLayout.LayoutParams.WRAP_CONTENT
        );
        params.gravity = Gravity.BOTTOM | Gravity.START;
        float density = activity.getResources().getDisplayMetrics().density;
        params.setMarginStart((int)(12 * density));
        params.bottomMargin = (int)(12 * density);
        rootView.post(() -> rootView.addView(badge, params));
    }
}
