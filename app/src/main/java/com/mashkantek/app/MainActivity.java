package com.mashkantek.app;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.util.Base64;
import android.webkit.JavascriptInterface;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;
import androidx.core.content.FileProvider;
import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;

public class MainActivity extends Activity {
    private WebView web;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        web = new WebView(this);
        setContentView(web);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setAllowFileAccess(true);
        s.setTextZoom(100);
        web.addJavascriptInterface(new Bridge(), "Android");
        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest req) {
                Uri u = req.getUrl();
                if ("file".equals(u.getScheme())) return false;
                openExternal(u);
                return true;
            }
        });
        if (state != null) web.restoreState(state);
        else web.loadUrl("file:///android_asset/index.html");
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        web.saveState(out);
    }

    private void openExternal(Uri u) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, u));
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, "לא נמצאה אפליקציה מתאימה", Toast.LENGTH_SHORT).show();
        }
    }

    private String waPackage() {
        PackageManager pm = getPackageManager();
        for (String p : new String[]{"com.whatsapp", "com.whatsapp.w4b"}) {
            try { pm.getPackageInfo(p, 0); return p; } catch (PackageManager.NameNotFoundException ignored) {}
        }
        return null;
    }

    private void sendFile(byte[] data, String fileName, String mime, String text, String phone) { sendFile(data, fileName, mime, text, phone, false); }

    private void sendFile(byte[] data, String fileName, String mime, String text, String phone, boolean chooser) {
        try {
            File dir = new File(getCacheDir(), "share");
            dir.mkdirs();
            File f = new File(dir, fileName.replaceAll("[\\\\/:*?\"<>|]", "_"));
            try (FileOutputStream o = new FileOutputStream(f)) { o.write(data); }
            Uri uri = FileProvider.getUriForFile(this, "com.mashkantek.app.files", f);
            Intent i = new Intent(Intent.ACTION_SEND);
            i.setType(mime);
            i.putExtra(Intent.EXTRA_STREAM, uri);
            i.putExtra(Intent.EXTRA_TEXT, text);
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            String wa = chooser ? null : waPackage();
            if (text == null || text.isEmpty()) i.removeExtra(Intent.EXTRA_TEXT);
            if (wa != null) {
                i.setPackage(wa);
                if (phone != null && phone.length() >= 11) i.putExtra("jid", phone + "@s.whatsapp.net");
                try { startActivity(i); return; } catch (ActivityNotFoundException ignored) { i.setPackage(null); i.removeExtra("jid"); }
            }
            startActivity(Intent.createChooser(i, chooser ? "שמירה / שיתוף הקובץ" : "שליחת הקובץ"));
        } catch (Exception e) {
            Toast.makeText(this, "שגיאה בשליחת הדוח", Toast.LENGTH_SHORT).show();
        }
    }

    class Bridge {
        @JavascriptInterface
        public void shareImage(String b64, String fileName, String text, String phone) {
            runOnUiThread(() -> sendFile(Base64.decode(b64, Base64.DEFAULT), fileName, "image/png", text, phone));
        }

        @JavascriptInterface
        public void shareFile(String content, String fileName, String mime, String text, String phone) {
            runOnUiThread(() -> sendFile(content.getBytes(StandardCharsets.UTF_8), fileName, mime, text, phone));
        }

        @JavascriptInterface
        public void saveFile(String content, String fileName, String mime) {
            runOnUiThread(() -> sendFile(content.getBytes(StandardCharsets.UTF_8), fileName, mime, "", null, true));
        }

        @JavascriptInterface
        public void copy(String text) {
            runOnUiThread(() -> {
                ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                cm.setPrimaryClip(ClipData.newPlainText("משכנתק", text));
            });
        }
    }
}
