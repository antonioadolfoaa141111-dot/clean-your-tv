/* =========================================================
   DATA.JS — Íconos SVG, perfiles, sonidos, apps y ajustes reales
========================================================= */

const STORAGE_KEY = 'clean_your_tv_ps5_v3';

/* Íconos SVG limpios (cero emojis) */
const UI_ICONS = {
    tv: `<svg width="19" height="19" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round"><rect x="2" y="4" width="20" height="14" rx="2.5"/><line x1="8" y1="21" x2="16" y2="21"/><line x1="12" y1="18" x2="12" y2="21"/></svg>`,
    sliders: `<svg width="19" height="19" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round"><line x1="4" y1="21" x2="4" y2="14"/><line x1="4" y1="10" x2="4" y2="3"/><line x1="12" y1="21" x2="12" y2="12"/><line x1="12" y1="8" x2="12" y2="3"/><line x1="20" y1="21" x2="20" y2="16"/><line x1="20" y1="12" x2="20" y2="3"/><line x1="2" y1="14" x2="6" y2="14"/><line x1="10" y1="8" x2="14" y2="8"/><line x1="18" y1="16" x2="22" y2="16"/></svg>`,
    clean: `<svg width="19" height="19" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round"><path d="M12 3l1.9 5.8L20 11l-6.1 2.2L12 19l-1.9-5.8L4 11l6.1-2.2z"/></svg>`,
    sound: `<svg width="19" height="19" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round"><polygon points="11 5 6 9 2 9 2 15 6 15 11 19 11 5"/><path d="M15.54 8.46a5 5 0 0 1 0 7.07"/><path d="M19.07 4.93a10 10 0 0 1 0 14.14"/></svg>`,
    user: `<svg width="19" height="19" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round"><path d="M20 21v-2a4 4 0 0 0-4-4H8a4 4 0 0 0-4 4v2"/><circle cx="12" cy="7" r="4"/></svg>`,
    gear: `<svg width="19" height="19" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="3"/><path d="M19.4 15a1.65 1.65 0 0 0 .33 1.82l.06.06a2 2 0 1 1-2.83 2.83l-.06-.06a1.65 1.65 0 0 0-1.82-.33 1.65 1.65 0 0 0-1 1.51V21a2 2 0 1 1-4 0v-.09A1.65 1.65 0 0 0 9 19.4a1.65 1.65 0 0 0-1.82.33l-.06.06a2 2 0 1 1-2.83-2.83l.06-.06a1.65 1.65 0 0 0 .33-1.82 1.65 1.65 0 0 0-1.51-1H3a2 2 0 1 1 0-4h.09A1.65 1.65 0 0 0 4.6 9a1.65 1.65 0 0 0-.33-1.82l-.06-.06a2 2 0 1 1 2.83-2.83l.06.06a1.65 1.65 0 0 0 1.82.33H9a1.65 1.65 0 0 0 1-1.51V3a2 2 0 1 1 4 0v.09a1.65 1.65 0 0 0 1 1.51 1.65 1.65 0 0 0 1.82-.33l.06-.06a2 2 0 1 1 2.83 2.83l-.06.06a1.65 1.65 0 0 0-.33 1.82V9c.26.6.85 1 1.51 1H21a2 2 0 1 1 0 4h-.09a1.65 1.65 0 0 0-1.51 1z"/></svg>`,
    wifi: `<svg width="17" height="17" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M5 12.55a11 11 0 0 1 14.08 0"/><path d="M1.42 9a16 16 0 0 1 21.16 0"/><path d="M8.53 16.11a6 6 0 0 1 6.95 0"/><line x1="12" y1="20" x2="12.01" y2="20"/></svg>`,
    bluetooth: `<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round"><polyline points="6.5 6.5 17.5 17.5 12 23 12 1 17.5 6.5 6.5 17.5"/></svg>`,
    hdmi: `<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round"><path d="M4 9h16v4l-2 2H6l-2-2V9z"/><line x1="8" y1="9" x2="8" y2="5"/><line x1="16" y1="9" x2="16" y2="5"/><line x1="9" y1="15" x2="9" y2="19"/><line x1="15" y1="15" x2="15" y2="19"/></svg>`,
    lock: `<svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.1" stroke-linecap="round" stroke-linejoin="round"><rect x="4" y="11" width="16" height="10" rx="2"/><path d="M8 11V7a4 4 0 0 1 8 0v4"/></svg>`,
    clock: `<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="9"/><polyline points="12 7 12 12 15.5 14"/></svg>`,
    grid: `<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round"><rect x="3" y="3" width="7" height="7" rx="1.5"/><rect x="14" y="3" width="7" height="7" rx="1.5"/><rect x="14" y="14" width="7" height="7" rx="1.5"/><rect x="3" y="14" width="7" height="7" rx="1.5"/></svg>`,
    search: `<svg width="19" height="19" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.1" stroke-linecap="round" stroke-linejoin="round"><circle cx="11" cy="11" r="8"/><line x1="21" y1="21" x2="16.65" y2="16.65"/></svg>`,
    mic: `<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><rect x="9" y="2" width="6" height="11" rx="3"/><path d="M5 10a7 7 0 0 0 14 0"/><line x1="12" y1="17" x2="12" y2="21"/><line x1="8" y1="21" x2="16" y2="21"/></svg>`,
    external: `<svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M18 13v6a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V8a2 2 0 0 1 2-2h6"/><polyline points="15 3 21 3 21 9"/><line x1="10" y1="14" x2="21" y2="3"/></svg>`,
    chevron: `<svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><polyline points="9 18 15 12 9 6"/></svg>`,
    plus: `<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><line x1="12" y1="5" x2="12" y2="19"/><line x1="5" y1="12" x2="19" y2="12"/></svg>`,
    reset: `<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round"><polyline points="1 4 1 10 7 10"/><path d="M3.51 15a9 9 0 1 0 2.13-9.36L1 10"/></svg>`,
    eye: `<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round"><path d="M1 12s4-8 11-8 11 8 11 8-4 8-11 8-11-8-11-8z"/><circle cx="12" cy="12" r="3"/></svg>`
};

/* Colores de avatar sin nada de morado */
const AVATAR_GRADIENTS = [
    'linear-gradient(135deg, #0284c7, #38bdf8)',
    'linear-gradient(135deg, #334155, #64748b)',
    'linear-gradient(135deg, #059669, #34d399)',
    'linear-gradient(135deg, #d97706, #fbbf24)',
    'linear-gradient(135deg, #dc2626, #f87171)',
    'linear-gradient(135deg, #0f172a, #475569)'
];

/* Temas de brillo para la app seleccionada (sin morado) */
const GLOW_THEMES = {
    white: { label: 'Blanco PS5',    border: 'rgba(255, 255, 255, 0.96)', glow: 'rgba(186, 224, 255, 0.55)' },
    ice:   { label: 'Azul Consola',  border: '#60a5fa',                   glow: 'rgba(59, 130, 246, 0.72)' },
    cyan:  { label: 'Azul Hielo',    border: '#7dd3fc',                   glow: 'rgba(56, 189, 248, 0.72)' },
    steel: { label: 'Plata Discreto', border: '#e2e8f0',                  glow: 'rgba(203, 213, 225, 0.45)' }
};

const CLOCK_STYLES = {
    subtle: { label: 'Muy transparente',       fill: 'rgba(255, 255, 255, 0.14)', stroke: 'rgba(255, 255, 255, 0.36)' },
    medium: { label: 'Liquid Glass (Original)', fill: 'rgba(255, 255, 255, 0.24)', stroke: 'rgba(255, 255, 255, 0.48)' },
    clear:  { label: 'Más nítido',             fill: 'rgba(255, 255, 255, 0.48)', stroke: 'rgba(255, 255, 255, 0.75)' }
};

const DEFAULT_STATE = {
    profiles: [
        { id: 'antonio',  name: 'Antonio',  email: 'Cuenta principal', tag: 'Perfil principal', initial: 'A', gradient: AVATAR_GRADIENTS[0], pin: '' },
        { id: 'familia',  name: 'Familia',  email: 'Sala Sansui',      tag: 'Uso familiar',     initial: 'F', gradient: AVATAR_GRADIENTS[1], pin: '' },
        { id: 'invitado', name: 'Invitado', email: 'Acceso local',     tag: 'Acceso rápido',    initial: 'I', gradient: AVATAR_GRADIENTS[2], pin: '' }
    ],
    activeProfileId: 'antonio',
    settings: {
        askProfileOnBoot: true,
        wifiName: 'Wi-Fi conectado',
        clock24h: false,
        showClock: true,
        clockOpacity: 'medium',
        wavesEnabled: true,
        particlesEnabled: true,
        glowTheme: 'white',
        soundEnabled: true,
        soundVolume: 0.55,
        autoCleanOnBoot: false,
        deviceName: 'Sansui Google TV'
    },
    hiddenAppIds: [],
    appCaches: {
        youtube: 340,
        netflix: 420,
        disney: 210,
        prime: 185,
        max: 260,
        spotify: 150,
        twitch: 295,
        plex: 120,
        appletv: 95
    },
    notifications: [
        { id: 1, app: 'Clean Your TV', title: 'Optimización lista',          desc: 'Puedes liberar memoria RAM y caché acumulada.',       time: 'Ahora',   unread: true },
        { id: 2, app: 'Netflix',       title: 'Nuevos episodios disponibles', desc: 'Continúa viendo tu serie desde donde la dejaste.',   time: 'Hace 2h', unread: true },
        { id: 3, app: 'Sansui TV',     title: 'Ajustes nativos disponibles',  desc: 'Tus modos de sonido e imagen siguen intactos en TV.', time: 'Ayer',    unread: true }
    ]
};

function cloneObj(obj) {
    return JSON.parse(JSON.stringify(obj));
}

function loadState() {
    try {
        const raw = localStorage.getItem(STORAGE_KEY);
        if (!raw) return cloneObj(DEFAULT_STATE);
        const parsed = JSON.parse(raw);
        return {
            ...cloneObj(DEFAULT_STATE),
            ...parsed,
            settings: { ...DEFAULT_STATE.settings, ...(parsed.settings || {}) },
            appCaches: { ...DEFAULT_STATE.appCaches, ...(parsed.appCaches || {}) }
        };
    } catch (e) {
        return cloneObj(DEFAULT_STATE);
    }
}

let appState = loadState();

function saveState() {
    try {
        localStorage.setItem(STORAGE_KEY, JSON.stringify(appState));
    } catch (e) {}
}

function getActiveProfile() {
    return appState.profiles.find(p => p.id === appState.activeProfileId) || appState.profiles[0];
}

/* =========================================================
   SONIDOS SUAVES ESTILO PS5
========================================================= */
let audioCtx = null;

function playTone(freq, duration = 0.08, type = 'sine', baseGain = 0.06, slideTo = null) {
    if (!appState.settings.soundEnabled) return;
    try {
        if (!audioCtx) audioCtx = new (window.AudioContext || window.webkitAudioContext)();
        if (audioCtx.state === 'suspended') audioCtx.resume();
        const osc = audioCtx.createOscillator();
        const gain = audioCtx.createGain();
        const vol = Math.max(0.005, baseGain * appState.settings.soundVolume);

        osc.type = type;
        osc.frequency.setValueAtTime(freq, audioCtx.currentTime);
        if (slideTo) osc.frequency.exponentialRampToValueAtTime(slideTo, audioCtx.currentTime + duration);

        gain.gain.setValueAtTime(0.0001, audioCtx.currentTime);
        gain.gain.exponentialRampToValueAtTime(vol, audioCtx.currentTime + 0.015);
        gain.gain.exponentialRampToValueAtTime(0.0001, audioCtx.currentTime + duration);

        osc.connect(gain);
        gain.connect(audioCtx.destination);
        osc.start();
        osc.stop(audioCtx.currentTime + duration + 0.02);
    } catch (e) {}
}

const sfx = {
    move:    () => playTone(520, 0.075, 'sine', 0.055, 640),
    tab:     () => playTone(420, 0.1,   'triangle', 0.055, 580),
    confirm: () => {
        playTone(523.25, 0.15, 'sine', 0.065, 659.25);
        setTimeout(() => playTone(783.99, 0.2, 'sine', 0.055), 55);
    },
    back:   () => playTone(440, 0.11, 'sine', 0.055, 310),
    toggle: () => playTone(600, 0.09, 'sine', 0.055, 760)
};

/* =========================================================
   GENERADOR DE BANNERS
========================================================= */
function makeBannerSvg(cfg) {
    const svg = `
    <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 1600 900" preserveAspectRatio="xMidYMid slice">
        <defs>
            <radialGradient id="g1" cx="${cfg.cx1 || '70%'}" cy="${cfg.cy1 || '30%'}" r="75%">
                <stop offset="0%" stop-color="${cfg.c1}" stop-opacity="0.95"/>
                <stop offset="48%" stop-color="${cfg.c2}" stop-opacity="0.88"/>
                <stop offset="100%" stop-color="${cfg.c3}" stop-opacity="1"/>
            </radialGradient>
            <radialGradient id="g2" cx="${cfg.cx2 || '25%'}" cy="${cfg.cy2 || '75%'}" r="60%">
                <stop offset="0%" stop-color="${cfg.accent}" stop-opacity="0.45"/>
                <stop offset="100%" stop-color="${cfg.accent}" stop-opacity="0"/>
            </radialGradient>
            <linearGradient id="horizon" x1="0" y1="0" x2="0" y2="1">
                <stop offset="0%" stop-color="#000" stop-opacity="0"/>
                <stop offset="100%" stop-color="#05070c" stop-opacity="0.85"/>
            </linearGradient>
        </defs>
        <rect width="1600" height="900" fill="url(#g1)"/>
        <rect width="1600" height="900" fill="url(#g2)"/>
        ${cfg.art || ''}
        <rect width="1600" height="900" fill="url(#horizon)"/>
    </svg>`;
    return `url("data:image/svg+xml;charset=utf-8,${encodeURIComponent(svg)}")`;
}

/* =========================================================
   APPS DEL TELEVISOR (LOGOS SVG AUTÉNTICOS)
========================================================= */
const ALL_APPS = [
    {
        id: 'youtube',
        name: 'YouTube',
        sizeMB: 245,
        subtitle: 'Videos, música y directos • Presiona OK para abrir',
        tabs: ['foryou', 'apps', 'library'],
        cardBg: '#1c1c20',
        customImage: '',
        banner: makeBannerSvg({
            c1: '#7f1d1d', c2: '#270a0d', c3: '#09090d', accent: '#ef4444', cx1: '65%', cy1: '22%',
            art: `<circle cx="1180" cy="280" r="240" fill="#ff0000" opacity="0.14"/>
                  <polygon points="1140,210 1280,280 1140,350" fill="#ffffff" opacity="0.12"/>`
        }),
        logo: `<svg viewBox="0 0 120 120"><rect x="14" y="28" width="92" height="64" rx="18" fill="#FF0000"/><polygon points="50,45 50,75 78,60" fill="#FFFFFF"/></svg>`
    },
    {
        id: 'netflix',
        name: 'Netflix',
        sizeMB: 310,
        subtitle: 'Cine y series • Presiona OK para abrir',
        tabs: ['foryou', 'movies', 'shows', 'apps', 'library'],
        cardBg: '#0b0b0d',
        customImage: '',
        banner: makeBannerSvg({
            c1: '#b91c1c', c2: '#3b0a14', c3: '#070a14', accent: '#f97316', cx1: '52%', cy1: '18%', cx2: '80%', cy2: '35%',
            art: `<path d="M0 530 L1600 530 L1600 900 L0 900 Z" fill="#090d16" opacity="0.72"/>
                  <polygon points="760,530 840,530 980,900 620,900" fill="#181c28" opacity="0.8"/>
                  <line x1="800" y1="530" x2="800" y2="900" stroke="#fbbf24" stroke-width="5" stroke-dasharray="28 24" opacity="0.55"/>
                  <path d="M1260 60 L1210 190 L1255 190 L1185 330" stroke="#93c5fd" stroke-width="4" fill="none" opacity="0.45"/>`
        }),
        logo: `<svg viewBox="0 0 120 120"><path d="M35 18h16v84H35z" fill="#B1060F"/><path d="M69 18h16v84H69z" fill="#B1060F"/><path d="M35 18h17l33 84H68z" fill="#E50914"/></svg>`
    },
    {
        id: 'disney',
        name: 'Disney+',
        sizeMB: 198,
        subtitle: 'Películas, series y clásicos • Presiona OK para abrir',
        tabs: ['foryou', 'movies', 'shows', 'apps'],
        cardBg: 'linear-gradient(155deg, #061c5c, #0f4c9c)',
        customImage: '',
        banner: makeBannerSvg({
            c1: '#1d4ed8', c2: '#0b1d4a', c3: '#050816', accent: '#38bdf8', cx1: '55%', cy1: '24%',
            art: `<path d="M320 420 Q800 100 1280 390" stroke="#7dd3fc" stroke-width="5" fill="none" opacity="0.5"/>
                  <circle cx="800" cy="310" r="240" fill="#38bdf8" opacity="0.14"/>`
        }),
        logo: `<svg viewBox="0 0 120 120"><path d="M24 52 Q60 16 96 46" stroke="#7dd3fc" stroke-width="4.5" fill="none" stroke-linecap="round"/><text x="60" y="75" text-anchor="middle" fill="#fff" font-size="25" font-weight="800" font-family="Georgia, serif">Disney+</text></svg>`
    },
    {
        id: 'prime',
        name: 'Prime Video',
        sizeMB: 175,
        subtitle: 'Amazon Originals y películas • Presiona OK para abrir',
        tabs: ['foryou', 'movies', 'shows', 'apps'],
        cardBg: 'linear-gradient(155deg, #0073e6, #00a8e1)',
        customImage: '',
        banner: makeBannerSvg({
            c1: '#0284c7', c2: '#082f49', c3: '#040914', accent: '#38bdf8', cx1: '68%', cy1: '26%',
            art: `<path d="M520 420 Q820 530 1120 400" stroke="#38bdf8" stroke-width="10" fill="none" stroke-linecap="round" opacity="0.32"/>`
        }),
        logo: `<svg viewBox="0 0 120 120"><text x="60" y="54" text-anchor="middle" fill="#fff" font-size="23" font-weight="800">prime</text><text x="60" y="77" text-anchor="middle" fill="#fff" font-size="22" font-weight="600">video</text><path d="M30 88 Q60 104 90 87" stroke="#ffffff" stroke-width="5" fill="none" stroke-linecap="round"/></svg>`
    },
    {
        id: 'max',
        name: 'Max',
        sizeMB: 215,
        subtitle: 'HBO, Warner Bros. y estrenos • Presiona OK para abrir',
        tabs: ['foryou', 'movies', 'shows', 'apps'],
        cardBg: 'linear-gradient(155deg, #001489, #0a2ea8)',
        customImage: '',
        banner: makeBannerSvg({
            c1: '#1e40af', c2: '#0b1947', c3: '#050814', accent: '#60a5fa', cx1: '60%', cy1: '24%',
            art: `<circle cx="960" cy="290" r="280" fill="#2563eb" opacity="0.22"/>`
        }),
        logo: `<svg viewBox="0 0 120 120"><text x="60" y="72" text-anchor="middle" fill="#fff" font-size="36" font-weight="900" letter-spacing="-1">max</text></svg>`
    },
    {
        id: 'spotify',
        name: 'Spotify',
        sizeMB: 140,
        subtitle: 'Tu música favorita en tu TV • Presiona OK para abrir',
        tabs: ['foryou', 'apps', 'library'],
        cardBg: '#0c1210',
        customImage: '',
        banner: makeBannerSvg({
            c1: '#15803d', c2: '#06331b', c3: '#050908', accent: '#22c55e', cx1: '66%', cy1: '28%',
            art: `<circle cx="1080" cy="320" r="260" fill="#22c55e" opacity="0.16"/>`
        }),
        logo: `<svg viewBox="0 0 120 120"><circle cx="60" cy="60" r="44" fill="#1DB954"/><path d="M38 49 Q62 41 84 52" stroke="#0b0f0d" stroke-width="7" fill="none" stroke-linecap="round"/><path d="M42 63 Q62 57 80 66" stroke="#0b0f0d" stroke-width="6" fill="none" stroke-linecap="round"/><path d="M46 76 Q61 72 75 79" stroke="#0b0f0d" stroke-width="5" fill="none" stroke-linecap="round"/></svg>`
    },
    {
        id: 'twitch',
        name: 'Twitch',
        sizeMB: 190,
        subtitle: 'Streams en vivo y gaming • Presiona OK para abrir',
        tabs: ['foryou', 'apps', 'library'],
        cardBg: '#772ce8',
        customImage: '',
        banner: makeBannerSvg({
            c1: '#334155', c2: '#111827', c3: '#06080d', accent: '#94a3b8', cx1: '62%', cy1: '26%',
            art: `<rect x="920" y="150" width="320" height="240" rx="34" fill="#ffffff" opacity="0.06"/>`
        }),
        logo: `<svg viewBox="0 0 120 120"><path d="M32 22 L92 22 L92 68 L74 86 L58 86 L46 98 L46 86 L28 86 L28 36 Z" fill="#FFFFFF"/><rect x="52" y="42" width="9" height="24" rx="2" fill="#772CE8"/><rect x="70" y="42" width="9" height="24" rx="2" fill="#772CE8"/></svg>`
    },
    {
        id: 'plex',
        name: 'Plex',
        sizeMB: 162,
        subtitle: 'Tu servidor de cine personal • Presiona OK para abrir',
        tabs: ['foryou', 'movies', 'apps', 'library'],
        cardBg: '#121318',
        customImage: '',
        banner: makeBannerSvg({
            c1: '#b45309', c2: '#2d1a07', c3: '#08080c', accent: '#f59e0b', cx1: '64%', cy1: '28%',
            art: `<polygon points="960,160 1120,310 960,460 1045,460 1205,310 1045,160" fill="#f59e0b" opacity="0.2"/>`
        }),
        logo: `<svg viewBox="0 0 120 120"><text x="60" y="72" text-anchor="middle" fill="#fff" font-size="34" font-weight="800">pl<tspan fill="#E5A00D">e</tspan>x</text></svg>`
    },
    {
        id: 'appletv',
        name: 'Apple TV',
        sizeMB: 135,
        subtitle: 'Apple Originals y cine 4K • Presiona OK para abrir',
        tabs: ['foryou', 'movies', 'shows', 'apps'],
        cardBg: '#16171d',
        customImage: '',
        banner: makeBannerSvg({
            c1: '#334155', c2: '#0f172a', c3: '#05070c', accent: '#e2e8f0', cx1: '58%', cy1: '22%',
            art: `<circle cx="960" cy="270" r="280" fill="#cbd5e1" opacity="0.1"/>`
        }),
        logo: `<svg viewBox="0 0 120 120"><path d="M46 47c-4.5 0-8 3.2-8 9.2 0 6.5 4.2 13.8 8.3 13.8 1.9 0 2.8-1.1 4.8-1.1 2 0 2.8 1.1 4.8 1.1 4.1 0 7.7-7.1 7.7-11.2-3.5-1.6-4.7-6.6-1.2-9.2-1.8-1.8-4.2-2.6-6.2-2.6-2.3 0-4 1.2-5.1 1.2-1.1 0-2.9-1.2-5.1-1.2z" fill="#fff"/><path d="M51.8 45.2c1.8-2.2 2.8-4.8 2.5-7.4-2.5.2-5.3 1.7-7 3.8-1.5 1.8-2.7 4.5-2.3 7.1 2.7.2 5.2-1.4 6.8-3.5z" fill="#fff"/><text x="82" y="70" text-anchor="middle" fill="#fff" font-size="32" font-weight="700">tv</text></svg>`
    }
];

/* =========================================================
   CATEGORÍAS REALES DE CONFIGURACIÓN (CON SVG)
========================================================= */
const SETTINGS_CATS = [
    { id: 'sansui',     title: 'Ajustes del TV Sansui',  sub: 'Imagen, sonido, Wi-Fi y HDMI',     icon: UI_ICONS.tv },
    { id: 'appearance', title: 'Apariencia del Launcher', sub: 'Reloj, brillo y ondas PS5',       icon: UI_ICONS.sliders },
    { id: 'apps',       title: 'Clean TV y Apps',         sub: 'Memoria, caché y visibilidad',    icon: UI_ICONS.clean },
    { id: 'sound',      title: 'Sonidos del Menú',        sub: 'Efectos suaves al navegar',       icon: UI_ICONS.sound },
    { id: 'profiles',   title: 'Perfiles del Launcher',   sub: 'Cuentas, PIN e inicio rápido',    icon: UI_ICONS.user },
    { id: 'system',     title: 'Sistema del Launcher',    sub: 'Nombre del TV y restablecer',     icon: UI_ICONS.gear }
];