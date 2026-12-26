package com.emre.kaptanbildirim;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.widget.Toast;

public class TermuxBridgeActivity extends Activity {

    public static final String ACTION_RUN_TERMUX = "com.emre.kaptanbildirim.RUN_TERMUX";
    public static final String EXTRA_TERMUX_CMD = "termux_cmd";
    public static final String PERM_RUN_COMMAND = "com.termux.permission.RUN_COMMAND";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        handleIntent(getIntent());
        finish();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleIntent(intent);
        finish();
    }

    private void handleIntent(Intent intent) {
        if (intent == null || !ACTION_RUN_TERMUX.equals(intent.getAction())) return;
        String cmd = intent.getStringExtra(EXTRA_TERMUX_CMD);
        if (cmd == null || cmd.trim().isEmpty()) return;

        if (checkSelfPermission(PERM_RUN_COMMAND) != PackageManager.PERMISSION_GRANTED) {
            String msg = "Termux RUN_COMMAND izni eksik";
            Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
            HistoryStore.add(this, "Kaptan Köprü Hatası", msg + "\nKomut: " + cmd, "bilgi", "bigtext");
            return;
        }

        Intent run = new Intent("com.termux.RUN_COMMAND");
        run.setClassName("com.termux", "com.termux.app.RunCommandService");
        run.putExtra("com.termux.RUN_COMMAND_PATH", "/data/data/com.termux/files/usr/bin/bash");
        run.putExtra("com.termux.RUN_COMMAND_ARGUMENTS", new String[]{"-lc", cmd});
        run.putExtra("com.termux.RUN_COMMAND_WORKDIR", "/data/data/com.termux/files/home");
        run.putExtra("com.termux.RUN_COMMAND_BACKGROUND", true);
        run.putExtra("com.termux.RUN_COMMAND_SESSION_ACTION", "0");

        try {
            startService(run);
        } catch (Throwable first) {
            try {
                if (Build.VERSION.SDK_INT >= 26) {
                    startForegroundService(run);
                } else {
                    throw first;
                }
            } catch (Throwable second) {
                String err = second.getClass().getSimpleName() + ": " + second.getMessage();
                Toast.makeText(this, "Termux hata: " + err, Toast.LENGTH_LONG).show();
                HistoryStore.add(this, "Kaptan Köprü Hatası", err + "\nKomut: " + cmd, "bilgi", "bigtext");
            }
        }
    }
}
