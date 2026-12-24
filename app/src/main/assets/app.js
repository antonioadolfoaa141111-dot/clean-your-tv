/* =========================================================
   APP.JS — Navegación, menús reales, SVG, animaciones y puente Sansui TV
========================================================= */

let screenMode = 'accounts'; // 'accounts' | 'home' | 'settings' | 'inbox' | 'modal' | 'splash'
let modalReturnTo = 'home';
let modalFocusIdx = 0;
let inboxFocusIdx = 0;

let focusZone = 'apps'; // 'apps' | 'nav'
let currentTab = 'foryou';
let visibleApps = [];
let selectedAppIdx = 1;
let navFocusIdx = 0;
let activeBannerSlot = 'a';
let profileFocusIdx = 0;

let settingsNav = { col: 'cats', catIdx: 0, itemIdx: 0 };
let currentSettingsActions = [];

const navElements = Array.from(document.querySelectorAll('#nav-track [data-nav]'));
const tabOrder = ['foryou', 'movies', 'shows', 'apps', 'library'];

const accountScreen   = document.getElementById('account-screen');
const profilesRow     = document.getElementById('profiles-row');
const homeShell       = document.getElementById('home-shell');
const appsTrack       = document.getElementById('apps-track');
const activeMeta      = document.getElementById('active-meta');
const activeTitle     = document.getElementById('active-title');
const activeSubtitle  = document.getElementById('active-subtitle');
const bannerA         = document.getElementById('banner-a');
const bannerB         = document.getElementById('banner-b');
const settingsScreen  = document.getElementById('settings-screen');
const settingsSidebar = document.getElementById('settings-sidebar');
const settingsDetail  = document.getElementById('settings-detail');
const inboxDrawer     = document.getElementById('inbox-drawer');
const modalBackdrop   = document.getElementById('modal-backdrop');
const modalContent    = document.getElementById('modal-content');
const launchSplash    = document.getElementById('launch-splash');

/* =========================================================
   1. TOAST, RELOJ Y AJUSTES VISUALES EN VIVO
========================================================= */
let toastTimer = null;
function showToast(text) {
    const t = document.getElementById('toast');
    t.textContent = text;
    t.classList.add('show');
    clearTimeout(toastTimer);
    toastTimer = setTimeout(() => t.classList.remove('show'), 2600);
}

function updateClocks() {
    const now = new Date();
    const m = String(now.getMinutes()).padStart(2, '0');
    let text = '';

    if (appState.settings.clock24h) {
        const h = String(now.getHours()).padStart(2, '0');
        text = `${h}:${m}`;
    } else {
        let h = now.getHours();
        const ampm = h >= 12 ? 'PM' : 'AM';
        h = h % 12 || 12;
        text = `${h}:${m} ${ampm}`;
    }

    document.getElementById('main-clock').textContent = text;
    document.getElementById('account-clock').textContent = text;
    document.getElementById('settings-clock').textContent = text;
}

function updateInboxBadge() {
    const count = appState.notifications.filter(n => n.unread).length;
    const badge = document.getElementById('inbox-badge');
    badge.textContent = count;
    badge.classList.toggle('empty', count === 0);
}

function applyVisualSettings() {
    const s = appState.settings;
    const glow = GLOW_THEMES[s.glowTheme] || GLOW_THEMES.white;
    const clk = CLOCK_STYLES[s.clockOpacity] || CLOCK_STYLES.medium;

    document.documentElement.style.setProperty('--focus-border', glow.border);
    document.documentElement.style.setProperty('--focus-glow', glow.glow);
    document.documentElement.style.setProperty('--clock-fill', clk.fill);
    document.documentElement.style.setProperty('--clock-stroke', clk.stroke);

    document.getElementById('main-clock').classList.toggle('hidden-clock', !s.showClock);
    document.getElementById('settings-device-subtitle').textContent = `${s.deviceName} • Clean Your TV`;
    document.getElementById('settings-wifi-pill').innerHTML = `<span class="svg-ico">${UI_ICONS.wifi}</span><span>${s.wifiName}</span>`;

    const p = getActiveProfile();
    document.getElementById('nav-avatar').textContent = p.initial;
    document.getElementById('nav-avatar').style.background = p.gradient;
    document.getElementById('nav-account-name').textContent = p.name;

    updateInboxBadge();
    updateClocks();
}

/* =========================================================
   2. PANTALLA DE CUENTAS Y CONTROL DE PIN
========================================================= */
function renderProfiles() {
    profilesRow.innerHTML = '';
    const items = [
        ...appState.profiles,
        { id: 'add', name: 'Agregar perfil', tag: 'Nuevo perfil', initial: '+', gradient: 'rgba(255,255,255,0.08)', pin: '' }
    ];

    if (profileFocusIdx >= items.length) profileFocusIdx = 0;

    items.forEach((p, idx) => {
        const el = document.createElement('div');
        el.className = `profile-item ${idx === profileFocusIdx ? 'focused' : ''}`;
        el.innerHTML = `
            <div class="profile-avatar-ring">
                <div class="profile-avatar" style="background:${p.gradient}">${p.initial}</div>
                ${p.pin ? `<div class="profile-lock" title="Protegido con PIN">${UI_ICONS.lock}</div>` : ''}
            </div>
            <div class="profile-name">${p.name}</div>
            <div class="profile-tag">${p.tag}</div>
        `;
        el.addEventListener('mouseenter', () => {
            if (profileFocusIdx !== idx) {
                profileFocusIdx = idx;
                sfx.move();
                updateProfileFocus();
            }
        });
        el.addEventListener('click', () => {
            profileFocusIdx = idx;
            confirmProfile();
        });
        profilesRow.appendChild(el);
    });
}

function updateProfileFocus() {
    Array.from(profilesRow.children).forEach((el, idx) => {
        el.classList.toggle('focused', idx === profileFocusIdx);
    });
}

function confirmProfile() {
    sfx.confirm();
    if (profileFocusIdx === appState.profiles.length) {
        openCreateProfileModal('accounts');
        return;
    }
    const chosen = appState.profiles[profileFocusIdx];
    if (chosen.pin) {
        openPinCheckModal(chosen);
        return;
    }
    enterHomeWithProfile(chosen);
}

function openPinCheckModal(profile) {
    openModal(`
        <div class="panel-head">
            <h2>PIN de ${profile.name}</h2>
            <button class="close-btn" onclick="closeModal()">✕</button>
        </div>
        <p style="font-size:14px; color:rgba(255,255,255,0.65); margin-bottom:14px;">Ingresa el PIN de 4 dígitos para entrar a este perfil.</p>
        <input class="panel-input" id="pin-check-input" type="password" maxlength="4" placeholder="••••" />
        <div style="display:flex; justify-content:flex-end; gap:10px;">
            <button class="action-btn secondary" onclick="closeModal()">Cancelar</button>
            <button class="action-btn" onclick="verifyProfilePin('${profile.id}')">Entrar</button>
        </div>
    `, 'accounts');

    setTimeout(() => {
        const inp = document.getElementById('pin-check-input');
        if (inp) {
            inp.focus();
            inp.addEventListener('keydown', (e) => {
                if (e.key === 'Enter') verifyProfilePin(profile.id);
            });
        }
    }, 50);
}

function verifyProfilePin(profileId) {
    const profile = appState.profiles.find(p => p.id === profileId);
    const val = document.getElementById('pin-check-input')?.value || '';
    if (profile && val === profile.pin) {
        closeModal(true);
        enterHomeWithProfile(profile);
    } else {
        sfx.back();
        showToast('PIN incorrecto. Intenta de nuevo.');
    }
}

function enterHomeWithProfile(profile) {
    appState.activeProfileId = profile.id;
    saveState();
    applyVisualSettings();
    accountScreen.classList.add('hidden');
    homeShell.classList.add('visible');
    screenMode = 'home';
    focusZone = 'apps';
    updateFocusVisuals();

    if (appState.settings.autoCleanOnBoot) {
        setTimeout(() => showToast('Clean TV optimizó la memoria al iniciar'), 700);
    }
}

function returnToAccounts() {
    closeModal(true);
    closeSettings(true);
    sfx.back();
    homeShell.classList.remove('visible');
    accountScreen.classList.remove('hidden');
    screenMode = 'accounts';
    profileFocusIdx = Math.max(0, appState.profiles.findIndex(p => p.id === appState.activeProfileId));
    renderProfiles();
}

/* =========================================================
   3. CARRUSEL FLUIDO DE APPS Y BARRA DE NAVEGACIÓN
========================================================= */
function buildAppsForTab(tabName) {
    currentTab = tabName;
    const enabledApps = ALL_APPS.filter(a => !appState.hiddenAppIds.includes(a.id));
    visibleApps = enabledApps.filter(a => a.tabs.includes(tabName));
    if (!visibleApps.length) visibleApps = enabledApps.length ? enabledApps : [ALL_APPS[0]];

    selectedAppIdx = tabName === 'foryou' ? Math.min(1, visibleApps.length - 1) : 0;
    appsTrack.innerHTML = '';

    visibleApps.forEach((app, idx) => {
        const card = document.createElement('div');
        card.className = 'app-card';
        card.style.background = app.cardBg;
        card.innerHTML = app.logo;

        card.addEventListener('click', () => {
            focusZone = 'apps';
            if (selectedAppIdx === idx) openSelectedApp();
            else {
                selectedAppIdx = idx;
                sfx.move();
                updateCarousel();
                updateFocusVisuals();
            }
        });
        appsTrack.appendChild(card);
    });

    document.querySelectorAll('.nav-item[data-tab]').forEach(item => {
        item.classList.toggle('active-tab', item.dataset.tab === tabName);
    });

    updateCarousel(true);
}

function updateCarousel(instant = false) {
    const cards = Array.from(appsTrack.children);
    cards.forEach((card, idx) => {
        card.classList.toggle('selected', idx === selectedAppIdx);
        card.classList.toggle('dimmed', focusZone !== 'apps');
    });

    const cardStep = 126 + 18;
    const anchorIndex = 1;
    const shiftCount = Math.max(0, selectedAppIdx - anchorIndex);
    appsTrack.style.transform = `translate3d(${-(shiftCount * cardStep)}px, 0, 0)`;

    const visualSlot = Math.min(selectedAppIdx, anchorIndex);
    const metaOffset = visualSlot * cardStep;
    const app = visibleApps[selectedAppIdx];
    if (!app) return;

    if (instant) {
        activeTitle.textContent = app.name;
        activeSubtitle.textContent = app.subtitle;
        activeMeta.style.transform = `translate3d(${metaOffset}px, 0, 0)`;
    } else {
        activeMeta.classList.add('switching');
        setTimeout(() => {
            activeTitle.textContent = app.name;
            activeSubtitle.textContent = app.subtitle;
            activeMeta.style.transform = `translate3d(${metaOffset}px, 0, 0)`;
            activeMeta.classList.remove('switching');
        }, 110);
    }

    const bgValue = app.customImage ? `url('${app.customImage}')` : app.banner;
    const nextLayer = activeBannerSlot === 'a' ? bannerB : bannerA;
    const prevLayer = activeBannerSlot === 'a' ? bannerA : bannerB;
    nextLayer.style.backgroundImage = bgValue;
    void nextLayer.offsetWidth;
    nextLayer.classList.add('active');
    prevLayer.classList.remove('active');
    activeBannerSlot = activeBannerSlot === 'a' ? 'b' : 'a';
}

function updateFocusVisuals() {
    navElements.forEach((el, idx) => {
        el.classList.toggle('nav-focused', focusZone === 'nav' && idx === navFocusIdx);
    });
    Array.from(appsTrack.children).forEach(card => {
        card.classList.toggle('dimmed', focusZone !== 'apps');
    });
}

function switchTabByDelta(delta) {
    const idx = tabOrder.indexOf(currentTab);
    const next = (idx + delta + tabOrder.length) % tabOrder.length;
    sfx.tab();
    buildAppsForTab(tabOrder[next]);
}

function openSelectedApp() {
    const app = visibleApps[selectedAppIdx];
    if (!app) return;
    sfx.confirm();
    screenMode = 'splash';
    const box = document.getElementById('launch-logo-box');
    box.style.background = app.cardBg;
    box.innerHTML = app.logo;
    document.getElementById('launch-text').textContent = `Iniciando ${app.name}...`;
    launchSplash.classList.add('open');
}

/* =========================================================
   4. PANTALLA DE CONFIGURACIÓN (REAL + ATAJOS SANSUI)
========================================================= */
function openNativeSansuiShortcut(menuLabel) {
    sfx.confirm();
    showToast(`En tu Sansui TV esto abrirá el menú real de: ${menuLabel}`);
}

function openSettings(initialCatId = 'sansui') {
    sfx.confirm();
    const catIndex = Math.max(0, SETTINGS_CATS.findIndex(c => c.id === initialCatId));
    settingsNav = { col: 'cats', catIdx: catIndex, itemIdx: 0 };
    screenMode = 'settings';
    settingsScreen.classList.add('open');
    renderSettings();
}

function closeSettings(silent = false) {
    if (!settingsScreen.classList.contains('open')) return;
    if (!silent) sfx.back();
    settingsScreen.classList.remove('open');
    screenMode = 'home';
    buildAppsForTab(currentTab);
    updateFocusVisuals();
}

function renderSettings() {
    settingsSidebar.innerHTML = '';
    SETTINGS_CATS.forEach((cat, idx) => {
        const div = document.createElement('div');
        const isActive = idx === settingsNav.catIdx;
        const isFocused = settingsNav.col === 'cats' && isActive;
        div.className = `cat-item ${isActive ? 'active-cat' : ''} ${isFocused ? 'focused-cat' : ''}`;
        div.innerHTML = `
            <div class="cat-icon">${cat.icon}</div>
            <div class="cat-label">
                <strong>${cat.title}</strong>
                <small>${cat.sub}</small>
            </div>
        `;
        div.addEventListener('click', () => {
            settingsNav.catIdx = idx;
            settingsNav.col = 'items';
            settingsNav.itemIdx = 0;
            sfx.move();
            renderSettings();
        });
        settingsSidebar.appendChild(div);
    });

    const activeCat = SETTINGS_CATS[settingsNav.catIdx];
    document.getElementById('settings-breadcrumb').textContent = `Configuración › ${activeCat.title}`;
    renderSettingsCategoryDetail(activeCat.id);
}

function buildSettingRow(item, index) {
    const isFocused = settingsNav.col === 'items' && settingsNav.itemIdx === index;
    const row = document.createElement('div');
    row.className = `setting-row ${item.danger ? 'danger-row' : ''} ${isFocused ? 'focused-row' : ''}`;

    let rightHtml = '';
    if (item.type === 'toggle') {
        rightHtml = `<div class="switch-pill ${item.value ? 'on' : ''}"></div>`;
    } else {
        const endIco = item.external ? UI_ICONS.external : (item.arrow === false ? '' : UI_ICONS.chevron);
        rightHtml = `<div class="row-value"><span>${item.valueText || ''}</span><span class="svg-ico">${endIco}</span></div>`;
    }

    row.innerHTML = `
        <div class="row-left">
            ${item.icon ? `<div class="row-ico-box">${item.icon}</div>` : ''}
            <div class="row-info">
                <div class="row-title">${item.title}</div>
                ${item.desc ? `<div class="row-desc">${item.desc}</div>` : ''}
            </div>
        </div>
        ${rightHtml}
    `;

    row.addEventListener('mouseenter', () => {
        if (settingsNav.col === 'items' && settingsNav.itemIdx !== index) {
            settingsNav.itemIdx = index;
            updateSettingsRowFocus();
        }
    });
    row.addEventListener('click', () => {
        settingsNav.col = 'items';
        settingsNav.itemIdx = index;
        item.onTrigger();
    });
    return row;
}

function renderSettingsCategoryDetail(catId) {
    settingsDetail.innerHTML = '';
    currentSettingsActions = [];
    const s = appState.settings;
    const activeProfile = getActiveProfile();

    const addSection = (title) => {
        const h = document.createElement('div');
        h.className = 'detail-section-title';
        h.textContent = title;
        settingsDetail.appendChild(h);
    };

    const addRow = (item) => {
        const idx = currentSettingsActions.length;
        currentSettingsActions.push(item);
        settingsDetail.appendChild(buildSettingRow(item, idx));
    };

    /* 1. AJUSTES NATIVOS DEL TV SANSUI */
    if (catId === 'sansui') {
        const hero = document.createElement('div');
        hero.className = 'detail-hero';
        hero.innerHTML = `
            <div style="display:flex; align-items:center; gap:16px;">
                <div class="row-ico-box" style="width:48px; height:48px; border-radius:14px;">${UI_ICONS.tv}</div>
                <div>
                    <div style="font-size:18px; font-weight:600;">${s.deviceName}</div>
                    <div style="font-size:13px; color:rgba(255,255,255,0.62); margin-top:2px;">Accesos directos a los menús originales de tu TV (no modifica ni quita ninguna función)</div>
                </div>
            </div>
        `;
        settingsDetail.appendChild(hero);

        addSection('Imagen, sonido y entradas');
        addRow({
            icon: UI_ICONS.sound,
            title: 'Sonido e Imagen del televisor',
            desc: 'Modos Cine, Deporte, Música, Estándar, brillo y HDR originales del Sansui',
            valueText: 'Abrir en TV',
            external: true,
            onTrigger: () => openNativeSansuiShortcut('Imagen y Sonido del TV Sansui')
        });
        addRow({
            icon: UI_ICONS.hdmi,
            title: 'Entradas y fuentes (HDMI / TV)',
            desc: 'Cambiar entre HDMI 1, HDMI 2, consola o antena',
            valueText: 'Abrir en TV',
            external: true,
            onTrigger: () => openNativeSansuiShortcut('Entradas HDMI')
        });

        addSection('Red, controles y sistema Google TV');
        addRow({
            icon: UI_ICONS.wifi,
            title: 'Red e Internet (Wi-Fi)',
            desc: 'Cambiar de red Wi-Fi o revisar tu conexión real',
            valueText: 'Abrir en TV',
            external: true,
            onTrigger: () => openNativeSansuiShortcut('Wi-Fi y Red')
        });
        addRow({
            icon: UI_ICONS.bluetooth,
            title: 'Controles remotos y Bluetooth',
            desc: 'Conectar controles, audífonos o barras de sonido',
            valueText: 'Abrir en TV',
            external: true,
            onTrigger: () => openNativeSansuiShortcut('Bluetooth y Controles')
        });
        addRow({
            icon: UI_ICONS.user,
            title: 'Cuentas oficiales de Google TV',
            desc: 'Administrar tus correos de Google sincronizados en el televisor',
            valueText: 'Abrir en TV',
            external: true,
            onTrigger: () => openNativeSansuiShortcut('Cuentas de Google TV')
        });
        addRow({
            icon: UI_ICONS.gear,
            title: 'Todos los ajustes de Android TV',
            desc: 'Abre la pantalla completa de configuración original de fábrica',
            valueText: 'Abrir en TV',
            external: true,
            onTrigger: () => openNativeSansuiShortcut('Configuración completa del sistema')
        });
    }

    /* 2. APARIENCIA DEL LAUNCHER */
    else if (catId === 'appearance') {
        const clkStyle = CLOCK_STYLES[s.clockOpacity] || CLOCK_STYLES.medium;
        const glow = GLOW_THEMES[s.glowTheme] || GLOW_THEMES.white;

        addSection('Reloj Liquid Glass');
        addRow({
            icon: UI_ICONS.clock,
            title: 'Mostrar reloj flotante',
            desc: 'Reloj central arriba del banner sin cápsula',
            type: 'toggle',
            value: s.showClock,
            onTrigger: () => { s.showClock = !s.showClock; sfx.toggle(); saveState(); applyVisualSettings(); renderSettings(); }
        });
        addRow({
            icon: UI_ICONS.clock,
            title: 'Formato de 24 horas',
            desc: s.clock24h ? 'Ejemplo: 20:24' : 'Ejemplo: 8:24 PM',
            type: 'toggle',
            value: s.clock24h,
            onTrigger: () => { s.clock24h = !s.clock24h; sfx.toggle(); saveState(); applyVisualSettings(); renderSettings(); }
        });
        addRow({
            icon: UI_ICONS.eye,
            title: 'Transparencia del reloj',
            desc: 'Ajusta qué tanto se funde la hora con el fondo',
            valueText: clkStyle.label,
            onTrigger: () => {
                const order = ['subtle', 'medium', 'clear'];
                s.clockOpacity = order[(order.indexOf(s.clockOpacity) + 1) % order.length];
                sfx.toggle(); saveState(); applyVisualSettings(); renderSettings();
            }
        });

        addSection('Estilo visual PS5');
        addRow({
            icon: UI_ICONS.sliders,
            title: 'Color del brillo al seleccionar app',
            desc: 'Borde luminoso de la app preseleccionada',
            valueText: glow.label,
            onTrigger: () => {
                const order = ['white', 'ice', 'cyan', 'steel'];
                s.glowTheme = order[(order.indexOf(s.glowTheme) + 1) % order.length];
                sfx.toggle(); saveState(); applyVisualSettings(); renderSettings();
                showToast(`Brillo cambiado a ${GLOW_THEMES[s.glowTheme].label}`);
            }
        });
        addRow({
            icon: UI_ICONS.sliders,
            title: 'Ondas animadas en la parte inferior',
            desc: 'Cintas suaves en movimiento estilo consola',
            type: 'toggle',
            value: s.wavesEnabled,
            onTrigger: () => { s.wavesEnabled = !s.wavesEnabled; sfx.toggle(); saveState(); renderSettings(); }
        });
        addRow({
            icon: UI_ICONS.clean,
            title: 'Partículas flotantes',
            desc: 'Destellos suaves sobre el fondo',
            type: 'toggle',
            value: s.particlesEnabled,
            onTrigger: () => { s.particlesEnabled = !s.particlesEnabled; sfx.toggle(); saveState(); renderSettings(); }
        });
    }

    /* 3. CLEAN TV Y APPS */
    else if (catId === 'apps') {
        const totalMB = 16000;
        const sysMB = 5200;
        const appsMB = ALL_APPS.reduce((sum, a) => sum + a.sizeMB, 0);
        const cacheMB = Object.values(appState.appCaches).reduce((sum, v) => sum + v, 0);
        const freeGB = ((totalMB - sysMB - appsMB - cacheMB) / 1000).toFixed(1);

        const hero = document.createElement('div');
        hero.className = 'detail-hero';
        hero.innerHTML = `
            <div class="storage-bar-wrap">
                <div style="display:flex; justify-content:space-between; align-items:baseline;">
                    <strong style="font-size:16px;">Almacenamiento del TV (16 GB)</strong>
                    <span style="color:#e2e8f0; font-weight:700;">${freeGB} GB libres</span>
                </div>
                <div class="storage-bar">
                    <div class="seg-sys" style="width:${(sysMB / totalMB) * 100}%"></div>
                    <div class="seg-apps" style="width:${(appsMB / totalMB) * 100}%"></div>
                    <div class="seg-cache" style="width:${(cacheMB / totalMB) * 100}%"></div>
                </div>
                <div class="storage-legend">
                    <span><i class="legend-dot" style="background:#475569"></i>Sistema: ${(sysMB / 1000).toFixed(1)} GB</span>
                    <span><i class="legend-dot" style="background:#e2e8f0"></i>Apps: ${(appsMB / 1000).toFixed(2)} GB</span>
                    <span><i class="legend-dot" style="background:#38bdf8"></i>Caché: ${cacheMB} MB</span>
                </div>
            </div>
        `;
        settingsDetail.appendChild(hero);

        addSection('Clean Your TV');
        addRow({
            icon: UI_ICONS.clean,
            title: 'Limpiar caché y memoria RAM ahora',
            desc: `Libera ${cacheMB} MB de caché y cierra procesos en segundo plano`,
            valueText: 'Ejecutar',
            onTrigger: () => openCleanTV('settings')
        });
        addRow({
            icon: UI_ICONS.clean,
            title: 'Optimización automática al encender',
            desc: 'Limpia la memoria automáticamente al abrir el launcher',
            type: 'toggle',
            value: s.autoCleanOnBoot,
            onTrigger: () => { s.autoCleanOnBoot = !s.autoCleanOnBoot; sfx.toggle(); saveState(); renderSettings(); }
        });

        addSection('Visibilidad de apps en el inicio');
        ALL_APPS.forEach(app => {
            const c = appState.appCaches[app.id] || 0;
            const hidden = appState.hiddenAppIds.includes(app.id);
            addRow({
                icon: UI_ICONS.grid,
                title: app.name,
                desc: `App: ${app.sizeMB} MB • Caché: ${c} MB • ${hidden ? 'Oculta' : 'Visible'}`,
                valueText: 'Gestionar',
                onTrigger: () => openSingleAppManagerModal(app.id)
            });
        });
    }

    /* 4. SONIDOS DEL MENÚ */
    else if (catId === 'sound') {
        const volLabel = s.soundVolume <= 0.3 ? 'Bajo' : s.soundVolume <= 0.65 ? 'Medio' : 'Alto';
        addSection('Efectos de navegación del Launcher');
        addRow({
            icon: UI_ICONS.sound,
            title: 'Sonidos estilo PS5 al moverte',
            desc: 'Tonos suaves al cambiar de app o abrir menús',
            type: 'toggle',
            value: s.soundEnabled,
            onTrigger: () => {
                s.soundEnabled = !s.soundEnabled;
                if (s.soundEnabled) sfx.confirm();
                saveState(); renderSettings();
            }
        });
        addRow({
            icon: UI_ICONS.sound,
            title: 'Volumen de los efectos',
            desc: 'Presiona OK para cambiar entre Bajo, Medio y Alto',
            valueText: volLabel,
            onTrigger: () => {
                const levels = [0.25, 0.55, 0.9];
                const cur = s.soundVolume <= 0.3 ? 0 : s.soundVolume <= 0.65 ? 1 : 2;
                s.soundVolume = levels[(cur + 1) % 3];
                sfx.confirm(); saveState(); renderSettings();
            }
        });

        addSection('Sonido original de tu Sansui');
        addRow({
            icon: UI_ICONS.tv,
            title: 'Modos de sonido del televisor',
            desc: 'Cine, Deporte, Música, Estándar y salida HDMI/Bluetooth del TV',
            valueText: 'Abrir en TV',
            external: true,
            onTrigger: () => openNativeSansuiShortcut('Modos de Sonido del Sansui')
        });
    }

    /* 5. PERFILES DEL LAUNCHER */
    else if (catId === 'profiles') {
        const hero = document.createElement('div');
        hero.className = 'detail-hero';
        hero.innerHTML = `
            <div style="display:flex; align-items:center; gap:16px;">
                <div class="profile-avatar" style="width:58px; height:58px; font-size:24px; background:${activeProfile.gradient}">${activeProfile.initial}</div>
                <div>
                    <div style="font-size:19px; font-weight:600;">${activeProfile.name}</div>
                    <div style="font-size:13px; color:rgba(255,255,255,0.62);">${activeProfile.tag}</div>
                </div>
            </div>
            <div style="font-size:12px; padding:6px 12px; border-radius:99px; background:rgba(56,189,248,0.14); color:#7dd3fc; font-weight:600;">Perfil en uso</div>
        `;
        settingsDetail.appendChild(hero);

        addSection('Perfil actual');
        addRow({
            icon: UI_ICONS.user,
            title: 'Editar nombre, color y etiqueta',
            desc: 'Personaliza cómo aparece este perfil en la pantalla inicial',
            valueText: activeProfile.name,
            onTrigger: () => openEditProfileModal(activeProfile.id)
        });
        addRow({
            icon: UI_ICONS.lock,
            title: 'PIN de acceso',
            desc: activeProfile.pin ? 'Pide un PIN de 4 números al entrar' : 'Sin contraseña al entrar',
            valueText: activeProfile.pin ? 'Activado' : 'Desactivado',
            onTrigger: () => openSetPinModal(activeProfile.id)
        });
        addRow({
            icon: UI_ICONS.user,
            title: 'Preguntar perfil al encender el TV',
            desc: 'Muestra el selector de cuentas estilo PS5 al iniciar',
            type: 'toggle',
            value: s.askProfileOnBoot,
            onTrigger: () => { s.askProfileOnBoot = !s.askProfileOnBoot; sfx.toggle(); saveState(); renderSettings(); }
        });

        addSection('Perfiles guardados');
        appState.profiles.forEach(p => {
            const isCurrent = p.id === activeProfile.id;
            addRow({
                icon: UI_ICONS.user,
                title: `${p.name} ${isCurrent ? '(En uso)' : ''}`,
                desc: `${p.tag}${p.pin ? ' • Con PIN' : ''}`,
                valueText: isCurrent ? 'Editar' : 'Gestionar',
                onTrigger: () => isCurrent ? openEditProfileModal(p.id) : openManageOtherProfileModal(p.id)
            });
        });
        addRow({
            icon: UI_ICONS.plus,
            title: 'Agregar nuevo perfil',
            desc: 'Crea otro perfil separado para alguien más en casa',
            valueText: 'Crear',
            onTrigger: () => openCreateProfileModal('settings')
        });
    }

    /* 6. SISTEMA DEL LAUNCHER */
    else if (catId === 'system') {
        addSection('Información');
        addRow({
            icon: UI_ICONS.tv,
            title: 'Nombre del televisor',
            desc: 'Nombre que se muestra en el encabezado del launcher',
            valueText: s.deviceName,
            onTrigger: () => openEditDeviceNameModal()
        });
        addRow({
            icon: UI_ICONS.gear,
            title: 'Versión de Clean Your TV',
            desc: 'Interfaz PS5 adaptada para Sansui Google TV',
            valueText: 'v3.0',
            arrow: false,
            onTrigger: () => showToast('Clean Your TV v3.0 — Listo para pasar a APK')
        });

        addSection('Mantenimiento');
        addRow({
            icon: UI_ICONS.reset,
            title: 'Restablecer configuración del launcher',
            desc: 'Devuelve los perfiles y el diseño a su estado inicial (no borra nada de tu TV)',
            valueText: 'Restablecer',
            danger: true,
            onTrigger: () => openFactoryResetModal()
        });
    }

    if (settingsNav.itemIdx >= currentSettingsActions.length) {
        settingsNav.itemIdx = Math.max(0, currentSettingsActions.length - 1);
    }
    updateSettingsRowFocus();
}

function updateSettingsRowFocus() {
    const rows = settingsDetail.querySelectorAll('.setting-row');
    rows.forEach((r, idx) => {
        const active = settingsNav.col === 'items' && idx === settingsNav.itemIdx;
        r.classList.toggle('focused-row', active);
        if (active) r.scrollIntoView({ behavior: 'smooth', block: 'nearest' });
    });
}

/* =========================================================
   5. MODALES, PANEL LATERAL DE CUENTA Y BUSCADOR AMPLIO
========================================================= */
function openModal(html, returnTo = 'home', modeClass = '') {
    modalReturnTo = returnTo;
    modalFocusIdx = 0;
    modalBackdrop.classList.remove('drawer-mode', 'search-mode');
    if (modeClass) modalBackdrop.classList.add(modeClass);
    modalContent.innerHTML = html;
    modalBackdrop.classList.add('open');
    screenMode = 'modal';
    updateModalRowFocus();
}

function closeModal(silent = false) {
    if (!modalBackdrop.classList.contains('open') && !launchSplash.classList.contains('open')) return;
    if (!silent) sfx.back();
    modalBackdrop.classList.remove('open');
    launchSplash.classList.remove('open');
    screenMode = modalReturnTo;
    if (screenMode === 'settings') renderSettings();
}

function getModalFocusables() {
    return modalContent.querySelectorAll('.panel-row, .search-tile');
}

function updateModalRowFocus() {
    const items = getModalFocusables();
    if (!items.length) return;
    if (modalFocusIdx >= items.length) modalFocusIdx = 0;
    if (modalFocusIdx < 0) modalFocusIdx = items.length - 1;
    items.forEach((el, idx) => el.classList.toggle('focused-row', idx === modalFocusIdx));
}

function openAccountQuickMenu() {
    sfx.confirm();
    const p = getActiveProfile();
    const chips = appState.profiles.map(prof => `
        <div class="quick-profile-chip ${prof.id === p.id ? 'active' : ''}" onclick="quickSwitchProfile('${prof.id}')">
            <div class="mini-avatar" style="background:${prof.gradient}">${prof.initial}</div>
            <span style="font-size:13px; font-weight:600;">${prof.name}</span>
        </div>
    `).join('');

    openModal(`
        <div class="panel-head">
            <h2>Cuenta</h2>
            <button class="close-btn" onclick="closeModal()">✕</button>
        </div>

        <div class="account-drawer-hero">
            <div class="profile-avatar" style="width:56px; height:56px; font-size:24px; background:${p.gradient}">${p.initial}</div>
            <div>
                <div style="font-size:18px; font-weight:600;">${p.name}</div>
                <div style="font-size:13px; color:rgba(255,255,255,0.6);">${p.tag}</div>
            </div>
        </div>

        <div class="detail-section-title" style="margin-top:0;">Cambiar rápido</div>
        <div class="quick-profiles-strip">${chips}</div>

        <div class="detail-section-title">Opciones</div>
        <div class="panel-list">
            <div class="panel-row" onclick="returnToAccounts()">
                <div class="row-left"><span class="svg-ico">${UI_ICONS.user}</span><span>Pantalla de cuentas PS5</span></div>
                <span class="svg-ico">${UI_ICONS.chevron}</span>
            </div>
            <div class="panel-row" onclick="closeModal(true); openSettings('profiles')">
                <div class="row-left"><span class="svg-ico">${UI_ICONS.lock}</span><span>Administrar perfiles y PIN</span></div>
                <span class="svg-ico">${UI_ICONS.chevron}</span>
            </div>
            <div class="panel-row" onclick="closeModal(true); openSettings('sansui')">
                <div class="row-left"><span class="svg-ico">${UI_ICONS.tv}</span><span>Ajustes del TV Sansui</span></div>
                <span class="svg-ico">${UI_ICONS.external}</span>
            </div>
            <div class="panel-row" onclick="closeModal(true); openCleanTV('home')">
                <div class="row-left"><span class="svg-ico">${UI_ICONS.clean}</span><span>Limpiar TV ahora</span></div>
                <span class="svg-ico">${UI_ICONS.chevron}</span>
            </div>
        </div>
    `, 'home', 'drawer-mode');
}

function quickSwitchProfile(profileId) {
    const p = appState.profiles.find(x => x.id === profileId);
    if (!p) return;
    if (p.id === appState.activeProfileId) {
        closeModal();
        return;
    }
    if (p.pin) {
        closeModal(true);
        openPinCheckModal(p);
        return;
    }
    closeModal(true);
    enterHomeWithProfile(p);
    showToast(`Cambiado a ${p.name}`);
}

function openSearch() {
    sfx.confirm();
    openModal(`
        <div class="panel-head" style="margin-bottom:14px;">
            <h2>Buscar en tu TV</h2>
            <button class="close-btn" onclick="closeModal()">✕</button>
        </div>
        <div class="search-bar-box">
            <span class="svg-ico" style="opacity:0.75;">${UI_ICONS.search}</span>
            <input id="search-input" placeholder="Buscar app instalada (Netflix, YouTube, Spotify...)" />
            <div class="search-mic-badge" title="Búsqueda por voz en Google TV">${UI_ICONS.mic}</div>
        </div>
        <div class="search-grid" id="search-results"></div>
    `, 'home', 'search-mode');

    const inp = document.getElementById('search-input');
    inp.addEventListener('input', () => filterSearch(inp.value));
    filterSearch('');
    setTimeout(() => inp.focus(), 50);
}

function filterSearch(q) {
    const grid = document.getElementById('search-results');
    if (!grid) return;
    const enabled = ALL_APPS.filter(a => !appState.hiddenAppIds.includes(a.id));
    const matches = enabled.filter(a => a.name.toLowerCase().includes(q.toLowerCase()));
    modalFocusIdx = 0;

    grid.innerHTML = matches.map((a, idx) => `
        <div class="search-tile ${idx === 0 ? 'focused-row' : ''}" onclick="jumpToApp('${a.id}')">
            <div class="search-tile-logo" style="background:${a.cardBg}">${a.logo}</div>
            <strong style="font-size:14px;">${a.name}</strong>
        </div>
    `).join('') || `<div style="grid-column:1/-1; padding:26px; text-align:center; opacity:0.6;">No se encontraron apps con ese nombre</div>`;
}

function jumpToApp(appId) {
    closeModal(true);
    buildAppsForTab('foryou');
    const idx = visibleApps.findIndex(a => a.id === appId);
    if (idx >= 0) {
        selectedAppIdx = idx;
        focusZone = 'apps';
        sfx.confirm();
        updateCarousel();
        updateFocusVisuals();
    }
}

function openEditProfileModal(profileId) {
    const p = appState.profiles.find(x => x.id === profileId);
    if (!p) return;
    let chosenGradient = p.gradient;

    openModal(`
        <div class="panel-head">
            <h2>Editar perfil</h2>
            <button class="close-btn" onclick="closeModal()">✕</button>
        </div>
        <label style="font-size:13px; color:rgba(255,255,255,0.65); display:block; margin-bottom:6px;">Nombre</label>
        <input class="panel-input" id="edit-p-name" value="${p.name}" maxlength="16" />
        <label style="font-size:13px; color:rgba(255,255,255,0.65); display:block; margin-bottom:6px;">Etiqueta</label>
        <input class="panel-input" id="edit-p-tag" value="${p.tag}" maxlength="22" />
        <label style="font-size:13px; color:rgba(255,255,255,0.65); display:block;">Color del avatar</label>
        <div class="color-swatches" id="swatch-row">
            ${AVATAR_GRADIENTS.map(g => `<div class="swatch ${g === p.gradient ? 'active' : ''}" data-grad="${g}" style="background:${g}"></div>`).join('')}
        </div>
        <div style="display:flex; justify-content:flex-end; gap:10px;">
            <button class="action-btn secondary" onclick="closeModal()">Cancelar</button>
            <button class="action-btn" id="save-edit-profile-btn">Guardar</button>
        </div>
    `, 'settings');

    document.querySelectorAll('#swatch-row .swatch').forEach(sw => {
        sw.addEventListener('click', () => {
            document.querySelectorAll('#swatch-row .swatch').forEach(x => x.classList.remove('active'));
            sw.classList.add('active');
            chosenGradient = sw.dataset.grad;
            sfx.move();
        });
    });

    document.getElementById('save-edit-profile-btn').addEventListener('click', () => {
        const newName = document.getElementById('edit-p-name').value.trim();
        const newTag = document.getElementById('edit-p-tag').value.trim();
        if (!newName) return;
        p.name = newName;
        p.initial = newName[0].toUpperCase();
        p.tag = newTag || 'Perfil del TV';
        p.gradient = chosenGradient;
        sfx.confirm();
        saveState();
        applyVisualSettings();
        closeModal(true);
        renderSettings();
        showToast(`Perfil "${p.name}" actualizado`);
    });
}

function openSetPinModal(profileId) {
    const p = appState.profiles.find(x => x.id === profileId);
    if (!p) return;
    openModal(`
        <div class="panel-head">
            <h2>PIN para ${p.name}</h2>
            <button class="close-btn" onclick="closeModal()">✕</button>
        </div>
        <p style="font-size:14px; color:rgba(255,255,255,0.65); margin-bottom:14px;">Escribe 4 números para proteger este perfil, o déjalo vacío para quitarlo.</p>
        <input class="panel-input" id="set-pin-input" type="password" maxlength="4" value="${p.pin}" placeholder="Ej: 1234" />
        <div style="display:flex; justify-content:flex-end; gap:10px;">
            ${p.pin ? `<button class="action-btn secondary" onclick="saveProfilePin('${p.id}', '')">Quitar PIN</button>` : ''}
            <button class="action-btn" onclick="saveProfilePin('${p.id}', document.getElementById('set-pin-input').value)">Guardar PIN</button>
        </div>
    `, 'settings');
    setTimeout(() => document.getElementById('set-pin-input')?.focus(), 50);
}

function saveProfilePin(profileId, rawPin) {
    const p = appState.profiles.find(x => x.id === profileId);
    if (!p) return;
    const clean = rawPin.trim();
    if (clean !== '' && !/^\d{4}$/.test(clean)) {
        showToast('El PIN debe tener exactamente 4 números');
        return;
    }
    p.pin = clean;
    sfx.confirm();
    saveState();
    closeModal(true);
    renderSettings();
    showToast(clean ? 'PIN activado' : 'PIN eliminado');
}

function openManageOtherProfileModal(profileId) {
    const p = appState.profiles.find(x => x.id === profileId);
    if (!p) return;
    openModal(`
        <div class="panel-head">
            <h2>Perfil: ${p.name}</h2>
            <button class="close-btn" onclick="closeModal()">✕</button>
        </div>
        <div class="panel-list">
            <div class="panel-row" onclick="switchDirectlyToProfile('${p.id}')"><span>Cambiar a este perfil ahora</span><span class="svg-ico">${UI_ICONS.chevron}</span></div>
            <div class="panel-row" onclick="closeModal(true); openEditProfileModal('${p.id}')"><span>Editar nombre o color</span><span class="svg-ico">${UI_ICONS.chevron}</span></div>
            <div class="panel-row" onclick="closeModal(true); openSetPinModal('${p.id}')"><span>Configurar PIN</span><span>${p.pin ? 'Activado' : 'Sin PIN'}</span></div>
            <div class="panel-row" style="border-color:rgba(239,68,68,0.4);" onclick="deleteProfile('${p.id}')"><span style="color:#f87171;">Eliminar perfil</span><span>✕</span></div>
        </div>
    `, 'settings');
}

function switchDirectlyToProfile(profileId) {
    const p = appState.profiles.find(x => x.id === profileId);
    if (!p) return;
    closeModal(true);
    closeSettings(true);
    enterHomeWithProfile(p);
    showToast(`Cambiado a ${p.name}`);
}

function deleteProfile(profileId) {
    if (appState.profiles.length <= 1) {
        showToast('Debe quedar al menos un perfil activo');
        return;
    }
    appState.profiles = appState.profiles.filter(p => p.id !== profileId);
    if (appState.activeProfileId === profileId) appState.activeProfileId = appState.profiles[0].id;
    sfx.back();
    saveState();
    applyVisualSettings();
    closeModal(true);
    renderSettings();
    showToast('Perfil eliminado');
}

function openCreateProfileModal(returnTo) {
    let selectedGrad = AVATAR_GRADIENTS[appState.profiles.length % AVATAR_GRADIENTS.length];
    openModal(`
        <div class="panel-head">
            <h2>Nuevo perfil</h2>
            <button class="close-btn" onclick="closeModal()">✕</button>
        </div>
        <input class="panel-input" id="new-p-name" placeholder="Nombre (ej: Mamá, Juegos, Sala...)" maxlength="16" />
        <div class="color-swatches" id="new-swatch-row">
            ${AVATAR_GRADIENTS.map(g => `<div class="swatch ${g === selectedGrad ? 'active' : ''}" data-grad="${g}" style="background:${g}"></div>`).join('')}
        </div>
        <div style="display:flex; justify-content:flex-end; gap:10px;">
            <button class="action-btn secondary" onclick="closeModal()">Cancelar</button>
            <button class="action-btn" id="confirm-create-p">Crear perfil</button>
        </div>
    `, returnTo);

    document.querySelectorAll('#new-swatch-row .swatch').forEach(sw => {
        sw.addEventListener('click', () => {
            document.querySelectorAll('#new-swatch-row .swatch').forEach(x => x.classList.remove('active'));
            sw.classList.add('active');
            selectedGrad = sw.dataset.grad;
        });
    });

    const doCreate = () => {
        const name = document.getElementById('new-p-name').value.trim();
        if (!name) return;
        const newP = {
            id: 'p_' + Date.now(),
            name,
            email: 'Perfil local',
            tag: 'Perfil del TV',
            initial: name[0].toUpperCase(),
            gradient: selectedGrad,
            pin: ''
        };
        appState.profiles.push(newP);
        saveState();
        sfx.confirm();
        closeModal(true);
        if (returnTo === 'accounts') {
            profileFocusIdx = appState.profiles.length - 1;
            renderProfiles();
            enterHomeWithProfile(newP);
        } else {
            renderSettings();
            showToast(`Perfil "${name}" creado`);
        }
    };

    document.getElementById('confirm-create-p').addEventListener('click', doCreate);
    setTimeout(() => {
        const inp = document.getElementById('new-p-name');
        if (inp) {
            inp.focus();
            inp.addEventListener('keydown', (e) => { if (e.key === 'Enter') doCreate(); });
        }
    }, 50);
}

function openSingleAppManagerModal(appId) {
    const app = ALL_APPS.find(a => a.id === appId);
    if (!app) return;
    const cache = appState.appCaches[app.id] || 0;
    const hidden = appState.hiddenAppIds.includes(app.id);

    openModal(`
        <div class="panel-head">
            <h2>${app.name}</h2>
            <button class="close-btn" onclick="closeModal()">✕</button>
        </div>
        <p style="font-size:14px; color:rgba(255,255,255,0.65); margin-bottom:16px;">Tamaño: ${app.sizeMB} MB • Caché: ${cache} MB</p>
        <div class="panel-list">
            <div class="panel-row" onclick="clearSingleAppCache('${app.id}')">
                <span>Borrar caché de ${app.name}</span>
                <span>${cache} MB</span>
            </div>
            <div class="panel-row" onclick="toggleHideApp('${app.id}')">
                <span>${hidden ? 'Mostrar nuevamente en el inicio' : 'Ocultar de la pantalla de inicio'}</span>
                <span>${hidden ? 'Mostrar' : 'Ocultar'}</span>
            </div>
        </div>
    `, 'settings');
}

function clearSingleAppCache(appId) {
    const app = ALL_APPS.find(a => a.id === appId);
    appState.appCaches[appId] = 0;
    sfx.confirm();
    saveState();
    closeModal(true);
    renderSettings();
    showToast(`Caché de ${app?.name || 'la app'} borrada`);
}

function toggleHideApp(appId) {
    const hidden = appState.hiddenAppIds.includes(appId);
    if (!hidden && ALL_APPS.length - appState.hiddenAppIds.length <= 1) {
        showToast('Debe quedar al menos una app visible');
        return;
    }
    if (hidden) appState.hiddenAppIds = appState.hiddenAppIds.filter(id => id !== appId);
    else appState.hiddenAppIds.push(appId);
    sfx.toggle();
    saveState();
    closeModal(true);
    renderSettings();
    showToast(hidden ? 'App visible en el inicio' : 'App ocultada del inicio');
}

function openEditDeviceNameModal() {
    openModal(`
        <div class="panel-head">
            <h2>Nombre del televisor</h2>
            <button class="close-btn" onclick="closeModal()">✕</button>
        </div>
        <input class="panel-input" id="device-name-input" value="${appState.settings.deviceName}" maxlength="26" />
        <div style="display:flex; justify-content:flex-end; gap:10px;">
            <button class="action-btn secondary" onclick="closeModal()">Cancelar</button>
            <button class="action-btn" onclick="saveDeviceName()">Guardar</button>
        </div>
    `, 'settings');
    setTimeout(() => {
        const inp = document.getElementById('device-name-input');
        if (inp) {
            inp.focus();
            inp.addEventListener('keydown', (e) => { if (e.key === 'Enter') saveDeviceName(); });
        }
    }, 50);
}

function saveDeviceName() {
    const val = document.getElementById('device-name-input')?.value.trim();
    if (!val) return;
    appState.settings.deviceName = val;
    sfx.confirm();
    saveState();
    applyVisualSettings();
    closeModal(true);
    renderSettings();
    showToast(`Televisor renombrado a "${val}"`);
}

function openFactoryResetModal() {
    openModal(`
        <div class="panel-head">
            <h2>¿Restablecer el launcher?</h2>
            <button class="close-btn" onclick="closeModal()">✕</button>
        </div>
        <p style="font-size:14px; color:rgba(255,255,255,0.7); margin-bottom:20px;">Solo se reinician los ajustes y perfiles del launcher. Tus apps y configuración del Sansui quedan intactos.</p>
        <div style="display:flex; justify-content:flex-end; gap:10px;">
            <button class="action-btn secondary" onclick="closeModal()">Cancelar</button>
            <button class="action-btn" style="background:#ef4444; color:#fff;" onclick="doFactoryReset()">Sí, restablecer</button>
        </div>
    `, 'settings');
}

function doFactoryReset() {
    localStorage.removeItem(STORAGE_KEY);
    appState = cloneObj(DEFAULT_STATE);
    applyVisualSettings();
    closeModal(true);
    closeSettings(true);
    returnToAccounts();
    showToast('Launcher restablecido');
}

/* =========================================================
   6. CLEAN TV Y BANDEJA DE ENTRADA LATERAL
========================================================= */
function openCleanTV(returnTo = 'home') {
    sfx.confirm();
    const totalCache = Math.max(180, Object.values(appState.appCaches).reduce((sum, v) => sum + v, 0));

    openModal(`
        <div class="clean-panel">
            <div class="panel-head" style="width:100%; margin-bottom:0;">
                <h2>Clean Your TV</h2>
                <button class="close-btn" onclick="closeModal()">✕</button>
            </div>
            <div class="clean-orb">
                <div class="clean-percent" id="clean-pct">0%</div>
            </div>
            <div style="font-size:16px; font-weight:500;" id="clean-msg">Analizando memoria RAM y caché...</div>
            <div class="clean-bar"><div class="clean-bar-fill" id="clean-fill"></div></div>
            <div class="clean-stats">
                <div class="stat-box"><div class="stat-val" id="st-ram">0 MB</div><div class="stat-lbl">RAM liberada</div></div>
                <div class="stat-box"><div class="stat-val" id="st-cache">0 MB</div><div class="stat-lbl">Caché limpia</div></div>
                <div class="stat-box"><div class="stat-val" id="st-apps">0</div><div class="stat-lbl">Apps cerradas</div></div>
            </div>
        </div>
    `, returnTo);

    let p = 0;
    const timer = setInterval(() => {
        if (screenMode !== 'modal') { clearInterval(timer); return; }
        p = Math.min(100, p + Math.floor(Math.random() * 9) + 4);
        const pct = document.getElementById('clean-pct');
        const fill = document.getElementById('clean-fill');
        const msg = document.getElementById('clean-msg');
        if (!pct) { clearInterval(timer); return; }

        pct.textContent = `${p}%`;
        fill.style.width = `${p}%`;
        document.getElementById('st-ram').textContent = `${Math.round(p * 11.4)} MB`;
        document.getElementById('st-cache').textContent = `${Math.round((p / 100) * totalCache)} MB`;
        document.getElementById('st-apps').textContent = `${Math.floor(p / 14)}`;

        if (p < 45) msg.textContent = 'Cerrando procesos en segundo plano...';
        else if (p < 95) msg.textContent = 'Limpiando caché acumulada...';
        else if (p === 100) {
            clearInterval(timer);
            Object.keys(appState.appCaches).forEach(k => appState.appCaches[k] = 0);
            saveState();
            sfx.confirm();
            msg.textContent = '¡Tu televisor quedó limpio y fluido!';
        }
    }, 90);
}

function openInbox() {
    sfx.confirm();
    inboxFocusIdx = 0;
    screenMode = 'inbox';
    inboxDrawer.classList.add('open');
    renderInboxList();
}

function closeInbox() {
    sfx.back();
    inboxDrawer.classList.remove('open');
    screenMode = 'home';
}

function renderInboxList() {
    const list = document.getElementById('inbox-list');
    const unread = appState.notifications.filter(n => n.unread).length;
    document.getElementById('inbox-count-label').textContent = unread ? `${unread} aviso(s) sin leer` : 'Todo al día';

    if (!appState.notifications.length) {
        list.innerHTML = `<div style="padding:30px 10px; text-align:center; color:rgba(255,255,255,0.5);">No tienes notificaciones pendientes.</div>`;
        return;
    }

    list.innerHTML = appState.notifications.map((n, idx) => `
        <div class="notif-card ${n.unread ? 'unread' : ''} ${idx === inboxFocusIdx ? 'focused-row' : ''}" onclick="readNotification(${n.id})">
            <div style="display:flex; justify-content:space-between; font-size:12px; opacity:0.7; margin-bottom:4px;">
                <strong>${n.app}</strong><span>${n.time}</span>
            </div>
            <div style="font-size:15px; font-weight:600; margin-bottom:3px;">${n.title}</div>
            <div style="font-size:13px; opacity:0.75;">${n.desc}</div>
        </div>
    `).join('');
}

function readNotification(id) {
    const n = appState.notifications.find(x => x.id === id);
    if (n) n.unread = false;
    sfx.toggle();
    saveState();
    updateInboxBadge();
    renderInboxList();
}

function markAllRead() {
    appState.notifications.forEach(n => n.unread = false);
    sfx.confirm();
    saveState();
    updateInboxBadge();
    renderInboxList();
}

/* =========================================================
   7. CONTROL REMOTO / TECLADO EN TODAS LAS PANTALLAS
========================================================= */
function triggerNavElement(el) {
    if (el.dataset.nav === 'tab') {
        sfx.tab();
        buildAppsForTab(el.dataset.tab);
    } else {
        const action = el.dataset.action;
        if (action === 'clean') openCleanTV('home');
        else if (action === 'inbox') openInbox();
        else if (action === 'settings') openSettings('sansui');
        else if (action === 'search') openSearch();
        else if (action === 'account') openAccountQuickMenu();
    }
}

navElements.forEach((el, idx) => {
    el.addEventListener('click', () => {
        navFocusIdx = idx;
        triggerNavElement(el);
        updateFocusVisuals();
    });
});

document.getElementById('btn-l1').addEventListener('click', () => switchTabByDelta(-1));
document.getElementById('btn-r1').addEventListener('click', () => switchTabByDelta(1));
document.getElementById('settings-back-btn').addEventListener('click', () => closeSettings());
document.getElementById('inbox-close-btn').addEventListener('click', () => closeInbox());
document.getElementById('btn-mark-all-read').addEventListener('click', () => markAllRead());

inboxDrawer.addEventListener('click', (e) => { if (e.target === inboxDrawer) closeInbox(); });
modalBackdrop.addEventListener('click', (e) => { if (e.target === modalBackdrop) closeModal(); });
launchSplash.addEventListener('click', () => closeModal());

document.addEventListener('keydown', (e) => {
    const isInput = e.target.tagName === 'INPUT';

    if (isInput) {
        if (e.key === 'Escape') { closeModal(); return; }
        if (e.target.id === 'search-input') {
            const items = getModalFocusables();
            if ((e.key === 'ArrowRight' || e.key === 'ArrowDown') && items.length) {
                e.preventDefault();
                modalFocusIdx = (modalFocusIdx + 1) % items.length;
                sfx.move();
                updateModalRowFocus();
            } else if ((e.key === 'ArrowLeft' || e.key === 'ArrowUp') && items.length) {
                e.preventDefault();
                modalFocusIdx = (modalFocusIdx - 1 + items.length) % items.length;
                sfx.move();
                updateModalRowFocus();
            } else if (e.key === 'Enter' && items[modalFocusIdx]) {
                e.preventDefault();
                items[modalFocusIdx].click();
            }
        }
        return;
    }

    if (screenMode === 'splash') {
        if (e.key === 'Escape' || e.key === 'Backspace') closeModal();
        return;
    }

    if (screenMode === 'modal') {
        const items = getModalFocusables();
        if (e.key === 'Escape' || e.key === 'Backspace') {
            closeModal();
        } else if ((e.key === 'ArrowDown' || e.key === 'ArrowRight') && items.length) {
            modalFocusIdx = (modalFocusIdx + 1) % items.length;
            sfx.move();
            updateModalRowFocus();
        } else if ((e.key === 'ArrowUp' || e.key === 'ArrowLeft') && items.length) {
            modalFocusIdx = (modalFocusIdx - 1 + items.length) % items.length;
            sfx.move();
            updateModalRowFocus();
        } else if (e.key === 'Enter' && items[modalFocusIdx]) {
            items[modalFocusIdx].click();
        }
        return;
    }

    if (screenMode === 'inbox') {
        const total = appState.notifications.length;
        if (e.key === 'Escape' || e.key === 'Backspace' || e.key === 'ArrowLeft') {
            closeInbox();
        } else if (e.key === 'ArrowDown' && total) {
            inboxFocusIdx = (inboxFocusIdx + 1) % total;
            sfx.move();
            renderInboxList();
        } else if (e.key === 'ArrowUp' && total) {
            inboxFocusIdx = (inboxFocusIdx - 1 + total) % total;
            sfx.move();
            renderInboxList();
        } else if (e.key === 'Enter' && appState.notifications[inboxFocusIdx]) {
            readNotification(appState.notifications[inboxFocusIdx].id);
        }
        return;
    }

    if (screenMode === 'settings') {
        if (e.key === 'Escape' || e.key === 'Backspace') {
            if (settingsNav.col === 'items') {
                settingsNav.col = 'cats';
                sfx.back();
                renderSettings();
            } else {
                closeSettings();
            }
            return;
        }
        if (settingsNav.col === 'cats') {
            if (e.key === 'ArrowDown') {
                settingsNav.catIdx = (settingsNav.catIdx + 1) % SETTINGS_CATS.length;
                settingsNav.itemIdx = 0;
                sfx.move();
                renderSettings();
            } else if (e.key === 'ArrowUp') {
                settingsNav.catIdx = (settingsNav.catIdx - 1 + SETTINGS_CATS.length) % SETTINGS_CATS.length;
                settingsNav.itemIdx = 0;
                sfx.move();
                renderSettings();
            } else if (e.key === 'ArrowRight' || e.key === 'Enter') {
                if (currentSettingsActions.length) {
                    settingsNav.col = 'items';
                    settingsNav.itemIdx = 0;
                    sfx.confirm();
                    renderSettings();
                }
            }
        } else {
            if (e.key === 'ArrowDown' && currentSettingsActions.length) {
                settingsNav.itemIdx = (settingsNav.itemIdx + 1) % currentSettingsActions.length;
                sfx.move();
                updateSettingsRowFocus();
            } else if (e.key === 'ArrowUp' && currentSettingsActions.length) {
                settingsNav.itemIdx = (settingsNav.itemIdx - 1 + currentSettingsActions.length) % currentSettingsActions.length;
                sfx.move();
                updateSettingsRowFocus();
            } else if (e.key === 'ArrowLeft') {
                settingsNav.col = 'cats';
                sfx.back();
                renderSettings();
            } else if (e.key === 'Enter' && currentSettingsActions[settingsNav.itemIdx]) {
                currentSettingsActions[settingsNav.itemIdx].onTrigger();
            }
        }
        return;
    }

    if (screenMode === 'accounts') {
        const count = appState.profiles.length + 1;
        if (e.key === 'ArrowRight') {
            profileFocusIdx = (profileFocusIdx + 1) % count;
            sfx.move();
            updateProfileFocus();
        } else if (e.key === 'ArrowLeft') {
            profileFocusIdx = (profileFocusIdx - 1 + count) % count;
            sfx.move();
            updateProfileFocus();
        } else if (e.key === 'Enter') {
            confirmProfile();
        }
        return;
    }

    if (e.key === 'q' || e.key === 'Q') { switchTabByDelta(-1); return; }
    if (e.key === 'e' || e.key === 'E') { switchTabByDelta(1); return; }
    if (e.key === 'u' || e.key === 'U') { openAccountQuickMenu(); return; }

    if (e.key === 'ArrowUp' && focusZone === 'apps') {
        focusZone = 'nav';
        sfx.move();
        updateFocusVisuals();
    } else if (e.key === 'ArrowDown' && focusZone === 'nav') {
        focusZone = 'apps';
        sfx.move();
        updateFocusVisuals();
    } else if (focusZone === 'apps') {
        if (e.key === 'ArrowRight' && selectedAppIdx < visibleApps.length - 1) {
            selectedAppIdx++;
            sfx.move();
            updateCarousel();
        } else if (e.key === 'ArrowLeft' && selectedAppIdx > 0) {
            selectedAppIdx--;
            sfx.move();
            updateCarousel();
        } else if (e.key === 'Enter') {
            openSelectedApp();
        }
    } else if (focusZone === 'nav') {
        if (e.key === 'ArrowRight') {
            navFocusIdx = (navFocusIdx + 1) % navElements.length;
            sfx.move();
            updateFocusVisuals();
        } else if (e.key === 'ArrowLeft') {
            navFocusIdx = (navFocusIdx - 1 + navElements.length) % navElements.length;
            sfx.move();
            updateFocusVisuals();
        } else if (e.key === 'Enter') {
            triggerNavElement(navElements[navFocusIdx]);
        }
    }
});

/* =========================================================
   8. ONDAS SUAVES PS5 (BLANCO Y AZUL HIELO, SIN MORADO)
========================================================= */
function initWaves() {
    const canvas = document.getElementById('ps5-waves-canvas');
    const ctx = canvas.getContext('2d');
    let w, h;

    const sparks = Array.from({ length: 32 }, () => ({
        x: Math.random(),
        y: 0.62 + Math.random() * 0.36,
        r: 1 + Math.random() * 2,
        vx: 0.00015 + Math.random() * 0.00024,
        color: Math.random() > 0.3 ? 'rgba(186, 224, 255, 0.5)' : 'rgba(255, 255, 255, 0.45)'
    }));

    function resize() {
        w = canvas.width = window.innerWidth;
        h = canvas.height = window.innerHeight;
    }
    window.addEventListener('resize', resize);
    resize();

    let t = 0;
    function draw() {
        ctx.clearRect(0, 0, w, h);
        t += 0.007;

        if (appState.settings.wavesEnabled) {
            const ribbons = [
                { yBase: h * 0.80, amp: 28, freq: 0.0022, speed: 1,    alpha: 0.14, width: 3 },
                { yBase: h * 0.84, amp: 36, freq: 0.0017, speed: -0.8, alpha: 0.10, width: 2 },
                { yBase: h * 0.88, amp: 22, freq: 0.0028, speed: 1.2,  alpha: 0.08, width: 1.5 }
            ];

            ribbons.forEach(rb => {
                ctx.beginPath();
                for (let x = 0; x <= w; x += 24) {
                    const y = rb.yBase + Math.sin(x * rb.freq + t * rb.speed) * rb.amp + Math.cos(x * 0.001 + t) * 12;
                    if (x === 0) ctx.moveTo(x, y);
                    else ctx.lineTo(x, y);
                }
                const grad = ctx.createLinearGradient(0, rb.yBase - 40, w, rb.yBase + 40);
                grad.addColorStop(0,   `rgba(148, 163, 184, ${rb.alpha})`);
                grad.addColorStop(0.5, `rgba(255, 255, 255, ${rb.alpha * 1.4})`);
                grad.addColorStop(1,   `rgba(56, 189, 248, ${rb.alpha})`);
                ctx.strokeStyle = grad;
                ctx.lineWidth = rb.width;
                ctx.stroke();
            });
        }

        if (appState.settings.particlesEnabled) {
            sparks.forEach(s => {
                s.x += s.vx;
                if (s.x > 1.02) s.x = -0.02;
                ctx.beginPath();
                ctx.arc(s.x * w, s.y * h + Math.sin(t * 2 + s.x * 10) * 6, s.r, 0, Math.PI * 2);
                ctx.fillStyle = s.color;
                ctx.fill();
            });
        }

        requestAnimationFrame(draw);
    }
    draw();
}

function initAccountParticles() {
    const canvas = document.getElementById('account-particles');
    const ctx = canvas.getContext('2d');
    let w, h;

    const dots = Array.from({ length: 65 }, () => ({
        x: Math.random(),
        y: Math.random(),
        r: 0.8 + Math.random() * 2.4,
        vx: 0.00018 + Math.random() * 0.00035,
        vy: -0.0001 + Math.random() * 0.0002,
        a: 0.15 + Math.random() * 0.65
    }));

    function resize() {
        w = canvas.width = window.innerWidth;
        h = canvas.height = window.innerHeight;
    }
    window.addEventListener('resize', resize);
    resize();

    function loop() {
        if (screenMode === 'accounts') {
            ctx.clearRect(0, 0, w, h);
            dots.forEach(d => {
                d.x += d.vx;
                d.y += d.vy;
                if (d.x > 1.02) d.x = -0.02;
                if (d.y < -0.02) d.y = 1.02;
                if (d.y > 1.02) d.y = -0.02;
                ctx.beginPath();
                ctx.arc(d.x * w, d.y * h, d.r, 0, Math.PI * 2);
                ctx.fillStyle = `rgba(255, 224, 178, ${d.a})`;
                ctx.fill();
            });
        }
        requestAnimationFrame(loop);
    }
    loop();
}

/* =========================================================
   9. ARRANQUE DEL SISTEMA
========================================================= */
function bootLauncher() {
    applyVisualSettings();
    buildAppsForTab('foryou');
    renderProfiles();
    initWaves();
    initAccountParticles();
    setInterval(updateClocks, 1000);

    if (!appState.settings.askProfileOnBoot) {
        enterHomeWithProfile(getActiveProfile());
    }
}

bootLauncher();

/* =========================================================
   10. PUENTE REAL CON ANDROID TV / SANSUI
========================================================= */
(function initAndroidTvBridge() {
    window.__onTvKey = function (key) {
        const evt = new KeyboardEvent('keydown', { key: key, bubbles: true });
        document.dispatchEvent(evt);
    };

    if (!window.AndroidTV || !window.AndroidTV.isAndroidTV()) return;

    try {
        const realName = window.AndroidTV.getDeviceName();
        if (realName && appState.settings.deviceName === 'Sansui Google TV') {
            appState.settings.deviceName = realName;
            applyVisualSettings();
        }
    } catch (e) {}

    try {
        const raw = window.AndroidTV.getInstalledApps();
        const installed = JSON.parse(raw || '[]');

        if (installed.length > 0) {
            const presetBanners = {};
            ALL_APPS.forEach(a => { presetBanners[a.name.toLowerCase()] = a.banner; });

            const defaultBanner = makeBannerSvg({
                c1: '#1e293b', c2: '#0f172a', c3: '#05070c', accent: '#38bdf8', cx1: '60%', cy1: '24%'
            });

            const mapped = installed.map(item => {
                const lower = (item.name || '').toLowerCase();
                const matchedKey = Object.keys(presetBanners).find(k => lower.includes(k));
                const iconHtml = item.icon
                    ? `<img src="${item.icon}" alt="${item.name}" style="width:74%;height:74%;object-fit:contain;border-radius:16px;">`
                    : `<span style="font-size:34px;font-weight:800;color:#fff;">${(item.name || '?')[0].toUpperCase()}</span>`;

                return {
                    id: item.packageName,
                    packageName: item.packageName,
                    name: item.name,
                    sizeMB: 0,
                    subtitle: 'Presiona OK para abrir',
                    tabs: ['foryou', 'apps', 'library'],
                    cardBg: '#141822',
                    customImage: '',
                    banner: matchedKey ? presetBanners[matchedKey] : defaultBanner,
                    logo: iconHtml
                };
            });

            ALL_APPS.length = 0;
            ALL_APPS.push(...mapped);
            buildAppsForTab(currentTab);
        }
    } catch (e) {}

    openSelectedApp = function () {
        const app = visibleApps[selectedAppIdx];
        if (!app) return;
        sfx.confirm();
        if (app.packageName) {
            const ok = window.AndroidTV.launchApp(app.packageName);
            if (!ok) showToast(`No se pudo abrir ${app.name}`);
        }
    };

    openNativeSansuiShortcut = function (menuLabel) {
        sfx.confirm();
        const text = (menuLabel || '').toLowerCase();
        let section = 'settings';
        if (text.includes('sonido')) section = 'sound';
        else if (text.includes('wi-fi') || text.includes('red')) section = 'wifi';
        else if (text.includes('bluetooth')) section = 'bluetooth';
        else if (text.includes('cuenta')) section = 'accounts';
        else if (text.includes('imagen')) section = 'display';
        window.AndroidTV.openSystemSettings(section);
    };

    openCleanTV = function (returnTo = 'home') {
        sfx.confirm();
        let result = { freedRamMB: 0, killedCount: 0, availRamMB: 0 };
        try {
            result = JSON.parse(window.AndroidTV.cleanTV() || '{}');
        } catch (e) {}

        openModal(`
            <div class="clean-panel">
                <div class="panel-head" style="width:100%; margin-bottom:0;">
                    <h2>Clean Your TV</h2>
                    <button class="close-btn" onclick="closeModal()">✕</button>
                </div>
                <div class="clean-orb">
                    <div class="clean-percent" id="clean-pct">0%</div>
                </div>
                <div style="font-size:16px; font-weight:500;" id="clean-msg">Optimizando tu Sansui TV...</div>
                <div class="clean-bar"><div class="clean-bar-fill" id="clean-fill"></div></div>
                <div class="clean-stats">
                    <div class="stat-box"><div class="stat-val" id="st-ram">0 MB</div><div class="stat-lbl">RAM liberada</div></div>
                    <div class="stat-box"><div class="stat-val" id="st-cache">${result.availRamMB || 0} MB</div><div class="stat-lbl">RAM libre</div></div>
                    <div class="stat-box"><div class="stat-val" id="st-apps">0</div><div class="stat-lbl">Apps cerradas</div></div>
                </div>
            </div>
        `, returnTo);

        let p = 0;
        const timer = setInterval(() => {
            if (screenMode !== 'modal') { clearInterval(timer); return; }
            p = Math.min(100, p + 10);
            const pct = document.getElementById('clean-pct');
            const fill = document.getElementById('clean-fill');
            const msg = document.getElementById('clean-msg');
            if (!pct) { clearInterval(timer); return; }

            pct.textContent = `${p}%`;
            fill.style.width = `${p}%`;
            document.getElementById('st-ram').textContent = `${Math.round((p / 100) * (result.freedRamMB || 0))} MB`;
            document.getElementById('st-apps').textContent = `${Math.round((p / 100) * (result.killedCount || 0))}`;

            if (p === 100) {
                clearInterval(timer);
                sfx.confirm();
                msg.textContent = '¡Tu televisor quedó limpio y fluido!';
            }
        }, 70);
    };
})();
