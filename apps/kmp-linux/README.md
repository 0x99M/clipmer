# Clipmer — Kotlin Multiplatform / Compose Desktop spike

A runnable port of Clipmer's core to Kotlin + Compose Desktop, Linux only, built
to answer one question: **could Clipmer be rebuilt in KMP with every feature
intact?**

It is a spike, not a replacement. It runs beside the shipping Electron app
without touching it, so the risky parts can be judged on real hardware instead
of from documentation.

## Run it

```bash
./dev.sh            # run it (isolated from production)
./dev.sh paths      # print exactly what it touches
./dev.sh test       # unit tests
./dev.sh reset      # wipe its data (never production's)
./dev.sh package    # build the .deb, then install it to test auto-paste
```

No JDK is installed system-wide on this machine; `dev.sh` uses the JetBrains
Runtime 25 that ships with Android Studio (`/opt/android-studio/jbr`). Override
with `JAVA_HOME` for any JDK 21+.

## How it stays clear of production

`Profile.kt` keeps **two** names, not one. `binaryName` is what the executable is
called; `stateName` is what every piece of persistent state is named after.

They have to differ, because the GNOME paste helper authorises callers by walking
`/proc/<pid>/exe` and demanding an exact basename:

```js
if (GLib.path_get_basename(exe) === 'clipmer') return true;
```

With a single name the dev build had to be `clipmer-dev`, which the helper
refused — so auto-paste could only be tested by a build that also wrote the real
history. Splitting them gives the dev build the binary name the helper wants
while keeping all of its state under `clipmer-dev`.

| | `prod` (= the Electron build) | `dev` |
|---|---|---|
| binary | `clipmer` | `clipmer` |
| installs to | `/opt/Clipmer/clipmer` | `/opt/clipmer-dev/bin/clipmer` |
| dpkg package | `clipmer` | `clipmer-dev` |
| config | `~/.config/clipmer/` | `~/.config/clipmer-dev/` |
| hotkey | `Ctrl+Shift+D`¹ | `Ctrl+Shift+J` |
| GNOME binding | `clipmer-toggle` | `clipmer-dev-toggle` |
| autostart | `clipmer.desktop` | `clipmer-dev.desktop` |
| auto-paste | works | works (once installed) |
| may install/remove the paste extension | yes | **no** |

¹ documented default; this machine is actually bound to `Ctrl+Shift+K`.

`dev` is the default profile. Production paths require `-Pclipmer.profile=prod`
explicitly, because the cost of getting this wrong is asymmetric: a stray run
writing `~/.config/clipmer/` could truncate a real 200-entry history.

The dev build may *call* the paste helper but may not *manage* it. The extension
is one directory under a fixed UUID that the production app installs and deletes;
a dev build touching it would uninstall auto-paste from under the real app.

jpackage takes the launcher name from `--name` and the install prefix from
`--linux-package-name`, which is what makes this work: same binary name,
different prefix and different package. Verified on the built package — nothing
installs outside `/opt`, so there is no `$PATH` shadowing either.

**Auto-paste needs the installed package.** Run from Gradle, `/proc/<pid>/exe` is
the JVM launcher, so the helper refuses — the same way it refuses the Electron
build under `npm start`.

Two defects are deliberately **not** reproduced: the data file is written `0600`
(production's is mode 666) and atomically (temp file + `ATOMIC_MOVE`), so a kill
mid-write cannot truncate it.

## What the spike established

### 1. SIGUSR1 cannot be ported — and the replacement is better

The Wayland hotkey path in `main.js` is `kill -USR1 $(cat clipmer.pid)`. On a JVM
that is impossible: HotSpot uses SIGUSR1 to implement `Thread.interrupt()` on
Linux, the handler cannot be overridden and cannot be chained.

A **FIFO** replaces it (`ToggleChannel.kt`). The keybinding becomes
`sh -c 'echo t > …/clipmer-dev.toggle'` — same shape, same cost (no JVM on the
hotkey path, so the same latency as `kill`), and strictly better: no stale-PID
hazard, it can carry a payload, and it lives in `$XDG_RUNTIME_DIR`. The
single-instance job moves to a file lock, which the kernel releases on death
however the process dies.

This was the hardest blocker identified before writing any code. It cost about
half a day and is now closed.

### 2. The tray is NOT a KMP problem on this machine — neither build has one

Compose's own `Tray()` is `java.awt.SystemTray`, the XEmbed tray GNOME dropped in
3.26, so this build uses `ComposeNativeTray` (D-Bus StatusNotifierItem) instead.
That part works: the app registers `org.kde.StatusNotifierItem-<pid>-1` on the
session bus.

But on this machine, measured:

- GNOME Shell **50.1**
- `ubuntu-appindicators@ubuntu.com` — **Enabled: No, State: INACTIVE**
- **no `org.kde.StatusNotifierWatcher` on the session bus at all**
- production Clipmer (Electron) has **no SNI registration whatsoever**

So nothing can display a tray icon here, and the Electron build is not
displaying one either. To test the tray fairly:

```bash
gnome-extensions enable ubuntu-appindicators@ubuntu.com
```

The app prints this diagnosis at startup rather than leaving the library's
cryptic `failed to register with watcher` line in the log.

Remaining real caveats, from the library's own docs: on GNOME the primary action
is a double-click where it is a single click elsewhere, submenu items cannot
carry icons, and its `TrayApp` API is marked Alpha. It also ships a JNI `.so`,
which jpackage has to bundle.

### 3. Two shipped bug classes disappear structurally

- **3.4.1** (white GTK scrollbar) existed because two containers were missing
  from a `::-webkit-scrollbar` selector list. Compose draws every pixel; there is
  no platform scrollbar to leak through.
- **3.4.2** (folder tabs leaking into other views) existed because two toggle
  functions each hid several elements by hand and nobody added the new strip to
  both lists. Here visibility is keyed off one state value.

Both were list-you-must-remember-to-extend bugs. Neither is expressible this way.

### 4. The 53 IPC channels collapse to ordinary properties

`main.js` has 53 `ipcMain.handle` channels because Electron forces a process
boundary. Compose has none, so they become properties and methods on `AppState`.
That is the single largest structural saving — and worth being precise about what
it costs: that boundary was also a *security* boundary. `main.js` can be audited
for what the UI may reach (`copy-to-clipboard` takes an id, never an entry,
specifically so a stale renderer copy cannot be written back). Here the same
discipline has to be held by convention instead of by architecture.

### 5. Clipboard under Wayland is a wash, not a regression

AWT's clipboard is X11-based, so it reads through XWayland. But the Electron
build sets no ozone flags and runs under XWayland too, and GNOME's Mutter does
not implement `wlr-data-control` at all — so no clipboard manager can read a
native Wayland clipboard on this desktop, whatever it is written in. Same
constraint, already shipped.

### 6. Encrypted backups are format-compatible — proven, not assumed

`backup.js` is scrypt (N=2^17, r=8) + AES-256-GCM, with the header bound in as
GCM additional data. AES-GCM is in the JCE, but **scrypt is not in the JDK** —
this is the single place in the whole port that needs a third-party crypto
library (BouncyCastle, KDF only; the cipher stays on the platform provider).

Rather than assert compatibility, `src/jvmTest/resources/node-backup.json` was
generated by **the shipping `linux/backup.js` itself**, and the Kotlin
implementation opens it. That exercises the canonical-JSON AAD byte for byte, the
scrypt parameters, the GCM tag split (the JCE appends the tag; Node exposes it
separately) and the base64 field layout. The suite also checks that a wrong
password and an edited entry count both fail authentication, and that hostile KDF
parameters are refused rather than allocated.

This matters more than any other parity item: users keep backups for years, and a
port that could not read existing files would strand them.

### 7. jpackage is not in every JDK

The JetBrains Runtime bundled with Android Studio — the only thing on this
machine that can run Gradle — has **no `jpackage` at all**. It is a runtime for
running IntelliJ, not a full JDK.

The build therefore allows the compile/run JDK and the packaging JDK to differ
(`clipmer.jpackageHome`, auto-detected). Gradle runs on JBR 25; jpackage runs on
OpenJDK 26.

Resulting package, built and inspected:

| | Electron `clipmer` 3.4.2 | KMP `clipmer-dev` 3.4.2 |
|---|---|---|
| `.deb` size | 85 MB | **63 MB** |
| installs to | `/opt/Clipmer/` | `/opt/clipmer-dev/` |
| `Conflicts`/`Replaces` | — | none — installs alongside |

### 8. A collision check the Electron build cannot do

`globalShortcut.register` returns false on a taken X11 combination; the gsettings
path has no such signal — a write always "succeeds" and you get two bindings
fighting with no error anywhere. `ShortcutRegistrar.takenBindings()` reads every
other custom keybinding first and refuses to steal one.

This is not hypothetical: the first run of this build bound the dev profile to
`Ctrl+Shift+D` and nothing reported it.

## Verified on this machine

GNOME Shell 50.1, Wayland session, XWayland available.

- compiles clean, zero deprecation warnings; **25 unit tests pass** (history rules, time buckets, accelerator grammar, backup)
- runs; UI renders; clipboard **captured within ~1s** of a copy and persisted
- data file written `0600` (production's is `666`)
- hotkey bound to `Ctrl+Shift+J`; production's `Ctrl+Shift+K` untouched throughout
- FIFO created `prw-------`, hotkey write consumed, FIFO removed on shutdown
- `~/.config/clipmer/clipmer-data.json` never modified (verified by mtime)
- `.deb` builds and installs to its own prefix
- tray registers an SNI item but no watcher exists on this desktop — see above
- the paste helper is `ACTIVE` and `com.clipmer.PasteHelper` is live on the bus;
  a direct call from a shell is correctly refused with
  `AccessDenied: Only Clipmer may call Paste`

One thing the sandbox could not do: GNOME 50 refuses
`org.gnome.Shell.Screenshot.ScreenshotWindow` to non-Shell callers, so there is
no screenshot here. Run `./dev.sh` and look at it.

## What is implemented

The renderer was ported element for element from `renderer/index.html`,
measurement for measurement from `renderer/style.css`, and behaviour for
behaviour from `renderer/app.js`.

### Views

| | State |
|---|---|
| Header: title, item count, expand/collapse | done |
| Drag strip (minimal view only) | done |
| Search bar: icon, input, content/notes badge with `tab` key hint | done |
| Filter button, showing a count when a folder is active | done |
| Filter dropdown (All entries + every folder, with ticks) | done |
| Folder tab strip with per-folder counts, hidden when no folders exist | done |
| History rows: type badge, 2-line preview, relative time, note field, ⋯ button, folder chips | done |
| Pagination: 25 per page, dashed "Load N more · N hidden" row | done |
| Empty state, and the contextual in-folder empty state | done |
| Per-entry menu: Add to folder ▸, View full content, Hide/Unhide, Delete (2-step) | done |
| Folder picker submenu with ticks, inline "New folder…" | done |
| Full-content viewer: char/line count, Reveal, Copy, masked-by-default | done |
| Folders view: create/rename inline, delete with confirm, Pro gate card | done |
| FAB with Folders/Settings pills; round back button in both sub-views | done |
| Backup overlay: password, confirm, merge/replace radios, busy states | done |
| Settings — General (7 toggles + auto-paste hints) | done |
| Settings — Appearance (theme, accent, minimal view, font size) | done |
| Settings — Shortcuts (recorder + 10 documented shortcuts) | done |
| Settings — License (status, activate, buy, stats, backup, danger zone, reset) | done |

### Keyboard

Every binding in the Shortcuts pane, in the same precedence order as
`handleKeyDown` — which matters: the backup prompt is checked before the
settings branch, because it opens from the settings pane and Escape would
otherwise close settings out from under it.

`↑` `↓` navigate · `Enter` select · `Shift+Enter` viewer · `Esc` close ·
`Tab` search mode · `Shift+Tab` cycle filter · `Ctrl+E` expand ·
`Ctrl+,` settings · `Tab`/`Shift+Tab` cycle settings tabs · any printable
character focuses the search box · the shortcut recorder swallows the keyboard
while armed and requires at least one modifier.

### Behaviour

| | State |
|---|---|
| Clipboard polling, 500ms | done |
| Dedup on exact content, bubble + reuse id, keep note and hidden flag | done, tested |
| 200-entry cap, group members exempt | done, tested |
| Clear history keeping folder members | done, tested |
| Free tier 100-entry visibility | done, tested |
| Hidden entries: masked list, masked note, excluded from search | done, tested |
| Masked viewer withholds char/line count | done |
| Delete entry, pruned from every group | done, tested |
| Folders: create / rename / delete / add / remove, with Pro gating | done |
| Pro gating incl. the lapsed-customer escapes (minimal view, folder delete) | done |
| Frozen time reference, refreshed on window show | done, tested |
| Hide on blur, suppressed in Settings/Folders | done |
| Window position & size persistence, expanded excluded | done |
| Dark **and light** theme, live accent derivation | done |
| Licence activation (Ed25519, existing keys work) | done |
| Encrypted backup/restore | done, **cross-verified against the Node implementation** |
| GNOME hotkey via gsettings + FIFO, with collision detection | done |
| KDE hotkey via kwriteconfig + .desktop | written, untested (no Plasma here) |
| Tray (D-Bus SNI) | done; needs a watcher — see above |
| Auto-paste via the GNOME extension | done (installed package only) |
| Autostart | done |
| `.deb` / `.rpm` via jpackage | done |
| AppImage | **not possible with jpackage alone** |

### Where it deliberately differs

Three places have no Compose equivalent, so they are substitutions rather than
ports. All three are noted in the code at the point of substitution:

1. **`<input type="color">`** — the accent picker is five preset swatches plus
   an editable hex field instead of a native colour dialog. The stored value is
   identical.
2. **`alert()` / `confirm()`** — there is no native modal, so refusals and
   warnings appear as a transient accent-coloured line. Destructive confirms
   that mattered became two-step buttons instead ("Click again to confirm"),
   which is what the entry Delete already did in the original.
3. **Icons** — the Feather SVGs were transcribed to `ImageVector`s in
   `ui/Icons.kt`, converting `<polyline>`, `<line>`, `<circle>` and `<rect>` to
   path data since ImageVector has no such primitives.

Still absent: drag-and-drop of entries between folders (the original has none
either — folders are assigned through the ⋯ menu), and the `Statistics` block
counts bytes from the serialised document rather than from two separate
`JSON.stringify` calls, so the number can differ by a few bytes.

## The strategic question this spike does not answer

KMP's value is sharing code across targets. Clipmer is Linux-only, and every hard
part is Linux-specific: gsettings, kwriteconfig, D-Bus, the GNOME Shell
extension, `/proc`. A Linux-only KMP project is Compose Desktop on the JVM with
extra ceremony.

The split also runs the wrong way. What `commonMain` holds here is the *small*
code — `History.kt` and the UI. What `jvmMain/platform` holds is the big and hard
code, and none of it survives a move to Windows or macOS, where the hotkey, tray,
auto-paste and autostart are all different again. `Licence.kt` needs no
`expect`/`actual` at all, and would not on a Windows or macOS JVM target either —
the JVM was already the portable layer.

So: if the goal is Clipmer on Windows and macOS, the UI layer genuinely ports and
this is the right direction. If the goal is "rewrite in Kotlin", the rewrite is
paid for and none of the multiplatform benefit is collected.

One thing a rewrite would buy regardless: a persistence layer that is not a
whole-file rewrite per copy. `Persistence.kt` reproduces electron-store's
read-parse-rewrite-everything behaviour on purpose, for a fair comparison — and
it is exactly what blocks image support.

## Layout

```
src/commonMain/kotlin/app/clipmer/
  model/Models.kt        on-disk shapes, byte-compatible with electron-store
  core/History.kt        every history rule, as pure functions
  ui/Theme.kt            design tokens (see the palette note below)
  ui/Components.kt       header, search, folder tabs, list, rows
  ui/SettingsScreen.kt   settings panes
src/jvmMain/kotlin/app/clipmer/
  Main.kt                window, tray, lifecycle
  AppState.kt            replaces the 53 IPC channels
  platform/Profile.kt    the isolation contract
  platform/Persistence.kt, ClipboardPoller.kt, ToggleChannel.kt,
  platform/SingleInstance.kt, ShortcutRegistrar.kt, Licence.kt,
  platform/AutoPaste.kt, Autostart.kt
src/commonTest/kotlin/   11 tests over the rules main.js cannot easily test
```

## One unresolved conflict, surfaced not guessed

`.claude/CLAUDE.md` specifies bg `#1e1e1e`, text `#f0f0f0`, accent `#7c6af7`.
`renderer/style.css` ships bg `#2d2d2d`, text `#EEEEEC`, accent `#E95420`.

They have drifted. The brief for this build is to replicate the shipped design,
so `ui/Theme.kt` uses the stylesheet's values — `Palette.Dark` and
`Palette.Light`, transcribed from `:root` and `body.theme-light`.
`Palette.ClaudeMd` is kept alongside them so the discrepancy stays recorded in
code rather than only in a conversation. Say which is canonical and the other
can go.
