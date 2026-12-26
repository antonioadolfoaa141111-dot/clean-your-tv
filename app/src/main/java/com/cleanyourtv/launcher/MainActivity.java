package com.cleanyourtv.launcher;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.InputFilter;
import android.text.InputType;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MainActivity extends Activity implements SettingsOverlay.Listener {

    private static final int MODE_ACCOUNTS = 0;
    private static final int MODE_HOME = 1;

    private static final int ZONE_APPS = 0;
    private static final int ZONE_NAV = 1;

    private static final String[] NAV_IDS = {
            "home", "clean", "inputs", "wifi", "search", "settings", "account"
    };
    private static final String[] NAV_LABELS = {
            "Inicio", "Clean TV", "Entradas", "Wi-Fi", "Buscar", "Ajustes", ""
    };

    private LauncherState state;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final DecelerateInterpolator ps5Ease = new DecelerateInterpolator(2.2f);

    // Raíz y capas principales
    private FrameLayout rootLayout;
    private Ps5BackgroundView bgView;
    private FrameLayout homeLayer;
    private FrameLayout accountsLayer;
    private SettingsOverlay settingsOverlay;

    // Pantalla de cuentas
    private TextView accountsClockTv;
    private LinearLayout profilesRow;
    private final List<View> profileViews = new ArrayList<>();
    private int profileFocusIdx = 0;

    // Pantalla principal (Home)
    private TextView mainClockTv;
    private LinearLayout navBarRow;
    private final List<View> navViews = new ArrayList<>();
    private TextView miniAvatarTv;
    private TextView miniNameTv;

    private FrameLayout carouselViewport;
    private LinearLayout appsTrack;
    private final List<View> appCardViews = new ArrayList<>();
    private List<LauncherState.AppItem> visibleApps = new ArrayList<>();

    private LinearLayout activeMetaBox;
    private TextView activeTitleTv;
    private TextView activeSubTv;

    // Toast nativo arriba a la derecha
    private TextView toastTv;
    private Runnable hideToastRunnable;

    // Estado de navegación
    private int screenMode = MODE_ACCOUNTS;
    private int focusZone = ZONE_APPS;
    private int selectedAppIdx = 0;
    private int navFocusIdx = 0;
    private long lastBackPressMs = 0;

    private final Runnable clockTicker = new Runnable() {
        @Override
        public void run() {
            updateClocks();
            handler.postDelayed(this, 1000);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        enableFullscreen();

        state = new LauncherState(this);

        rootLayout = new FrameLayout(this);
        rootLayout.setBackgroundColor(0xFF06080D);
        rootLayout.setClipChildren(false);
        rootLayout.setClipToPadding(false);

        // 1. Fondo nativo estilo PS5
        bgView = new Ps5BackgroundView(this);
        rootLayout.addView(bgView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        // 2. Interfaz principal (Home)
        buildHomeLayer();
        rootLayout.addView(homeLayer, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        // 3. Pantalla de perfiles estilo PS5
        buildAccountsLayer();
        rootLayout.addView(accountsLayer, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        // 4. Overlay de Configuración y Clean Your TV
        settingsOverlay = new SettingsOverlay(this, state, this);
        rootLayout.addView(settingsOverlay, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        // 5. Toast flotante
        buildToastView();
        rootLayout.addView(toastTv);

        setContentView(rootLayout);

        // Arranque inicial
        applyVisualSettings();
        rebuildAppsCarousel(true);
        renderProfiles();

        if (state.askProfileOnBoot) {
            showAccountsScreen();
        } else {
            enterHomeWithProfile(state.getActiveProfile());
        }

        handler.post(clockTicker);
    }

    @Override
    protected void onResume() {
        super.onResume();
        enableFullscreen();
        if (bgView != null && !settingsOverlay.isOpen()) {
            bgView.setPaused(false);
        }
        // Actualizar lista por si instalaste o desinstalaste alguna app
        int prevCount = state.allInstalledApps.size();
        state.reloadApps();
        if (state.allInstalledApps.size() != prevCount) {
            rebuildAppsCarousel(true);
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (bgView != null) bgView.setPaused(true);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        handler.removeCallbacks(clockTicker);
        if (hideToastRunnable != null) handler.removeCallbacks(hideToastRunnable);
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) enableFullscreen();
    }

    private void enableFullscreen() {
        View decor = getWindow().getDecorView();
        decor.setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                        | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                        | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_FULLSCREEN
        );
    }

    private int dp(int v) {
        return state.dp(v);
    }

    /* =========================================================
       1. CONSTRUCCIÓN DE LA PANTALLA PRINCIPAL (HOME PS5)
    ========================================================= */
    private void buildHomeLayer() {
        homeLayer = new FrameLayout(this);
        homeLayer.setClipChildren(false);
        homeLayer.setClipToPadding(false);

        // Reloj flotante central (estilo Liquid Glass suave, sin cápsula)
        mainClockTv = new TextView(this);
        mainClockTv.setTextColor(0x55FFFFFF);
        mainClockTv.setTextSize(46);
        mainClockTv.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        mainClockTv.setShadowLayer(12f, 0f, 4f, 0x77000000);
        mainClockTv.setGravity(Gravity.CENTER);
        FrameLayout.LayoutParams clockLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        clockLp.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
        clockLp.topMargin = dp(34);
        homeLayer.addView(mainClockTv, clockLp);

        // Bloque inferior (Barra de navegación + Carrusel + Título)
        LinearLayout lower = new LinearLayout(this);
        lower.setOrientation(LinearLayout.VERTICAL);
        lower.setClipChildren(false);
        lower.setClipToPadding(false);

        // Barra superior de accesos rápidos (encaja perfecto en 960dp sin cortar nada)
        navBarRow = new LinearLayout(this);
        navBarRow.setOrientation(LinearLayout.HORIZONTAL);
        navBarRow.setGravity(Gravity.CENTER_VERTICAL);
        navBarRow.setPadding(dp(44), 0, dp(44), dp(8));
        buildNavBarItems();
        lower.addView(navBarRow, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // Contenedor del carrusel con altura extra para que el zoom nunca se recorte
        carouselViewport = new FrameLayout(this);
        carouselViewport.setClipChildren(false);
        carouselViewport.setClipToPadding(false);
        carouselViewport.setPadding(dp(44), dp(18), dp(44), dp(18));

        appsTrack = new LinearLayout(this);
        appsTrack.setOrientation(LinearLayout.HORIZONTAL);
        appsTrack.setGravity(Gravity.CENTER_VERTICAL);
        appsTrack.setClipChildren(false);
        appsTrack.setClipToPadding(false);

        FrameLayout.LayoutParams trackLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        trackLp.gravity = Gravity.CENTER_VERTICAL | Gravity.START;
        carouselViewport.addView(appsTrack, trackLp);

        lower.addView(carouselViewport, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(148)));

        // Metadatos debajo de la app seleccionada
        FrameLayout metaWrap = new FrameLayout(this);
        metaWrap.setPadding(dp(44), dp(2), dp(44), 0);

        activeMetaBox = new LinearLayout(this);
        activeMetaBox.setOrientation(LinearLayout.VERTICAL);

        LinearLayout titleRow = new LinearLayout(this);
        titleRow.setOrientation(LinearLayout.HORIZONTAL);
        titleRow.setGravity(Gravity.CENTER_VERTICAL);

        TextView badge = new TextView(this);
        badge.setText("TV");
        badge.setTextColor(0xFF06080D);
        badge.setTextSize(10.5f);
        badge.setTypeface(Typeface.DEFAULT_BOLD);
        badge.setPadding(dp(7), dp(2), dp(7), dp(2));
        badge.setBackground(LauncherState.makeRoundedBg(0xF5FFFFFF, 0, 0, dp(4)));
        LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        bLp.rightMargin = dp(10);
        titleRow.addView(badge, bLp);

        activeTitleTv = new TextView(this);
        activeTitleTv.setTextColor(Color.WHITE);
        activeTitleTv.setTextSize(22);
        activeTitleTv.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        activeTitleTv.setShadowLayer(8f, 0f, 2f, 0xAA000000);
        activeTitleTv.setSingleLine(true);
        activeTitleTv.setEllipsize(TextUtils.TruncateAt.END);
        titleRow.addView(activeTitleTv);

        activeMetaBox.addView(titleRow);

        activeSubTv = new TextView(this);
        activeSubTv.setText("Presiona OK para abrir  •  ↑ Menú superior");
        activeSubTv.setTextColor(0xAAFFFFFF);
        activeSubTv.setTextSize(12);
        LinearLayout.LayoutParams subLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        subLp.topMargin = dp(2);
        activeMetaBox.addView(activeSubTv, subLp);

        metaWrap.addView(activeMetaBox, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        lower.addView(metaWrap, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(54)));

        FrameLayout.LayoutParams lowerLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lowerLp.gravity = Gravity.BOTTOM;
        lowerLp.bottomMargin = dp(26);
        homeLayer.addView(lower, lowerLp);
    }

    private void buildNavBarItems() {
        navBarRow.removeAllViews();
        navViews.clear();

        for (int i = 0; i < NAV_IDS.length; i++) {
            final int idx = i;
            String id = NAV_IDS[i];

            if ("account".equals(id)) {
                // Separador elástico para empujar el perfil limpio a la derecha
                View spacer = new View(this);
                navBarRow.addView(spacer, new LinearLayout.LayoutParams(0, dp(1), 1f));

                LinearLayout pill = new LinearLayout(this);
                pill.setOrientation(LinearLayout.HORIZONTAL);
                pill.setGravity(Gravity.CENTER_VERTICAL);
                pill.setPadding(dp(4), dp(3), dp(12), dp(3));

                miniAvatarTv = new TextView(this);
                miniAvatarTv.setTextColor(Color.WHITE);
                miniAvatarTv.setTextSize(12);
                miniAvatarTv.setTypeface(Typeface.DEFAULT_BOLD);
                miniAvatarTv.setGravity(Gravity.CENTER);
                LinearLayout.LayoutParams avLp = new LinearLayout.LayoutParams(dp(24), dp(24));
                avLp.rightMargin = dp(7);
                pill.addView(miniAvatarTv, avLp);

                miniNameTv = new TextView(this);
                miniNameTv.setTextSize(13);
                miniNameTv.setTypeface(Typeface.DEFAULT_BOLD);
                miniNameTv.setSingleLine(true);
                miniNameTv.setMaxWidth(dp(100));
                miniNameTv.setEllipsize(TextUtils.TruncateAt.END);
                pill.addView(miniNameTv);

                pill.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        navFocusIdx = idx;
                        triggerNavItem(idx);
                    }
                });

                navBarRow.addView(pill);
                navViews.add(pill);
            } else {
                TextView btn = new TextView(this);
                btn.setText(NAV_LABELS[i]);
                btn.setTextSize(13.5f);
                btn.setTypeface(Typeface.DEFAULT_BOLD);
                btn.setPadding(dp(13), dp(6), dp(13), dp(6));
                btn.setSingleLine(true);

                btn.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        navFocusIdx = idx;
                        triggerNavItem(idx);
                    }
                });

                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                lp.rightMargin = dp(8);
                navBarRow.addView(btn, lp);
                navViews.add(btn);
            }
        }
    }

    /* =========================================================
       2. CONSTRUCCIÓN DE LA PANTALLA DE PERFILES (SAFE AREA TV)
    ========================================================= */
    private void buildAccountsLayer() {
        accountsLayer = new FrameLayout(this);
        accountsLayer.setBackground(LauncherState.makeGradientBg(0xFF0E1420, 0xFF05070B, 0));

        // Reloj arriba a la derecha con margen seguro (nunca se corta)
        accountsClockTv = new TextView(this);
        accountsClockTv.setTextColor(0xCCFFFFFF);
        accountsClockTv.setTextSize(17);
        accountsClockTv.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        FrameLayout.LayoutParams acLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        acLp.gravity = Gravity.TOP | Gravity.END;
        acLp.topMargin = dp(26);
        acLp.rightMargin = dp(44);
        accountsLayer.addView(accountsClockTv, acLp);

        // Contenido centrado
        LinearLayout centerBox = new LinearLayout(this);
        centerBox.setOrientation(LinearLayout.VERTICAL);
        centerBox.setGravity(Gravity.CENTER_HORIZONTAL);
        centerBox.setPadding(dp(40), dp(20), dp(40), dp(20));

        TextView heading = new TextView(this);
        heading.setText("Bienvenido de nuevo");
        heading.setTextColor(Color.WHITE);
        heading.setTextSize(30);
        heading.setTypeface(Typeface.create("sans-serif-light", Typeface.NORMAL));
        centerBox.addView(heading);

        TextView sub = new TextView(this);
        sub.setText("¿Quién va a usar el televisor?");
        sub.setTextColor(0x99FFFFFF);
        sub.setTextSize(14);
        LinearLayout.LayoutParams subLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        subLp.topMargin = dp(6);
        subLp.bottomMargin = dp(32);
        centerBox.addView(sub, subLp);

        HorizontalScrollView scroll = new HorizontalScrollView(this);
        scroll.setHorizontalScrollBarEnabled(false);
        scroll.setClipChildren(false);
        scroll.setClipToPadding(false);

        profilesRow = new LinearLayout(this);
        profilesRow.setOrientation(LinearLayout.HORIZONTAL);
        profilesRow.setGravity(Gravity.CENTER);
        profilesRow.setPadding(dp(16), dp(14), dp(16), dp(14));
        profilesRow.setClipChildren(false);
        scroll.addView(profilesRow);

        centerBox.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        FrameLayout.LayoutParams cLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cLp.gravity = Gravity.CENTER;
        accountsLayer.addView(centerBox, cLp);

        // Ayuda abajo a la derecha con margen seguro
        TextView hint = new TextView(this);
        hint.setText("← → Elegir perfil   •   OK Entrar");
        hint.setTextColor(0x99FFFFFF);
        hint.setTextSize(12.5f);
        FrameLayout.LayoutParams hLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hLp.gravity = Gravity.BOTTOM | Gravity.END;
        hLp.bottomMargin = dp(24);
        hLp.rightMargin = dp(44);
        accountsLayer.addView(hint, hLp);
    }

    private void buildToastView() {
        toastTv = new TextView(this);
        toastTv.setTextColor(Color.WHITE);
        toastTv.setTextSize(13);
        toastTv.setTypeface(Typeface.DEFAULT_BOLD);
        toastTv.setPadding(dp(16), dp(10), dp(16), dp(10));
        toastTv.setBackground(LauncherState.makeRoundedBg(0xF0121824, 0x33FFFFFF, dp(1), dp(12)));
        toastTv.setVisibility(View.GONE);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.gravity = Gravity.TOP | Gravity.END;
        lp.topMargin = dp(24);
        lp.rightMargin = dp(44);
        toastTv.setLayoutParams(lp);
    }

    /* =========================================================
       3. LÓGICA DE PERFILES Y RELOJ
    ========================================================= */
    private void updateClocks() {
        String pattern = state.clock24h ? "HH:mm" : "h:mm a";
        String text = new SimpleDateFormat(pattern, Locale.getDefault()).format(new Date()).toUpperCase(Locale.getDefault());
        mainClockTv.setText(text);
        accountsClockTv.setText(text);
    }

    private void applyVisualSettings() {
        mainClockTv.setVisibility(state.showClock ? View.VISIBLE : View.INVISIBLE);
        bgView.setWavesEnabled(state.wavesEnabled);

        LauncherState.Profile p = state.getActiveProfile();
        if (miniAvatarTv != null && miniNameTv != null) {
            miniAvatarTv.setText(p.getInitial());
            miniAvatarTv.setBackground(LauncherState.makeGradientBg(
                    LauncherState.AVATAR_START[p.colorIndex],
                    LauncherState.AVATAR_END[p.colorIndex],
                    dp(99)
            ));
            miniNameTv.setText(p.name);
        }

        updateClocks();
        updateNavFocusVisuals();
        updateCarouselVisuals(true);
    }

    private void renderProfiles() {
        profilesRow.removeAllViews();
        profileViews.clear();

        int total = state.profiles.size() + 1;
        if (profileFocusIdx >= total) profileFocusIdx = 0;

        for (int i = 0; i < total; i++) {
            final int idx = i;
            boolean isAdd = (i == state.profiles.size());
            LauncherState.Profile prof = isAdd ? null : state.profiles.get(i);

            LinearLayout item = new LinearLayout(this);
            item.setOrientation(LinearLayout.VERTICAL);
            item.setGravity(Gravity.CENTER_HORIZONTAL);
            item.setClipChildren(false);

            FrameLayout ring = new FrameLayout(this);
            ring.setTag("ring");
            ring.setPadding(dp(4), dp(4), dp(4), dp(4));

            TextView avatar = new TextView(this);
            avatar.setText(isAdd ? "+" : prof.getInitial());
            avatar.setTextColor(Color.WHITE);
            avatar.setTextSize(34);
            avatar.setTypeface(Typeface.DEFAULT_BOLD);
            avatar.setGravity(Gravity.CENTER);
            if (isAdd) {
                avatar.setBackground(LauncherState.makeRoundedBg(0x18FFFFFF, 0x33FFFFFF, dp(1), dp(99)));
            } else {
                avatar.setBackground(LauncherState.makeGradientBg(
                        LauncherState.AVATAR_START[prof.colorIndex],
                        LauncherState.AVATAR_END[prof.colorIndex],
                        dp(99)
                ));
            }
            ring.addView(avatar, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

            LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(dp(96), dp(96));
            rLp.bottomMargin = dp(10);
            item.addView(ring, rLp);

            TextView nameTv = new TextView(this);
            nameTv.setText(isAdd ? "Agregar perfil" : prof.name);
            nameTv.setTextColor(Color.WHITE);
            nameTv.setTextSize(15);
            nameTv.setTypeface(Typeface.DEFAULT_BOLD);
            item.addView(nameTv);

            TextView tagTv = new TextView(this);
            tagTv.setText(isAdd ? "Nuevo perfil" : (prof.pin.isEmpty() ? prof.tag : prof.tag + " • PIN"));
            tagTv.setTextColor(0x99FFFFFF);
            tagTv.setTextSize(11.5f);
            item.addView(tagTv);

            item.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    profileFocusIdx = idx;
                    confirmProfile();
                }
            });

            LinearLayout.LayoutParams itemLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            itemLp.setMargins(dp(16), 0, dp(16), 0);
            profilesRow.addView(item, itemLp);
            profileViews.add(item);
        }

        updateProfileFocusVisuals();
    }

    private void updateProfileFocusVisuals() {
        for (int i = 0; i < profileViews.size(); i++) {
            View item = profileViews.get(i);
            boolean focused = (i == profileFocusIdx);
            View ring = item.findViewWithTag("ring");

            if (ring != null) {
                ring.setBackground(LauncherState.makeRoundedBg(
                        Color.TRANSPARENT,
                        focused ? Color.WHITE : Color.TRANSPARENT,
                        dp(3),
                        dp(99)
                ));
            }
            item.animate()
                    .scaleX(focused ? 1.12f : 0.96f)
                    .scaleY(focused ? 1.12f : 0.96f)
                    .alpha(focused ? 1f : 0.6f)
                    .setDuration(180)
                    .setInterpolator(ps5Ease)
                    .start();
        }
    }

    private void confirmProfile() {
        state.playNavSound(1);
        if (profileFocusIdx >= state.profiles.size()) {
            settingsOverlay.showCreateProfileDialog();
            return;
        }
        final LauncherState.Profile chosen = state.profiles.get(profileFocusIdx);
        if (!chosen.pin.isEmpty()) {
            askPinForProfile(chosen);
        } else {
            enterHomeWithProfile(chosen);
        }
    }

    private void askPinForProfile(final LauncherState.Profile profile) {
        final EditText input = new EditText(this);
        input.setHint("PIN de 4 números");
        input.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        input.setFilters(new InputFilter[]{new InputFilter.LengthFilter(4)});

        new AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle("PIN de " + profile.name)
                .setView(input)
                .setPositiveButton("Entrar", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                        if (profile.pin.equals(input.getText().toString().trim())) {
                            enterHomeWithProfile(profile);
                        } else {
                            state.playNavSound(2);
                            showToast("PIN incorrecto");
                        }
                    }
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private void showAccountsScreen() {
        screenMode = MODE_ACCOUNTS;
        accountsLayer.setVisibility(View.VISIBLE);
        accountsLayer.setAlpha(1f);
        homeLayer.setVisibility(View.INVISIBLE);

        profileFocusIdx = 0;
        for (int i = 0; i < state.profiles.size(); i++) {
            if (state.profiles.get(i).id.equals(state.activeProfileId)) {
                profileFocusIdx = i;
                break;
            }
        }
        renderProfiles();
    }

    private void enterHomeWithProfile(LauncherState.Profile profile) {
        state.activeProfileId = profile.id;
        state.save();
        applyVisualSettings();

        screenMode = MODE_HOME;
        focusZone = ZONE_APPS;
        homeLayer.setVisibility(View.VISIBLE);
        accountsLayer.animate().alpha(0f).setDuration(220).withEndAction(new Runnable() {
            @Override
            public void run() {
                accountsLayer.setVisibility(View.GONE);
            }
        }).start();

        updateNavFocusVisuals();
        updateCarouselVisuals(true);

        if (state.autoCleanOnBoot) {
            new Thread(new Runnable() {
                @Override
                public void run() {
                    state.cleanTV();
                    handler.post(new Runnable() {
                        @Override
                        public void run() {
                            showToast("Clean TV optimizó la memoria al iniciar");
                        }
                    });
                }
            }).start();
        }
    }

    /* =========================================================
       4. CARRUSEL NATIVO A 60 FPS Y NAVEGACIÓN SUPERIOR
    ========================================================= */
    private void rebuildAppsCarousel(boolean instant) {
        visibleApps = state.getVisibleApps();
        appsTrack.removeAllViews();
        appCardViews.clear();

        if (selectedAppIdx >= visibleApps.size()) {
            selectedAppIdx = Math.max(0, visibleApps.size() - 1);
        }

        int cardSize = dp(88);
        int gap = dp(18);

        for (int i = 0; i < visibleApps.size(); i++) {
            final int idx = i;
            LauncherState.AppItem app = visibleApps.get(i);

            FrameLayout card = new FrameLayout(this);
            card.setPadding(dp(12), dp(12), dp(12), dp(12));
            card.setElevation(dp(4));

            ImageView iconView = new ImageView(this);
            iconView.setImageDrawable(app.icon);
            iconView.setScaleType(ImageView.ScaleType.FIT_CENTER);
            card.addView(iconView, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

            card.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    focusZone = ZONE_APPS;
                    if (selectedAppIdx == idx) {
                        launchSelectedApp();
                    } else {
                        selectedAppIdx = idx;
                        state.playNavSound(0);
                        updateNavFocusVisuals();
                        updateCarouselVisuals(false);
                    }
                }
            });

            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(cardSize, cardSize);
            lp.rightMargin = gap;
            appsTrack.addView(card, lp);
            appCardViews.add(card);
        }

        updateCarouselVisuals(instant);
    }

    private void updateCarouselVisuals(boolean instant) {
        if (visibleApps.isEmpty()) {
            activeTitleTv.setText("Sin apps visibles");
            return;
        }
        if (selectedAppIdx >= visibleApps.size()) selectedAppIdx = visibleApps.size() - 1;
        if (selectedAppIdx < 0) selectedAppIdx = 0;

        int glowColor = state.getGlowColor();
        boolean appsFocused = (focusZone == ZONE_APPS);

        for (int i = 0; i < appCardViews.size(); i++) {
            View card = appCardViews.get(i);
            boolean selected = (i == selectedAppIdx);

            int bgColor = selected ? 0xFF1A2232 : 0xCC121722;
            int strokeColor = selected ? (appsFocused ? glowColor : 0x66FFFFFF) : 0x1FFFFFFF;
            int strokeW = selected ? dp(3) : dp(1);
            card.setBackground(LauncherState.makeRoundedBg(bgColor, strokeColor, strokeW, dp(18)));

            float targetScale = selected ? (appsFocused ? 1.20f : 1.10f) : 0.96f;
            float targetAlpha = selected ? 1.0f : 0.80f;
            card.setElevation(selected ? dp(12) : dp(3));
            card.setTranslationZ(selected ? dp(8) : 0f);

            if (instant) {
                card.setScaleX(targetScale);
                card.setScaleY(targetScale);
                card.setAlpha(targetAlpha);
            } else {
                card.animate()
                        .scaleX(targetScale)
                        .scaleY(targetScale)
                        .alpha(targetAlpha)
                        .setDuration(190)
                        .setInterpolator(ps5Ease)
                        .start();
            }
        }

        // Desplazamiento exacto estilo PS5 (anclado en la posición 1)
        int stepPx = dp(88 + 18);
        int anchor = 1;
        int shiftCount = Math.max(0, selectedAppIdx - anchor);
        float targetX = -(shiftCount * stepPx);

        int visualSlot = Math.min(selectedAppIdx, anchor);
        float metaX = visualSlot * stepPx;

        if (instant) {
            appsTrack.setTranslationX(targetX);
            activeMetaBox.setTranslationX(metaX);
        } else {
            appsTrack.animate()
                    .translationX(targetX)
                    .setDuration(220)
                    .setInterpolator(ps5Ease)
                    .start();
            activeMetaBox.animate()
                    .translationX(metaX)
                    .setDuration(220)
                    .setInterpolator(ps5Ease)
                    .start();
        }

        LauncherState.AppItem current = visibleApps.get(selectedAppIdx);
        activeTitleTv.setText(current.name);
        bgView.setAmbientColor(current.accentColor);
    }

    private void updateNavFocusVisuals() {
        boolean navFocused = (focusZone == ZONE_NAV);

        for (int i = 0; i < navViews.size(); i++) {
            View v = navViews.get(i);
            String id = NAV_IDS[i];
            boolean isFocused = (navFocused && i == navFocusIdx);
            boolean isHomeTab = "home".equals(id);

            if ("account".equals(id)) {
                int bg = isFocused ? Color.WHITE : 0x1AFFFFFF;
                int stroke = isFocused ? Color.WHITE : 0x33FFFFFF;
                v.setBackground(LauncherState.makeRoundedBg(bg, stroke, dp(1), dp(99)));
                if (miniNameTv != null) {
                    miniNameTv.setTextColor(isFocused ? 0xFF06080D : Color.WHITE);
                }
            } else {
                TextView tv = (TextView) v;
                int bg = isFocused ? Color.WHITE : (isHomeTab ? 0x22FFFFFF : Color.TRANSPARENT);
                int stroke = isFocused ? Color.WHITE : (isHomeTab ? 0x44FFFFFF : Color.TRANSPARENT);
                tv.setBackground(LauncherState.makeRoundedBg(bg, stroke, dp(1), dp(99)));

                if (isFocused) {
                    tv.setTextColor(0xFF06080D);
                } else if ("clean".equals(id)) {
                    tv.setTextColor(0xFF7DD3FC);
                } else if (isHomeTab) {
                    tv.setTextColor(Color.WHITE);
                } else {
                    tv.setTextColor(0xBBFFFFFF);
                }
            }

            v.animate()
                    .scaleX(isFocused ? 1.07f : 1f)
                    .scaleY(isFocused ? 1.07f : 1f)
                    .setDuration(140)
                    .start();
        }
    }

    private void triggerNavItem(int idx) {
        if (idx < 0 || idx >= NAV_IDS.length) return;
        String id = NAV_IDS[idx];
        state.playNavSound(1);

        if ("home".equals(id)) {
            focusZone = ZONE_APPS;
            updateNavFocusVisuals();
            updateCarouselVisuals(false);
        } else if ("clean".equals(id)) {
            bgView.setPaused(true);
            settingsOverlay.openCleanTv(false);
        } else if ("inputs".equals(id)) {
            state.openSystemSettings("inputs");
        } else if ("wifi".equals(id)) {
            state.openSystemSettings("wifi");
        } else if ("search".equals(id)) {
            openQuickSearchDialog();
        } else if ("settings".equals(id)) {
            bgView.setPaused(true);
            settingsOverlay.openSettings("sansui");
        } else if ("account".equals(id)) {
            openQuickAccountDialog();
        }
    }

    private void launchSelectedApp() {
        if (visibleApps.isEmpty() || selectedAppIdx >= visibleApps.size()) return;
        LauncherState.AppItem app = visibleApps.get(selectedAppIdx);
        state.playNavSound(1);
        if (!state.launchApp(app.packageName)) {
            showToast("No se pudo abrir " + app.name);
        }
    }

    /* =========================================================
       5. BUSCADOR RÁPIDO Y MENÚ DE CUENTA NATIVOS
    ========================================================= */
    private void openQuickAccountDialog() {
        LauncherState.Profile p = state.getActiveProfile();
        String[] options = {
                "Cambiar de perfil (pantalla PS5)",
                "Administrar perfiles y PIN",
                "Ajustes del TV Sansui",
                "Limpiar memoria RAM ahora"
        };

        new AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle("Cuenta: " + p.name)
                .setItems(options, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int which) {
                        state.playNavSound(1);
                        if (which == 0) {
                            showAccountsScreen();
                        } else if (which == 1) {
                            bgView.setPaused(true);
                            settingsOverlay.openSettings("profiles");
                        } else if (which == 2) {
                            bgView.setPaused(true);
                            settingsOverlay.openSettings("sansui");
                        } else if (which == 3) {
                            bgView.setPaused(true);
                            settingsOverlay.openCleanTv(false);
                        }
                    }
                })
                .show();
    }

    private void openQuickSearchDialog() {
        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setPadding(dp(20), dp(14), dp(20), dp(10));

        final EditText searchInput = new EditText(this);
        searchInput.setHint("Escribe el nombre de la app...");
        searchInput.setSingleLine(true);
        container.addView(searchInput);

        ScrollView scroll = new ScrollView(this);
        final LinearLayout resultsList = new LinearLayout(this);
        resultsList.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(resultsList);
        LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(240));
        sLp.topMargin = dp(10);
        container.addView(scroll, sLp);

        final AlertDialog dialog = new AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle("Buscar app instalada")
                .setView(container)
                .setNegativeButton("Cerrar", null)
                .create();

        final Runnable refreshResults = new Runnable() {
            @Override
            public void run() {
                String q = searchInput.getText().toString().trim().toLowerCase(Locale.getDefault());
                resultsList.removeAllViews();

                for (final LauncherState.AppItem app : state.allInstalledApps) {
                    if (!q.isEmpty() && !app.name.toLowerCase(Locale.getDefault()).contains(q)) continue;

                    LinearLayout row = new LinearLayout(MainActivity.this);
                    row.setOrientation(LinearLayout.HORIZONTAL);
                    row.setGravity(Gravity.CENTER_VERTICAL);
                    row.setPadding(dp(10), dp(8), dp(10), dp(8));
                    row.setFocusable(true);
                    row.setClickable(true);

                    ImageView ico = new ImageView(MainActivity.this);
                    ico.setImageDrawable(app.icon);
                    LinearLayout.LayoutParams iLp = new LinearLayout.LayoutParams(dp(32), dp(32));
                    iLp.rightMargin = dp(12);
                    row.addView(ico, iLp);

                    TextView lbl = new TextView(MainActivity.this);
                    lbl.setText(app.name);
                    lbl.setTextColor(Color.WHITE);
                    lbl.setTextSize(14);
                    row.addView(lbl);

                    row.setOnFocusChangeListener(new View.OnFocusChangeListener() {
                        @Override
                        public void onFocusChange(View v, boolean hasFocus) {
                            v.setBackground(hasFocus
                                    ? LauncherState.makeRoundedBg(0x3338BDF8, 0xFF38BDF8, dp(1), dp(8))
                                    : null);
                        }
                    });
                    row.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            dialog.dismiss();
                            state.playNavSound(1);
                            state.launchApp(app.packageName);
                        }
                    });

                    resultsList.addView(row, new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
                }
            }
        };

        searchInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { refreshResults.run(); }
            @Override public void afterTextChanged(Editable s) {}
        });

        refreshResults.run();
        dialog.show();
    }

    /* =========================================================
       6. CONTROL REMOTO (D-PAD, OK, ATRÁS, MENÚ)
    ========================================================= */
    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        if (event.getAction() != KeyEvent.ACTION_DOWN) {
            if (event.getKeyCode() == KeyEvent.KEYCODE_BACK) return true;
            return super.dispatchKeyEvent(event);
        }

        int code = event.getKeyCode();

        // 1. Si Configuración o Clean TV está abierto, ellos manejan el control
        if (settingsOverlay != null && settingsOverlay.isOpen()) {
            return settingsOverlay.handleKeyDown(code);
        }

        // 2. Pantalla de selección de cuentas
        if (screenMode == MODE_ACCOUNTS) {
            int count = state.profiles.size() + 1;
            if (code == KeyEvent.KEYCODE_DPAD_RIGHT) {
                profileFocusIdx = (profileFocusIdx + 1) % count;
                state.playNavSound(0);
                updateProfileFocusVisuals();
                return true;
            } else if (code == KeyEvent.KEYCODE_DPAD_LEFT) {
                profileFocusIdx = (profileFocusIdx - 1 + count) % count;
                state.playNavSound(0);
                updateProfileFocusVisuals();
                return true;
            } else if (code == KeyEvent.KEYCODE_DPAD_CENTER || code == KeyEvent.KEYCODE_ENTER) {
                confirmProfile();
                return true;
            } else if (code == KeyEvent.KEYCODE_BACK) {
                enterHomeWithProfile(state.getActiveProfile());
                return true;
            }
            return true;
        }

        // 3. Pantalla principal (Home)
        if (code == KeyEvent.KEYCODE_MENU) {
            bgView.setPaused(true);
            settingsOverlay.openSettings("sansui");
            return true;
        }

        if (code == KeyEvent.KEYCODE_DPAD_UP && focusZone == ZONE_APPS) {
            focusZone = ZONE_NAV;
            state.playNavSound(0);
            updateNavFocusVisuals();
            updateCarouselVisuals(false);
            return true;
        } else if (code == KeyEvent.KEYCODE_DPAD_DOWN && focusZone == ZONE_NAV) {
            focusZone = ZONE_APPS;
            state.playNavSound(0);
            updateNavFocusVisuals();
            updateCarouselVisuals(false);
            return true;
        } else if (code == KeyEvent.KEYCODE_BACK) {
            if (focusZone == ZONE_NAV) {
                focusZone = ZONE_APPS;
                state.playNavSound(2);
                updateNavFocusVisuals();
                updateCarouselVisuals(false);
            } else {
                long now = System.currentTimeMillis();
                if (now - lastBackPressMs < 1800) {
                    finish();
                } else {
                    lastBackPressMs = now;
                    showToast("Presiona Atrás otra vez para salir");
                }
            }
            return true;
        }

        if (focusZone == ZONE_APPS) {
            if (code == KeyEvent.KEYCODE_DPAD_RIGHT && selectedAppIdx < visibleApps.size() - 1) {
                selectedAppIdx++;
                state.playNavSound(0);
                updateCarouselVisuals(false);
                return true;
            } else if (code == KeyEvent.KEYCODE_DPAD_LEFT && selectedAppIdx > 0) {
                selectedAppIdx--;
                state.playNavSound(0);
                updateCarouselVisuals(false);
                return true;
            } else if (code == KeyEvent.KEYCODE_DPAD_CENTER || code == KeyEvent.KEYCODE_ENTER) {
                launchSelectedApp();
                return true;
            }
        } else {
            if (code == KeyEvent.KEYCODE_DPAD_RIGHT) {
                navFocusIdx = (navFocusIdx + 1) % NAV_IDS.length;
                state.playNavSound(0);
                updateNavFocusVisuals();
                return true;
            } else if (code == KeyEvent.KEYCODE_DPAD_LEFT) {
                navFocusIdx = (navFocusIdx - 1 + NAV_IDS.length) % NAV_IDS.length;
                state.playNavSound(0);
                updateNavFocusVisuals();
                return true;
            } else if (code == KeyEvent.KEYCODE_DPAD_CENTER || code == KeyEvent.KEYCODE_ENTER) {
                triggerNavItem(navFocusIdx);
                return true;
            }
        }

        return super.dispatchKeyEvent(event);
    }

    /* =========================================================
       7. CALLBACKS DE CONFIGURACIÓN Y TOAST
    ========================================================= */
    @Override
    public void onVisualSettingsChanged() {
        applyVisualSettings();
        rebuildAppsCarousel(true);
        if (screenMode == MODE_ACCOUNTS) {
            renderProfiles();
        }
    }

    @Override
    public void onReturnToProfiles() {
        bgView.setPaused(false);
        showAccountsScreen();
    }

    @Override
    public void onOverlayClosed() {
        bgView.setPaused(false);
        rebuildAppsCarousel(true);
        updateNavFocusVisuals();
    }

    @Override
    public void onShowToast(String message) {
        showToast(message);
    }

    private void showToast(String text) {
        toastTv.setText(text);
        toastTv.setVisibility(View.VISIBLE);
        toastTv.setAlpha(0f);
        toastTv.animate().alpha(1f).setDuration(160).start();

        if (hideToastRunnable != null) handler.removeCallbacks(hideToastRunnable);
        hideToastRunnable = new Runnable() {
            @Override
            public void run() {
                toastTv.animate().alpha(0f).setDuration(200).withEndAction(new Runnable() {
                    @Override
                    public void run() {
                        toastTv.setVisibility(View.GONE);
                    }
                }).start();
            }
        };
        handler.postDelayed(hideToastRunnable, 2200);
    }
}
