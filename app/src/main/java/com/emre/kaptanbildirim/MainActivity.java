package com.emre.kaptanbildirim;

import android.Manifest;
import android.app.Activity;
import android.app.NotificationManager;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Insets;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.WindowInsets;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends Activity {

    private static final int REQ_NOTIF = 1001;

    private TextView statusBadge;
    private Button btnPerm;
    private LinearLayout historyList;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null) {
            NotifyReceiver.ensureAllChannels(nm);
        }

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(Color.parseColor("#0A1526"));
        scroll.setClipToPadding(false);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(18), dp(24), dp(18), dp(32));

        if (Build.VERSION.SDK_INT >= 30) {
            scroll.setOnApplyWindowInsetsListener((v, insets) -> {
                Insets bars = insets.getInsets(WindowInsets.Type.systemBars());
                v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
                return insets;
            });
        } else {
            scroll.setFitsSystemWindows(true);
        }

        LinearLayout hero = makeCard("#11223B");
        hero.setGravity(Gravity.CENTER_HORIZONTAL);
        hero.setPadding(dp(20), dp(22), dp(20), dp(20));

        ImageView icon = new ImageView(this);
        icon.setImageResource(R.drawable.ic_kaptan_large);
        LinearLayout.LayoutParams iconLp = new LinearLayout.LayoutParams(dp(76), dp(76));
        iconLp.bottomMargin = dp(10);
        hero.addView(icon, iconLp);

        TextView heading = new TextView(this);
        heading.setText("Kaptan Bildirim");
        heading.setTextColor(Color.WHITE);
        heading.setTextSize(22f);
        heading.setTypeface(null, Typeface.BOLD);
        hero.addView(heading);

        TextView sub = new TextView(this);
        sub.setText("v2.0.0 · Yerel · Sıfır arka plan servisi");
        sub.setTextColor(Color.parseColor("#8FA9C7"));
        sub.setTextSize(12.5f);
        LinearLayout.LayoutParams subLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        subLp.topMargin = dp(3);
        subLp.bottomMargin = dp(12);
        hero.addView(sub, subLp);

        statusBadge = new TextView(this);
        statusBadge.setTextSize(13f);
        statusBadge.setTypeface(null, Typeface.BOLD);
        statusBadge.setPadding(dp(14), dp(6), dp(14), dp(6));
        hero.addView(statusBadge);

        root.addView(hero, cardParams(14));

        btnPerm = makeButton("Bildirim İzni Ver", "#2563EB");
        btnPerm.setOnClickListener(v -> {
            java.util.ArrayList<String> req = new java.util.ArrayList<>();
            if (Build.VERSION.SDK_INT >= 33 &&
                    checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                req.add(Manifest.permission.POST_NOTIFICATIONS);
            }
            if (checkSelfPermission(TermuxBridgeActivity.PERM_RUN_COMMAND) != PackageManager.PERMISSION_GRANTED) {
                req.add(TermuxBridgeActivity.PERM_RUN_COMMAND);
            }
            if (!req.isEmpty()) {
                requestPermissions(req.toArray(new String[0]), REQ_NOTIF);
            } else {
                refreshStatus();
            }
        });
        root.addView(btnPerm, gapParams(10));

        LinearLayout settingsRow = new LinearLayout(this);
        settingsRow.setOrientation(LinearLayout.HORIZONTAL);
        Button btnCh = makeButton("Kanal Ayarları", "#1B3556");
        btnCh.setOnClickListener(v -> {
            Intent i = new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName());
            startActivity(i);
        });
        Button btnApp = makeButton("Pil / Oto Başlat", "#1B3556");
        btnApp.setOnClickListener(v -> {
            Intent i = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.fromParts("package", getPackageName(), null));
            startActivity(i);
        });
        settingsRow.addView(btnCh, halfParams(true));
        settingsRow.addView(btnApp, halfParams(false));
        root.addView(settingsRow, gapParams(20));

        root.addView(sectionTitle("Canlı Stil Testleri"), gapParams(8));

        LinearLayout row1 = new LinearLayout(this);
        row1.setOrientation(LinearLayout.HORIZONTAL);
        Button tBig = makeButton("BigText (Öğün)", "#163A5F");
        tBig.setOnClickListener(v -> sendDemoBigText());
        Button tInbox = makeButton("Inbox (Eczane)", "#163A5F");
        tInbox.setOnClickListener(v -> sendDemoInbox());
        row1.addView(tBig, halfParams(true));
        row1.addView(tInbox, halfParams(false));
        root.addView(row1, gapParams(10));

        LinearLayout row2 = new LinearLayout(this);
        row2.setOrientation(LinearLayout.HORIZONTAL);
        Button tMsg = makeButton("WhatsApp Stil", "#163A5F");
        tMsg.setOnClickListener(v -> sendDemoMessaging());
        Button tProg = makeButton("Progress (Hedef)", "#163A5F");
        tProg.setOnClickListener(v -> sendDemoProgress());
        row2.addView(tMsg, halfParams(true));
        row2.addView(tProg, halfParams(false));
        root.addView(row2, gapParams(22));

        LinearLayout histHeader = new LinearLayout(this);
        histHeader.setOrientation(LinearLayout.HORIZONTAL);
        histHeader.setGravity(Gravity.CENTER_VERTICAL);
        TextView histTitle = sectionTitle("Son Bildirimler (Uzun bas → Kopyala)");
        LinearLayout.LayoutParams htLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        histHeader.addView(histTitle, htLp);

        TextView btnClear = new TextView(this);
        btnClear.setText("Temizle");
        btnClear.setTextColor(Color.parseColor("#60A5FA"));
        btnClear.setTextSize(13f);
        btnClear.setTypeface(null, Typeface.BOLD);
        btnClear.setPadding(dp(10), dp(6), dp(4), dp(6));
        btnClear.setOnClickListener(v -> {
            HistoryStore.clear(this);
            renderHistory();
            Toast.makeText(this, "Geçmiş temizlendi", Toast.LENGTH_SHORT).show();
        });
        histHeader.addView(btnClear);
        root.addView(histHeader, gapParams(8));

        historyList = new LinearLayout(this);
        historyList.setOrientation(LinearLayout.VERTICAL);
        root.addView(historyList);

        scroll.addView(root);
        setContentView(scroll);
        refreshStatus();
        renderHistory();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshStatus();
        renderHistory();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        refreshStatus();
    }

    private void refreshStatus() {
        boolean notifOk = Build.VERSION.SDK_INT < 33 ||
                checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED;
        boolean termuxOk = checkSelfPermission(TermuxBridgeActivity.PERM_RUN_COMMAND) == PackageManager.PERMISSION_GRANTED;
        GradientDrawable badgeBg = new GradientDrawable();
        badgeBg.setCornerRadius(dp(20));
        if (notifOk && termuxOk) {
            badgeBg.setColor(Color.parseColor("#134E3A"));
            statusBadge.setTextColor(Color.parseColor("#6EE7B7"));
            statusBadge.setText("● Hazır · Bildirim ve Termux açık");
            btnPerm.setText("Tüm İzinler Verildi");
        } else {
            badgeBg.setColor(Color.parseColor("#5C2819"));
            statusBadge.setTextColor(Color.parseColor("#FCA5A5"));
            statusBadge.setText("● Eksik: " + (notifOk ? "" : "Bildirim ") + (termuxOk ? "" : "Termux RUN_COMMAND"));
            btnPerm.setText("Eksik İzinleri Ver");
        }
        statusBadge.setBackground(badgeBg);
    }

    private void renderHistory() {
        historyList.removeAllViews();
        JSONArray arr = HistoryStore.load(this);
        if (arr.length() == 0) {
            LinearLayout empty = makeCard("#0F1E34");
            TextView tv = new TextView(this);
            tv.setText("Henüz bildirim kaydedilmedi. Yukarıdaki test butonlarıyla deneyebilirsin.");
            tv.setTextColor(Color.parseColor("#8FA9C7"));
            tv.setTextSize(13.5f);
            empty.addView(tv);
            historyList.addView(empty, cardParams(8));
            return;
        }

        SimpleDateFormat fmt = new SimpleDateFormat("dd.MM HH:mm", Locale.getDefault());
        for (int i = 0; i < arr.length(); i++) {
            JSONObject obj = arr.optJSONObject(i);
            if (obj == null) continue;
            long ts = obj.optLong("ts", 0);
            String title = obj.optString("title", "Kaptan");
            String body = obj.optString("body", "");
            String ch = obj.optString("channel", "koc");
            String st = obj.optString("style", "bigtext");

            String tapAction = obj.optString("tap_action", "");
            JSONArray btns = obj.optJSONArray("buttons");

            String primaryAction = "";
            if (!tapAction.isEmpty() && !"open_app".equals(tapAction)) {
                primaryAction = tapAction;
            } else if (btns != null && btns.length() == 1) {
                JSONObject onlyBtn = btns.optJSONObject(0);
                String onlyAct = onlyBtn != null ? onlyBtn.optString("action", "") : "";
                if (onlyAct.startsWith("http://") || onlyAct.startsWith("https://")) {
                    primaryAction = onlyAct;
                }
            }

            LinearLayout card = makeCard("#11223B");
            LinearLayout top = new LinearLayout(this);
            top.setOrientation(LinearLayout.HORIZONTAL);
            top.setGravity(Gravity.CENTER_VERTICAL);
            TextView meta = new TextView(this);
            meta.setText((ts > 0 ? fmt.format(new Date(ts)) : "") + "  ·  " + ch.toUpperCase(Locale.ROOT) + " / " + st);
            meta.setTextColor(Color.parseColor("#7AA2D4"));
            meta.setTextSize(11.5f);
            top.addView(meta, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

            final String copyPayload = title + (body.isEmpty() ? "" : "\n" + body);
            TextView copyChip = new TextView(this);
            copyChip.setText("Kopyala");
            copyChip.setTextColor(Color.parseColor("#93C5FD"));
            copyChip.setTextSize(11.5f);
            copyChip.setTypeface(null, Typeface.BOLD);
            copyChip.setPadding(dp(8), dp(2), dp(2), dp(2));
            copyChip.setOnClickListener(v -> copyToClipboard(copyPayload));
            top.addView(copyChip);
            card.addView(top);

            TextView tTitle = new TextView(this);
            tTitle.setText(title);
            tTitle.setTextColor(Color.WHITE);
            tTitle.setTextSize(15f);
            tTitle.setTypeface(null, Typeface.BOLD);
            LinearLayout.LayoutParams tLp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            tLp.topMargin = dp(4);
            card.addView(tTitle, tLp);

            if (!body.isEmpty()) {
                TextView tBody = new TextView(this);
                tBody.setText(body);
                tBody.setTextColor(Color.parseColor("#CBD5E1"));
                tBody.setTextSize(13f);
                tBody.setLineSpacing(dp(2), 1f);
                LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                bLp.topMargin = dp(4);
                card.addView(tBody, bLp);
            }

            boolean hasPrimaryBtn = false;
            LinearLayout actRow = new LinearLayout(this);
            actRow.setOrientation(LinearLayout.HORIZONTAL);
            if (btns != null) {
                for (int bi = 0; bi < btns.length(); bi++) {
                    JSONObject bo = btns.optJSONObject(bi);
                    if (bo == null) continue;
                    String bLbl = bo.optString("label", "");
                    String bAct = bo.optString("action", "");
                    if (bLbl.isEmpty() || bAct.isEmpty()) continue;
                    if (!primaryAction.isEmpty() && primaryAction.equals(bAct)) {
                        hasPrimaryBtn = true;
                    }
                    Button ab = makeButton(bLbl, "#1D4ED8");
                    ab.setTextSize(12.5f);
                    ab.setPadding(dp(10), dp(7), dp(10), dp(7));
                    final String actVal = bAct;
                    ab.setOnClickListener(v -> runHistoryAction(actVal));
                    LinearLayout.LayoutParams abLp = new LinearLayout.LayoutParams(
                            0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
                    if (actRow.getChildCount() > 0) abLp.leftMargin = dp(6);
                    actRow.addView(ab, abLp);
                }
            }
            if (!hasPrimaryBtn && (primaryAction.startsWith("http://") || primaryAction.startsWith("https://"))) {
                Button openBtn = makeButton("Linki Aç", "#1D4ED8");
                openBtn.setTextSize(12.5f);
                openBtn.setPadding(dp(10), dp(7), dp(10), dp(7));
                final String openUrl = primaryAction;
                openBtn.setOnClickListener(v -> runHistoryAction(openUrl));
                LinearLayout.LayoutParams obLp = new LinearLayout.LayoutParams(
                        0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
                if (actRow.getChildCount() > 0) obLp.leftMargin = dp(6);
                actRow.addView(openBtn, obLp);
            }
            if (actRow.getChildCount() > 0) {
                LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                rowLp.topMargin = dp(10);
                card.addView(actRow, rowLp);
            }

            if (!primaryAction.isEmpty()) {
                final String tapVal = primaryAction;
                card.setOnClickListener(v -> runHistoryAction(tapVal));
            }
            card.setOnLongClickListener(v -> {
                copyToClipboard(copyPayload);
                return true;
            });

            historyList.addView(card, cardParams(10));
        }
    }

    private void fireDemo(Intent i) {
        NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;
        NotifyReceiver.postFromIntent(this, nm, i);
        renderHistory();
        Toast.makeText(this, "Test bildirimi gönderildi", Toast.LENGTH_SHORT).show();
    }

    private void sendDemoBigText() {
        Intent i = new Intent(NotifyReceiver.ACTION_NOTIFY);
        i.putExtra("id", "demo_bigtext");
        i.putExtra("style", "bigtext");
        i.putExtra("channel", "koc");
        i.putExtra("title", "Örnek Öğün Hatırlatması");
        i.putExtra("subtext", "Koç");
        i.putExtra("preview", "Örnek satır 1 · Örnek satır 2...");
        i.putExtra("body", "Örnek satır 1: Ana protein\nÖrnek satır 2: Karbonhidrat\nÖrnek satır 3: Sebze\nKısa motivasyon notu.");
        i.putExtra("snooze_min", 15);
        fireDemo(i);
    }

    private void sendDemoInbox() {
        Intent i = new Intent(NotifyReceiver.ACTION_NOTIFY);
        i.putExtra("id", "demo_inbox");
        i.putExtra("style", "inbox");
        i.putExtra("channel", "eczane");
        i.putExtra("title", "Nöbetçi Eczaneler");
        i.putExtra("subtext", "3 kayıt");
        i.putExtra("preview", "Örnek 1, Örnek 2, Örnek 3");
        i.putExtra("body", "1. Örnek Eczane A (Merkez)\n2. Örnek Eczane B (Bulvar)\n3. Örnek Eczane C (Hastane)");
        i.putExtra("btn1_label", "1 Ara");
        i.putExtra("btn1_action", "tel:0000000001");
        i.putExtra("btn2_label", "2 Ara");
        i.putExtra("btn2_action", "tel:0000000002");
        i.putExtra("btn3_label", "3 Ara");
        i.putExtra("btn3_action", "tel:0000000003");
        fireDemo(i);
    }

    private void sendDemoMessaging() {
        Intent i = new Intent(NotifyReceiver.ACTION_NOTIFY);
        i.putExtra("id", "demo_msg");
        i.putExtra("style", "messaging");
        i.putExtra("channel", "koc");
        i.putExtra("title", "Kaptan Koç");
        i.putExtra("preview", "Yeni plan özeti hazır...");
        i.putExtra("body", "Bugünkü hedef kontrolü yaklaşıyor.\nOka basınca tüm satırlar mesaj gibi açılır.\nİstersen erteleme butonunu kullanabilirsin.");
        i.putExtra("snooze_min", 15);
        fireDemo(i);
    }

    private void sendDemoProgress() {
        Intent i = new Intent(NotifyReceiver.ACTION_NOTIFY);
        i.putExtra("id", "demo_progress");
        i.putExtra("style", "bigtext");
        i.putExtra("channel", "bilgi");
        i.putExtra("title", "Günlük Hedef Durumu");
        i.putExtra("subtext", "3/5 tamam");
        i.putExtra("preview", "İlerleme: %60");
        i.putExtra("body", "Tamamlanan: 3 görev\nKalan: 2 görev\nGenişletince tüm detaylar görünür.");
        i.putExtra("progress", 3);
        i.putExtra("progress_max", 5);
        fireDemo(i);
    }

    private TextView sectionTitle(String text) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextColor(Color.parseColor("#CBD5E1"));
        tv.setTextSize(14f);
        tv.setTypeface(null, Typeface.BOLD);
        return tv;
    }

    private LinearLayout makeCard(String bgHex) {
        LinearLayout ll = new LinearLayout(this);
        ll.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.parseColor(bgHex));
        bg.setCornerRadius(dp(16));
        bg.setStroke(dp(1), Color.parseColor("#1E3A5F"));
        ll.setBackground(bg);
        ll.setPadding(dp(14), dp(12), dp(14), dp(12));
        return ll;
    }

    private Button makeButton(String text, String colorHex) {
        Button b = new Button(this);
        b.setText(text);
        b.setAllCaps(false);
        b.setTextColor(Color.WHITE);
        b.setTextSize(13.5f);
        b.setTypeface(null, Typeface.BOLD);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.parseColor(colorHex));
        bg.setCornerRadius(dp(12));
        b.setBackground(bg);
        b.setPadding(dp(12), dp(10), dp(12), dp(10));
        return b;
    }

    private LinearLayout.LayoutParams halfParams(boolean isLeft) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        if (isLeft) {
            lp.rightMargin = dp(6);
        } else {
            lp.leftMargin = dp(6);
        }
        return lp;
    }

    private LinearLayout.LayoutParams cardParams(int bottomDp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(bottomDp);
        return lp;
    }

    private LinearLayout.LayoutParams gapParams(int bottomDp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(bottomDp);
        return lp;
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    private void copyToClipboard(String text) {
        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm != null) {
            cm.setPrimaryClip(ClipData.newPlainText("Kaptan", text));
            Toast.makeText(this, "Kopyalandı", Toast.LENGTH_SHORT).show();
        }
    }

    private void runHistoryAction(String action) {
        if (action == null || action.isEmpty()) return;
        if (action.contains("$REPLY")) {
            Toast.makeText(this, "Bildirim üzerinden yanıtla", Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            if (action.startsWith("http://") || action.startsWith("https://") || action.startsWith("geo:")) {
                Intent view = new Intent(Intent.ACTION_VIEW, Uri.parse(action));
                view.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(view);
            } else if (action.startsWith("tel:")) {
                Intent dial = new Intent(Intent.ACTION_DIAL, Uri.parse(action));
                dial.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(dial);
            } else if (action.startsWith("copy:")) {
                copyToClipboard(action.substring("copy:".length()));
            } else if (action.startsWith("termux:")) {
                Intent run = new Intent(this, TermuxBridgeActivity.class);
                run.setAction(TermuxBridgeActivity.ACTION_RUN_TERMUX);
                run.putExtra(TermuxBridgeActivity.EXTRA_TERMUX_CMD, action.substring("termux:".length()));
                run.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NO_ANIMATION);
                startActivity(run);
            } else {
                Toast.makeText(this, "Bu aksiyon bildirim üzerinden çalışır", Toast.LENGTH_SHORT).show();
            }
        } catch (Throwable t) {
            Toast.makeText(this, "Açılamadı: " + t.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }
}
