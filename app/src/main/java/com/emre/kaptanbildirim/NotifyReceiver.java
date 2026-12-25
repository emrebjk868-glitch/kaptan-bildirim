package com.emre.kaptanbildirim;

import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class NotifyReceiver extends BroadcastReceiver {
    public static final String ACTION_RUN_TERMUX = "com.emre.kaptanbildirim.RUN_TERMUX";
    public static final String EXTRA_TERMUX_CMD = "termux_cmd";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null) return;
        String action = intent.getAction();
        if (action != null && action.startsWith("termux:")) {
            String cmd = action.substring("termux:".length());
            launchTermuxViaActivity(context, cmd, 0);
        }
    }

    public static PendingIntent buildActionPendingIntent(Context context, int reqCode, String action) {
        if (action != null && action.startsWith("termux:")) {
            String cmd = action.substring("termux:".length());
            Intent actIntent = new Intent(context, MainActivity.class);
            actIntent.setAction(ACTION_RUN_TERMUX);
            actIntent.putExtra(EXTRA_TERMUX_CMD, cmd);
            actIntent.addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK |
                Intent.FLAG_ACTIVITY_CLEAR_TOP |
                Intent.FLAG_ACTIVITY_NO_ANIMATION
            );
            int flags = PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE;
            return PendingIntent.getActivity(context, reqCode, actIntent, flags);
        }

        Intent intent = new Intent(context, NotifyReceiver.class);
        intent.setAction(action);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE;
        return PendingIntent.getBroadcast(context, reqCode, intent, flags);
    }

    public static void launchTermuxViaActivity(Context context, String cmd, int reqCode) {
        Intent actIntent = new Intent(context, MainActivity.class);
        actIntent.setAction(ACTION_RUN_TERMUX);
        actIntent.putExtra(EXTRA_TERMUX_CMD, cmd);
        actIntent.addFlags(
            Intent.FLAG_ACTIVITY_NEW_TASK |
            Intent.FLAG_ACTIVITY_CLEAR_TOP |
            Intent.FLAG_ACTIVITY_NO_ANIMATION
        );
        context.startActivity(actIntent);
    }
}
