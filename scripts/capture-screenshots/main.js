// Takes the AlternativeTo screenshots from the real Clipmer UI.
//
//   node scripts/capture-screenshots/run.js [out-dir]
//
// out-dir defaults to marketing/alternativeto/. run.js creates the temporary
// demo profile, starts Electron on this file and deletes the profile after.
//
// This loads the app's own preload.js and renderer/index.html, so every pixel
// is the shipping UI. What it does NOT load is linux/main.js: that would start
// polling the live clipboard (and record whatever is on it into the history),
// register the GNOME/KDE keybindings and install the paste extension. Instead
// this file answers the preload's IPC channels from a demo profile (demo-data.js)
// kept in a temporary userData directory that run.js deletes afterwards. Nothing reads
// or writes the clipboard, ~/.config/clipmer or any desktop setting, and Pro is
// switched on in the demo profile only.
//
// Windows are rendered offscreen, so nothing appears on screen while it runs.

const { app, BrowserWindow, ipcMain } = require('electron');
const fs = require('fs');
const path = require('path');
const { buildProfile } = require('./demo-data');

const REPO = path.resolve(__dirname, '..', '..');
const APP_DIR = path.join(REPO, 'linux');
const OUT_DIR = path.resolve(process.argv.find((a, i) => i >= 2 && !a.startsWith('-')) || path.join(REPO, 'marketing', 'alternativeto'));

const OUT_W = 1280;
const OUT_H = 800;
const POPUP_W = 440;
const POPUP_H = 720;
// Render at 2x and scale down once at the end, so text is supersampled rather
// than drawn straight at 1x.
const SCALE = 2;

const DEMO_DIR = process.env.CLIPMER_DEMO_DIR;
if (!DEMO_DIR) {
  console.error('Run this through run.js, which creates the demo profile directory.');
  process.exit(1);
}
app.setPath('userData', DEMO_DIR);
app.commandLine.appendSwitch('force-device-scale-factor', String(SCALE));

const profile = buildProfile();
fs.writeFileSync(path.join(DEMO_DIR, 'demo-profile.json'), JSON.stringify(profile, null, 2));

// ─── IPC, answered from the demo profile ────────────────────────────────────────

const s = profile.settings;
const handlers = {
  'get-app-version': () => require(path.join(APP_DIR, 'package.json')).version,
  'get-history': () => profile.history,
  'get-groups': () => profile.groups,
  'get-stats': () => ({
    historyTotal: profile.history.length,
    historyNotes: profile.history.filter((e) => e.note).length,
    totalGroups: profile.groups.length,
    groupedEntries: new Set(profile.groups.flatMap((g) => g.memberIds)).size,
    totalBytes: Buffer.byteLength(JSON.stringify(profile.history) + JSON.stringify(profile.groups)),
  }),
  'get-theme': () => s.theme,
  'get-accent': () => s.accentColor,
  'get-shortcut': () => s.shortcut,
  'get-effective-shortcut': () => s.shortcut,
  'get-auto-paste': () => s.autoPaste,
  'get-auto-paste-status': () => null,
  'get-auto-scroll-top': () => s.autoScrollTop,
  'get-auto-clear-search': () => s.autoClearSearch,
  'get-close-settings-on-open': () => s.closeSettingsOnOpen,
  'get-auto-focus-first': () => s.autoFocusFirst,
  'get-active-filter': () => s.activeFilter,
  'set-active-filter': (_e, v) => { s.activeFilter = v; },
  'get-window-opacity': () => s.windowOpacity,
  'get-font-size': () => s.fontSize,
  'get-minimal-view': () => s.minimalView,
  'get-remember-position': () => s.rememberPosition,
  'get-autostart': () => s.autostart,
  // The real command string, from the module main.js gets it from. Pure: no
  // electron, no store.
  'get-copyq-export-command': () => require(path.join(APP_DIR, 'textimport.js')).COPYQ_EXPORT_COMMAND,
  'license:info': () => ({ isPro: profile.pro, email: profile.pro ? profile.licenseEmail : '' }),
  'license:isPro': () => profile.pro,
};

// Every other channel the preload exposes — copy, paste, hide, the setters,
// backup, import — is a no-op here. Read from preload.js rather than listed, so
// a channel added to the app later can't make the renderer hang on an
// unanswered invoke.
const preloadSrc = fs.readFileSync(path.join(APP_DIR, 'preload.js'), 'utf8');
for (const [, channel] of preloadSrc.matchAll(/invoke\('([^']+)'/g)) {
  ipcMain.handle(channel, handlers[channel] || (() => ({ success: false })));
}

// ─── Scenes ─────────────────────────────────────────────────────────────────────

const SCENES = [
  {
    file: '01-history.png',
    title: 'Every copy, kept',
    body: 'Ctrl+Shift+D opens your clipboard history over the app you are in.',
    setup: '',
  },
  {
    file: '02-search.png',
    title: 'Type to search',
    body: 'Matches anywhere in an entry. Enter copies it back.',
    setup: `
      const el = document.getElementById('search');
      el.focus();
      el.value = 'addr';
      el.dispatchEvent(new Event('input', { bubbles: true }));
    `,
  },
  {
    file: '03-folders-notes.png',
    title: 'Folders and notes',
    body: 'Pro: file entries into folders, and add notes you can search with Tab.',
    setup: `
      [...document.querySelectorAll('.folder-tab')]
        .find((t) => t.title === 'Replies')?.click();
    `,
  },
  {
    file: '04-copyq-import.png',
    title: 'Import from CopyQ',
    body: 'Bring your history over from CopyQ or any text export.',
    setup: `
      document.getElementById('fab-settings').click();
      await new Promise((r) => setTimeout(r, 300));
      document.getElementById('text-import-section').scrollIntoView({ block: 'start' });
    `,
  },
];

const wait = (ms) => new Promise((r) => setTimeout(r, ms));

function offscreenWindow(width, height, extra = {}) {
  return new BrowserWindow({
    width,
    height,
    show: false,
    frame: false,
    transparent: true,
    ...extra,
    webPreferences: {
      offscreen: true,
      // A red squiggle under the search term is noise in a screenshot.
      spellcheck: false,
      contextIsolation: true,
      nodeIntegration: false,
      ...(extra.webPreferences || {}),
    },
  });
}

async function capturePopup(scene) {
  // Each scene starts from the same state; scene 03's folder tab would
  // otherwise still be selected in 04.
  s.activeFilter = 'all';
  const win = offscreenWindow(POPUP_W, POPUP_H, {
    webPreferences: { preload: path.join(APP_DIR, 'preload.js') },
  });
  win.webContents.setFrameRate(30);
  await win.loadFile(path.join(APP_DIR, 'renderer', 'index.html'));
  // DOMContentLoaded kicks off a chain of awaited IPC calls; give it time to
  // settle and paint.
  await wait(800);
  await win.webContents.executeJavaScript(`(async () => { ${scene.setup} })()`);
  await wait(700);
  const image = await win.webContents.capturePage();
  win.destroy();
  return image;
}

// The backdrop follows the app theme, so a dark window never sits on a light
// page or the other way round.
const STAGE = {
  dark: { bg: 'radial-gradient(120% 90% at 85% 40%, #2b2927 0%, #171615 100%)', fallback: '#171615',
    title: '#EEEEEC', body: '#A9A9A9', brand: '#D6D6D4', shadow: '0 2px 6px rgba(0,0,0,.35), 0 28px 72px rgba(0,0,0,.55)' },
  light: { bg: 'radial-gradient(120% 90% at 85% 40%, #f7f5f3 0%, #e6e3e0 100%)', fallback: '#e6e3e0',
    title: '#1a1a1a', body: '#555555', brand: '#3b3b3b', shadow: '0 2px 6px rgba(0,0,0,.08), 0 24px 64px rgba(40,30,20,.22)' },
};

function stageHtml(scene, popupFile) {
  const logo = path.join(APP_DIR, 'assets', 'icons', '128x128.png');
  const c = STAGE[s.theme] || STAGE.dark;
  return `<!doctype html><html><head><meta charset="utf-8"><style>
    * { margin: 0; box-sizing: border-box; }
    html, body { width: ${OUT_W}px; height: ${OUT_H}px; overflow: hidden; }
    body {
      font-family: 'Ubuntu', 'Cantarell', sans-serif;
      background: ${c.fallback};
      background: ${c.bg};
      color: ${c.title};
      display: grid;
      grid-template-columns: 1fr ${POPUP_W}px;
      align-items: center;
      gap: 72px;
      padding: 0 104px 0 96px;
    }
    .brand { display: flex; align-items: center; gap: 14px; font-size: 22px; font-weight: 500; color: ${c.brand}; }
    .brand img { width: 44px; height: 44px; }
    h1 { font-size: 52px; line-height: 1.08; font-weight: 500; letter-spacing: -0.01em; margin: 40px 0 20px; text-wrap: balance; }
    p { font-size: 22px; line-height: 1.45; color: ${c.body}; max-width: 30ch; }
    .popup { width: ${POPUP_W}px; height: ${POPUP_H}px; border-radius: 10px;
      box-shadow: ${c.shadow}; }
    .popup img { display: block; width: 100%; height: 100%; }
  </style></head><body>
    <div>
      <div class="brand"><img src="file://${logo}" alt="">Clipmer</div>
      <h1>${scene.title}</h1>
      <p>${scene.body}</p>
    </div>
    <div class="popup"><img src="${popupFile}" alt=""></div>
  </body></html>`;
}

async function compose(scene, popup) {
  const popupFile = path.join(DEMO_DIR, scene.file);
  fs.writeFileSync(popupFile, popup.toPNG());
  const htmlFile = path.join(DEMO_DIR, scene.file.replace('.png', '.html'));
  fs.writeFileSync(htmlFile, stageHtml(scene, path.basename(popupFile)));

  const win = offscreenWindow(OUT_W, OUT_H);
  await win.loadFile(htmlFile);
  await wait(400);
  const shot = await win.webContents.capturePage();
  win.destroy();
  return shot.resize({ width: OUT_W, height: OUT_H, quality: 'best' });
}

// Each scene destroys its windows before the next opens, and Electron's default
// is to quit the moment the last window closes.
app.on('window-all-closed', () => {});

app.whenReady().then(async () => {
  let failed = false;
  try {
    fs.mkdirSync(OUT_DIR, { recursive: true });
    for (const scene of SCENES) {
      const popup = await capturePopup(scene);
      const out = await compose(scene, popup);
      fs.writeFileSync(path.join(OUT_DIR, scene.file), out.toPNG());
      const { width, height } = out.getSize();
      console.log(`${scene.file}  ${width}x${height}`);
    }
  } catch (err) {
    failed = true;
    console.error(err);
  } finally {
    app.exit(failed ? 1 : 0);
  }
});
