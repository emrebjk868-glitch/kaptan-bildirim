package com.emre.kaptanbildirim;

import android.annotation.TargetApi;
import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Person;
import android.content.BroadcastReceiver;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.Icon;
import android.net.Uri;
import android.os.Build;
import android.widget.Toast;

public class NotifyReceiver extends BroadcastReceiver {

    public static final String ACTION_NOTIFY = "com.emre.kaptanbildirim.NOTIFY";
    public static final String ACTION_CANCEL = "com.emre.kaptanbildirim.CANCEL";
    public static final String ACTION_SNOOZE = "com.emre.kaptanbildirim.SNOOZE";
    public static final String ACTION_COPY = "com.emre.kaptanbildirim.COPY";

    private static final int NOTIF_NUM = 1;

    private static final String[] EXTRA_STRINGS = {
            "id", "title", "subtext", "preview", "body", "style", "channel", "group", "tap_action",
            "btn1_label", "btn1_action",
            "btn2_label", "btn2_action",
            "btn3_label", "btn3_action"
    };

    private static final String[] EXTRA_INTS = {
            "snooze_min", "progress", "progress_max"
    };

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null || intent.getAction() == null) return;
        String act = intent.getAction();

        if (ACTION_COPY.equals(act)) {
            String copyText = intent.getStringExtra("copy_text");
            if (copyText != null && !copyText.isEmpty()) {
                ClipboardManager cm = (ClipboardManager) context.getSystemService(Context.CLIPBOARD_SERVICE);
                if (cm != null) {
                    cm.setPrimaryClip(ClipData.newPlainText("Kaptan", copyText));
                    Toast.makeText(context, "Panoya kopyalandı", Toast.LENGTH_SHORT).show();
                }
            }
            return;
        }

        NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;
        String id = nonEmpty(intent.getStringExtra("id"), "kaptan_default");

        if (ACTION_CANCEL.equals(act)) {
            nm.cancel(id, NOTIF_NUM);
            return;
        }

        if (ACTION_SNOOZE.equals(act)) {
            int mins = intent.getIntExtra("snooze_delay_min", 15);
            if (mins < 1) mins = 15;
            nm.cancel(id, NOTIF_NUM);
            scheduleSnooze(context, intent, mins);
            return;
        }

        if (ACTION_NOTIFY.equals(act)) {
            postFromIntent(context, nm, intent);
        }
    }

    public static void postFromIntent(Context context, NotificationManager nm, Intent intent) {
        String id = nonEmpty(intent.getStringExtra("id"), "kaptan_default");
        String title = nonEmpty(intent.getStringExtra("title"), "Kaptan");
        String subtext = intent.getStringExtra("subtext");
        String rawBody = nonEmpty(intent.getStringExtra("body"), "");
        String body = rawBody.replace("\\n", "\n");
        String rawPreview = intent.getStringExtra("preview");
        String preview = (rawPreview != null && !rawPreview.isEmpty())
                ? rawPreview.replace("\\n", " ")
                : body.replace('\n', ' ').trim();
        String styleKey = nonEmpty(intent.getStringExtra("style"), "bigtext").toLowerCase();
        String channelKey = nonEmpty(intent.getStringExtra("channel"), "koc").toLowerCase();
        String group = intent.getStringExtra("group");
        int progress = intent.getIntExtra("progress", -1);
        int progressMax = intent.getIntExtra("progress_max", 0);

        String channelId = ensureChannel(nm, channelKey);
        Bitmap large = getLargeIconBitmap(context);

        Notification.Builder b = new Notification.Builder(context, channelId)
                .setSmallIcon(R.drawable.ic_stat_kaptan)
                .setColor(0xFF163A5F)
                .setContentTitle(title)
                .setContentText(preview)
                .setShowWhen(true)
                .setVisibility(Notification.VISIBILITY_PUBLIC)
                .setAutoCancel(true);

        if (large != null) {
            b.setLargeIcon(large);
        }
        if (subtext != null && !subtext.isEmpty()) {
            b.setSubText(subtext);
        }
        if (group != null && !group.isEmpty()) {
            b.setGroup(group);
        }
        if (progressMax > 0 && progress >= 0) {
            b.setProgress(progressMax, Math.min(progress, progressMax), false);
        }

        if ("inbox".equals(styleKey)) {
            Notification.InboxStyle inbox = new Notification.InboxStyle()
                    .setBigContentTitle(title);
            if (subtext != null && !subtext.isEmpty()) {
                inbox.setSummaryText(subtext);
            }
            int added = 0;
            for (String line : body.split("\n")) {
                String clean = line.trim();
                if (!clean.isEmpty() && added < 7) {
                    inbox.addLine(clean);
                    added++;
                }
            }
            b.setStyle(inbox);
        } else if ("messaging".equals(styleKey) && Build.VERSION.SDK_INT >= 28) {
            applyMessagingStyle(b, title, subtext, body, large);
        } else {
            Notification.BigTextStyle big = new Notification.BigTextStyle()
                    .setBigContentTitle(title)
                    .bigText(body);
            if (subtext != null && !subtext.isEmpty()) {
                big.setSummaryText(subtext);
            }
            b.setStyle(big);
        }

        String tapAction = intent.getStringExtra("tap_action");
        PendingIntent contentPi = buildActionIntent(
                context,
                intent,
                (tapAction != null && !tapAction.isEmpty()) ? tapAction : "open_app",
                (id + "_tap").hashCode()
        );
        if (contentPi != null) {
            b.setContentIntent(contentPi);
        }

        int snoozeMin = intent.getIntExtra("snooze_min", 0);
        int addedButtons = 0;

        for (int i = 1; i <= 3; i++) {
            String label = intent.getStringExtra("btn" + i + "_label");
            String action = intent.getStringExtra("btn" + i + "_action");
            if (label != null && !label.isEmpty() && action != null && !action.isEmpty()) {
                PendingIntent pi = buildActionIntent(context, intent, action, (id + "_btn" + i).hashCode());
                if (pi != null) {
                    b.addAction(new Notification.Action.Builder((Icon) null, label, pi).build());
                    addedButtons++;
                }
            }
        }

        if (snoozeMin > 0 && addedButtons < 3) {
            PendingIntent snoozePi = buildActionIntent(
                    context,
                    intent,
                    "snooze:" + snoozeMin,
                    (id + "_snooze").hashCode()
            );
            if (snoozePi != null) {
                b.addAction(new Notification.Action.Builder((Icon) null, snoozeMin + " dk Ertele", snoozePi).build());
            }
        }

        nm.notify(id, NOTIF_NUM, b.build());

        if (intent.getBooleanExtra("save_history", true)) {
            org.json.JSONArray histBtns = new org.json.JSONArray();
            try {
                for (int i = 1; i <= 3; i++) {
                    String bLbl = intent.getStringExtra("btn" + i + "_label");
                    String bAct = intent.getStringExtra("btn" + i + "_action");
                    if (bLbl != null && !bLbl.isEmpty() && bAct != null && !bAct.isEmpty()) {
                        org.json.JSONObject bo = new org.json.JSONObject();
                        bo.put("label", bLbl);
                        bo.put("action", bAct);
                        histBtns.put(bo);
                    }
                }
            } catch (Throwable ignored) {
            }
            HistoryStore.add(context, title, body, channelKey, styleKey, tapAction, histBtns);
        }
    }

    @TargetApi(28)
    private static void applyMessagingStyle(
            Notification.Builder b,
            String title,
            String subtext,
            String body,
            Bitmap large
    ) {
        Person user = new Person.Builder().setName("Kullanıcı").build();
        Person.Builder senderBuilder = new Person.Builder().setName(title);
        if (large != null) {
            senderBuilder.setIcon(Icon.createWithBitmap(large));
        }
        Person sender = senderBuilder.build();

        Notification.MessagingStyle style = new Notification.MessagingStyle(user);
        if (subtext != null && !subtext.isEmpty()) {
            style.setConversationTitle(title + " · " + subtext);
            style.setGroupConversation(true);
        } else {
            style.setGroupConversation(false);
        }

        long now = System.currentTimeMillis();
        String[] lines = body.split("\n");
        int count = 0;
        for (String line : lines) {
            String clean = line.trim();
            if (!clean.isEmpty()) {
                style.addMessage(clean, now + count, sender);
                count++;
            }
        }
        if (count == 0) {
            style.addMessage(body, now, sender);
        }
        b.setStyle(style);
    }

    private static PendingIntent buildActionIntent(Context context, Intent src, String action, int reqCode) {
        int flags = PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE;

        if ("open_app".equals(action)) {
            Intent open = new Intent(context, MainActivity.class);
            open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            return PendingIntent.getActivity(context, reqCode, open, flags);
        }

        if (action.startsWith("tel:")) {
            Intent dial = new Intent(Intent.ACTION_DIAL, Uri.parse(action));
            dial.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            return PendingIntent.getActivity(context, reqCode, dial, flags);
        }

        if (action.startsWith("http://") || action.startsWith("https://") || action.startsWith("geo:")) {
            Intent view = new Intent(Intent.ACTION_VIEW, Uri.parse(action));
            view.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            return PendingIntent.getActivity(context, reqCode, view, flags);
        }

        if (action.startsWith("copy:")) {
            Intent copy = new Intent(context, NotifyReceiver.class);
            copy.setAction(ACTION_COPY);
            copy.putExtra("copy_text", action.substring("copy:".length()));
            return PendingIntent.getBroadcast(context, reqCode, copy, flags);
        }

        if (action.startsWith("snooze:")) {
            int mins = 15;
            try {
                mins = Integer.parseInt(action.substring("snooze:".length()).trim());
            } catch (NumberFormatException ignored) {
            }
            Intent snooze = new Intent(context, NotifyReceiver.class);
            snooze.setAction(ACTION_SNOOZE);
            copyExtras(src, snooze);
            snooze.putExtra("snooze_delay_min", mins);
            return PendingIntent.getBroadcast(context, reqCode, snooze, flags);
        }

        if ("cancel".equals(action)) {
            Intent cancel = new Intent(context, NotifyReceiver.class);
            cancel.setAction(ACTION_CANCEL);
            cancel.putExtra("id", nonEmpty(src.getStringExtra("id"), "kaptan_default"));
            return PendingIntent.getBroadcast(context, reqCode, cancel, flags);
        }

        if (action.startsWith("termux:")) {
            String cmd = action.substring("termux:".length());
            Intent actIntent = new Intent(context, TermuxBridgeActivity.class);
            actIntent.setAction(TermuxBridgeActivity.ACTION_RUN_TERMUX);
            actIntent.putExtra(TermuxBridgeActivity.EXTRA_TERMUX_CMD, cmd);
            actIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NO_ANIMATION);
            return PendingIntent.getActivity(context, reqCode, actIntent, flags);
        }

        return null;
    }

    private static void scheduleSnooze(Context context, Intent src, int mins) {
        AlarmManager am = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        String id = nonEmpty(src.getStringExtra("id"), "kaptan_default");
        Intent replay = new Intent(context, NotifyReceiver.class);
        replay.setAction(ACTION_NOTIFY);
        copyExtras(src, replay);
        replay.putExtra("save_history", false);
        PendingIntent pi = PendingIntent.getBroadcast(
                context,
                (id + "_replay").hashCode(),
                replay,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );
        long triggerAt = System.currentTimeMillis() + (mins * 60_000L);
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi);
    }

    private static void copyExtras(Intent from, Intent to) {
        for (String key : EXTRA_STRINGS) {
            String val = from.getStringExtra(key);
            if (val != null) {
                to.putExtra(key, val);
            }
        }
        for (String key : EXTRA_INTS) {
            if (from.hasExtra(key)) {
                to.putExtra(key, from.getIntExtra(key, 0));
            }
        }
    }

    public static void ensureAllChannels(NotificationManager nm) {
        ensureChannel(nm, "koc");
        ensureChannel(nm, "eczane");
        ensureChannel(nm, "vakit");
        ensureChannel(nm, "bilgi");
        ensureChannel(nm, "kart");
    }

    private static String ensureChannel(NotificationManager nm, String key) {
        String id;
        String name;
        int importance;
        switch (key) {
            case "eczane":
                id = "kaptan_eczane";
                name = "Nöbetçi Eczane";
                importance = NotificationManager.IMPORTANCE_HIGH;
                break;
            case "vakit":
                id = "kaptan_vakit";
                name = "Namaz Vakitleri";
                importance = NotificationManager.IMPORTANCE_DEFAULT;
                break;
            case "bilgi":
            case "low":
                id = "kaptan_bilgi";
                name = "Hava / Özet / Bilgi";
                importance = NotificationManager.IMPORTANCE_LOW;
                break;
            case "kart":
                id = "kaptan_kart";
                name = "Kaptan Köşkü";
                importance = NotificationManager.IMPORTANCE_LOW;
                break;
            case "default":
                id = "kaptan_default";
                name = "Kaptan Genel";
                importance = NotificationManager.IMPORTANCE_DEFAULT;
                break;
            default:
                id = "kaptan_koc";
                name = "Kaptan Koç";
                importance = NotificationManager.IMPORTANCE_HIGH;
                break;
        }
        NotificationChannel ch = new NotificationChannel(id, name, importance);
        ch.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
        ch.enableVibration(importance >= NotificationManager.IMPORTANCE_HIGH);
        nm.createNotificationChannel(ch);
        return id;
    }

    private static Bitmap getLargeIconBitmap(Context context) {
        Drawable d = context.getDrawable(R.drawable.ic_kaptan_large);
        if (d == null) return null;
        int size = 192;
        Bitmap bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bmp);
        d.setBounds(0, 0, size, size);
        d.draw(canvas);
        return bmp;
    }

    private static String nonEmpty(String v, String fallback) {
        return (v != null && !v.isEmpty()) ? v : fallback;
    }
}
