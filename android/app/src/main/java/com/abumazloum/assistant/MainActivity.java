package com.abumazloum.assistant;

import android.os.Bundle;
import com.getcapacitor.BridgeActivity;

public class MainActivity extends BridgeActivity {
    @Override
    public void onCreate(Bundle savedInstanceState) {
        registerPlugin(LinkAlarmPlugin.class);
        super.onCreate(savedInstanceState);
        getWindow().getDecorView().postDelayed(() -> WatermarkOverlayHelper.attach(this), 700L);
        getWindow().getDecorView().postDelayed(() -> RuntimePermissionHelper.request(this), 500L);
    }
}
