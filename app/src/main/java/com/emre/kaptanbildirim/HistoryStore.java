package com.emre.kaptanbildirim;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;

public final class HistoryStore {

    private static final String FILE_NAME = "history.json";
    private static final int MAX_ITEMS = 50;

    private HistoryStore() {
    }

    public static synchronized void add(Context context, String title, String body, String channel, String style) {
        add(context, title, body, channel, style, "", null);
    }

    public static synchronized void add(
            Context context,
            String title,
            String body,
            String channel,
            String style,
            String tapAction,
            JSONArray buttons
    ) {
        try {
            JSONArray oldArr = load(context);
            JSONArray next = new JSONArray();

            JSONObject item = new JSONObject();
            item.put("ts", System.currentTimeMillis());
            item.put("title", title == null ? "" : title);
            item.put("body", body == null ? "" : body);
            item.put("channel", channel == null ? "koc" : channel);
            item.put("style", style == null ? "bigtext" : style);
            if (tapAction != null && !tapAction.isEmpty()) {
                item.put("tap_action", tapAction);
            }
            if (buttons != null && buttons.length() > 0) {
                item.put("buttons", buttons);
            }
            next.put(item);

            int keep = Math.min(oldArr.length(), MAX_ITEMS - 1);
            for (int i = 0; i < keep; i++) {
                next.put(oldArr.getJSONObject(i));
            }

            File f = new File(context.getFilesDir(), FILE_NAME);
            try (FileOutputStream out = new FileOutputStream(f)) {
                out.write(next.toString().getBytes(StandardCharsets.UTF_8));
            }
        } catch (Exception ignored) {
        }
    }

    public static synchronized JSONArray load(Context context) {
        File f = new File(context.getFilesDir(), FILE_NAME);
        if (!f.exists()) {
            return new JSONArray();
        }
        try (FileInputStream in = new FileInputStream(f);
             ByteArrayOutputStream bos = new ByteArrayOutputStream()) {
            byte[] buf = new byte[2048];
            int n;
            while ((n = in.read(buf)) != -1) {
                bos.write(buf, 0, n);
            }
            return new JSONArray(bos.toString("UTF-8"));
        } catch (Exception e) {
            return new JSONArray();
        }
    }

    public static synchronized void clear(Context context) {
        try {
            File f = new File(context.getFilesDir(), FILE_NAME);
            if (f.exists()) {
                //noinspection ResultOfMethodCallIgnored
                f.delete();
            }
        } catch (Exception ignored) {
        }
    }
}
