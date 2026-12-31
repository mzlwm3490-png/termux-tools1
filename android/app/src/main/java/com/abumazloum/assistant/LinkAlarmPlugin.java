package com.abumazloum.assistant;

import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;

/** Exact alarms that open a link by themselves, even when the app is closed. */
@CapacitorPlugin(name = "LinkAlarm")
public class LinkAlarmPlugin extends Plugin {

    @PluginMethod
    public void schedule(PluginCall call) {
        Integer id = call.getInt("id");
        String url = call.getString("url");
        Double at = call.getDouble("at");
        String note = call.getString("note", "");
        if (id == null || url == null || at == null) {
            call.reject("missing id/url/at");
            return;
        }
        LinkAlarmStore.save(getContext(), id, url, at.longValue(), note);
        LinkAlarmReceiver.arm(getContext(), id, url, at.longValue(), note);
        call.resolve();
    }

    @PluginMethod
    public void cancel(PluginCall call) {
        Integer id = call.getInt("id");
        if (id != null) {
            LinkAlarmReceiver.disarm(getContext(), id);
            LinkAlarmStore.remove(getContext(), id);
        }
        call.resolve();
    }

    @PluginMethod
    public void canOpenFromBackground(PluginCall call) {
        JSObject out = new JSObject();
        out.put("allowed", Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.canDrawOverlays(getContext()));
        call.resolve(out);
    }

    /** "Display over other apps" is what lets Android open the link while you're outside the app. */
    @PluginMethod
    public void requestOpenFromBackground(PluginCall call) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(getContext())) {
            Intent intent = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + getContext().getPackageName()));
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            getContext().startActivity(intent);
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            android.app.AlarmManager am = (android.app.AlarmManager) getContext().getSystemService(android.content.Context.ALARM_SERVICE);
            if (am != null && !am.canScheduleExactAlarms()) {
                Intent intent = new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                        Uri.parse("package:" + getContext().getPackageName()));
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                getContext().startActivity(intent);
            }
        }
        call.resolve();
    }
}
