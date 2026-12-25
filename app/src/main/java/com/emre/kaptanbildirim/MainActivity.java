package com.emre.kaptanbildirim;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;

public class MainActivity extends Activity {
    private static final String TERMUX_PKG = "com.termux";
    private static final String TERMUX_RUN_SERVICE = "com.termux.app.RunCommandService";
    private static final String TERMUX_ACTION_RUN = "com.termux.RUN_COMMAND";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        handleTermuxIntent(getIntent());
        finish();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleTermuxIntent(intent);
        finish();
    }

    private void handleTermuxIntent(Intent intent) {
        if (intent == null) return;
        if (!NotifyReceiver.ACTION_RUN_TERMUX.equals(intent.getAction())) return;

        String cmd = intent.getStringExtra(NotifyReceiver.EXTRA_TERMUX_CMD);
        if (cmd == null || cmd.trim().isEmpty()) return;

        Intent runIntent = new Intent(TERMUX_ACTION_RUN);
        runIntent.setClassName(TERMUX_PKG, TERMUX_RUN_SERVICE);
        runIntent.putExtra("com.termux.RUN_COMMAND_PATH", "/data/data/com.termux/files/usr/bin/bash");
        runIntent.putExtra("com.termux.RUN_COMMAND_ARGUMENTS", new String[]{"-lc", cmd});
        runIntent.putExtra("com.termux.RUN_COMMAND_BACKGROUND", true);
        runIntent.putExtra("com.termux.RUN_COMMAND_SESSION_ACTION", "0");

        try {
            startService(runIntent);
        } catch (Throwable ignored) {
            try {
                startForegroundService(runIntent);
            } catch (Throwable ignored2) {
            }
        }
    }
}
