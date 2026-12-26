package com.cleanyourtv.launcher;

import android.app.ActivityManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioTrack;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.os.StatFs;
import android.provider.Settings;
import android.util.DisplayMetrics;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

public class LauncherState {

    private static final String PREFS_NAME = "clean_your_tv_native_v1";

    // Paleta de avatares elegante (cero morado)
    public static final int[] AVATAR_START = {
            0xFF0284C7, 0xFF334155, 0xFF059669, 0xFFD97706, 0xFFDC2626, 0xFF1E293B
    };
    public static final int[] AVATAR_END = {
            0xFF38BDF8, 0xFF64748B, 0xFF34D399, 0xFFFBBF24, 0xFFF87171, 0xFF475569
    };

    public static final String[] GLOW_LABELS = {
            "Blanco PS5", "Azul Consola", "Azul Hielo", "Plata Discreto"
    };
    public static final int[] GLOW_COLORS = {
            0xFFF8FAFC, 0xFF60A5FA, 0xFF38BDF8, 0xFFCBD5E1
    };

    public static class Profile {
        public String id;
        public String name;
        public String tag;
        public String pin;
        public int colorIndex;

        public Profile(String id, String name, String tag, String pin, int colorIndex) {
            this.id = id;
            this.name = name;
            this.tag = tag;
            this.pin = pin == null ? "" : pin;
            this.colorIndex = Math.abs(colorIndex) % AVATAR_START.length;
        }

        public String getInitial() {
            if (name == null || name.trim().isEmpty()) return "?";
            return name.trim().substring(0, 1).toUpperCase();
        }
    }

    public static class AppItem {
        public String packageName;
        public String name;
        public Drawable icon;
        public int accentColor;
        public boolean isSystemApp;

        public AppItem(String packageName, String name, Drawable icon, int accentColor, boolean isSystemApp) {
            this.packageName = packageName;
            this.name = name;
            this.icon = icon;
            this.accentColor = accentColor;
            this.isSystemApp = isSystemApp;
        }
    }

    public static class SystemStats {
        public long totalRamMB;
        public long availRamMB;
        public long usedRamMB;
        public long totalStorageMB;
        public long freeStorageMB;
        public long usedStorageMB;
    }

    public static class CleanResult {
        public long freedRamMB;
        public long availRamMB;
        public long totalRamMB;
        public int killedCount;
    }

    private final Context context;
    private final SharedPreferences prefs;
    private final float density;

    public List<Profile> profiles = new ArrayList<>();
    public String activeProfileId = "antonio";
    public boolean askProfileOnBoot = true;
    public boolean showClock = true;
    public boolean clock24h = false;
    public int glowTheme = 0;
    public boolean wavesEnabled = true;
    public boolean soundEnabled = true;
    public boolean autoCleanOnBoot = false;
    public String deviceName = "Sansui Google TV";

    public Set<String> hiddenPackages = new HashSet<>();
    public List<String> appOrder = new ArrayList<>();
    public List<AppItem> allInstalledApps = new ArrayList<>();

    // Sonidos suaves nativos estilo PS5 (sin archivos extra)
    private final ExecutorService soundExecutor = Executors.newSingleThreadExecutor();
    private final AtomicBoolean isPlayingSound = new AtomicBoolean(false);
    private final short[] pcmMove;
    private final short[] pcmConfirm;
    private final short[] pcmBack;
    private final short[] pcmTab;

    public LauncherState(Context context) {
        this.context = context.getApplicationContext();
        this.prefs = this.context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        this.density = this.context.getResources().getDisplayMetrics().density;

        this.pcmMove = buildTonePcm(520, 640, 48, 0.14f);
        this.pcmConfirm = buildTonePcm(540, 780, 90, 0.18f);
        this.pcmBack = buildTonePcm(430, 300, 65, 0.15f);
        this.pcmTab = buildTonePcm(410, 560, 58, 0.14f);

        load();
        reloadApps();
    }

    public int dp(int value) {
        return Math.round(value * density);
    }

    public static GradientDrawable makeRoundedBg(int fillColor, int strokeColor, int strokePx, float radiusPx) {
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.RECTANGLE);
        d.setColor(fillColor);
        d.setCornerRadius(radiusPx);
        if (strokePx > 0) {
            d.setStroke(strokePx, strokeColor);
        }
        return d;
    }

    public static GradientDrawable makeGradientBg(int c1, int c2, float radiusPx) {
        GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{c1, c2});
        d.setShape(GradientDrawable.RECTANGLE);
        d.setCornerRadius(radiusPx);
        return d;
    }

    private void load() {
        askProfileOnBoot = prefs.getBoolean("askProfileOnBoot", true);
        showClock = prefs.getBoolean("showClock", true);
        clock24h = prefs.getBoolean("clock24h", false);
        glowTheme = prefs.getInt("glowTheme", 0) % GLOW_COLORS.length;
        wavesEnabled = prefs.getBoolean("wavesEnabled", true);
        soundEnabled = prefs.getBoolean("soundEnabled", true);
        autoCleanOnBoot = prefs.getBoolean("autoCleanOnBoot", false);
        activeProfileId = prefs.getString("activeProfileId", "antonio");
        deviceName = prefs.getString("deviceName", readRealDeviceName());

        profiles.clear();
        String profJson = prefs.getString("profiles", null);
        if (profJson != null) {
            try {
                JSONArray arr = new JSONArray(profJson);
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject o = arr.getJSONObject(i);
                    profiles.add(new Profile(
                            o.optString("id", "p_" + i),
                            o.optString("name", "Perfil"),
                            o.optString("tag", "Perfil del TV"),
                            o.optString("pin", ""),
                            o.optInt("colorIndex", i)
                    ));
                }
            } catch (Exception ignored) {}
        }
        if (profiles.isEmpty()) {
            profiles.add(new Profile("antonio", "Antonio", "Perfil principal", "", 0));
            profiles.add(new Profile("familia", "Familia", "Uso familiar", "", 1));
            profiles.add(new Profile("invitado", "Invitado", "Acceso rápido", "", 2));
        }

        hiddenPackages.clear();
        String hiddenJson = prefs.getString("hiddenPackages", null);
        if (hiddenJson != null) {
            try {
                JSONArray arr = new JSONArray(hiddenJson);
                for (int i = 0; i < arr.length(); i++) {
                    hiddenPackages.add(arr.getString(i));
                }
            } catch (Exception ignored) {}
        }

        appOrder.clear();
        String orderJson = prefs.getString("appOrder", null);
        if (orderJson != null) {
            try {
                JSONArray arr = new JSONArray(orderJson);
                for (int i = 0; i < arr.length(); i++) {
                    appOrder.add(arr.getString(i));
                }
            } catch (Exception ignored) {}
        }
    }

    public void save() {
        try {
            JSONArray pArr = new JSONArray();
            for (Profile p : profiles) {
                JSONObject o = new JSONObject();
                o.put("id", p.id);
                o.put("name", p.name);
                o.put("tag", p.tag);
                o.put("pin", p.pin);
                o.put("colorIndex", p.colorIndex);
                pArr.put(o);
            }

            JSONArray hArr = new JSONArray();
            for (String pkg : hiddenPackages) hArr.put(pkg);

            JSONArray oArr = new JSONArray();
            for (String pkg : appOrder) oArr.put(pkg);

            prefs.edit()
                    .putBoolean("askProfileOnBoot", askProfileOnBoot)
                    .putBoolean("showClock", showClock)
                    .putBoolean("clock24h", clock24h)
                    .putInt("glowTheme", glowTheme)
                    .putBoolean("wavesEnabled", wavesEnabled)
                    .putBoolean("soundEnabled", soundEnabled)
                    .putBoolean("autoCleanOnBoot", autoCleanOnBoot)
                    .putString("activeProfileId", activeProfileId)
                    .putString("deviceName", deviceName)
                    .putString("profiles", pArr.toString())
                    .putString("hiddenPackages", hArr.toString())
                    .putString("appOrder", oArr.toString())
                    .apply();
        } catch (Exception ignored) {}
    }

    public void resetToDefaults() {
        prefs.edit().clear().apply();
        load();
        reloadApps();
    }

    public Profile getActiveProfile() {
        for (Profile p : profiles) {
            if (p.id.equals(activeProfileId)) return p;
        }
        return profiles.get(0);
    }

    public int getGlowColor() {
        return GLOW_COLORS[Math.abs(glowTheme) % GLOW_COLORS.length];
    }

    public String getGlowLabel() {
        return GLOW_LABELS[Math.abs(glowTheme) % GLOW_LABELS.length];
    }

    private String readRealDeviceName() {
        try {
            String n = Settings.Global.getString(context.getContentResolver(), "device_name");
            if (n != null && !n.trim().isEmpty()) return n.trim();
        } catch (Exception ignored) {}
        if (Build.MANUFACTURER != null && Build.MANUFACTURER.toLowerCase().contains("sansui")) {
            return "Sansui Google TV";
        }
        return "Sansui Google TV";
    }

    /* ================= CARGA REAL Y NÍTIDA DE APPS DEL TELEVISOR ================= */
    public void reloadApps() {
        PackageManager pm = context.getPackageManager();
        String myPkg = context.getPackageName();
        boolean firstInitHidden = !prefs.getBoolean("hiddenInitialized", false);

        Set<String> seen = new HashSet<>();
        List<AppItem> loaded = new ArrayList<>();

        Intent tvIntent = new Intent(Intent.ACTION_MAIN, null);
        tvIntent.addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER);
        collectResolveInfos(pm, pm.queryIntentActivities(tvIntent, 0), seen, myPkg, firstInitHidden, loaded);

        Intent mainIntent = new Intent(Intent.ACTION_MAIN, null);
        mainIntent.addCategory(Intent.CATEGORY_LAUNCHER);
        collectResolveInfos(pm, pm.queryIntentActivities(mainIntent, 0), seen, myPkg, firstInitHidden, loaded);

        if (firstInitHidden) {
            prefs.edit().putBoolean("hiddenInitialized", true).apply();
            save();
        }

        // Ordenar: primero las que están en appOrder, luego alfabéticamente
        final Map<String, Integer> orderMap = new HashMap<>();
        for (int i = 0; i < appOrder.size(); i++) {
            orderMap.put(appOrder.get(i), i);
        }

        Collections.sort(loaded, new Comparator<AppItem>() {
            @Override
            public int compare(AppItem a, AppItem b) {
                Integer ia = orderMap.get(a.packageName);
                Integer ib = orderMap.get(b.packageName);
                if (ia != null && ib != null) return ia.compareTo(ib);
                if (ia != null) return -1;
                if (ib != null) return 1;
                return a.name.compareToIgnoreCase(b.name);
            }
        });

        allInstalledApps = loaded;
    }

    private void collectResolveInfos(
            PackageManager pm,
            List<ResolveInfo> list,
            Set<String> seen,
            String myPkg,
            boolean firstInitHidden,
            List<AppItem> out
    ) {
        if (list == null) return;
        for (ResolveInfo ri : list) {
            try {
                String pkg = ri.activityInfo.packageName;
                if (pkg == null || pkg.equals(myPkg) || seen.contains(pkg)) continue;

                // Ignorar siempre launchers del sistema y stubs invisibles
                String lp = pkg.toLowerCase();
                if (lp.contains("tvlauncher") || lp.contains("launcherx")
                        || lp.contains("leanbacklauncher") || lp.contains("setupwraith")) {
                    continue;
                }

                seen.add(pkg);
                CharSequence seq = ri.loadLabel(pm);
                String label = seq != null ? seq.toString().trim() : pkg;
                boolean isSys = (ri.activityInfo.applicationInfo.flags & ApplicationInfo.FLAG_SYSTEM) != 0;

                // Primera vez: ocultar automáticamente utilidades internas del TV para un inicio limpio
                if (firstInitHidden && shouldHideByDefault(pkg, label, isSys)) {
                    hiddenPackages.add(pkg);
                }

                Drawable icon = loadHighResIcon(pm, ri);
                int accent = extractAmbientColor(icon);
                out.add(new AppItem(pkg, label, icon, accent, isSys));
            } catch (Exception ignored) {}
        }
    }

    private boolean shouldHideByDefault(String pkg, String label, boolean isSystemApp) {
        String p = pkg.toLowerCase();
        String l = label.toLowerCase();

        // Utilidades del TV que ya tenemos en nuestro menú superior / Ajustes del TV
        if (p.contains("settings") || p.contains("miracast") || p.contains("wfd")
                || p.contains("screencast") || p.contains("mediashell") || p.contains("backdrop")
                || p.contains("katniss") || p.contains("factory") || p.contains("gallery")
                || p.contains("mediaplayer") || p.contains("multimedia") || p.contains("documentsui")
                || p.contains("tvinput") || p.contains("bugreport") || p.contains("inputmethod")
                || l.equals("ajustes") || l.equals("settings") || l.contains("configuraci")
                || l.contains("miracast") || l.contains("cast") || l.contains("galer")
                || l.contains("reproductor multimedia") || l.contains("live tv")) {
            return true;
        }

        // Si es una app de sistema que NO es de streaming ni Play Store, ocultarla por defecto
        // (igual el usuario puede volver a mostrar cualquiera desde Configuración -> Clean TV y Apps)
        if (isSystemApp) {
            boolean popular = p.contains("youtube") || p.contains("netflix") || p.contains("disney")
                    || p.contains("amazon.avod") || p.contains("amazon.amazonvideo")
                    || p.contains("apple.atve") || p.contains("hbo") || p.contains("wbd.stream")
                    || p.contains("spotify") || p.contains("twitch") || p.contains("plex")
                    || p.contains("crunchyroll") || p.contains("pluto") || p.contains("tubi")
                    || p.contains("vix") || p.contains("paramount") || p.contains("starplus")
                    || p.contains("mercadolibre") || p.equals("com.android.vending")
                    || l.contains("play store") || l.contains("youtube") || l.contains("netflix")
                    || l.contains("prime video") || l.contains("disney") || l.contains("apple tv")
                    || l.equals("max") || l.contains("spotify");
            return !popular;
        }
        return false;
    }

    private Drawable loadHighResIcon(PackageManager pm, ResolveInfo ri) {
        int[] densities = new int[]{
                DisplayMetrics.DENSITY_XXXHIGH,
                DisplayMetrics.DENSITY_XXHIGH,
                DisplayMetrics.DENSITY_XHIGH
        };
        try {
            Resources res = pm.getResourcesForApplication(ri.activityInfo.applicationInfo);
            int iconRes = ri.getIconResource();
            if (iconRes == 0) iconRes = ri.activityInfo.applicationInfo.icon;
            if (iconRes != 0) {
                for (int d : densities) {
                    try {
                        Drawable dr = res.getDrawableForDensity(iconRes, d, null);
                        if (dr != null) return dr;
                    } catch (Exception ignored) {}
                }
            }
        } catch (Exception ignored) {}
        return ri.loadIcon(pm);
    }

    // Extrae el color principal del ícono para teñir suavemente el fondo estilo PS5
    private int extractAmbientColor(Drawable drawable) {
        int fallback = 0xFF1E3A5F; // Azul grafito elegante
        if (drawable == null) return fallback;
        try {
            Bitmap bmp = Bitmap.createBitmap(20, 20, Bitmap.Config.ARGB_8888);
            Canvas c = new Canvas(bmp);
            drawable.setBounds(0, 0, 20, 20);
            drawable.draw(c);

            long rSum = 0, gSum = 0, bSum = 0;
            int count = 0;
            float[] hsv = new float[3];

            for (int x = 2; x < 18; x += 2) {
                for (int y = 2; y < 18; y += 2) {
                    int px = bmp.getPixel(x, y);
                    if (Color.alpha(px) < 160) continue;
                    Color.colorToHSV(px, hsv);
                    // Ignorar casi negros y casi blancos
                    if (hsv[2] < 0.22f || (hsv[1] < 0.18f && hsv[2] > 0.82f)) continue;
                    rSum += Color.red(px);
                    gSum += Color.green(px);
                    bSum += Color.blue(px);
                    count++;
                }
            }
            bmp.recycle();

            if (count == 0) return fallback;
            int avg = Color.rgb((int) (rSum / count), (int) (gSum / count), (int) (bSum / count));
            Color.colorToHSV(avg, hsv);
            // Mantener elegante y oscuro para el fondo del TV
            hsv[1] = Math.min(hsv[1], 0.72f);
            hsv[2] = Math.min(Math.max(hsv[2], 0.30f), 0.52f);
            return Color.HSVToColor(hsv);
        } catch (Exception e) {
            return fallback;
        }
    }

    public List<AppItem> getVisibleApps() {
        List<AppItem> res = new ArrayList<>();
        for (AppItem item : allInstalledApps) {
            if (!hiddenPackages.contains(item.packageName)) {
                res.add(item);
            }
        }
        if (res.isEmpty() && !allInstalledApps.isEmpty()) {
            res.add(allInstalledApps.get(0));
        }
        return res;
    }

    public void moveApp(String pkg, int delta) {
        List<AppItem> visible = getVisibleApps();
        int idx = -1;
        for (int i = 0; i < visible.size(); i++) {
            if (visible.get(i).packageName.equals(pkg)) {
                idx = i;
                break;
            }
        }
        if (idx < 0) return;
        int target = idx + delta;
        if (target < 0 || target >= visible.size()) return;

        List<String> newOrder = new ArrayList<>();
        for (AppItem a : visible) newOrder.add(a.packageName);
        Collections.swap(newOrder, idx, target);

        // Mantener el resto de paquetes al final
        for (AppItem a : allInstalledApps) {
            if (!newOrder.contains(a.packageName)) newOrder.add(a.packageName);
        }

        appOrder = newOrder;
        save();
        reloadApps();
    }

    public void toggleHidden(String pkg) {
        if (hiddenPackages.contains(pkg)) {
            hiddenPackages.remove(pkg);
        } else {
            if (getVisibleApps().size() <= 1) return;
            hiddenPackages.add(pkg);
        }
        save();
    }

    /* ================= ACCIONES REALES DEL TELEVISOR ================= */
    public boolean launchApp(String packageName) {
        try {
            PackageManager pm = context.getPackageManager();
            Intent intent = pm.getLeanbackLaunchIntentForPackage(packageName);
            if (intent == null) intent = pm.getLaunchIntentForPackage(packageName);
            if (intent == null) return false;
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(intent);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public void openSystemSettings(String section) {
        String action = Settings.ACTION_SETTINGS;
        if ("sound".equals(section)) action = Settings.ACTION_SOUND_SETTINGS;
        else if ("display".equals(section)) action = Settings.ACTION_DISPLAY_SETTINGS;
        else if ("wifi".equals(section)) action = Settings.ACTION_WIFI_SETTINGS;
        else if ("bluetooth".equals(section)) action = Settings.ACTION_BLUETOOTH_SETTINGS;
        else if ("accounts".equals(section)) action = Settings.ACTION_SYNC_SETTINGS;
        else if ("storage".equals(section)) action = Settings.ACTION_INTERNAL_STORAGE_SETTINGS;
        else if ("inputs".equals(section)) action = "com.android.tv.action.VIEW_INPUTS";

        try {
            Intent intent = new Intent(action);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(intent);
        } catch (Exception e) {
            try {
                Intent fallback = new Intent(Settings.ACTION_SETTINGS);
                fallback.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                context.startActivity(fallback);
            } catch (Exception ignored) {}
        }
    }

    public void openAppInfo(String packageName) {
        try {
            Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
            intent.setData(Uri.parse("package:" + packageName));
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(intent);
        } catch (Exception ignored) {}
    }

    public SystemStats getSystemStats() {
        SystemStats st = new SystemStats();
        try {
            ActivityManager am = (ActivityManager) context.getSystemService(Context.ACTIVITY_SERVICE);
            if (am != null) {
                ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
                am.getMemoryInfo(mi);
                st.totalRamMB = mi.totalMem / (1024L * 1024L);
                st.availRamMB = mi.availMem / (1024L * 1024L);
                st.usedRamMB = Math.max(0, st.totalRamMB - st.availRamMB);
            }
            StatFs stat = new StatFs(Environment.getDataDirectory().getPath());
            st.totalStorageMB = stat.getTotalBytes() / (1024L * 1024L);
            st.freeStorageMB = stat.getAvailableBytes() / (1024L * 1024L);
            st.usedStorageMB = Math.max(0, st.totalStorageMB - st.freeStorageMB);
        } catch (Exception ignored) {}
        return st;
    }

    public CleanResult cleanTV() {
        CleanResult res = new CleanResult();
        try {
            ActivityManager am = (ActivityManager) context.getSystemService(Context.ACTIVITY_SERVICE);
            PackageManager pm = context.getPackageManager();
            if (am != null) {
                ActivityManager.MemoryInfo before = new ActivityManager.MemoryInfo();
                am.getMemoryInfo(before);

                List<ApplicationInfo> pkgs = pm.getInstalledApplications(0);
                String myPkg = context.getPackageName();
                for (ApplicationInfo ai : pkgs) {
                    if (ai.packageName.equals(myPkg)) continue;
                    if ((ai.flags & ApplicationInfo.FLAG_SYSTEM) != 0) continue;
                    try {
                        am.killBackgroundProcesses(ai.packageName);
                        res.killedCount++;
                    } catch (Exception ignored) {}
                }
                System.gc();

                ActivityManager.MemoryInfo after = new ActivityManager.MemoryInfo();
                am.getMemoryInfo(after);
                res.freedRamMB = Math.max(0, (after.availMem - before.availMem) / (1024L * 1024L));
                res.availRamMB = after.availMem / (1024L * 1024L);
                res.totalRamMB = after.totalMem / (1024L * 1024L);
            }
        } catch (Exception ignored) {}
        return res;
    }

    /* ================= SONIDOS SUAVES NATIVOS ================= */
    private short[] buildTonePcm(double startHz, double endHz, int durationMs, float volume) {
        int sampleRate = 22050;
        int count = (sampleRate * durationMs) / 1000;
        short[] samples = new short[count];
        double phase = 0.0;
        for (int i = 0; i < count; i++) {
            double progress = (double) i / count;
            double freq = startHz + (endHz - startHz) * progress;
            phase += 2.0 * Math.PI * freq / sampleRate;
            // Envolvente suave sin clics
            double env = Math.sin(Math.PI * progress);
            samples[i] = (short) (Math.sin(phase) * env * volume * Short.MAX_VALUE);
        }
        return samples;
    }

    public void playNavSound(int type) {
        if (!soundEnabled) return;
        if (!isPlayingSound.compareAndSet(false, true)) return;

        final short[] data = (type == 1) ? pcmConfirm : (type == 2 ? pcmBack : (type == 3 ? pcmTab : pcmMove));
        soundExecutor.execute(new Runnable() {
            @Override
            public void run() {
                AudioTrack track = null;
                try {
                    track = new AudioTrack.Builder()
                            .setAudioAttributes(new AudioAttributes.Builder()
                                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                                    .build())
                            .setAudioFormat(new AudioFormat.Builder()
                                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                                    .setSampleRate(22050)
                                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                                    .build())
                            .setBufferSizeInBytes(data.length * 2)
                            .setTransferMode(AudioTrack.MODE_STATIC)
                            .build();
                    track.write(data, 0, data.length);
                    track.play();
                    Thread.sleep((data.length * 1000L / 22050L) + 15L);
                } catch (Exception ignored) {
                } finally {
                    if (track != null) {
                        try { track.release(); } catch (Exception ignored) {}
                    }
                    isPlayingSound.set(false);
                }
            }
        });
    }
}
