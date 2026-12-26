package com.cleanyourtv.launcher;

import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Handler;
import android.os.Looper;
import android.text.InputFilter;
import android.text.InputType;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class SettingsOverlay extends FrameLayout {

    public interface Listener {
        void onVisualSettingsChanged();
        void onReturnToProfiles();
        void onOverlayClosed();
        void onShowToast(String message);
    }

    private static class Category {
        final String id;
        final String title;
        final String subtitle;

        Category(String id, String title, String subtitle) {
            this.id = id;
            this.title = title;
            this.subtitle = subtitle;
        }
    }

    private static class RowAction {
        final String title;
        final String desc;
        final String valueText;
        final boolean isToggle;
        final boolean toggleVal;
        final boolean isDanger;
        final Runnable onTrigger;

        RowAction(String title, String desc, String valueText, boolean isToggle, boolean toggleVal, boolean isDanger, Runnable onTrigger) {
            this.title = title;
            this.desc = desc;
            this.valueText = valueText;
            this.isToggle = isToggle;
            this.toggleVal = toggleVal;
            this.isDanger = isDanger;
            this.onTrigger = onTrigger;
        }
    }

    private static final Category[] CATS = {
            new Category("sansui",     "Ajustes del TV Sansui",  "Sonido, imagen, Wi-Fi y HDMI"),
            new Category("appearance", "Apariencia",             "Reloj, brillo y ondas PS5"),
            new Category("apps",       "Clean TV y Apps",        "RAM, espacio, orden y ocultar"),
            new Category("sound",      "Sonidos del Menú",       "Efectos suaves al navegar"),
            new Category("profiles",   "Perfiles",               "Cuentas, PIN e inicio"),
            new Category("system",     "Sistema",                "Nombre del TV y restablecer")
    };

    private final Context ctx;
    private final LauncherState state;
    private final Listener listener;
    private final Handler handler = new Handler(Looper.getMainLooper());

    // Vistas principales
    private final LinearLayout settingsRoot;
    private final TextView headerSub;
    private final TextView footerBreadcrumb;
    private final LinearLayout sidebarList;
    private final ScrollView detailScroll;
    private final LinearLayout detailList;

    // Ventana de Clean Your TV
    private final FrameLayout cleanBackdrop;
    private final TextView cleanPctText;
    private final TextView cleanMsgText;
    private final View cleanBarFill;
    private final TextView cleanStatRam;
    private final TextView cleanStatAvail;
    private final TextView cleanStatApps;
    private Runnable cleanAnimRunnable;

    private boolean isSettingsOpen = false;
    private boolean isCleanOpen = false;
    private boolean cleanReturnToSettings = false;

    private boolean focusOnItems = false;
    private int catIdx = 0;
    private int itemIdx = 0;
    private final List<View> catViews = new ArrayList<>();
    private final List<View> rowViews = new ArrayList<>();
    private final List<RowAction> currentActions = new ArrayList<>();

    public SettingsOverlay(Context context, LauncherState state, Listener listener) {
        super(context);
        this.ctx = context;
        this.state = state;
        this.listener = listener;
        setVisibility(GONE);

        /* ================= 1. PANTALLA DE CONFIGURACIÓN ================= */
        settingsRoot = new LinearLayout(ctx);
        settingsRoot.setOrientation(LinearLayout.VERTICAL);
        settingsRoot.setBackgroundColor(0xF5080B12);
        settingsRoot.setVisibility(GONE);
        addView(settingsRoot, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));

        // Barra superior
        LinearLayout topBar = new LinearLayout(ctx);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        topBar.setPadding(dp(36), dp(20), dp(36), dp(14));

        LinearLayout titleWrap = new LinearLayout(ctx);
        titleWrap.setOrientation(LinearLayout.VERTICAL);

        TextView titleTv = new TextView(ctx);
        titleTv.setText("Configuración");
        titleTv.setTextColor(Color.WHITE);
        titleTv.setTextSize(22);
        titleTv.setTypeface(Typeface.DEFAULT_BOLD);
        titleWrap.addView(titleTv);

        headerSub = new TextView(ctx);
        headerSub.setTextColor(0x99FFFFFF);
        headerSub.setTextSize(12);
        titleWrap.addView(headerSub);

        topBar.addView(titleWrap, new LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f));

        TextView backHint = new TextView(ctx);
        backHint.setText("Atrás: Volver  •  OK: Seleccionar");
        backHint.setTextColor(0x99FFFFFF);
        backHint.setTextSize(12);
        topBar.addView(backHint);

        settingsRoot.addView(topBar, new LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));

        View topDivider = new View(ctx);
        topDivider.setBackgroundColor(0x18FFFFFF);
        settingsRoot.addView(topDivider, new LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, dp(1)));

        // Cuerpo Maestro-Detalle
        LinearLayout body = new LinearLayout(ctx);
        body.setOrientation(LinearLayout.HORIZONTAL);
        body.setPadding(dp(36), dp(16), dp(36), dp(12));

        ScrollView sideScroll = new ScrollView(ctx);
        sideScroll.setVerticalScrollBarEnabled(false);
        sidebarList = new LinearLayout(ctx);
        sidebarList.setOrientation(LinearLayout.VERTICAL);
        sidebarList.setPadding(0, 0, dp(16), 0);
        sideScroll.addView(sidebarList, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
        body.addView(sideScroll, new LinearLayout.LayoutParams(dp(260), LayoutParams.MATCH_PARENT));

        View midDivider = new View(ctx);
        midDivider.setBackgroundColor(0x16FFFFFF);
        LinearLayout.LayoutParams mdLp = new LinearLayout.LayoutParams(dp(1), LayoutParams.MATCH_PARENT);
        mdLp.setMargins(0, 0, dp(22), 0);
        body.addView(midDivider, mdLp);

        detailScroll = new ScrollView(ctx);
        detailScroll.setVerticalScrollBarEnabled(false);
        detailList = new LinearLayout(ctx);
        detailList.setOrientation(LinearLayout.VERTICAL);
        detailScroll.addView(detailList, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
        body.addView(detailScroll, new LinearLayout.LayoutParams(0, LayoutParams.MATCH_PARENT, 1f));

        settingsRoot.addView(body, new LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f));

        // Pie de pantalla
        View botDivider = new View(ctx);
        botDivider.setBackgroundColor(0x16FFFFFF);
        settingsRoot.addView(botDivider, new LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, dp(1)));

        LinearLayout footer = new LinearLayout(ctx);
        footer.setOrientation(LinearLayout.HORIZONTAL);
        footer.setGravity(Gravity.CENTER_VERTICAL);
        footer.setPadding(dp(36), dp(10), dp(36), dp(12));

        footerBreadcrumb = new TextView(ctx);
        footerBreadcrumb.setTextColor(0x99FFFFFF);
        footerBreadcrumb.setTextSize(12);
        footer.addView(footerBreadcrumb, new LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f));

        TextView navHint = new TextView(ctx);
        navHint.setText("↑↓ Mover  •  → Entrar  •  ← Categorías");
        navHint.setTextColor(0x88FFFFFF);
        navHint.setTextSize(12);
        footer.addView(navHint);

        settingsRoot.addView(footer, new LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));

        /* ================= 2. MODAL DE CLEAN YOUR TV ================= */
        cleanBackdrop = new FrameLayout(ctx);
        cleanBackdrop.setBackgroundColor(0xDC05070C);
        cleanBackdrop.setVisibility(GONE);
        addView(cleanBackdrop, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));

        LinearLayout cleanCard = new LinearLayout(ctx);
        cleanCard.setOrientation(LinearLayout.VERTICAL);
        cleanCard.setGravity(Gravity.CENTER_HORIZONTAL);
        cleanCard.setPadding(dp(28), dp(24), dp(28), dp(24));
        cleanCard.setBackground(LauncherState.makeRoundedBg(0xFF101520, 0x26FFFFFF, dp(1), dp(22)));

        TextView cleanTitle = new TextView(ctx);
        cleanTitle.setText("Clean Your TV");
        cleanTitle.setTextColor(Color.WHITE);
        cleanTitle.setTextSize(20);
        cleanTitle.setTypeface(Typeface.DEFAULT_BOLD);
        cleanCard.addView(cleanTitle);

        FrameLayout orb = new FrameLayout(ctx);
        orb.setBackground(LauncherState.makeRoundedBg(0x1E38BDF8, 0xFF38BDF8, dp(3), dp(64)));
        LinearLayout.LayoutParams orbLp = new LinearLayout.LayoutParams(dp(116), dp(116));
        orbLp.setMargins(0, dp(18), 0, dp(14));
        cleanPctText = new TextView(ctx);
        cleanPctText.setText("0%");
        cleanPctText.setTextColor(Color.WHITE);
        cleanPctText.setTextSize(28);
        cleanPctText.setTypeface(Typeface.DEFAULT_BOLD);
        cleanPctText.setGravity(Gravity.CENTER);
        orb.addView(cleanPctText, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
        cleanCard.addView(orb, orbLp);

        cleanMsgText = new TextView(ctx);
        cleanMsgText.setText("Optimizando memoria del televisor...");
        cleanMsgText.setTextColor(0xDDFFFFFF);
        cleanMsgText.setTextSize(14);
        cleanCard.addView(cleanMsgText);

        // Barra de progreso
        FrameLayout barTrack = new FrameLayout(ctx);
        barTrack.setBackground(LauncherState.makeRoundedBg(0x22FFFFFF, 0, 0, dp(4)));
        LinearLayout.LayoutParams btLp = new LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, dp(7));
        btLp.setMargins(0, dp(14), 0, dp(16));
        cleanBarFill = new View(ctx);
        cleanBarFill.setBackground(LauncherState.makeGradientBg(0xFFE2E8F0, 0xFF38BDF8, dp(4)));
        barTrack.addView(cleanBarFill, new LayoutParams(0, LayoutParams.MATCH_PARENT));
        cleanCard.addView(barTrack, btLp);

        // 3 cajas de estadísticas reales
        LinearLayout statsRow = new LinearLayout(ctx);
        statsRow.setOrientation(LinearLayout.HORIZONTAL);
        cleanStatRam = addCleanStatBox(statsRow, "RAM liberada", false);
        cleanStatAvail = addCleanStatBox(statsRow, "RAM libre", true);
        cleanStatApps = addCleanStatBox(statsRow, "Procesos", true);
        cleanCard.addView(statsRow, new LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));

        TextView cleanCloseHint = new TextView(ctx);
        cleanCloseHint.setText("Presiona OK o Atrás para cerrar");
        cleanCloseHint.setTextColor(0x88FFFFFF);
        cleanCloseHint.setTextSize(12);
        LinearLayout.LayoutParams chLp = new LinearLayout.LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
        chLp.topMargin = dp(16);
        cleanCard.addView(cleanCloseHint, chLp);

        LayoutParams cardLp = new LayoutParams(dp(440), LayoutParams.WRAP_CONTENT);
        cardLp.gravity = Gravity.CENTER;
        cleanBackdrop.addView(cleanCard, cardLp);
    }

    private TextView addCleanStatBox(LinearLayout parent, String label, boolean marginLeft) {
        LinearLayout box = new LinearLayout(ctx);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.setPadding(dp(8), dp(10), dp(8), dp(10));
        box.setBackground(LauncherState.makeRoundedBg(0x10FFFFFF, 0x18FFFFFF, dp(1), dp(12)));

        TextView val = new TextView(ctx);
        val.setText("0");
        val.setTextColor(Color.WHITE);
        val.setTextSize(15);
        val.setTypeface(Typeface.DEFAULT_BOLD);
        box.addView(val);

        TextView lbl = new TextView(ctx);
        lbl.setText(label);
        lbl.setTextColor(0x99FFFFFF);
        lbl.setTextSize(11);
        box.addView(lbl);

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f);
        if (marginLeft) lp.leftMargin = dp(8);
        parent.addView(box, lp);
        return val;
    }

    private int dp(int v) {
        return state.dp(v);
    }

    public boolean isOpen() {
        return isSettingsOpen || isCleanOpen;
    }

    /* ================= ABRIR Y CERRAR ================= */
    public void openSettings(String initialCatId) {
        catIdx = 0;
        for (int i = 0; i < CATS.length; i++) {
            if (CATS[i].id.equals(initialCatId)) {
                catIdx = i;
                break;
            }
        }
        focusOnItems = false;
        itemIdx = 0;
        isSettingsOpen = true;
        isCleanOpen = false;
        cleanBackdrop.setVisibility(GONE);
        settingsRoot.setVisibility(VISIBLE);
        setVisibility(VISIBLE);
        renderSettings();
    }

    public void closeAll(boolean notify) {
        if (cleanAnimRunnable != null) handler.removeCallbacks(cleanAnimRunnable);
        isSettingsOpen = false;
        isCleanOpen = false;
        settingsRoot.setVisibility(GONE);
        cleanBackdrop.setVisibility(GONE);
        setVisibility(GONE);
        if (notify && listener != null) {
            listener.onOverlayClosed();
        }
    }

    public void openCleanTv(boolean fromSettings) {
        cleanReturnToSettings = fromSettings;
        isCleanOpen = true;
        setVisibility(VISIBLE);
        cleanBackdrop.setVisibility(VISIBLE);
        cleanPctText.setText("0%");
        cleanMsgText.setText("Cerrando procesos en segundo plano...");
        cleanStatRam.setText("0 MB");
        cleanStatAvail.setText("...");
        cleanStatApps.setText("0");

        ViewGroup.LayoutParams flp = cleanBarFill.getLayoutParams();
        flp.width = 0;
        cleanBarFill.setLayoutParams(flp);

        if (cleanAnimRunnable != null) handler.removeCallbacks(cleanAnimRunnable);

        // Ejecutar limpieza real en hilo secundario para no trabar la interfaz
        new Thread(new Runnable() {
            @Override
            public void run() {
                final LauncherState.CleanResult res = state.cleanTV();
                handler.post(new Runnable() {
                    @Override
                    public void run() {
                        animateCleanResult(res);
                    }
                });
            }
        }).start();
    }

    private void animateCleanResult(final LauncherState.CleanResult res) {
        final int[] progress = {0};
        cleanAnimRunnable = new Runnable() {
            @Override
            public void run() {
                if (!isCleanOpen) return;
                progress[0] = Math.min(100, progress[0] + 10);
                int p = progress[0];

                cleanPctText.setText(p + "%");
                cleanStatRam.setText(Math.round((p / 100f) * res.freedRamMB) + " MB");
                cleanStatAvail.setText(res.availRamMB + " MB");
                cleanStatApps.setText(String.valueOf(Math.round((p / 100f) * res.killedCount)));

                View parent = (View) cleanBarFill.getParent();
                int fullW = parent.getWidth() > 0 ? parent.getWidth() : dp(380);
                ViewGroup.LayoutParams flp = cleanBarFill.getLayoutParams();
                flp.width = (fullW * p) / 100;
                cleanBarFill.setLayoutParams(flp);

                if (p < 100) {
                    handler.postDelayed(this, 55);
                } else {
                    state.playNavSound(1);
                    cleanMsgText.setText("¡Tu Sansui quedó limpio y más fluido!");
                }
            }
        };
        handler.post(cleanAnimRunnable);
    }

    private void closeCleanTv() {
        if (cleanAnimRunnable != null) handler.removeCallbacks(cleanAnimRunnable);
        state.playNavSound(2);
        isCleanOpen = false;
        cleanBackdrop.setVisibility(GONE);
        if (cleanReturnToSettings && isSettingsOpen) {
            renderSettings();
        } else {
            closeAll(true);
        }
    }

    /* ================= RENDER DE CONFIGURACIÓN ================= */
    private void renderSettings() {
        headerSub.setText(state.deviceName + "  •  Clean Your TV Nativo");
        footerBreadcrumb.setText("Configuración  ›  " + CATS[catIdx].title);

        // Sidebar
        sidebarList.removeAllViews();
        catViews.clear();
        for (int i = 0; i < CATS.length; i++) {
            final int index = i;
            Category cat = CATS[i];
            boolean isActive = (i == catIdx);
            boolean isFocused = (!focusOnItems && isActive);

            LinearLayout item = new LinearLayout(ctx);
            item.setOrientation(LinearLayout.VERTICAL);
            item.setPadding(dp(14), dp(11), dp(14), dp(11));

            int bg = isFocused ? Color.WHITE : (isActive ? 0x1AFFFFFF : Color.TRANSPARENT);
            int stroke = isFocused ? Color.WHITE : (isActive ? 0x33FFFFFF : Color.TRANSPARENT);
            item.setBackground(LauncherState.makeRoundedBg(bg, stroke, dp(1), dp(12)));

            TextView t = new TextView(ctx);
            t.setText(cat.title);
            t.setTextColor(isFocused ? 0xFF080B12 : (isActive ? Color.WHITE : 0xB8FFFFFF));
            t.setTextSize(14);
            t.setTypeface(Typeface.DEFAULT_BOLD);
            item.addView(t);

            TextView sub = new TextView(ctx);
            sub.setText(cat.subtitle);
            sub.setTextColor(isFocused ? 0xBB080B12 : 0x77FFFFFF);
            sub.setTextSize(11);
            item.addView(sub);

            item.setOnClickListener(new OnClickListener() {
                @Override
                public void onClick(View v) {
                    catIdx = index;
                    focusOnItems = true;
                    itemIdx = 0;
                    state.playNavSound(0);
                    renderSettings();
                }
            });

            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = dp(6);
            sidebarList.addView(item, lp);
            catViews.add(item);
        }

        // Detalle de categoría
        detailList.removeAllViews();
        rowViews.clear();
        currentActions.clear();

        String id = CATS[catIdx].id;
        if ("sansui".equals(id)) buildSansuiCat();
        else if ("appearance".equals(id)) buildAppearanceCat();
        else if ("apps".equals(id)) buildAppsCat();
        else if ("sound".equals(id)) buildSoundCat();
        else if ("profiles".equals(id)) buildProfilesCat();
        else if ("system".equals(id)) buildSystemCat();

        if (itemIdx >= currentActions.size()) {
            itemIdx = Math.max(0, currentActions.size() - 1);
        }
        updateRowFocusVisuals();
    }

    private void addSectionHeader(String title) {
        TextView tv = new TextView(ctx);
        tv.setText(title.toUpperCase(Locale.getDefault()));
        tv.setTextColor(0x77FFFFFF);
        tv.setTextSize(10.5f);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        lp.setMargins(dp(4), dp(10), 0, dp(5));
        detailList.addView(tv, lp);
    }

    private void addHeroBox(String title, String subtitle, String badge) {
        LinearLayout box = new LinearLayout(ctx);
        box.setOrientation(LinearLayout.HORIZONTAL);
        box.setGravity(Gravity.CENTER_VERTICAL);
        box.setPadding(dp(18), dp(14), dp(18), dp(14));
        box.setBackground(LauncherState.makeRoundedBg(0x0DFFFFFF, 0x1AFFFFFF, dp(1), dp(14)));

        LinearLayout txt = new LinearLayout(ctx);
        txt.setOrientation(LinearLayout.VERTICAL);

        TextView t = new TextView(ctx);
        t.setText(title);
        t.setTextColor(Color.WHITE);
        t.setTextSize(16);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        txt.addView(t);

        TextView s = new TextView(ctx);
        s.setText(subtitle);
        s.setTextColor(0x99FFFFFF);
        s.setTextSize(12);
        txt.addView(s);

        box.addView(txt, new LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f));

        if (badge != null && !badge.isEmpty()) {
            TextView b = new TextView(ctx);
            b.setText(badge);
            b.setTextColor(0xFF7DD3FC);
            b.setTextSize(11);
            b.setTypeface(Typeface.DEFAULT_BOLD);
            b.setPadding(dp(10), dp(4), dp(10), dp(4));
            b.setBackground(LauncherState.makeRoundedBg(0x2238BDF8, 0, 0, dp(99)));
            box.addView(b);
        }

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(6);
        detailList.addView(box, lp);
    }

    private void addRow(final RowAction action) {
        final int idx = currentActions.size();
        currentActions.add(action);

        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(16), dp(12), dp(16), dp(12));

        LinearLayout left = new LinearLayout(ctx);
        left.setOrientation(LinearLayout.VERTICAL);

        TextView t = new TextView(ctx);
        t.setTag("title");
        t.setText(action.title);
        t.setTextSize(14);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setSingleLine(true);
        t.setEllipsize(TextUtils.TruncateAt.END);
        left.addView(t);

        if (action.desc != null && !action.desc.isEmpty()) {
            TextView d = new TextView(ctx);
            d.setTag("desc");
            d.setText(action.desc);
            d.setTextSize(11.5f);
            d.setSingleLine(true);
            d.setEllipsize(TextUtils.TruncateAt.END);
            left.addView(d);
        }

        row.addView(left, new LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f));

        if (action.isToggle) {
            TextView pill = new TextView(ctx);
            pill.setTag("toggle");
            pill.setText(action.toggleVal ? "ACTIVADO" : "APAGADO");
            pill.setTextSize(10.5f);
            pill.setTypeface(Typeface.DEFAULT_BOLD);
            pill.setPadding(dp(10), dp(4), dp(10), dp(4));
            row.addView(pill);
        } else {
            TextView val = new TextView(ctx);
            val.setTag("val");
            val.setText(action.valueText != null ? action.valueText + "  ›" : "›");
            val.setTextSize(12.5f);
            val.setTypeface(Typeface.DEFAULT_BOLD);
            row.addView(val);
        }

        row.setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View v) {
                focusOnItems = true;
                itemIdx = idx;
                action.onTrigger.run();
            }
        });

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(6);
        detailList.addView(row, lp);
        rowViews.add(row);
    }

    private void updateRowFocusVisuals() {
        for (int i = 0; i < rowViews.size(); i++) {
            View row = rowViews.get(i);
            RowAction act = currentActions.get(i);
            boolean focused = (focusOnItems && i == itemIdx);

            int bg;
            int stroke;
            if (act.isDanger) {
                bg = focused ? 0xFFEF4444 : 0x18EF4444;
                stroke = focused ? 0xFFFCA5A5 : 0x44EF4444;
            } else {
                bg = focused ? Color.WHITE : 0x0BFFFFFF;
                stroke = focused ? Color.WHITE : 0x12FFFFFF;
            }
            row.setBackground(LauncherState.makeRoundedBg(bg, stroke, dp(1), dp(12)));

            TextView t = row.findViewWithTag("title");
            TextView d = row.findViewWithTag("desc");
            TextView val = row.findViewWithTag("val");
            TextView tog = row.findViewWithTag("toggle");

            int mainColor = focused ? (act.isDanger ? Color.WHITE : 0xFF080B12) : Color.WHITE;
            int subColor = focused ? (act.isDanger ? 0xDDFFFFFF : 0xAA080B12) : 0x99FFFFFF;

            if (t != null) t.setTextColor(mainColor);
            if (d != null) d.setTextColor(subColor);
            if (val != null) val.setTextColor(focused ? mainColor : 0xFFCBD5E1);
            if (tog != null) {
                if (act.toggleVal) {
                    tog.setBackground(LauncherState.makeRoundedBg(focused ? 0xFF0284C7 : 0xFF38BDF8, 0, 0, dp(99)));
                    tog.setTextColor(focused ? Color.WHITE : 0xFF06101B);
                } else {
                    tog.setBackground(LauncherState.makeRoundedBg(focused ? 0x22080B12 : 0x1EFFFFFF, 0, 0, dp(99)));
                    tog.setTextColor(focused ? 0xFF080B12 : 0xCCFFFFFF);
                }
            }
        }

        if (focusOnItems && itemIdx >= 0 && itemIdx < rowViews.size()) {
            final View target = rowViews.get(itemIdx);
            detailScroll.post(new Runnable() {
                @Override
                public void run() {
                    int top = target.getTop();
                    int bottom = target.getBottom();
                    int sy = detailScroll.getScrollY();
                    int h = detailScroll.getHeight();
                    if (top < sy) detailScroll.smoothScrollTo(0, Math.max(0, top - dp(12)));
                    else if (bottom > sy + h) detailScroll.smoothScrollTo(0, bottom - h + dp(20));
                }
            });
        }
    }

    /* ================= CATEGORÍAS ================= */
    private void buildSansuiCat() {
        addHeroBox(state.deviceName, "Accesos directos a los menús originales de fábrica (sin quitar funciones)", "Nativo");

        addSectionHeader("Imagen, sonido y entradas");
        addRow(new RowAction("Sonido del televisor", "Modos Cine, Deporte, Música, Estándar y salida de audio", "Abrir", false, false, false, new Runnable() {
            @Override public void run() { state.playNavSound(1); state.openSystemSettings("sound"); }
        }));
        addRow(new RowAction("Imagen y pantalla", "Brillo, HDR y modos de imagen originales del Sansui", "Abrir", false, false, false, new Runnable() {
            @Override public void run() { state.playNavSound(1); state.openSystemSettings("display"); }
        }));
        addRow(new RowAction("Entradas y fuentes (HDMI / TV)", "Cambiar entre HDMI 1, HDMI 2, consola o antena", "Abrir", false, false, false, new Runnable() {
            @Override public void run() { state.playNavSound(1); state.openSystemSettings("inputs"); }
        }));

        addSectionHeader("Red, controles y sistema Google TV");
        addRow(new RowAction("Red e Internet (Wi-Fi)", "Cambiar red Wi-Fi o revisar tu conexión real", "Abrir", false, false, false, new Runnable() {
            @Override public void run() { state.playNavSound(1); state.openSystemSettings("wifi"); }
        }));
        addRow(new RowAction("Controles remotos y Bluetooth", "Vincular controles, audífonos o barras de sonido", "Abrir", false, false, false, new Runnable() {
            @Override public void run() { state.playNavSound(1); state.openSystemSettings("bluetooth"); }
        }));
        addRow(new RowAction("Cuentas oficiales de Google", "Administrar correos sincronizados en tu televisor", "Abrir", false, false, false, new Runnable() {
            @Override public void run() { state.playNavSound(1); state.openSystemSettings("accounts"); }
        }));
        addRow(new RowAction("Todos los ajustes de Android TV", "Abre el menú completo original de tu Sansui", "Abrir", false, false, false, new Runnable() {
            @Override public void run() { state.playNavSound(1); state.openSystemSettings("settings"); }
        }));
    }

    private void buildAppearanceCat() {
        addSectionHeader("Reloj flotante");
        addRow(new RowAction("Mostrar reloj arriba", "Hora central grande sobre el fondo", null, true, state.showClock, false, new Runnable() {
            @Override public void run() {
                state.showClock = !state.showClock;
                state.playNavSound(1);
                state.save();
                notifyVisualChange();
                renderSettings();
            }
        }));
        addRow(new RowAction("Formato de 24 horas", state.clock24h ? "Ejemplo: 20:30" : "Ejemplo: 8:30 PM", null, true, state.clock24h, false, new Runnable() {
            @Override public void run() {
                state.clock24h = !state.clock24h;
                state.playNavSound(1);
                state.save();
                notifyVisualChange();
                renderSettings();
            }
        }));

        addSectionHeader("Estilo PS5");
        addRow(new RowAction("Color del borde al seleccionar app", "Cambia el brillo de la tarjeta seleccionada", state.getGlowLabel(), false, false, false, new Runnable() {
            @Override public void run() {
                state.glowTheme = (state.glowTheme + 1) % LauncherState.GLOW_COLORS.length;
                state.playNavSound(1);
                state.save();
                notifyVisualChange();
                renderSettings();
                toast("Brillo: " + state.getGlowLabel());
            }
        }));
        addRow(new RowAction("Ondas suaves en el fondo", "Desactívalo si prefieres el fondo totalmente quieto", null, true, state.wavesEnabled, false, new Runnable() {
            @Override public void run() {
                state.wavesEnabled = !state.wavesEnabled;
                state.playNavSound(1);
                state.save();
                notifyVisualChange();
                renderSettings();
            }
        }));
    }

    private void buildAppsCat() {
        LauncherState.SystemStats st = state.getSystemStats();
        String freeGb = String.format(Locale.getDefault(), "%.1f GB libres de %.1f GB", st.freeStorageMB / 1024f, st.totalStorageMB / 1024f);
        String ramInfo = "RAM libre: " + st.availRamMB + " MB de " + st.totalRamMB + " MB";
        addHeroBox("Almacenamiento y Memoria", freeGb + "  •  " + ramInfo, null);

        addSectionHeader("Clean Your TV");
        addRow(new RowAction("Limpiar memoria RAM ahora", "Cierra procesos en segundo plano para agilizar el TV", "Ejecutar", false, false, false, new Runnable() {
            @Override public void run() { state.playNavSound(1); openCleanTv(true); }
        }));
        addRow(new RowAction("Optimizar al encender", "Limpia procesos automáticamente al entrar al inicio", null, true, state.autoCleanOnBoot, false, new Runnable() {
            @Override public void run() {
                state.autoCleanOnBoot = !state.autoCleanOnBoot;
                state.playNavSound(1);
                state.save();
                renderSettings();
            }
        }));

        addSectionHeader("Tus apps (ocultar o cambiar el orden)");
        for (final LauncherState.AppItem app : state.allInstalledApps) {
            boolean hidden = state.hiddenPackages.contains(app.packageName);
            String desc = hidden ? "Oculta del inicio  •  OK para mostrar" : "Visible en el inicio  •  OK para ordenar u ocultar";
            addRow(new RowAction(app.name, desc, hidden ? "Oculta" : "Visible", false, false, false, new Runnable() {
                @Override public void run() {
                    state.playNavSound(1);
                    showAppManageDialog(app);
                }
            }));
        }
    }

    private void buildSoundCat() {
        addSectionHeader("Efectos del launcher");
        addRow(new RowAction("Sonidos de navegación estilo PS5", "Tonos suaves al moverte por las apps y menús", null, true, state.soundEnabled, false, new Runnable() {
            @Override public void run() {
                state.soundEnabled = !state.soundEnabled;
                state.save();
                if (state.soundEnabled) state.playNavSound(1);
                renderSettings();
            }
        }));

        addSectionHeader("Audio original del Sansui");
        addRow(new RowAction("Modos de sonido del televisor", "Cine, Deporte, Música, Estándar y salida HDMI/Bluetooth", "Abrir", false, false, false, new Runnable() {
            @Override public void run() { state.playNavSound(1); state.openSystemSettings("sound"); }
        }));
    }

    private void buildProfilesCat() {
        final LauncherState.Profile active = state.getActiveProfile();
        addHeroBox(active.name, active.tag + (active.pin.isEmpty() ? "  •  Sin PIN" : "  •  Protegido con PIN"), "En uso");

        addSectionHeader("Perfil actual");
        addRow(new RowAction("Editar nombre y color", "Cambia el nombre o color de este perfil", active.name, false, false, false, new Runnable() {
            @Override public void run() { state.playNavSound(1); showProfileEditorDialog(active); }
        }));
        addRow(new RowAction("PIN de acceso", active.pin.isEmpty() ? "Sin contraseña al abrir" : "Pide PIN de 4 números", active.pin.isEmpty() ? "Desactivado" : "Activo", false, false, false, new Runnable() {
            @Override public void run() { state.playNavSound(1); showPinEditorDialog(active); }
        }));
        addRow(new RowAction("Preguntar perfil al encender", "Muestra el selector estilo PS5 al iniciar el TV", null, true, state.askProfileOnBoot, false, new Runnable() {
            @Override public void run() {
                state.askProfileOnBoot = !state.askProfileOnBoot;
                state.playNavSound(1);
                state.save();
                renderSettings();
            }
        }));

        addSectionHeader("Todos los perfiles");
        for (final LauncherState.Profile p : state.profiles) {
            boolean isCurrent = p.id.equals(active.id);
            addRow(new RowAction(
                    p.name + (isCurrent ? " (En uso)" : ""),
                    p.tag + (p.pin.isEmpty() ? "" : "  •  Con PIN"),
                    isCurrent ? "Editar" : "Gestionar",
                    false, false, false,
                    new Runnable() {
                        @Override public void run() {
                            state.playNavSound(1);
                            if (p.id.equals(state.activeProfileId)) showProfileEditorDialog(p);
                            else showOtherProfileDialog(p);
                        }
                    }
            ));
        }

        addRow(new RowAction("+ Agregar nuevo perfil", "Crea otro perfil separado para alguien más", "Crear", false, false, false, new Runnable() {
            @Override public void run() { state.playNavSound(1); showCreateProfileDialog(); }
        }));
    }

    private void buildSystemCat() {
        addSectionHeader("Información");
        addRow(new RowAction("Nombre del televisor", "Nombre que aparece en tu launcher", state.deviceName, false, false, false, new Runnable() {
            @Override public void run() { state.playNavSound(1); showDeviceNameDialog(); }
        }));
        addRow(new RowAction("Versión", "Clean Your TV Nativo (sin navegador web)", "v4.0 Nativo", false, false, false, new Runnable() {
            @Override public void run() { toast("Clean Your TV v4.0 Nativo"); }
        }));

        addSectionHeader("Mantenimiento");
        addRow(new RowAction("Restablecer launcher", "Devuelve perfiles y diseño al estado original (no borra nada del TV)", "Restablecer", false, false, true, new Runnable() {
            @Override public void run() { state.playNavSound(1); showResetDialog(); }
        }));
    }

    /* ================= DIÁLOGOS NATIVOS (COMPATIBLES CON TECLADO DE TV) ================= */
    private void showAppManageDialog(final LauncherState.AppItem app) {
        final boolean hidden = state.hiddenPackages.contains(app.packageName);
        String[] opts = hidden
                ? new String[]{"Mostrar en el inicio", "Información y caché en Android TV"}
                : new String[]{"Mover a la izquierda (más al principio)", "Mover a la derecha", "Ocultar del inicio", "Información y caché en Android TV"};

        new AlertDialog.Builder(ctx, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle(app.name)
                .setItems(opts, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        if (hidden) {
                            if (which == 0) {
                                state.toggleHidden(app.packageName);
                                notifyVisualChange();
                                renderSettings();
                                toast(app.name + " ahora visible");
                            } else {
                                state.openAppInfo(app.packageName);
                            }
                        } else {
                            if (which == 0) {
                                state.moveApp(app.packageName, -1);
                                notifyVisualChange();
                                renderSettings();
                                toast("Movida hacia el principio");
                            } else if (which == 1) {
                                state.moveApp(app.packageName, 1);
                                notifyVisualChange();
                                renderSettings();
                                toast("Movida a la derecha");
                            } else if (which == 2) {
                                state.toggleHidden(app.packageName);
                                notifyVisualChange();
                                renderSettings();
                                toast(app.name + " ocultada");
                            } else {
                                state.openAppInfo(app.packageName);
                            }
                        }
                    }
                })
                .show();
    }

    private void showProfileEditorDialog(final LauncherState.Profile p) {
        final EditText input = new EditText(ctx);
        input.setText(p.name);
        input.setHint("Nombre del perfil");
        input.setSingleLine(true);
        input.setFilters(new InputFilter[]{new InputFilter.LengthFilter(16)});

        new AlertDialog.Builder(ctx, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle("Editar perfil")
                .setView(input)
                .setPositiveButton("Guardar", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                        String n = input.getText().toString().trim();
                        if (!n.isEmpty()) {
                            p.name = n;
                            state.save();
                            notifyVisualChange();
                            renderSettings();
                            toast("Perfil actualizado");
                        }
                    }
                })
                .setNeutralButton("Cambiar color", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                        p.colorIndex = (p.colorIndex + 1) % LauncherState.AVATAR_START.length;
                        state.save();
                        notifyVisualChange();
                        renderSettings();
                        toast("Color del avatar cambiado");
                    }
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private void showPinEditorDialog(final LauncherState.Profile p) {
        final EditText input = new EditText(ctx);
        input.setHint("4 números (vacío para quitar)");
        input.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        input.setFilters(new InputFilter[]{new InputFilter.LengthFilter(4)});
        input.setText(p.pin);

        new AlertDialog.Builder(ctx, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle("PIN de " + p.name)
                .setView(input)
                .setPositiveButton("Guardar", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                        String val = input.getText().toString().trim();
                        if (!val.isEmpty() && val.length() != 4) {
                            toast("El PIN debe tener 4 números");
                            return;
                        }
                        p.pin = val;
                        state.save();
                        renderSettings();
                        toast(val.isEmpty() ? "PIN eliminado" : "PIN activado");
                    }
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private void showOtherProfileDialog(final LauncherState.Profile p) {
        String[] opts = {"Cambiar a este perfil ahora", "Editar nombre o color", "Configurar PIN", "Eliminar perfil"};
        new AlertDialog.Builder(ctx, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle("Perfil: " + p.name)
                .setItems(opts, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int which) {
                        if (which == 0) {
                            state.activeProfileId = p.id;
                            state.save();
                            notifyVisualChange();
                            closeAll(true);
                            toast("Cambiado a " + p.name);
                        } else if (which == 1) {
                            showProfileEditorDialog(p);
                        } else if (which == 2) {
                            showPinEditorDialog(p);
                        } else if (which == 3) {
                            if (state.profiles.size() <= 1) {
                                toast("Debe quedar al menos un perfil");
                                return;
                            }
                            state.profiles.remove(p);
                            state.save();
                            renderSettings();
                            toast("Perfil eliminado");
                        }
                    }
                })
                .show();
    }

    public void showCreateProfileDialog() {
        final EditText input = new EditText(ctx);
        input.setHint("Nombre (ej: Mamá, Juegos, Sala...)");
        input.setSingleLine(true);
        input.setFilters(new InputFilter[]{new InputFilter.LengthFilter(16)});

        new AlertDialog.Builder(ctx, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle("Nuevo perfil")
                .setView(input)
                .setPositiveButton("Crear", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                        String n = input.getText().toString().trim();
                        if (n.isEmpty()) return;
                        LauncherState.Profile np = new LauncherState.Profile(
                                "p_" + System.currentTimeMillis(), n, "Perfil del TV", "", state.profiles.size()
                        );
                        state.profiles.add(np);
                        state.save();
                        notifyVisualChange();
                        if (isSettingsOpen) renderSettings();
                        toast("Perfil \"" + n + "\" creado");
                    }
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private void showDeviceNameDialog() {
        final EditText input = new EditText(ctx);
        input.setText(state.deviceName);
        input.setSingleLine(true);
        input.setFilters(new InputFilter[]{new InputFilter.LengthFilter(26)});

        new AlertDialog.Builder(ctx, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle("Nombre del televisor")
                .setView(input)
                .setPositiveButton("Guardar", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                        String n = input.getText().toString().trim();
                        if (!n.isEmpty()) {
                            state.deviceName = n;
                            state.save();
                            renderSettings();
                            toast("Nombre actualizado");
                        }
                    }
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private void showResetDialog() {
        new AlertDialog.Builder(ctx, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle("¿Restablecer launcher?")
                .setMessage("Solo reinicia los perfiles y opciones del launcher. Tus apps y ajustes del Sansui quedan intactos.")
                .setPositiveButton("Sí, restablecer", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                        state.resetToDefaults();
                        closeAll(false);
                        if (listener != null) listener.onReturnToProfiles();
                        toast("Launcher restablecido");
                    }
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    /* ================= CONTROL REMOTO ================= */
    public boolean handleKeyDown(int keyCode) {
        if (!isOpen()) return false;

        if (isCleanOpen) {
            if (keyCode == KeyEvent.KEYCODE_BACK
                    || keyCode == KeyEvent.KEYCODE_DPAD_CENTER
                    || keyCode == KeyEvent.KEYCODE_ENTER) {
                closeCleanTv();
                return true;
            }
            return true;
        }

        if (keyCode == KeyEvent.KEYCODE_BACK) {
            if (focusOnItems) {
                focusOnItems = false;
                state.playNavSound(2);
                renderSettings();
            } else {
                state.playNavSound(2);
                closeAll(true);
            }
            return true;
        }

        if (!focusOnItems) {
            if (keyCode == KeyEvent.KEYCODE_DPAD_DOWN) {
                catIdx = (catIdx + 1) % CATS.length;
                itemIdx = 0;
                state.playNavSound(0);
                renderSettings();
                return true;
            } else if (keyCode == KeyEvent.KEYCODE_DPAD_UP) {
                catIdx = (catIdx - 1 + CATS.length) % CATS.length;
                itemIdx = 0;
                state.playNavSound(0);
                renderSettings();
                return true;
            } else if (keyCode == KeyEvent.KEYCODE_DPAD_RIGHT
                    || keyCode == KeyEvent.KEYCODE_DPAD_CENTER
                    || keyCode == KeyEvent.KEYCODE_ENTER) {
                if (!currentActions.isEmpty()) {
                    focusOnItems = true;
                    itemIdx = 0;
                    state.playNavSound(1);
                    renderSettings();
                }
                return true;
            }
        } else {
            if (keyCode == KeyEvent.KEYCODE_DPAD_DOWN && !currentActions.isEmpty()) {
                itemIdx = (itemIdx + 1) % currentActions.size();
                state.playNavSound(0);
                updateRowFocusVisuals();
                return true;
            } else if (keyCode == KeyEvent.KEYCODE_DPAD_UP && !currentActions.isEmpty()) {
                itemIdx = (itemIdx - 1 + currentActions.size()) % currentActions.size();
                state.playNavSound(0);
                updateRowFocusVisuals();
                return true;
            } else if (keyCode == KeyEvent.KEYCODE_DPAD_LEFT) {
                focusOnItems = false;
                state.playNavSound(2);
                renderSettings();
                return true;
            } else if ((keyCode == KeyEvent.KEYCODE_DPAD_CENTER || keyCode == KeyEvent.KEYCODE_ENTER)
                    && itemIdx >= 0 && itemIdx < currentActions.size()) {
                currentActions.get(itemIdx).onTrigger.run();
                return true;
            }
        }
        return true;
    }

    private void notifyVisualChange() {
        if (listener != null) listener.onVisualSettingsChanged();
    }

    private void toast(String msg) {
        if (listener != null) listener.onShowToast(msg);
    }
}
