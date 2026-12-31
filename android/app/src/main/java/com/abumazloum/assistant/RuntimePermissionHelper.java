package com.abumazloum.assistant;

import android.app.Activity;
import android.os.Build;
import android.content.pm.PackageManager;
import java.util.ArrayList;
import java.util.List;

public final class RuntimePermissionHelper {
    private static final String[] SELECTED = new String[] {
        "android.permission.POST_NOTIFICATIONS"
    };

    private static boolean supported(String permission, int sdk) {
        if (permission.equals("android.permission.POST_NOTIFICATIONS") ||
            permission.equals("android.permission.NEARBY_WIFI_DEVICES") ||
            permission.equals("android.permission.READ_MEDIA_IMAGES") ||
            permission.equals("android.permission.READ_MEDIA_VIDEO") ||
            permission.equals("android.permission.READ_MEDIA_AUDIO") ||
            permission.equals("android.permission.BODY_SENSORS_BACKGROUND")) return sdk >= 33;
        if (permission.equals("android.permission.READ_MEDIA_VISUAL_USER_SELECTED")) return sdk >= 34;
        if (permission.equals("android.permission.BLUETOOTH_CONNECT") ||
            permission.equals("android.permission.BLUETOOTH_SCAN") ||
            permission.equals("android.permission.BLUETOOTH_ADVERTISE") ||
            permission.equals("android.permission.UWB_RANGING")) return sdk >= 31;
        if (permission.equals("android.permission.ACCESS_BACKGROUND_LOCATION")) return sdk == 29;
        if (permission.equals("android.permission.ACCESS_MEDIA_LOCATION")) return sdk >= 29;
        if (permission.equals("android.permission.ACTIVITY_RECOGNITION")) return sdk >= 29;
        if (permission.equals("android.permission.READ_PHONE_NUMBERS") ||
            permission.equals("android.permission.ANSWER_PHONE_CALLS")) return sdk >= 26;
        if (permission.equals("android.permission.READ_EXTERNAL_STORAGE")) return sdk < 33;
        if (permission.equals("android.permission.WRITE_EXTERNAL_STORAGE")) return sdk <= 28;
        return true;
    }

    public static void request(Activity activity) {
        if (Build.VERSION.SDK_INT < 23) return;
        int sdk = Build.VERSION.SDK_INT;
        List<String> missing = new ArrayList<>();
        for (String permission : SELECTED) {
            if (!supported(permission, sdk)) continue;
            if (permission.equals("android.permission.ACCESS_BACKGROUND_LOCATION") && sdk >= 30) {
                boolean foreground = activity.checkSelfPermission("android.permission.ACCESS_FINE_LOCATION") == PackageManager.PERMISSION_GRANTED ||
                    activity.checkSelfPermission("android.permission.ACCESS_COARSE_LOCATION") == PackageManager.PERMISSION_GRANTED;
                if (!foreground) continue;
            }
            if (activity.checkSelfPermission(permission) != PackageManager.PERMISSION_GRANTED) missing.add(permission);
        }
        if (!missing.isEmpty()) activity.requestPermissions(missing.toArray(new String[0]), 8401);
    }
}
