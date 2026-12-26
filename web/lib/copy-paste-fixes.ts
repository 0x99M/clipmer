/**
 * The data behind /copy-paste-not-working-linux: what can go wrong with copy
 * and paste on Linux, and the fix for each distro, desktop and session.
 *
 * Every fix names the source it was read from. `tested` says what we ran
 * ourselves and where. A fix without it is shown as "Not tested by us", so
 * never fill it in from documentation. The container tests ran on 26 December
 * 2026, headless: Sway 1.11, Mutter 50.1 and Xvfb from Ubuntu 26.04's packages,
 * and Sway 1.12, wl-clip-persist 0.5.0 and tmux 3.8 from Arch's.
 *
 * All of it is plain data with no imports, so tests/ can check every
 * combination and the page can render every fix into the HTML.
 */

/** The last day the sources were read. Shown on the page, used by the sitemap. */
export const FIXES_CHECKED_ON = "2026-12-26";

export type Os =
  | "ubuntu-26-04"
  | "ubuntu-26-10"
  | "ubuntu-24-04"
  | "fedora"
  | "debian-13"
  | "mint"
  | "arch"
  | "other";

export type Desktop =
  | "gnome"
  | "kde"
  | "cinnamon"
  | "xfce"
  | "sway"
  | "hyprland"
  | "niri"
  | "labwc"
  | "other";

export type Session = "wayland" | "x11";

export type Symptom =
  | "nothing"
  | "one-app"
  | "terminal"
  | "between-apps"
  | "app-closed"
  | "middle-click"
  | "virtual-machine"
  | "remote"
  | "history"
  | "command-line";

/** A missing answer means "not sure", and never hides a fix. */
export type Answers = {
  symptom?: Symptom;
  os?: Os;
  desktop?: Desktop;
  session?: Session;
};

/** Where something applies. A missing list means everywhere. */
export type Scope = {
  os?: Os[];
  desktops?: Desktop[];
  sessions?: Session[];
};

export type Command = { code: string; label?: string; for?: Scope };

export type Fix = {
  /** Anchor id. People paste these links into forum replies, so keep them. */
  id: string;
  symptom: Symptom;
  title: string;
  /** Shown under the title: who this is for, in words. */
  appliesTo: string;
  for?: Scope;
  /** The answer first. `backticks` become code. */
  answer: string;
  steps: string[];
  commands?: Command[];
  /** One extra thing worth knowing. */
  note?: string;
  sources: { label: string; href: string }[];
  /** What we ran and where. Leave out when we only read about it. */
  tested?: string;
  more?: { label: string; href: string };
};

export const SYMPTOMS: { value: Symptom; label: string; heading: string; intro: string }[] = [
  {
    value: "nothing",
    label: "Nothing pastes in any app",
    heading: "Copy and paste not working in any app",
    intro: "First find out which half is broken, the copy or the paste.",
  },
  {
    value: "one-app",
    label: "It fails in one app only",
    heading: "Copy and paste not working in one app",
    intro: "If every other app works, your clipboard is fine and the app is the place to look.",
  },
  {
    value: "terminal",
    label: "Ctrl+C and Ctrl+V fail in the terminal",
    heading: "Ctrl+C and Ctrl+V not working in the Linux terminal",
    intro: "This one is normal. The terminal uses other keys.",
  },
  {
    value: "between-apps",
    label: "Some apps can't paste from others (Wayland and XWayland)",
    heading: "Copy and paste not working between Wayland and XWayland apps",
    intro:
      "On Wayland, older apps run through a helper called XWayland. Your desktop passes the clipboard between the two kinds, and each desktop has its own rule.",
  },
  {
    value: "app-closed",
    label: "The clipboard empties when I close the app",
    heading: "Clipboard is empty after closing the app",
    intro:
      "On Linux the app you copied from holds the text. When it closes, the text goes too, unless something kept a copy.",
  },
  {
    value: "middle-click",
    label: "Middle click paste stopped, or pastes by accident",
    heading: "Middle click paste not working, or pasting by accident",
    intro:
      "Middle click pastes the text you last highlighted, not the text you copied with Ctrl+C. You can switch it on or off.",
  },
  {
    value: "virtual-machine",
    label: "Between my computer and a virtual machine",
    heading: "Copy and paste not working between host and virtual machine",
    intro:
      "The virtual machine has its own clipboard. A small program inside it has to connect the two.",
  },
  {
    value: "remote",
    label: "Over remote desktop, VNC or SSH",
    heading: "Copy and paste not working over remote desktop, VNC or SSH",
    intro: "Pick the tool you connect with.",
  },
  {
    value: "history",
    label: "The clipboard history shortcut does nothing",
    heading: "Clipboard history shortcut not working",
    intro: "Super+V, Meta+V or the key you set opens nothing, or the list is empty.",
  },
  {
    value: "command-line",
    label: "xclip, tmux or Neovim copies but nothing pastes",
    heading: "xclip, tmux or Neovim copy not reaching the clipboard",
    intro: "The copy worked, but it went to a clipboard your other apps don't read.",
  },
];

export const OSES: { value: Os; label: string }[] = [
  { value: "ubuntu-26-04", label: "Ubuntu 26.04 LTS" },
  { value: "ubuntu-26-10", label: "Ubuntu 26.10" },
  { value: "ubuntu-24-04", label: "Ubuntu 24.04 LTS" },
  { value: "fedora", label: "Fedora 44 or 45" },
  { value: "debian-13", label: "Debian 13" },
  { value: "mint", label: "Linux Mint 22" },
  { value: "arch", label: "Arch Linux" },
  { value: "other", label: "Something else" },
];

export const DESKTOPS: { value: Desktop; label: string }[] = [
  { value: "gnome", label: "GNOME (Ubuntu's default)" },
  { value: "kde", label: "KDE Plasma" },
  { value: "cinnamon", label: "Cinnamon (Linux Mint)" },
  { value: "xfce", label: "Xfce" },
  { value: "sway", label: "Sway" },
  { value: "hyprland", label: "Hyprland" },
  { value: "niri", label: "niri" },
  { value: "labwc", label: "labwc" },
  { value: "other", label: "Something else" },
];

export const SESSIONS: { value: Session; label: string }[] = [
  { value: "wayland", label: "Wayland" },
  { value: "x11", label: "X11" },
];

/** Desktops that are Wayland compositors, with no X11 session to choose. */
const WAYLAND_ONLY: Desktop[] = ["sway", "hyprland", "niri", "labwc"];
/** Systems whose GNOME is 50 or later, which dropped the X11 session. */
const GNOME_50_UP: Os[] = ["ubuntu-26-04", "ubuntu-26-10", "fedora", "arch"];

const APT: Scope = { os: ["ubuntu-26-04", "ubuntu-26-10", "ubuntu-24-04", "debian-13", "mint"] };
const DNF: Scope = { os: ["fedora"] };
const PACMAN: Scope = { os: ["arch"] };
const ON_WAYLAND: Scope = { sessions: ["wayland"] };
const ON_X11: Scope = { sessions: ["x11"] };

/** The same install line for each package manager. */
function install(apt: string, dnf = apt, pacman = dnf): Command[] {
  return [
    { label: "Ubuntu, Debian and Mint", code: `sudo apt install ${apt}`, for: APT },
    { label: "Fedora", code: `sudo dnf install ${dnf}`, for: DNF },
    { label: "Arch", code: `sudo pacman -S ${pacman}`, for: PACMAN },
  ];
}

const WL_MAN = {
  label: "wl-clipboard manual",
  href: "https://github.com/bugaevc/wl-clipboard/blob/master/data/wl-clipboard.1",
};
const WLROOTS = {
  label: "wlroots source, the library Sway and labwc use",
  href: "https://gitlab.freedesktop.org/wlroots/wlroots/-/blob/master/xwayland/selection/incoming.c",
};
const GNOME_SHORTCUTS = {
  label: "GNOME help: set keyboard shortcuts",
  href: "https://help.gnome.org/gnome-help/keyboard-shortcuts-set.html",
};
const MIDDLE_GNOME: Command[] = [
  {
    label: "Turn it on",
    code: "gsettings set org.gnome.desktop.interface gtk-enable-primary-paste true",
  },
  {
    label: "Turn it off",
    code: "gsettings set org.gnome.desktop.interface gtk-enable-primary-paste false",
  },
];

export const FIXES: Fix[] = [
  // ── Nothing pastes ───────────────────────────────────────────────────
  {
    id: "check-the-clipboard",
    symptom: "nothing",
    title: "See what is on your clipboard",
    appliesTo: "Every desktop",
    answer:
      "Copy a word, then print the clipboard in a terminal. If the word appears, the copy worked and the app you paste into is the problem. If it doesn't, the copy failed.",
    steps: [
      "Install the clipboard tool for your session. Use `wl-clipboard` on Wayland and `xclip` on X11.",
      "Copy a word in a text editor and leave the editor open.",
      "Print the clipboard with the command below.",
      "If your word appears, look at the fixes for one app only.",
      "If you see `Nothing is copied`, the clipboard is empty. Copy again from a different app. If that works, the first app is the problem.",
    ],
    commands: [
      ...install("wl-clipboard").map((c) => ({
        ...c,
        label: `Wayland, ${c.label}`,
        for: { ...c.for, ...ON_WAYLAND },
      })),
      { label: "Wayland, print the clipboard", code: "wl-paste", for: ON_WAYLAND },
      ...install("xclip").map((c) => ({
        ...c,
        label: `X11, ${c.label}`,
        for: { ...c.for, ...ON_X11 },
      })),
      { label: "X11, print the clipboard", code: "xclip -selection clipboard -o", for: ON_X11 },
    ],
    note: "If no app can copy at all, save your work, log out and log in again. That starts a fresh clipboard. It doesn't fix the cause, so note which app you used last if it comes back.",
    sources: [
      WL_MAN,
      { label: "xclip manual", href: "https://github.com/astrand/xclip/blob/master/xclip.1" },
    ],
    tested:
      "We ran both commands with text on the clipboard and with an empty one, in an Ubuntu 26.04 container. We didn't test the log out step.",
    more: { label: "Get back something you copied over", href: "/blog/get-back-overwritten-clipboard-linux" },
  },

  // ── One app ──────────────────────────────────────────────────────────
  {
    id: "app-uses-the-keys",
    symptom: "one-app",
    title: "The app uses Ctrl+C or Ctrl+V for something else",
    appliesTo: "Every desktop",
    answer:
      "Try the right click menu or Edit, then Paste. If that works, only the shortcut is broken and your clipboard is fine.",
    steps: [
      "Copy with the app's menu, then paste with the menu.",
      "If the menu works, open the app's keyboard shortcut settings and look for Copy and Paste.",
      "Update the app. The code editor Cursor had this bug on Linux in March 2026, where Ctrl+C stopped a chat instead of copying. Its team said in April that an update fixes it.",
    ],
    sources: [
      {
        label: "Cursor forum: Ctrl+C and Ctrl+V broken, right click works",
        href: "https://forum.cursor.com/t/bug-ubuntu-wayland-ctrl-c-ctrl-v-broken-in-cursor-glass-right-click-copy-works/155562",
      },
    ],
  },
  {
    id: "wrong-kind-of-content",
    symptom: "one-app",
    title: "The app can't take what you copied",
    appliesTo: "Every desktop",
    answer:
      "Copied content has a type, such as text or an image. If the app doesn't accept that type, the paste does nothing. List the types to see what you have.",
    steps: [
      "Copy the thing that won't paste.",
      "List its types with the command below.",
      "If you only see `image/png` and the app wants text, or the other way round, the app can't use it. Save the image to a file and open or attach the file.",
      "If you see `text/plain`, try pasting without formatting. In many apps that is Ctrl+Shift+V.",
    ],
    commands: [
      { label: "Wayland", code: "wl-paste --list-types", for: ON_WAYLAND },
      { label: "X11", code: "xclip -selection clipboard -o -t TARGETS", for: ON_X11 },
    ],
    sources: [
      WL_MAN,
      { label: "xclip manual", href: "https://github.com/astrand/xclip/blob/master/xclip.1" },
    ],
    tested: "We ran both commands in an Ubuntu 26.04 container, with copied text only.",
    more: { label: "Paste without formatting, app by app", href: "/blog/paste-without-formatting-linux" },
  },
  {
    id: "website-blocks-paste",
    symptom: "one-app",
    title: "A website blocks paste in Firefox",
    appliesTo: "Firefox on every desktop",
    answer:
      "Some sites catch the paste and throw it away. Firefox has a setting that stops sites from seeing copy and paste.",
    steps: [
      "Type `about:config` in the address bar and accept the warning.",
      "Search for `dom.event.clipboardevents.enabled`.",
      "Set it to `false`, reload the site and paste.",
      "Set it back to `true` afterwards. Online editors that handle paste themselves need it.",
    ],
    sources: [
      {
        label: "Firefox source, where the setting is described",
        href: "https://searchfox.org/firefox-main/source/modules/libpref/init/StaticPrefList.yaml",
      },
    ],
  },
  {
    id: "run-electron-app-on-wayland",
    symptom: "one-app",
    title: "The app is an older Electron app running through XWayland",
    appliesTo: "Wayland",
    for: { sessions: ["wayland"] },
    answer:
      "Find out if the app runs through XWayland. If it does and it is built on Electron, start it as a Wayland app. Then it reads the clipboard directly.",
    steps: [
      "Run `xlsclients` with the app open. If the app is in the list, it runs through XWayland. On Ubuntu the command is in the `x11-utils` package.",
      "Update the app first. Since Electron 38, from September 2025, Electron apps start on Wayland by default.",
      "If the app still uses Electron 28 to 37, start it with the setting below. Put the app's own command in place of `my-app`.",
      "If the app got worse after an update, do the opposite and start it with `--ozone-platform=x11`.",
    ],
    commands: [
      { label: "List apps that run through XWayland", code: "xlsclients" },
      { label: "Older Electron app, use Wayland", code: "ELECTRON_OZONE_PLATFORM_HINT=auto my-app" },
      { label: "Newer Electron app, go back to XWayland", code: "my-app --ozone-platform=x11" },
    ],
    sources: [
      {
        label: "Electron 38 breaking changes",
        href: "https://www.electronjs.org/docs/latest/breaking-changes",
      },
      {
        label: "Electron 37 environment variables",
        href: "https://github.com/electron/electron/blob/v37.0.0/docs/api/environment-variables.md",
      },
    ],
    tested:
      "We ran xlsclients on Ubuntu 26.04 with GNOME. We didn't test the two ways to start an app.",
  },

  // ── Terminal ─────────────────────────────────────────────────────────
  {
    id: "terminal-shortcuts",
    symptom: "terminal",
    title: "Use Ctrl+Shift+C and Ctrl+Shift+V",
    appliesTo: "Ptyxis, GNOME Terminal, Konsole, kitty and Alacritty",
    answer:
      "In a terminal, Ctrl+Shift+C copies and Ctrl+Shift+V pastes. Plain Ctrl+C stops the running program, so the terminal can't use it for copy.",
    steps: [
      "Select the text with the mouse and press Ctrl+Shift+C.",
      "Click in the terminal and press Ctrl+Shift+V.",
      "If you already pressed Ctrl+V, the shell is waiting for one more key. Press Ctrl+C until you get a clean line.",
      "You can also right click and choose Copy or Paste.",
    ],
    sources: [
      { label: "GNOME Terminal help", href: "https://help.gnome.org/gnome-terminal/txt-copy-paste.html" },
      { label: "Konsole handbook", href: "https://docs.kde.org/trunk_kf6/en/konsole/konsole/commandreference.html" },
      { label: "kitty shortcuts", href: "https://sw.kovidgoyal.net/kitty/overview/" },
      { label: "Alacritty key bindings", href: "https://alacritty.org/config-alacritty-bindings.html" },
      {
        label: "Bash manual: what Ctrl+V does",
        href: "https://www.gnu.org/software/bash/manual/html_node/Commands-For-Text.html",
      },
    ],
    tested:
      "We read the default shortcuts in Ptyxis and GNOME Terminal, and the Ctrl+V setting in bash, on Ubuntu 26.04. We didn't test Konsole, kitty or Alacritty.",
    more: { label: "Copy and paste shortcuts in every terminal", href: "/blog/copy-paste-linux-terminal" },
  },
  {
    id: "copy-command-output",
    symptom: "terminal",
    title: "Copy a command's output without the mouse",
    appliesTo: "Every terminal",
    answer: "Send the output straight to the clipboard with a pipe. Then paste it anywhere with Ctrl+V.",
    steps: [
      "Install `wl-clipboard` on Wayland or `xclip` on X11.",
      "Add the pipe after your command. This example copies the output of `ip addr`.",
    ],
    commands: [
      { label: "Wayland", code: "ip addr | wl-copy", for: ON_WAYLAND },
      { label: "X11", code: "ip addr | xclip -selection clipboard", for: ON_X11 },
    ],
    sources: [
      WL_MAN,
      { label: "xclip manual", href: "https://github.com/astrand/xclip/blob/master/xclip.1" },
    ],
    tested: "We piped text into both tools and read it back, in an Ubuntu 26.04 container.",
  },

  // ── Between Wayland and XWayland ─────────────────────────────────────
  {
    id: "wayland-x11-gnome",
    symptom: "between-apps",
    title: "GNOME shares the clipboard both ways, so look at the app",
    appliesTo: "GNOME on Wayland",
    for: { desktops: ["gnome"], sessions: ["wayland"] },
    answer:
      "GNOME passes every copy between Wayland and XWayland apps, whichever window is active. There is no setting to change. If one app still fails, that app is the problem.",
    steps: [
      "Close the app that can't paste and open it again.",
      "Run `xlsclients` with the app open to see if it runs through XWayland.",
      "If it does, update it or start it as a Wayland app. The fixes for one app only show how.",
    ],
    commands: [{ label: "List apps that run through XWayland", code: "xlsclients" }],
    sources: [
      {
        label: "GNOME's Mutter source for the X11 clipboard",
        href: "https://gitlab.gnome.org/GNOME/mutter/-/blob/main/src/x11/meta-x11-selection.c",
      },
    ],
  },
  {
    id: "wayland-x11-kde",
    symptom: "between-apps",
    title: "On KDE Plasma, click the XWayland app before it reads the clipboard",
    appliesTo: "KDE Plasma on Wayland",
    for: { desktops: ["kde"], sessions: ["wayland"] },
    answer:
      "Plasma lets an XWayland app read text from a Wayland app only while an XWayland window is active. So click into the window first, then paste. A tool that reads the clipboard in the background gets old text or nothing.",
    steps: [
      "Copy in the first app.",
      "Click inside the window you want to paste into, then press Ctrl+V.",
      "For scripts, use `wl-paste` in place of `xclip`.",
    ],
    commands: [{ label: "Read the clipboard in a script", code: "wl-paste --no-newline" }],
    note: "Copying from an XWayland app to a Wayland app has no such limit on Plasma.",
    sources: [
      {
        label: "KDE's KWin source, with the rule in a comment",
        href: "https://github.com/KDE/kwin/blob/master/src/xwayland/clipboard.cpp",
      },
    ],
  },
  {
    id: "wayland-x11-sway-hyprland",
    symptom: "between-apps",
    title: "On Sway, labwc and Hyprland, keep the XWayland window active",
    appliesTo: "Sway, labwc and Hyprland",
    for: { desktops: ["sway", "labwc", "hyprland"], sessions: ["wayland"] },
    answer:
      "These desktops share the clipboard with XWayland apps only while an XWayland window has focus, in both directions. Click the XWayland window before you copy from it and before you paste into it.",
    steps: [
      "Click inside the XWayland app, copy, and wait a second before you switch windows.",
      "To paste into it, click inside it first, then press Ctrl+V.",
      "Tools with no window, such as `xclip`, are blocked. Use `wl-copy` and `wl-paste`.",
      "To see which windows use XWayland, run the command below.",
    ],
    commands: [
      {
        label: "Sway",
        code: "swaymsg -t get_tree | grep -E '\"name\"|\"shell\"'",
        for: { desktops: ["sway"] },
      },
      {
        label: "Hyprland",
        code: "hyprctl clients | grep -E 'title:|xwayland:'",
        for: { desktops: ["hyprland"] },
      },
      { label: "labwc", code: "xlsclients", for: { desktops: ["labwc"] } },
    ],
    sources: [
      WLROOTS,
      {
        label: "Hyprland source, the same rule",
        href: "https://github.com/hyprwm/Hyprland/blob/main/src/xwayland/XWM.cpp",
      },
      {
        label: "Hyprland source, what hyprctl clients prints",
        href: "https://github.com/hyprwm/Hyprland/blob/main/src/ipc/s1/Commands.cpp",
      },
    ],
    tested:
      "On Sway 1.11 in a container, copies crossed in both directions with an xterm window focused, and in neither direction with no XWayland window open. We didn't test Hyprland or labwc.",
  },
  {
    id: "wayland-x11-other",
    symptom: "between-apps",
    title: "On other desktops, find out which apps use XWayland",
    appliesTo: "Cinnamon, Xfce, niri and others on Wayland",
    for: { desktops: ["cinnamon", "xfce", "niri", "other"], sessions: ["wayland"] },
    answer:
      "We don't know the exact rule on these desktops. Check if the app that fails uses XWayland. If it does, click its window before you copy or paste, and keep it open.",
    steps: [
      "Run `xlsclients` with both apps open. The apps in the list use XWayland.",
      "Click the window first, then copy or paste.",
      "If that fails, try the same two apps in an X11 session, if your login screen offers one. If it works there, report it to your desktop's bug tracker.",
    ],
    commands: [{ label: "List apps that run through XWayland", code: "xlsclients" }],
    sources: [
      {
        label: "xlsclients manual",
        href: "https://gitlab.freedesktop.org/xorg/app/xlsclients/-/blob/master/man/xlsclients.man",
      },
    ],
  },
  {
    id: "between-apps-x11",
    symptom: "between-apps",
    title: "On X11 there is only one kind of app",
    appliesTo: "X11",
    for: { sessions: ["x11"] },
    answer:
      "Every app in an X11 session shares one clipboard, so this problem doesn't exist there. Check that both apps use the same clipboard. Highlighted text and copied text are stored apart.",
    steps: [
      "Copy with Ctrl+C, then print both places with the commands below.",
      "If your text is only in the second one, the app put it in the highlight, not the clipboard. Paste it with the middle mouse button.",
    ],
    commands: [
      { label: "Copied text", code: "xclip -selection clipboard -o" },
      { label: "Highlighted text", code: "xclip -selection primary -o" },
    ],
    sources: [
      {
        label: "freedesktop.org clipboard specification",
        href: "https://specifications.freedesktop.org/clipboard/latest/",
      },
    ],
    tested: "We ran both commands on a plain X11 server in a container.",
  },

  // ── App closed ───────────────────────────────────────────────────────
  {
    id: "app-closed-gnome",
    symptom: "app-closed",
    title: "GNOME keeps your last copy, but cuts long text at 4 MB",
    appliesTo: "GNOME",
    for: { desktops: ["gnome"] },
    answer:
      "GNOME keeps your last copy when the app closes, so this should work for normal text and images. Text over 4 MB comes back cut off. Images over 200 MB and other kinds of content are not safe either, so paste them before you close the app.",
    steps: [
      "Copy again and paste before you close the app.",
      "For a very long text, save it to a file.",
      "If a short text disappears too, wait a second before you close the app and try again.",
    ],
    note: "GNOME keeps one item only. The copy before it is gone.",
    sources: [
      {
        label: "GNOME's Mutter source, with both limits",
        href: "https://gitlab.gnome.org/GNOME/mutter/-/blob/main/src/core/meta-clipboard-manager.c",
      },
    ],
    tested:
      "On Mutter 50.1, GNOME's window manager, in a container, a short text survived after its owner closed. A 5 MB text came back as the first 4 MB. We didn't test images.",
    more: { label: "Why the clipboard empties when you close an app", href: "/blog/clipboard-empty-after-closing-app-linux" },
  },
  {
    id: "app-closed-kde",
    symptom: "app-closed",
    title: "On KDE Plasma, bring back the Clipboard icon",
    appliesTo: "KDE Plasma",
    for: { desktops: ["kde"] },
    answer:
      "Plasma's own clipboard tool, Klipper, puts your text back when an app closes. It is on by default. If your clipboard still empties, its icon was probably removed from the system tray.",
    steps: [
      "Right click the arrow in the system tray and choose Configure System Tray.",
      "Under Entries, find Clipboard and set it to be shown.",
      "Copy a word, close the app and paste.",
    ],
    sources: [
      {
        label: "Klipper settings source: prevent the clipboard from being cleared",
        href: "https://github.com/KDE/plasma-workspace/blob/master/klipper/klipper.kcfg",
      },
      {
        label: "Klipper handbook",
        href: "https://docs.kde.org/trunk_kf6/en/plasma-workspace/klipper/preferences.html",
      },
    ],
    more: { label: "KDE Plasma clipboard history not working", href: "/blog/kde-plasma-clipboard-history-not-working" },
  },
  {
    id: "app-closed-cinnamon",
    symptom: "app-closed",
    title: "Cinnamon keeps your last copy",
    appliesTo: "Cinnamon",
    for: { desktops: ["cinnamon"] },
    answer:
      "Cinnamon has a built-in helper that keeps the last copy after an app closes. On X11 it is part of the settings service. If your clipboard empties, check that the service is running.",
    steps: [
      "On X11, run `pgrep -af csd-clipboard`. It should print a line with `csd-clipboard` in it.",
      "If it prints nothing, log out and log in again.",
      "On a Wayland session the window manager does this job, so that command doesn't apply.",
    ],
    commands: [{ label: "X11", code: "pgrep -af csd-clipboard", for: ON_X11 }],
    sources: [
      {
        label: "Cinnamon settings service source",
        href: "https://github.com/linuxmint/cinnamon-settings-daemon/blob/master/plugins/clipboard/csd-clipboard-manager.c",
      },
      {
        label: "Cinnamon's Muffin source",
        href: "https://github.com/linuxmint/muffin/blob/master/src/core/meta-clipboard-manager.c",
      },
    ],
  },
  {
    id: "app-closed-xfce",
    symptom: "app-closed",
    title: "On Xfce, check that the settings service is running",
    appliesTo: "Xfce on X11",
    for: { desktops: ["xfce"], sessions: ["x11"] },
    answer:
      "Xfce's settings service, xfsettingsd, keeps your last copy after an app closes. If it isn't running, the clipboard empties.",
    steps: [
      "Check it with the first command.",
      "If it prints nothing, start it with the second.",
      "If it is running and the clipboard still empties, look for `XFSETTINGSD_NO_CLIPBOARD` in your environment. That setting switches the feature off.",
    ],
    commands: [
      { label: "Is it running?", code: "pgrep -a xfsettingsd" },
      { label: "Start it", code: "xfsettingsd --daemon" },
    ],
    sources: [
      {
        label: "xfsettingsd source",
        href: "https://gitlab.xfce.org/xfce/xfce4-settings/-/blob/master/xfsettingsd/main.c",
      },
    ],
  },
  {
    id: "app-closed-sway-hyprland",
    symptom: "app-closed",
    title: "On Sway, Hyprland, niri and labwc, run wl-clip-persist",
    appliesTo: "Sway, Hyprland, niri and labwc",
    for: { desktops: ["sway", "hyprland", "niri", "labwc"] },
    answer:
      "These desktops don't keep your copy when the app closes. A small tool called wl-clip-persist does. Start it with your desktop.",
    steps: [
      "Install it. Arch has a package. We found none for Ubuntu, Debian or Fedora, so there you build it from its page.",
      "Add the line for your desktop to its config file, then log out and in.",
      "Use `regular`, not `both`. Its author warns that the other modes can stop you selecting text in some apps.",
    ],
    commands: [
      { label: "Arch", code: "sudo pacman -S wl-clip-persist", for: PACMAN },
      {
        label: "Sway, in ~/.config/sway/config",
        code: "exec wl-clip-persist --clipboard regular",
        for: { desktops: ["sway"] },
      },
      {
        label: "Hyprland 0.55 and later, in ~/.config/hypr/hyprland.lua",
        code: 'hl.on("hyprland.start", function()\n    hl.exec_cmd("wl-clip-persist --clipboard regular")\nend)',
        for: { desktops: ["hyprland"] },
      },
      {
        label: "Older Hyprland, in ~/.config/hypr/hyprland.conf",
        code: "exec-once = wl-clip-persist --clipboard regular",
        for: { desktops: ["hyprland"] },
      },
      {
        label: "niri, in ~/.config/niri/config.kdl",
        code: 'spawn-at-startup "wl-clip-persist" "--clipboard" "regular"',
        for: { desktops: ["niri"] },
      },
      {
        label: "labwc, in ~/.config/labwc/autostart",
        code: "wl-clip-persist --clipboard regular &",
        for: { desktops: ["labwc"] },
      },
    ],
    sources: [
      { label: "wl-clip-persist", href: "https://github.com/Linus789/wl-clip-persist" },
      { label: "Hyprland wiki: autostart", href: "https://wiki.hypr.land/configuring/core/autostart/" },
      { label: "labwc: clipboard", href: "https://labwc.github.io/integration.html" },
    ],
    tested:
      "On Sway 1.12 with wl-clip-persist 0.5.0 from Arch's packages, in a container, the text survived. Without the tool the clipboard was empty. We didn't test Hyprland, niri or labwc.",
  },
  {
    id: "app-closed-cliphist",
    symptom: "app-closed",
    title: "No wl-clip-persist package? Get the text back with cliphist",
    appliesTo: "Sway, Hyprland, niri and labwc, on distros other than Arch",
    // Arch packages wl-clip-persist, so this detour is for everyone else.
    for: { os: [...APT.os!, "fedora", "other"], desktops: ["sway", "hyprland", "niri", "labwc"] },
    answer:
      "Ubuntu, Debian and Fedora package cliphist. It saves each copy to a list. It doesn't refill the clipboard by itself, so you put the last copy back with one command.",
    steps: [
      "Install it, then add the command marked Start with your desktop to your startup programs.",
      "After you close an app and the clipboard is empty, run the command marked Put the last copy back. Then paste.",
    ],
    commands: [
      ...install("cliphist wl-clipboard"),
      { label: "Start with your desktop", code: "wl-paste --watch cliphist store" },
      { label: "Put the last copy back", code: "cliphist list | head -1 | cliphist decode | wl-copy" },
    ],
    sources: [{ label: "cliphist", href: "https://github.com/sentriz/cliphist" }],
    tested:
      "On Sway 1.11 with cliphist 0.5.0 in a container, the clipboard was empty after the app closed, and the command to put it back worked.",
  },
  {
    id: "app-closed-other",
    symptom: "app-closed",
    title: "On other desktops, run a clipboard manager",
    appliesTo: "i3, Openbox, Xfce on Wayland and others",
    for: { desktops: ["other", "xfce"] },
    answer:
      "If your desktop has no helper for this, nothing keeps the text. Any clipboard manager that starts when you log in will save your copies. CopyQ is one that most distros package.",
    steps: [
      "Check your desktop first. Copy a word, close the app and paste. If the word arrives, you have a helper already.",
      "If not, install a clipboard manager and add it to the programs your desktop starts at login.",
    ],
    commands: install("copyq"),
    sources: [
      {
        label: "freedesktop.org: how clipboard managers keep the text",
        href: "https://www.freedesktop.org/wiki/ClipboardManager/",
      },
      { label: "CopyQ known issues, including Wayland", href: "https://copyq.readthedocs.io/en/latest/known-issues.html" },
    ],
    tested:
      "On a plain X11 server with no helper, in a container, the clipboard was gone once the program that owned it closed. We didn't test CopyQ for this page.",
    more: { label: "Clipboard managers for i3, Xfce and X11", href: "/blog/best-clipboard-manager-x11" },
  },

  // ── Middle click ─────────────────────────────────────────────────────
  {
    id: "middle-click-gnome-50",
    symptom: "middle-click",
    title: "GNOME 50 turned middle click paste off",
    appliesTo: "GNOME 50 and later: Ubuntu 26.04 and 26.10, Fedora 44 and 45, Arch",
    for: { os: [...GNOME_50_UP, "other"], desktops: ["gnome"] },
    answer:
      "Middle click paste is off by default since GNOME 50, so an upgrade switches it off. One command turns it back on.",
    steps: [
      "Run the command marked Turn it on in a terminal.",
      "Highlight a word, then press the middle button in another window.",
      "Chrome and Chromium follow the same setting since version 144. Firefox doesn't.",
    ],
    commands: MIDDLE_GNOME,
    sources: [
      {
        label: "GNOME's change of the default",
        href: "https://github.com/GNOME/gsettings-desktop-schemas/commit/4278209e6a506dfc795afbf7c75043d64cf6c521",
      },
      {
        label: "Chromium's change to follow it",
        href: "https://github.com/chromium/chromium/commit/362c5e879c30c4b833d5550a9956700058bbb3ed",
      },
    ],
    tested:
      "On Ubuntu 26.04 with GNOME 50.1 we checked that the setting exists and that its default is off. We didn't test each app.",
    more: { label: "Middle click paste, desktop by desktop", href: "/blog/middle-click-paste-linux" },
  },
  {
    id: "middle-click-gnome-49",
    symptom: "middle-click",
    title: "On GNOME 49 and earlier, middle click paste is on",
    appliesTo: "GNOME 49 and earlier: Ubuntu 24.04, Debian 13",
    for: { os: ["ubuntu-24-04", "debian-13", "mint", "other"], desktops: ["gnome"] },
    answer:
      "Here it is on by default. If it doesn't work, something switched it off. If it pastes by accident, switch it off yourself.",
    steps: [
      "Check it with the first command. `true` means on.",
      "Change it with one of the other two.",
    ],
    commands: [
      {
        label: "Check it",
        code: "gsettings get org.gnome.desktop.interface gtk-enable-primary-paste",
      },
      ...MIDDLE_GNOME,
    ],
    sources: [
      {
        label: "GNOME's change, which shows the earlier default",
        href: "https://github.com/GNOME/gsettings-desktop-schemas/commit/4278209e6a506dfc795afbf7c75043d64cf6c521",
      },
    ],
  },
  {
    id: "middle-click-kde",
    symptom: "middle-click",
    title: "KDE Plasma has a checkbox for it",
    appliesTo: "KDE Plasma on Wayland",
    for: { desktops: ["kde"], sessions: ["wayland"] },
    answer:
      "Open System Settings, then General Behavior, and find Middle-click: Pastes selected text. Tick it to turn it on. Restart the computer afterwards.",
    steps: [
      "Open System Settings and go to General Behavior.",
      "Tick or untick Pastes selected text next to Middle-click.",
      "Restart. The page itself says the change needs it.",
    ],
    note: "The checkbox only shows on Wayland. On X11 we don't know of a setting.",
    sources: [
      {
        label: "Plasma settings page source",
        href: "https://github.com/KDE/plasma-desktop/blob/master/kcms/workspaceoptions/ui/main.qml",
      },
    ],
  },
  {
    id: "middle-click-cinnamon",
    symptom: "middle-click",
    title: "Cinnamon has a switch in the mouse settings",
    appliesTo: "Cinnamon",
    for: { desktops: ["cinnamon"] },
    answer:
      "Open System Settings, then Mouse and Touchpad. The switch is called Paste the current selection when middle-click is pressed.",
    steps: ["Open System Settings and go to Mouse and Touchpad.", "Turn the switch on or off, then try it in a text editor."],
    sources: [
      {
        label: "Cinnamon's mouse settings source",
        href: "https://github.com/linuxmint/cinnamon/blob/master/files/usr/share/cinnamon/cinnamon-settings/modules/cs_mouse.py",
      },
    ],
  },
  {
    id: "middle-click-compositors",
    symptom: "middle-click",
    title: "Sway, Hyprland, niri and labwc have a config line",
    appliesTo: "Sway, Hyprland, niri and labwc",
    for: { desktops: ["sway", "hyprland", "niri", "labwc"] },
    answer:
      "Middle click paste is on by default in all four. If it stopped, look for the line below in your config and remove it. Add the line if you want it off.",
    steps: [
      "Open your config file and search for the setting.",
      "On Sway and labwc the change only counts after you log out and in. On niri it counts for apps you start afterwards.",
      "On Hyprland before 0.55, the setting is `middle_click_paste` in the `misc` part of `hyprland.conf`.",
    ],
    commands: [
      { label: "Sway, turns it off", code: "primary_selection disabled", for: { desktops: ["sway"] } },
      {
        label: "Hyprland 0.55 and later, turns it off",
        code: "hl.config({\n  misc = {\n    middle_click_paste = false\n  }\n})",
        for: { desktops: ["hyprland"] },
      },
      {
        label: "niri, turns it off",
        code: "clipboard {\n    disable-primary\n}",
        for: { desktops: ["niri"] },
      },
      {
        label: "labwc, inside <core> in rc.xml, turns it off",
        code: "<primarySelection>no</primarySelection>",
        for: { desktops: ["labwc"] },
      },
    ],
    sources: [
      { label: "Sway manual", href: "https://github.com/swaywm/sway/blob/master/sway/sway.5.scd" },
      { label: "Hyprland config options", href: "https://wiki.hypr.land/configuring/core/config-options/" },
      {
        label: "niri settings",
        href: "https://github.com/niri-wm/niri/blob/main/docs/wiki/Configuration:-Miscellaneous.md",
      },
      { label: "labwc settings", href: "https://github.com/labwc/labwc/blob/master/docs/labwc-config.5.scd" },
    ],
  },
  {
    id: "middle-click-firefox",
    symptom: "middle-click",
    title: "Firefox has its own middle click setting",
    appliesTo: "Firefox on every desktop",
    answer:
      "Firefox ignores the desktop's setting. It has its own, and it is on by default on Linux.",
    steps: [
      "Type `about:config` in the address bar and accept the warning.",
      "Search for `middlemouse.paste`.",
      "Set it to `true` to paste with the middle button, or `false` to stop it.",
    ],
    sources: [
      {
        label: "Firefox source, the default on Linux",
        href: "https://searchfox.org/firefox-main/source/modules/libpref/init/all.js",
      },
      {
        label: "Firefox bug 1747207, closed without following the desktop",
        href: "https://bugzilla.mozilla.org/show_bug.cgi?id=1747207",
      },
    ],
  },

  // ── Virtual machines ─────────────────────────────────────────────────
  {
    id: "virtualbox",
    symptom: "virtual-machine",
    title: "VirtualBox: install Guest Additions and turn on Shared Clipboard",
    appliesTo: "VirtualBox",
    answer:
      "VirtualBox keeps the shared clipboard off by default. You need the Guest Additions inside the virtual machine and the setting turned on.",
    steps: [
      "In the virtual machine, install the Guest Additions. Use the package below, or choose Devices, then Insert Guest Additions CD Image.",
      "In the VirtualBox menu choose Devices, then Shared Clipboard, then Bidirectional.",
      "Restart the virtual machine.",
      "If either side uses Wayland, update VirtualBox and the Guest Additions first. Clipboard fixes for Wayland came in 7.2.8, 7.2.10 and 7.2.16.",
    ],
    commands: [
      {
        label: "In an Ubuntu virtual machine",
        code: "sudo apt install virtualbox-guest-utils virtualbox-guest-x11",
        for: { os: ["ubuntu-26-04", "ubuntu-26-10", "ubuntu-24-04"] },
      },
      {
        label: "In a Fedora virtual machine",
        code: "sudo dnf install virtualbox-guest-additions",
        for: DNF,
      },
      {
        label: "In an Arch virtual machine",
        code: "sudo pacman -S virtualbox-guest-utils",
        for: PACMAN,
      },
      {
        label: "On your computer, in place of the menu (use your machine's name)",
        code: 'VBoxManage controlvm "my-vm" clipboard mode bidirectional',
      },
    ],
    sources: [
      { label: "VirtualBox manual: Guest Additions", href: "https://www.virtualbox.org/manual/topics/guestadditions.html" },
      { label: "VirtualBox 7.2 changelog", href: "https://www.virtualbox.org/wiki/Changelog-7.2" },
    ],
    more: { label: "Copy and paste in a VM, in detail", href: "/blog/copy-paste-not-working-vm-linux" },
  },
  {
    id: "gnome-boxes-virt-manager",
    symptom: "virtual-machine",
    title: "GNOME Boxes, virt-manager and QEMU: install spice-vdagent",
    appliesTo: "GNOME Boxes, virt-manager, QEMU and KVM",
    answer:
      "Install `spice-vdagent` inside the virtual machine, then log out and in there. The machine also needs a SPICE display and a SPICE channel.",
    steps: [
      "In the virtual machine, install the package below and log out and in.",
      "Still inside, run the check. You should see `com.redhat.spice.0`.",
      "If it is missing in virt-manager, open the machine's details, choose Add Hardware, then Channel, and pick Spice agent (spicevmc).",
      "If the virtual machine runs Wayland, it may still fail. The tool's manual only promises copy and paste for X11 sessions.",
    ],
    commands: [
      ...install("spice-vdagent"),
      { label: "Check the channel, inside the virtual machine", code: "ls /dev/virtio-ports/" },
    ],
    sources: [
      { label: "SPICE manual", href: "https://www.spice-space.org/spice-user-manual.html" },
      {
        label: "spice-vdagent manual",
        href: "https://manpages.ubuntu.com/manpages/resolute/en/man1/spice-vdagent.1.html",
      },
    ],
    more: { label: "Copy and paste in a VM, in detail", href: "/blog/copy-paste-not-working-vm-linux" },
  },
  {
    id: "vmware",
    symptom: "virtual-machine",
    title: "VMware: install the desktop part of open-vm-tools",
    appliesTo: "VMware Workstation",
    answer:
      "Most distros split the VMware tools in two. Copy and paste needs the second package, `open-vm-tools-desktop`, inside the virtual machine.",
    steps: [
      "Install the package below in the virtual machine and restart it.",
      "If the virtual machine runs Wayland, copying from its Wayland apps to your computer may still fail. The bug report has been open for years.",
    ],
    commands: [
      {
        label: "Ubuntu, Debian and Mint",
        code: "sudo apt install open-vm-tools-desktop",
        for: APT,
      },
      { label: "Fedora", code: "sudo dnf install open-vm-tools-desktop", for: DNF },
      { label: "Arch", code: "sudo pacman -S open-vm-tools gtkmm3", for: PACMAN },
    ],
    sources: [
      { label: "open-vm-tools README", href: "https://github.com/vmware/open-vm-tools#readme" },
      { label: "open-vm-tools issue 443, Wayland", href: "https://github.com/vmware/open-vm-tools/issues/443" },
      {
        label: "ArchWiki, the Arch packages",
        href: "https://wiki.archlinux.org/title/VMware/Install_Arch_Linux_as_a_guest",
      },
    ],
    more: { label: "Copy and paste in a VM, in detail", href: "/blog/copy-paste-not-working-vm-linux" },
  },

  // ── Remote ───────────────────────────────────────────────────────────
  {
    id: "ssh",
    symptom: "remote",
    title: "SSH: send the text to your own clipboard",
    appliesTo: "SSH",
    answer:
      "Running `xclip` or `wl-copy` on the server sets the server's clipboard, not yours. Run the command through SSH and pipe the result into the clipboard tool on your own computer.",
    steps: [
      "For a few lines on the screen, select them and press Ctrl+Shift+C. Your own terminal does the copying.",
      "For more, open a terminal on your computer, not on the server, and use the command below.",
    ],
    commands: [
      { label: "Your computer uses Wayland", code: "ssh user@server 'cat file.txt' | wl-copy", for: ON_WAYLAND },
      {
        label: "Your computer uses X11",
        code: "ssh user@server 'cat file.txt' | xclip -selection clipboard",
        for: ON_X11,
      },
    ],
    sources: [
      WL_MAN,
      { label: "ssh manual", href: "https://man.openbsd.org/ssh" },
    ],
    more: { label: "Copy from SSH to your local clipboard", href: "/blog/copy-from-ssh-to-local-clipboard" },
  },
  {
    id: "xrdp",
    symptom: "remote",
    title: "xrdp: disconnect the other connection to your session",
    appliesTo: "Remote desktop (RDP) into a Linux computer that runs xrdp",
    answer:
      "In xrdp 0.10 and earlier, only the first connection to a session gets the clipboard. If you reconnect while an old connection is still open, copy and paste stops.",
    steps: [
      "Close every other remote desktop window that is connected to the same session, on every computer.",
      "Disconnect and connect again.",
      "If it still fails, save your work, log out inside the remote desktop and log in again.",
      "Check that clipboard sharing is on in the app you connect with.",
    ],
    commands: [
      { label: "On the remote computer, check that the clipboard helper runs", code: "pgrep -a xrdp-chansrv" },
    ],
    sources: [
      {
        label: "xrdp wiki: copy and paste after a reconnect",
        href: "https://github.com/neutrinolabs/xrdp/wiki/Copy-Paste-and-network-drives-don't-work-on-a-reconnect",
      },
    ],
  },
  {
    id: "remmina",
    symptom: "remote",
    title: "Remmina: check that clipboard sync isn't turned off",
    appliesTo: "Remmina, connecting to Windows or another RDP computer",
    answer:
      "Remmina has a setting called Turn off clipboard sync for each RDP connection. If it is ticked, nothing passes between the two computers.",
    steps: [
      "In Remmina, right click the connection and choose Edit.",
      "Open the Advanced tab and find Turn off clipboard sync. Untick it.",
      "Save and connect again.",
      "If copying from the remote side fails on KDE Plasma with Wayland, update Remmina. That bug was closed in December 2022.",
    ],
    sources: [
      {
        label: "Remmina source, the setting",
        href: "https://gitlab.com/Remmina/Remmina/-/blob/master/plugins/rdp/rdp_plugin.c",
      },
      { label: "Remmina issue 2737", href: "https://gitlab.com/Remmina/Remmina/-/issues/2737" },
    ],
  },
  {
    id: "tigervnc",
    symptom: "remote",
    title: "TigerVNC: check the two clipboard settings on the server",
    appliesTo: "VNC into a Linux computer that runs TigerVNC",
    answer:
      "TigerVNC has one setting for each direction and both are on by default. Check them from a terminal inside the VNC session.",
    steps: [
      "Run the first two commands inside the VNC session.",
      "If one is off, turn it on with the third or fourth.",
      "In the viewer, check that sending and accepting the clipboard are both ticked.",
      "A very long text may not arrive. The default limit is 262144 bytes.",
      "TigerVNC 1.7 and older need a helper running in the session. Start it with `vncconfig -nowin &`.",
    ],
    commands: [
      { label: "From your computer to the server", code: "vncconfig -get AcceptCutText" },
      { label: "From the server to your computer", code: "vncconfig -get SendCutText" },
      { label: "Turn the first one on", code: "vncconfig -set AcceptCutText=1" },
      { label: "Turn the second one on", code: "vncconfig -set SendCutText=1" },
    ],
    sources: [
      { label: "TigerVNC Xvnc manual", href: "https://tigervnc.org/doc/Xvnc.html" },
      {
        label: "vncconfig manual",
        href: "https://github.com/TigerVNC/tigervnc/blob/master/unix/vncconfig/vncconfig.man",
      },
      {
        label: "vncconfig manual for TigerVNC 1.7",
        href: "https://manpages.ubuntu.com/manpages/bionic/man1/tigervncconfig.1.html",
      },
    ],
  },

  // ── History ──────────────────────────────────────────────────────────
  {
    id: "gnome-has-no-history",
    symptom: "history",
    title: "GNOME has no clipboard history, and Super+V opens notifications",
    appliesTo: "GNOME, on Ubuntu and others",
    for: { desktops: ["gnome"] },
    answer:
      "Super+V is not broken. On GNOME it opens the notification list, because GNOME has no clipboard history. You have to add one.",
    steps: [
      "The simplest free choice is the Clipboard History extension. It works on GNOME 46 to 51.",
      "Install Extension Manager from your app store or with `apt`, search for Clipboard History and install it. It opens with Super+Shift+V.",
      "Another way is Clipmer, which we make. It is a separate app that adds its own GNOME shortcut, Ctrl+Shift+D. It saves text only. The free version shows and searches the newest 100 (saves up to 200).",
      "To use Super+V for either one, free the key first with the command marked Free Super+V. Notifications stay on Super+M.",
    ],
    commands: [
      {
        label: "Ubuntu and Debian",
        code: "sudo apt install gnome-shell-extension-manager",
        for: { os: ["ubuntu-26-04", "ubuntu-26-10", "ubuntu-24-04", "debian-13"] },
      },
      {
        label: "See what Super+V does now",
        code: "gsettings get org.gnome.shell.keybindings toggle-message-tray",
      },
      {
        label: "Free Super+V",
        code: "gsettings set org.gnome.shell.keybindings toggle-message-tray \"['<Super>m']\"",
      },
    ],
    sources: [
      {
        label: "Clipboard History on GNOME Extensions",
        href: "https://extensions.gnome.org/extension/4839/clipboard-history/",
      },
    ],
    tested:
      "On Ubuntu 26.04 the command that shows what Super+V does prints Super+V and Super+M. We didn't test the extension for this page.",
    more: { label: "Clipboard history on Ubuntu, all the options", href: "/blog/clipboard-history-ubuntu" },
  },
  {
    id: "gnome-extension-out-of-date",
    symptom: "history",
    title: "Your clipboard extension stopped after a GNOME upgrade",
    appliesTo: "GNOME with a clipboard extension",
    for: { desktops: ["gnome"] },
    answer:
      "GNOME doesn't load an extension that isn't marked for your GNOME version. The extension is still installed. It needs an update.",
    steps: [
      "List your extensions with the first command and copy the name of the clipboard one.",
      "Check it with the second command. `OUT OF DATE` means it doesn't support your version yet.",
      "Update it in the Extensions app or Extension Manager, then log out and in.",
    ],
    commands: [
      { label: "List extensions", code: "gnome-extensions list" },
      {
        label: "Check one, here Clipboard Indicator",
        code: "gnome-extensions info clipboard-indicator@tudmotu.com",
      },
    ],
    sources: [
      {
        label: "GNOME's extension guide: shell-version",
        href: "https://gjs.guide/extensions/overview/anatomy.html",
      },
    ],
    more: {
      label: "Clipboard extension broken after a GNOME upgrade",
      href: "/blog/clipboard-extension-stopped-working-gnome-upgrade",
    },
  },
  {
    id: "kde-history",
    symptom: "history",
    title: "On KDE Plasma, Meta+V needs the Clipboard icon",
    appliesTo: "KDE Plasma",
    for: { desktops: ["kde"] },
    answer:
      "Plasma has a clipboard history, and Meta+V opens it. If nothing opens, the Clipboard entry was probably removed from the system tray.",
    steps: [
      "Right click the arrow in the system tray and choose Configure System Tray.",
      "Under Entries, set Clipboard to be shown.",
      "Press Meta+V. If another program took the key, set it again in System Settings, Keyboard, Shortcuts.",
      "If the list only ever shows one item, run the command below. If it prints `wayland-egl`, remove that setting or change it to `wayland`, then log out and in.",
    ],
    commands: [{ label: "Only one item in the list?", code: "echo $QT_QPA_PLATFORM" }],
    sources: [
      {
        label: "Klipper source, where Meta+V is set",
        href: "https://github.com/KDE/plasma-workspace/blob/master/klipper/klipper.cpp",
      },
      { label: "KDE bug 500927, only one item", href: "https://bugs.kde.org/show_bug.cgi?id=500927" },
    ],
    more: { label: "KDE Plasma clipboard history not working", href: "/blog/kde-plasma-clipboard-history-not-working" },
  },
  {
    id: "set-shortcut-in-desktop",
    symptom: "history",
    title: "Set the shortcut in your desktop, not in the clipboard app",
    appliesTo: "Wayland, with CopyQ, GPaste or another clipboard manager",
    for: { sessions: ["wayland"] },
    answer:
      "On Wayland an app can't see keys you press in another window. So a shortcut set inside the clipboard app may never reach it. Add the shortcut in your desktop's settings and let it run the app's command.",
    steps: [
      "Find the command that opens your clipboard app. For CopyQ it is `copyq toggle`. For GPaste it is `gpaste-client ui`.",
      "Run it in a terminal first. If the window opens, only the shortcut is broken.",
      "On GNOME, open Settings, Keyboard, View and Customize Shortcuts, Custom Shortcuts. Add the command and press your keys.",
      "On KDE Plasma, open System Settings, Keyboard, Shortcuts, Add New, Command or Script.",
      "On Sway or Hyprland, add the line for it to your config file.",
    ],
    commands: [
      {
        label: "Sway, in ~/.config/sway/config",
        code: "bindsym $mod+Shift+v exec copyq toggle",
        for: { desktops: ["sway"] },
      },
      {
        label: "Hyprland 0.55 and later, in ~/.config/hypr/hyprland.lua",
        code: 'hl.bind("SUPER + SHIFT + V", hl.dsp.exec_cmd("copyq toggle"))',
        for: { desktops: ["hyprland"] },
      },
      {
        label: "Older Hyprland, in ~/.config/hypr/hyprland.conf",
        code: "bind = SUPER SHIFT, V, exec, copyq toggle",
        for: { desktops: ["hyprland"] },
      },
    ],
    sources: [
      { label: "CopyQ known issues: Wayland", href: "https://copyq.readthedocs.io/en/latest/known-issues.html" },
      GNOME_SHORTCUTS,
      { label: "Hyprland wiki: binds", href: "https://wiki.hypr.land/configuring/core/binds/" },
      {
        label: "Plasma shortcuts page source",
        href: "https://github.com/KDE/plasma-desktop/blob/master/kcms/keys/ui/main.qml",
      },
    ],
    more: { label: "Clipboard shortcut not working on Wayland", href: "/blog/clipboard-shortcut-not-working-wayland" },
  },
  {
    id: "history-is-the-app-running",
    symptom: "history",
    title: "Check that the clipboard app is running",
    appliesTo: "Every desktop, with a clipboard manager you installed",
    answer:
      "A clipboard manager only saves what you copy while it runs. If it didn't start when you logged in, the shortcut does nothing and the list is empty.",
    steps: [
      "Start the app from your applications menu, copy a word and try the shortcut again.",
      "If that works, turn on start at login in the app's settings.",
      "If the window opens but the shortcut still fails, another program may own the key. Pick a different one.",
    ],
    commands: [{ label: "Is it running? Here for CopyQ", code: "pgrep -a copyq" }],
    sources: [
      {
        label: "freedesktop.org: what a clipboard manager does",
        href: "https://www.freedesktop.org/wiki/ClipboardManager/",
      },
    ],
  },
  {
    id: "watch-mode-gnome",
    symptom: "history",
    title: "\"Watch mode requires a compositor\" error on GNOME",
    appliesTo: "GNOME on Wayland, with cliphist or another tool built on wl-paste",
    for: { desktops: ["gnome"], sessions: ["wayland"] },
    answer:
      "Tools that use `wl-paste --watch`, such as cliphist, can't work on GNOME. GNOME doesn't have the feature they need, and no setting adds it. Use a GNOME extension or an app that works on GNOME.",
    steps: [
      "Remove the `wl-paste --watch` line from your startup programs.",
      "Install a clipboard history that works on GNOME. The first fix in this list has two.",
    ],
    sources: [
      WL_MAN,
      { label: "Wayland registry: which desktops have it", href: "https://wayland.app/protocols/ext-data-control-v1" },
    ],
    tested:
      "On Mutter 50.1, GNOME's window manager, in a container, the command stopped with this error.",
    more: { label: "Which desktops support clipboard managers", href: "/wayland-clipboard-support" },
  },
  {
    id: "watch-mode-kde",
    symptom: "history",
    title: "cliphist on KDE Plasma needs wl-clipboard 2.3.0",
    appliesTo: "KDE Plasma on Wayland, with cliphist or another tool built on wl-paste",
    for: { desktops: ["kde"], sessions: ["wayland"] },
    answer:
      "Plasma works with `wl-paste --watch` only from wl-clipboard 2.3.0. Ubuntu 24.04 and 26.04 and Debian 13 have 2.2.1. The simple way out is Plasma's own history on Meta+V.",
    steps: [
      "Check your version with the command below.",
      "If it is older than 2.3.0, use Meta+V, or move to a release that has 2.3.0. Ubuntu 26.10, Fedora 45 and Arch do. Debian 13 has it in backports.",
    ],
    commands: [{ label: "Check the version", code: "wl-copy --version" }],
    sources: [
      {
        label: "wl-clipboard 2.3.0 release notes",
        href: "https://github.com/bugaevc/wl-clipboard/releases/tag/v2.3.0",
      },
      { label: "Debian's wl-clipboard versions", href: "https://tracker.debian.org/pkg/wl-clipboard" },
    ],
  },
  {
    id: "cliphist-compositors",
    symptom: "history",
    title: "On Sway, Hyprland, niri and labwc, start the part that saves",
    appliesTo: "Sway, Hyprland, niri and labwc, with cliphist",
    for: { desktops: ["sway", "hyprland", "niri", "labwc"] },
    answer:
      "cliphist has two parts. One saves each copy and has to run all the time. The other shows the list. If the list is empty, the first part isn't running.",
    steps: [
      "Run the first command. If it prints nothing, the saving part isn't running.",
      "Start it with the second command, and add that command to your desktop's startup.",
      "Copy a word, then print the list with the third.",
    ],
    commands: [
      { label: "Is it saving?", code: "pgrep -af 'wl-paste --watch'" },
      { label: "Start saving", code: "wl-paste --watch cliphist store &" },
      { label: "Show the list", code: "cliphist list" },
    ],
    sources: [
      { label: "cliphist", href: "https://github.com/sentriz/cliphist" },
      { label: "Hyprland wiki: clipboard managers", href: "https://wiki.hypr.land/useful-utilities/clipboard-managers/" },
    ],
    tested: "On Sway 1.11 with cliphist 0.5.0 in a container, saving and listing worked.",
  },

  // ── Command line tools ───────────────────────────────────────────────
  {
    id: "xclip-on-wayland",
    symptom: "command-line",
    title: "On Wayland, use wl-copy and not xclip",
    appliesTo: "Wayland",
    for: { sessions: ["wayland"] },
    answer:
      "xclip is an X11 tool. On Sway, labwc and Hyprland its copies never reach your Wayland apps. On KDE Plasma it can't read what they copied. Install wl-clipboard and use `wl-copy` and `wl-paste`.",
    steps: [
      "Install wl-clipboard.",
      "Replace `xclip -selection clipboard` with `wl-copy`.",
      "Replace `xclip -selection clipboard -o` with `wl-paste`.",
      "If xclip says `target STRING not available`, this is the cause.",
    ],
    commands: [
      ...install("wl-clipboard"),
      { label: "Copy, then read it back", code: "echo hello | wl-copy\nwl-paste" },
    ],
    sources: [
      WL_MAN,
      WLROOTS,
      { label: "KDE's KWin source", href: "https://github.com/KDE/kwin/blob/master/src/xwayland/clipboard.cpp" },
    ],
    tested:
      "On Sway 1.11 in a container, text from xclip never reached wl-paste, and xclip failed with that error. The same text through wl-copy worked.",
    more: { label: "xclip not working on Wayland", href: "/blog/xclip-not-working-wayland" },
  },
  {
    id: "xclip-on-x11",
    symptom: "command-line",
    title: "On X11, tell xclip to use the clipboard",
    appliesTo: "X11",
    for: { sessions: ["x11"] },
    answer:
      "Without an option, xclip fills the middle click selection, not the clipboard. Ctrl+V can't paste that. Add `-selection clipboard`.",
    steps: ["Add the option each time you copy and each time you read."],
    commands: [
      {
        label: "Copy, then read it back",
        code: "echo hello | xclip -selection clipboard\nxclip -selection clipboard -o",
      },
    ],
    sources: [{ label: "xclip manual", href: "https://github.com/astrand/xclip/blob/master/xclip.1" }],
    tested:
      "On a plain X11 server in a container, text sent without the option was missing from the clipboard. With the option it was there.",
  },
  {
    id: "tmux",
    symptom: "command-line",
    title: "tmux: send copies to the clipboard",
    appliesTo: "tmux 3.2 and later",
    answer:
      "tmux keeps its own copies. One line in its config sends them to your clipboard as well.",
    steps: [
      "Add the line for your session to `~/.tmux.conf`.",
      "Load it with `tmux source-file ~/.tmux.conf`.",
      "Select text with the mouse in tmux and paste it in another app.",
      "If it still doesn't arrive, look for older mouse bindings in your config that use `copy-selection`. Only the `copy-pipe` ones use this setting.",
    ],
    commands: [
      { label: "Wayland", code: "set -s copy-command 'wl-copy'", for: ON_WAYLAND },
      { label: "X11", code: "set -s copy-command 'xclip -selection clipboard'", for: ON_X11 },
      { label: "Load the config", code: "tmux source-file ~/.tmux.conf" },
    ],
    sources: [
      { label: "tmux changes, version 3.2", href: "https://github.com/tmux/tmux/blob/master/CHANGES" },
      { label: "tmux wiki: clipboard", href: "https://github.com/tmux/tmux/wiki/Clipboard" },
    ],
    tested:
      "On Sway 1.11 in a container, tmux copy mode with the Wayland line put the text on the clipboard. The X11 line did the same with tmux 3.8 on a plain X11 server.",
  },
  {
    id: "neovim",
    symptom: "command-line",
    title: "Neovim: give it a clipboard tool",
    appliesTo: "Neovim",
    answer:
      "Neovim can't reach the clipboard alone. It looks for `wl-copy` on Wayland and for `xsel` or `xclip` on X11. Install the right one and turn on the shared clipboard.",
    steps: [
      "Install `wl-clipboard` on Wayland or `xclip` on X11.",
      "Add the line below to your `init.lua`.",
      "In Neovim run `:checkhealth` and read the Clipboard part. It names the tool it found.",
      "If it names `xclip` on a Wayland session, `wl-clipboard` is missing.",
    ],
    commands: [{ label: "In init.lua", code: "vim.o.clipboard = 'unnamedplus'" }],
    sources: [{ label: "Neovim manual: clipboard", href: "https://neovim.io/doc/user/provider/" }],
    more: { label: "xclip, tmux and Neovim on Wayland", href: "/blog/xclip-not-working-wayland" },
  },
];

/** Does this scope cover the answers? "Not sure" always matches. */
export function covers(scope: Scope | undefined, answers: Answers): boolean {
  if (!scope) return true;
  // "Something else" for the distro hides nothing: we can't know what it has.
  if (scope.os && answers.os && answers.os !== "other" && !scope.os.includes(answers.os)) {
    return false;
  }
  if (scope.desktops && answers.desktop && !scope.desktops.includes(answers.desktop)) return false;
  if (scope.sessions && answers.session && !scope.sessions.includes(answers.session)) return false;
  return true;
}

/**
 * Fill in what the other answers already decide, with a sentence to show when
 * that changes the session someone picked.
 */
export function settle(answers: Answers): { answers: Answers; note?: string } {
  const label = (d: Desktop) => DESKTOPS.find((x) => x.value === d)?.label ?? d;
  const waylandOnly =
    answers.desktop &&
    (WAYLAND_ONLY.includes(answers.desktop) ||
      (answers.desktop === "gnome" && answers.os && GNOME_50_UP.includes(answers.os)));
  if (!waylandOnly || answers.session === "wayland") return { answers };
  const name = answers.desktop === "gnome" ? "GNOME 50 and later" : label(answers.desktop!);
  return {
    answers: { ...answers, session: "wayland" },
    note:
      answers.session === "x11"
        ? `${name} only runs on Wayland, so these are the Wayland fixes.`
        : undefined,
  };
}

/** The fixes for a set of answers, in reading order. */
export function fixesFor(answers: Answers): Fix[] {
  const a = settle(answers).answers;
  return FIXES.filter((f) => (!a.symptom || f.symptom === a.symptom) && covers(f.for, a));
}

/** The commands of a fix that fit the answers. */
export function commandsFor(fix: Fix, answers: Answers): Command[] {
  const a = settle(answers).answers;
  return (fix.commands ?? []).filter((c) => covers(c.for, a));
}

const KEYS = { problem: SYMPTOMS, system: OSES, desktop: DESKTOPS, session: SESSIONS } as const;

/** Answers as a URL hash. A hash never leaves the browser. */
export function toHash(answers: Answers): string {
  const p = new URLSearchParams();
  if (answers.symptom) p.set("problem", answers.symptom);
  if (answers.os) p.set("system", answers.os);
  if (answers.desktop) p.set("desktop", answers.desktop);
  if (answers.session) p.set("session", answers.session);
  return p.toString();
}

/** Read answers back from a hash. Unknown values are ignored. */
export function fromHash(hash: string): Answers {
  const p = new URLSearchParams(hash.replace(/^#/, ""));
  const pick = (key: keyof typeof KEYS) => {
    const v = p.get(key);
    return KEYS[key].some((o) => o.value === v) ? v : undefined;
  };
  const answers: Answers = {};
  const symptom = pick("problem");
  const os = pick("system");
  const desktop = pick("desktop");
  const session = pick("session");
  if (symptom) answers.symptom = symptom as Symptom;
  if (os) answers.os = os as Os;
  if (desktop) answers.desktop = desktop as Desktop;
  if (session) answers.session = session as Session;
  return answers;
}
