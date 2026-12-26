package com.emre.kaptanbildirim;

import android.app.Activity;
import android.app.NotificationManager;
import android.app.RemoteInput;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.widget.Toast;

public class TermuxBridgeActivity extends Activity {

    public static final String ACTION_RUN_TERMUX = "com.emre.kaptanbildirim.RUN_TERMUX";
    public static final String EXTRA_TERMUX_CMD = "termux_cmd";
    public static final String EXTRA_REPLY_FROM_NOTIF = "reply_from_notif";
    public static final String EXTRA_REPLY_ORIG_ONGOING = "reply_orig_ongoing";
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

        if (intent.getBooleanExtra(EXTRA_REPLY_FROM_NOTIF, false)) {
            Bundle results = RemoteInput.getResultsFromIntent(intent);
            CharSequence raw = results != null ? results.getCharSequence(NotifyReceiver.KEY_REPLY_TEXT) : null;
            String reply = raw != null ? raw.toString().trim() : "";

            NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm != null) {
                Intent repost = new Intent(NotifyReceiver.ACTION_NOTIFY);
                NotifyReceiver.copyExtras(intent, repost);
                repost.putExtra("ongoing", intent.getBooleanExtra(EXTRA_REPLY_ORIG_ONGOING, false));
                repost.putExtra("only_alert_once", true);
                repost.putExtra("silent_repost", true);
                repost.putExtra("save_history", false);
                NotifyReceiver.postFromIntent(this, nm, repost);
            }

            if (reply.isEmpty()) {
                Toast.makeText(this, "Soru boş olamaz", Toast.LENGTH_SHORT).show();
                return;
            }
            cmd = "REPLY=" + shellSingleQuote(reply) + "; " + cmd;
            Toast.makeText(this, "Kaptan'a iletildi", Toast.LENGTH_SHORT).show();
        }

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

    private static String shellSingleQuote(String s) {
        return "'" + s.replace("'", "'\"'\"'") + "'";
    }
}
