# AlternativeTo listing: Clipmer

## Basics

- **Name:** Clipmer
- **Website:** https://clipmer.app
- **Platform:** Linux
- **License:** Freemium / Proprietary
  (The code is source-available under the PolyForm Strict License 1.0.0, which is not an
  open-source licence, so "Proprietary" is the right AlternativeTo choice.)
- **Logo:** `logo-512.png`

## Short description

Win+V-style clipboard history for Linux on Wayland. Press Ctrl+Shift+D, type a few
letters and press Enter to copy back anything you copied earlier.

## Long description

Clipmer keeps a searchable history of the text you copy on Linux. Press Ctrl+Shift+D to
open it over the app you are in, type a few letters to filter it, and press Enter to copy
the entry back to the clipboard. Auto-paste on select works on GNOME only; it is off by
default, and on other desktops you paste with Ctrl+V yourself. Clipmer ships as .deb,
.rpm and AppImage, and can import your existing history from CopyQ or any plain-text
export. The free version keeps your last 100 items. Pro is a one-time $9 and adds
folders, notes with note search, a minimal view, 200 entries and encrypted backup. The
app makes no network connections and collects no usage data.

## Feature tags

- Clipboard history
- Wayland support
- Keyboard shortcuts
- Search
- Encrypted backup
- Works offline
- No tracking

None dropped; each is backed by the code (see the check below).

## Alternative to

| App | Honest one-liner |
|---|---|
| Windows Clipboard History | Clipmer gives Linux the same open-pick-paste flow as Win+V, which exists only on Windows. |
| Ditto | Ditto is a free, open-source Windows clipboard manager; Clipmer covers the same need on Linux. |
| Maccy | Maccy is a free, open-source, keyboard-first history for macOS; Clipmer works the same way on Linux. |
| Paste | Paste is a subscription app for Apple devices; Clipmer is Linux-only and Pro is a one-time $9. |
| CopyQ | CopyQ is free, open source and far more configurable (scripting, images); Clipmer is simpler, text-only, and can import your CopyQ history. |
| GPaste | GPaste is a free, open-source clipboard manager built into GNOME; Clipmer is a separate app that also wires its shortcut on KDE Plasma. |
| Clipboard Indicator | Clipboard Indicator is a free GNOME Shell extension in the top bar; Clipmer is a separate searchable window that also runs outside GNOME. |
| Diodon | Diodon is a free, lightweight GTK clipboard manager; Clipmer adds type-to-search across full entries and, with Pro, folders and notes. |

## Screenshots (1280×800, dark theme: the app's default)

| File | Caption |
|---|---|
| `01-history.png` | Every copy, kept: Ctrl+Shift+D opens your clipboard history over the app you are in. |
| `02-search.png` | Type to search: matches anywhere in an entry. Enter copies it back. |
| `03-folders-notes.png` | Folders and notes (Pro): file entries into folders, and add notes you can search with Tab. |
| `04-copyq-import.png` | Import from CopyQ: bring your history over from CopyQ or any text export. |

All screenshot content is made up (example.com addresses, 555-01xx numbers, 192.0.2.x, a
key labelled "not a real key"). None shows a terminal or auto-paste. To regenerate them:
`node scripts/capture-screenshots/run.js` from the repo root.

## Claims checked against the code

| Claim | Where it is true |
|---|---|
| Ctrl+Shift+D (fallback Ctrl+Shift+B) | `linux/profile.js` `defaultShortcut` / `fallbackShortcut` |
| Free keeps 100, Pro 200 | `linux/main.js` `FREE_HISTORY_LIMIT = 100`, `MAX_HISTORY = 200`, `getVisibleHistory()` |
| Search matches anywhere in an entry | `linux/renderer/app.js` `applyFilter()`, case-insensitive `includes` on content |
| Folders are Pro | `create-group` and the other folder handlers refuse without `license.isPro()` |
| Notes and note search are Pro | `update-note` refuses without Pro; notes mode needs `proActive` in `applyFilter()` |
| Minimal view is Pro | `set-minimal-view` only enables it with Pro |
| Encrypted backup is Pro | `export-backup` / `import-backup-*` refuse without Pro; `linux/backup.js` uses AES-256-GCM with a scrypt key |
| CopyQ import (free) | `linux/textimport.js` `COPYQ_EXPORT_COMMAND`; `import-text-*` handlers have no Pro check |
| Auto-paste is GNOME only, off by default | `simulate-paste` calls the Clipmer GNOME Shell extension over D-Bus; store default `autoPaste: false` |
| .deb / .rpm / AppImage | `linux/package.json` `build.linux.target` |
| $9 one-time | `web/app/pro/layout.tsx`, `web/app/terms/page.tsx` |
| Works offline / no tracking | No HTTP, fetch or telemetry code in `linux/`; renderer CSP sets `connect-src 'none'`; licence keys are checked offline with an Ed25519 signature (`linux/license.js`). The only outbound link is Buy Pro, which opens clipmer.app in your browser. |
