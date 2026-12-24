package com.cleanyourtv.launcher;

import android.app.Activity;
import android.app.ActivityManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.StatFs;
import android.provider.Settings;
import android.util.Base64;
import android.util.DisplayMetrics;
import android.view.KeyEvent;
import android.view.View;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class MainActivity extends Activity {

    private WebView webView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        enableFullscreen();

        webView = new WebView(this);
        webView.setBackgroundColor(Color.parseColor("#06080D"));
        webView.setLayerType(View.LAYER_TYPE_HARDWARE, null);
        webView.setScrollBarStyle(View.SCROLLBARS_INSIDE_OVERLAY);
        webView.setOverScrollMode(View.OVER_SCROLL_NEVER);

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setUseWideViewPort(true);
        settings.setLoadWithOverviewMode(true);
        settings.setTextZoom(100);
        settings.setSupportZoom(false);
        settings.setBuiltInZoomControls(false);
        settings.setAllowFileAccess(true);
        settings.setAllowFileAccessFromFileURLs(true);
        settings.setAllowUniversalAccessFromFileURLs(true);
        settings.setMediaPlaybackRequiresUserGesture(false);

        webView.setWebViewClient(new WebViewClient());
        webView.setWebChromeClient(new WebChromeClient());
        webView.addJavascriptInterface(new TvBridge(), "AndroidTV");

        setContentView(webView);
        webView.loadUrl("file:///android_asset/index.html");
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) {
            enableFullscreen();
        }
    }

    private void enableFullscreen() {
        View decorView = getWindow().getDecorView();
        decorView.setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                        | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                        | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_FULLSCREEN
        );
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        int code = event.getKeyCode();

        if (event.getAction() == KeyEvent.ACTION_DOWN) {
            String jsKey = mapRemoteKey(code);
            if (jsKey != null) {
                webView.evaluateJavascript(
                        "if (window.__onTvKey) { window.__onTvKey('" + jsKey + "'); }",
                        null
                );
                return true;
            }
        } else if (event.getAction() == KeyEvent.ACTION_UP && code == KeyEvent.KEYCODE_BACK) {
            return true;
        }

        return super.dispatchKeyEvent(event);
    }

    private String mapRemoteKey(int keyCode) {
        switch (keyCode) {
            case KeyEvent.KEYCODE_DPAD_UP:
                return "ArrowUp";
            case KeyEvent.KEYCODE_DPAD_DOWN:
                return "ArrowDown";
            case KeyEvent.KEYCODE_DPAD_LEFT:
                return "ArrowLeft";
            case KeyEvent.KEYCODE_DPAD_RIGHT:
                return "ArrowRight";
            case KeyEvent.KEYCODE_DPAD_CENTER:
            case KeyEvent.KEYCODE_ENTER:
            case KeyEvent.KEYCODE_NUMPAD_ENTER:
                return "Enter";
            case KeyEvent.KEYCODE_BACK:
                return "Escape";
            case KeyEvent.KEYCODE_BUTTON_L1:
            case KeyEvent.KEYCODE_MEDIA_REWIND:
            case KeyEvent.KEYCODE_CHANNEL_DOWN:
                return "q";
            case KeyEvent.KEYCODE_BUTTON_R1:
            case KeyEvent.KEYCODE_MEDIA_FAST_FORWARD:
            case KeyEvent.KEYCODE_CHANNEL_UP:
                return "e";
            default:
                return null;
        }
    }

    /* ================= PUENTE OPTIMIZADO PARA SANSUI TV ================= */
    public class TvBridge {

        @JavascriptInterface
        public boolean isAndroidTV() {
            return true;
        }

        @JavascriptInterface
        public String getDeviceName() {
            try {
                String name = Settings.Global.getString(getContentResolver(), "device_name");
                if (name != null && !name.trim().isEmpty()) {
                    return name.trim();
                }
            } catch (Exception ignored) {}
            return Build.MANUFACTURER + " " + Build.MODEL;
        }

        @JavascriptInterface
        public String getInstalledApps() {
            JSONArray result = new JSONArray();
            try {
                PackageManager pm = getPackageManager();
                Set<String> added = new HashSet<>();
                List<AppEntry> entries = new ArrayList<>();
                String myPkg = getPackageName();

                // 1. Apps oficiales de Google TV (filtrando basura interna del sistema)
                Intent tvIntent = new Intent(Intent.ACTION_MAIN, null);
                tvIntent.addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER);
                collectApps(pm, pm.queryIntentActivities(tvIntent, 0), added, myPkg, true, false, entries);

                // 2. Apps instaladas manualmente por ti (sin meter apps internas de fabrica)
                Intent mainIntent = new Intent(Intent.ACTION_MAIN, null);
                mainIntent.addCategory(Intent.CATEGORY_LAUNCHER);
                collectApps(pm, pm.queryIntentActivities(mainIntent, 0), added, myPkg, false, true, entries);

                Collections.sort(entries, new Comparator<AppEntry>() {
                    @Override
                    public int compare(AppEntry a, AppEntry b) {
                        return a.name.compareToIgnoreCase(b.name);
                    }
                });

                for (AppEntry e : entries) {
                    JSONObject obj = new JSONObject();
                    obj.put("packageName", e.packageName);
                    obj.put("name", e.name);
                    obj.put("icon", e.iconBase64);
                    obj.put("isTvApp", e.isTvApp);
                    result.put(obj);
                }
            } catch (Exception ignored) {}
            return result.toString();
        }

        private boolean isHiddenSystemPackage(String pkg) {
            if (pkg == null) return true;
            String p = pkg.toLowerCase();
            if (p.equals("com.android.tv.settings")
                    || p.equals("com.google.android.tvlauncher")
                    || p.equals("com.google.android.apps.tv.launcherx")
                    || p.equals("com.google.android.leanbacklauncher")
                    || p.equals("com.google.android.tvrecommendations")
                    || p.equals("com.google.android.katniss")
                    || p.equals("com.google.android.backdrop")
                    || p.equals("com.google.android.tv.remote.service")
                    || p.equals("com.android.documentsui")
                    || p.equals("com.google.android.documentsui")
                    || p.equals("com.android.providers.downloads.ui")
                    || p.equals("com.google.android.partnersetup")
                    || p.equals("com.google.android.tungsten.setupwraith")
                    || p.equals("com.google.android.gms")) {
                return true;
            }
            return p.contains("factory")
                    || p.contains("setupwizard")
                    || p.contains("bugreport")
                    || p.contains("systemui")
                    || p.contains("overlay")
                    || p.contains("inputmethod")
                    || p.contains("keychain")
                    || p.contains("telemetry");
        }

        private void collectApps(
                PackageManager pm,
                List<ResolveInfo> list,
                Set<String> added,
                String myPkg,
                boolean isTvApp,
                boolean onlyUserApps,
                List<AppEntry> out
        ) {
            if (list == null) return;
            for (ResolveInfo ri : list) {
                try {
                    String pkg = ri.activityInfo.packageName;
                    if (pkg == null || pkg.equals(myPkg) || added.contains(pkg)) continue;
                    if (isHiddenSystemPackage(pkg)) continue;

                    if (onlyUserApps) {
                        int flags = ri.activityInfo.applicationInfo.flags;
                        if ((flags & ApplicationInfo.FLAG_SYSTEM) != 0) continue;
                    }

                    added.add(pkg);
                    CharSequence labelSeq = ri.loadLabel(pm);
                    String label = labelSeq != null ? labelSeq.toString().trim() : pkg;
                    Drawable icon = loadHighResIcon(pm, ri);
                    String iconData = drawableToBase64(icon, 192);

                    out.add(new AppEntry(pkg, label, iconData, isTvApp));
                } catch (Exception ignored) {}
            }
        }

        private Drawable loadHighResIcon(PackageManager pm, ResolveInfo ri) {
            try {
                int iconRes = ri.getIconResource();
                if (iconRes != 0) {
                    Resources res = pm.getResourcesForApplication(ri.activityInfo.applicationInfo);
                    Drawable d = res.getDrawableForDensity(iconRes, DisplayMetrics.DENSITY_XXXHIGH, null);
                    if (d != null) return d;
                }
            } catch (Exception ignored) {}
            return ri.loadIcon(pm);
        }

        private String drawableToBase64(Drawable drawable, int size) {
            if (drawable == null) return "";
            try {
                Bitmap bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
                Canvas canvas = new Canvas(bmp);
                drawable.setBounds(0, 0, size, size);
                drawable.draw(canvas);

                ByteArrayOutputStream baos = new ByteArrayOutputStream();
                bmp.compress(Bitmap.CompressFormat.PNG, 100, baos);
                bmp.recycle();

                return "data:image/png;base64," + Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP);
            } catch (Exception e) {
                return "";
            }
        }

        @JavascriptInterface
        public boolean launchApp(final String packageName) {
            try {
                PackageManager pm = getPackageManager();
                Intent intent = pm.getLeanbackLaunchIntentForPackage(packageName);
                if (intent == null) {
                    intent = pm.getLaunchIntentForPackage(packageName);
                }
                if (intent == null) return false;

                final Intent finalIntent = intent;
                finalIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        try {
                            startActivity(finalIntent);
                        } catch (Exception ignored) {}
                    }
                });
                return true;
            } catch (Exception e) {
                return false;
            }
        }

        @JavascriptInterface
        public void openSystemSettings(final String section) {
            runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    String action = Settings.ACTION_SETTINGS;
                    if ("sound".equals(section)) {
                        action = Settings.ACTION_SOUND_SETTINGS;
                    } else if ("display".equals(section)) {
                        action = Settings.ACTION_DISPLAY_SETTINGS;
                    } else if ("wifi".equals(section)) {
                        action = Settings.ACTION_WIFI_SETTINGS;
                    } else if ("bluetooth".equals(section)) {
                        action = Settings.ACTION_BLUETOOTH_SETTINGS;
                    } else if ("accounts".equals(section)) {
                        action = Settings.ACTION_SYNC_SETTINGS;
                    } else if ("storage".equals(section)) {
                        action = Settings.ACTION_INTERNAL_STORAGE_SETTINGS;
                    } else if ("apps".equals(section)) {
                        action = Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS;
                    }

                    try {
                        Intent intent = new Intent(action);
                        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                        startActivity(intent);
                    } catch (Exception e) {
                        try {
                            Intent fallback = new Intent(Settings.ACTION_SETTINGS);
                            fallback.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                            startActivity(fallback);
                        } catch (Exception ignored) {}
                    }
                }
            });
        }

        @JavascriptInterface
        public void openAppInfo(final String packageName) {
            runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    try {
                        Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
                        intent.setData(Uri.parse("package:" + packageName));
                        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                        startActivity(intent);
                    } catch (Exception ignored) {}
                }
            });
        }

        @JavascriptInterface
        public String getSystemStats() {
            JSONObject obj = new JSONObject();
            try {
                ActivityManager am = (ActivityManager) getSystemService(Context.ACTIVITY_SERVICE);
                ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
                if (am != null) {
                    am.getMemoryInfo(mi);
                    long totalRamMB = mi.totalMem / (1024L * 1024L);
                    long availRamMB = mi.availMem / (1024L * 1024L);
                    obj.put("totalRamMB", totalRamMB);
                    obj.put("availRamMB", availRamMB);
                    obj.put("usedRamMB", Math.max(0, totalRamMB - availRamMB));
                }

                StatFs stat = new StatFs(Environment.getDataDirectory().getPath());
                long totalStorageMB = stat.getTotalBytes() / (1024L * 1024L);
                long freeStorageMB = stat.getAvailableBytes() / (1024L * 1024L);
                obj.put("totalStorageMB", totalStorageMB);
                obj.put("freeStorageMB", freeStorageMB);
                obj.put("usedStorageMB", Math.max(0, totalStorageMB - freeStorageMB));
            } catch (Exception ignored) {}
            return obj.toString();
        }

        @JavascriptInterface
        public String cleanTV() {
            JSONObject obj = new JSONObject();
            try {
                ActivityManager am = (ActivityManager) getSystemService(Context.ACTIVITY_SERVICE);
                PackageManager pm = getPackageManager();
                ActivityManager.MemoryInfo before = new ActivityManager.MemoryInfo();
                int killed = 0;

                if (am != null) {
                    am.getMemoryInfo(before);
                    List<ApplicationInfo> packages = pm.getInstalledApplications(0);
                    String myPkg = getPackageName();
                    for (ApplicationInfo appInfo : packages) {
                        if (appInfo.packageName.equals(myPkg)) continue;
                        if ((appInfo.flags & ApplicationInfo.FLAG_SYSTEM) != 0) continue;
                        try {
                            am.killBackgroundProcesses(appInfo.packageName);
                            killed++;
                        } catch (Exception ignored) {}
                    }
                    System.gc();

                    ActivityManager.MemoryInfo after = new ActivityManager.MemoryInfo();
                    am.getMemoryInfo(after);
                    long freedMB = Math.max(0, (after.availMem - before.availMem) / (1024L * 1024L));
                    obj.put("freedRamMB", freedMB);
                    obj.put("killedCount", killed);
                    obj.put("availRamMB", after.availMem / (1024L * 1024L));
                    obj.put("totalRamMB", after.totalMem / (1024L * 1024L));
                }
            } catch (Exception ignored) {}
            return obj.toString();
        }
    }

    private static class AppEntry {
        final String packageName;
        final String name;
        final String iconBase64;
        final boolean isTvApp;

        AppEntry(String packageName, String name, String iconBase64, boolean isTvApp) {
            this.packageName = packageName;
            this.name = name;
            this.iconBase64 = iconBase64;
            this.isTvApp = isTvApp;
        }
    }
}
