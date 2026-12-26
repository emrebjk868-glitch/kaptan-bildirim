package com.emre.kaptanbildirim;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.os.Bundle;
import android.speech.RecognizerIntent;
import android.text.InputType;
import android.util.Base64;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;

public class KaptanDialogActivity extends Activity {

    private static final int REQ_SPEECH = 7701;

    private String mode = "text";
    private int port = 0;
    private String token = "";
    private boolean sent = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Intent in = getIntent();
        if (in == null) {
            finish();
            return;
        }
        mode = safe(in.getStringExtra("mode"), "text");
        port = in.getIntExtra("port", 0);
        token = safe(in.getStringExtra("token"), "");
        String title = decodeB64(in.getStringExtra("title_b64"), "");
        String hint = decodeB64(in.getStringExtra("hint_b64"), "");
        String itemsJson = decodeB64(in.getStringExtra("items_b64"), "[]");

        if ("speech".equals(mode)) {
            startSpeech(title.isEmpty() ? "Kaptan'a konuş..." : title);
        } else if ("sheet".equals(mode)) {
            showSheetDialog(title.isEmpty() ? "Liste" : title, itemsJson);
        } else {
            boolean multiline = in.getBooleanExtra("multiline", false);
            boolean numeric = in.getBooleanExtra("numeric", false);
            boolean password = in.getBooleanExtra("password", false);
            showTextDialog(title.isEmpty() ? "Kaptan" : title, hint, multiline, numeric, password);
        }
    }

    private void showTextDialog(String title, String hint, boolean multiline, boolean numeric, boolean password) {
        EditText et = new EditText(this);
        et.setHint(hint);
        et.setTextColor(0xFFFFFFFF);
        et.setHintTextColor(0xFF94A3B8);
        if (numeric) {
            et.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL | InputType.TYPE_NUMBER_FLAG_SIGNED);
            et.setSingleLine(true);
        } else if (password) {
            et.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
            et.setSingleLine(true);
        } else if (multiline) {
            et.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
            et.setSingleLine(false);
            et.setMinLines(2);
        } else {
            et.setInputType(InputType.TYPE_CLASS_TEXT);
            et.setSingleLine(true);
        }

        FrameLayout wrap = new FrameLayout(this);
        int padH = dp(20);
        int padV = dp(8);
        wrap.setPadding(padH, padV, padH, 0);
        wrap.addView(et);

        AlertDialog dlg = new AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle(title)
                .setView(wrap)
                .setPositiveButton("Tamam", (d, w) -> {
                    String val = et.getText() == null ? "" : et.getText().toString();
                    sendJson(-1, val, null);
                })
                .setNegativeButton("İptal", (d, w) -> sendJson(-2, "", null))
                .setOnCancelListener(d -> sendJson(-2, "", null))
                .create();
        dlg.setOnDismissListener(d -> {
            if (!sent) sendJson(-2, "", null);
        });
        if (dlg.getWindow() != null) {
            dlg.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE);
        }
        dlg.show();
        et.requestFocus();
    }

    private void showSheetDialog(String title, String itemsJson) {
        String[] items;
        try {
            JSONArray arr = new JSONArray(itemsJson);
            items = new String[arr.length()];
            for (int i = 0; i < arr.length(); i++) {
                items[i] = arr.optString(i, "");
            }
        } catch (Exception e) {
            items = new String[0];
        }
        if (items.length == 0) {
            sendJson(-2, "", null);
            return;
        }
        final String[] fItems = items;
        AlertDialog dlg = new AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle(title)
                .setItems(fItems, (d, which) -> sendJson(0, fItems[which], which))
                .setNegativeButton("Kapat", (d, w) -> sendJson(-2, "", null))
                .setOnCancelListener(d -> sendJson(-2, "", null))
                .create();
        dlg.setOnDismissListener(d -> {
            if (!sent) sendJson(-2, "", null);
        });
        dlg.show();
    }

    private void startSpeech(String prompt) {
        Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "tr-TR");
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "tr-TR");
        i.putExtra(RecognizerIntent.EXTRA_PROMPT, prompt);
        try {
            startActivityForResult(i, REQ_SPEECH);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, "Ses tanıma servisi bulunamadı", Toast.LENGTH_SHORT).show();
            sendAndFinish("");
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_SPEECH) {
            String out = "";
            if (resultCode == RESULT_OK && data != null) {
                ArrayList<String> list = data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
                if (list != null && !list.isEmpty() && list.get(0) != null) {
                    out = list.get(0).trim();
                }
            }
            sendAndFinish(out);
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (!sent && !isChangingConfigurations()) {
            sendAndFinish("speech".equals(mode) ? "" : "{\"code\":-2,\"text\":\"\"}");
        }
    }

    private void sendJson(int code, String text, Integer index) {
        try {
            JSONObject obj = new JSONObject();
            obj.put("code", code);
            obj.put("text", text == null ? "" : text);
            if (index != null) {
                obj.put("index", index);
            }
            sendAndFinish(obj.toString());
        } catch (Exception e) {
            sendAndFinish("{\"code\":-2,\"text\":\"\"}");
        }
    }

    private void sendAndFinish(final String payload) {
        if (sent) return;
        sent = true;
        if (port <= 0 || token.isEmpty()) {
            finish();
            return;
        }
        final int fPort = port;
        final String fToken = token;
        new Thread(() -> {
            Socket sock = null;
            try {
                sock = new Socket();
                sock.connect(new InetSocketAddress("127.0.0.1", fPort), 3000);
                OutputStream os = sock.getOutputStream();
                os.write((fToken + "\n" + payload).getBytes(StandardCharsets.UTF_8));
                os.flush();
            } catch (Exception ignored) {
            } finally {
                if (sock != null) {
                    try { sock.close(); } catch (Exception ignored) {}
                }
                runOnUiThread(this::finish);
            }
        }).start();
    }

    private static String decodeB64(String b64, String fallback) {
        if (b64 == null || b64.isEmpty()) return fallback;
        try {
            return new String(Base64.decode(b64, Base64.NO_WRAP), StandardCharsets.UTF_8);
        } catch (Exception e) {
            return fallback;
        }
    }

    private static String safe(String v, String fallback) {
        return (v == null || v.isEmpty()) ? fallback : v;
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
