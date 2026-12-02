package com.forgefitness.app;

import android.os.Bundle;
import com.getcapacitor.BridgeActivity;

public class MainActivity extends BridgeActivity {
    private static volatile boolean forgeVisible = false;
    public static boolean isForgeVisible() { return forgeVisible; }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        registerPlugin(ForgeActivityPlugin.class);
        registerPlugin(ForgeSpeechPlugin.class);
        super.onCreate(savedInstanceState);
    }

    @Override
    public void onResume() {
        super.onResume();
        forgeVisible = true;
        ForgeUpdateReceiver.tryInstallPending(this);
    }

    @Override
    public void onPause() {
        forgeVisible = false;
        super.onPause();
    }
}
