import type { ComponentType } from "react";

export type TocEntry = {
  /** Must match slugify() of the heading text — see lib/slug.ts. */
  id: string;
  title: string;
};

export type Post = {
  slug: string;
  /** The <h1>, rendered by the article shell. */
  title: string;
  /** <title> / OG title when it should differ from the h1. */
  seoTitle?: string;
  description: string;
  /**
   * Search-snippet copy, kept under ~158 chars. `description` is the full
   * standfirst and is what OG, Twitter and the JSON-LD keep using.
   */
  metaDescription?: string;
  /** ISO publication date. */
  date: string;
  /** ISO date of the last material prose change. Never equal to `date`. */
  updated?: string;
  tags: string[];
  readingMinutes: number;
  toc: TocEntry[];
  /**
   * Curated "Keep reading" picks: three slugs, in display order. An unknown
   * slug throws in components/blog/article-shell.tsx and fails `next build`.
   */
  related?: string[];
  /** Pinned ahead of the newest posts in the home page's blog section. */
  featured?: boolean;
};

export const POSTS: Post[] = [
  {
    slug: "clipboard-manager-for-developers-linux",
    title: "Clipmer for developers: SSH commands, API keys and snippets on Linux",
    seoTitle: "Clipboard Manager for Developers on Linux: 4 Uses",
    metaDescription:
      "Find an SSH command you copied, hide an API key before a screen share, keep snippets in folders, and paste into a terminal. With Clipmer's limits.",
    description:
      "Four uses for a clipboard history when you copy commands, keys and code: finding an SSH command again, hiding an API key before a screen share, keeping snippets in folders, and pasting into a terminal or Claude Code on Wayland. What is free, what is Pro, and what Clipmer doesn't do.",
    date: "2026-12-30",
    tags: ["Clipboard", "Linux", "Wayland"],
    readingMinutes: 5,
    related: ["copy-paste-linux-terminal", "api-key-shown-on-screen-share", "best-clipboard-manager-linux"],
    toc: [
      { id: "the-short-answer", title: "The short answer" },
      { id: "find-an-ssh-command-and-paste-it-again", title: "Find an SSH command and paste it again" },
      { id: "hide-an-api-key-before-you-share-your-screen", title: "Hide an API key before you share your screen" },
      { id: "keep-snippets-in-folders", title: "Keep snippets in folders" },
      { id: "paste-into-a-terminal-or-claude-code-on-wayland", title: "Paste into a terminal or Claude Code on Wayland" },
      { id: "what-clipmer-doesnt-do", title: "What Clipmer doesn't do" },
      { id: "how-we-checked", title: "How we checked" },
    ],
  },
  {
    slug: "copyq-not-pasting-wayland",
    title: "CopyQ not pasting on Wayland? Why, and what to try",
    seoTitle: "CopyQ Not Pasting on Wayland: Why, and What to Try",
    metaDescription:
      "CopyQ can't paste into other windows on Wayland. What to check first, the Wayland Support command with ydotool, and the 25-second freeze on GNOME.",
    description:
      "Why CopyQ copies the item you pick but doesn't paste it on Wayland, what to check first, how to add CopyQ's Wayland Support command with ydotool and what that costs you, and how to get around the 25-second freeze on GNOME. Read from CopyQ's own docs, code and issues on 28 December 2026.",
    date: "2026-12-28",
    tags: ["Clipboard", "Wayland", "Linux"],
    readingMinutes: 6,
    related: ["clipboard-manager-auto-paste-wayland", "clipboard-shortcut-not-working-wayland", "best-clipboard-manager-linux"],
    toc: [
      { id: "why-copyq-doesnt-paste-on-wayland", title: "Why CopyQ doesn't paste on Wayland" },
      { id: "check-these-first", title: "Check these first" },
      { id: "fix-1-make-copyq-paste-with-the-wayland-support-command", title: "Fix 1: make CopyQ paste with the Wayland Support command" },
      { id: "copyq-freezes-for-25-seconds-when-you-paste-on-gnome", title: "CopyQ freezes for 25 seconds when you paste on GNOME" },
      { id: "if-you-are-on-x11", title: "If you are on X11" },
      { id: "which-fix-to-use", title: "Which fix to use" },
      { id: "if-you-only-want-pasting-to-work-on-gnome", title: "If you only want pasting to work on GNOME" },
    ],
  },
  {
    slug: "clipboard-indicator-alternative",
    title: "Clipboard Indicator alternatives, and what to try before you switch",
    seoTitle: "Clipboard Indicator Alternative: Fix It or Switch",
    metaDescription:
      "Clipboard Indicator not working? Try these four fixes first, then compare Clipboard History, GPaste, CopyQ and Clipmer, with the limits of each one.",
    description:
      "What people report with the Clipboard Indicator GNOME extension, which problems version 74 changed, and four things to try before you replace it. Then Clipboard History, GPaste, CopyQ and our own Clipmer compared on images, pasting, passwords and GNOME versions, with pros, cons and who each one suits. Read from each project's docs, code and issues on 27 December 2026.",
    date: "2026-12-27",
    updated: "2026-12-28",
    tags: ["Clipboard", "GNOME", "Linux"],
    readingMinutes: 9,
    related: ["clipboard-extension-stopped-working-gnome-upgrade", "best-clipboard-manager-linux", "clipboard-manager-saving-passwords-linux"],
    toc: [
      { id: "the-short-answer", title: "The short answer" },
      { id: "what-people-report-with-clipboard-indicator", title: "What people report with Clipboard Indicator" },
      { id: "what-to-try-first-if-you-want-to-keep-it", title: "What to try first if you want to keep it" },
      { id: "the-alternatives-compared", title: "The alternatives compared" },
      { id: "clipboard-history", title: "Clipboard History" },
      { id: "gpaste", title: "GPaste" },
      { id: "copyq", title: "CopyQ" },
      { id: "clipmer", title: "Clipmer" },
      { id: "how-we-checked", title: "How we checked" },
    ],
  },
  {
    slug: "best-clipboard-manager-linux",
    title: "The best clipboard managers for Linux in 2026, checked for Wayland",
    seoTitle: "Best Clipboard Managers for Linux (2026, Wayland)",
    metaDescription:
      "CopyQ, Klipper, GPaste, Clipboard Indicator, Clipboard History, cliphist, Diodon and Clipmer compared on Wayland shortcuts, paste, images and secrets.",
    description:
      "Eight Linux clipboard managers compared on what breaks on Wayland: the shortcut on GNOME and KDE, pasting for you, images, password-manager secrets, open issue counts and last release dates. Read from each project's docs, settings files and issue tracker on 24 December 2026, with pros, cons and a best-for line for each, including our own Clipmer and its limits.",
    date: "2026-12-24",
    tags: ["Clipboard", "Linux", "Wayland"],
    readingMinutes: 12,
    related: ["best-clipboard-manager-wayland", "copyq-alternatives", "clipboard-manager-saving-passwords-linux"],
    toc: [
      { id: "the-short-answer", title: "The short answer" },
      { id: "the-comparison-table", title: "The comparison table" },
      { id: "how-we-checked", title: "How we checked" },
      { id: "copyq", title: "CopyQ" },
      { id: "klipper", title: "Klipper" },
      { id: "gpaste", title: "GPaste" },
      { id: "clipboard-indicator", title: "Clipboard Indicator" },
      { id: "clipboard-history", title: "Clipboard History" },
      { id: "cliphist", title: "cliphist" },
      { id: "diodon", title: "Diodon" },
      { id: "clipmer", title: "Clipmer" },
      { id: "names-youll-see-on-older-lists", title: "Names you'll see on older lists" },
      { id: "one-thing-all-of-them-share", title: "One thing all of them share" },
    ],
  },
  {
    slug: "linux-apps-pay-once",
    title: "Linux apps you pay for once: what the one-time price covers",
    seoTitle: "Linux Apps You Pay For Once: What One-Time Covers",
    metaDescription:
      "Sublime Text, Beyond Compare, Typora, CrossOver and more sell one-time Linux licences: what each covers, what to check, and a sum to weigh it up.",
    description:
      "Some Linux apps sell a licence you pay for once instead of a subscription. What Sublime Text, Beyond Compare, Typora, CrossOver, SoftMaker Office and Insync charge and include, read from their own pages, what \"one-time\" can mean for updates, the questions to ask before paying, a worksheet for the cost per year with your own numbers, and free alternatives.",
    date: "2026-12-21",
    tags: ["Linux", "Productivity"],
    readingMinutes: 6,
    related: ["free-vs-paid-clipboard-managers-linux", "retyping-text-cost", "linux-tools-worth-installing"],
    toc: [
      { id: "the-short-answer", title: "The short answer" },
      { id: "linux-apps-with-a-one-time-price", title: "Linux apps with a one-time price" },
      { id: "what-one-time-can-mean", title: "What \"one-time\" can mean" },
      { id: "questions-to-ask-before-you-pay", title: "Questions to ask before you pay" },
      { id: "work-out-the-cost-per-year", title: "Work out the cost per year" },
      { id: "free-tools-that-cover-the-same-jobs", title: "Free tools that cover the same jobs" },
      { id: "where-clipmer-fits", title: "Where Clipmer fits" },
    ],
  },
  {
    slug: "clipboard-history-debian",
    title: "Clipboard history on Debian 13: which tools load on GNOME 48",
    seoTitle: "Clipboard History on Debian 13 (GNOME 48)",
    metaDescription:
      "Debian 13 ships no clipboard history. Which extensions load on its GNOME 48, GPaste and CopyQ from apt, a Super+V shortcut, and what changes in Debian 14.",
    description:
      "Debian 13 \"trixie\" ships no clipboard history, and Super+V opens notifications. The Clipboard History extension, GPaste 45.3 and CopyQ 10.0.0 from Debian's own archive, which of them load on GNOME 48 and Wayland, how to put clipboard history on Super+V, what changes when Debian 14 moves to GNOME 51, and what we checked of our own Clipmer, which is not tested on Debian.",
    date: "2026-12-21",
    tags: ["Clipboard", "GNOME", "Linux"],
    readingMinutes: 7,
    related: ["clipboard-history-ubuntu", "clipboard-history-fedora", "clipboard-history-linux-mint"],
    toc: [
      { id: "check-your-session-and-gnome-version-first", title: "Check your session and GNOME version first" },
      { id: "option-1-clipboard-history-extension-declares-gnome-48-to-51", title: "Option 1: Clipboard History extension (declares GNOME 48 to 51)" },
      { id: "option-2-gpaste-from-debians-own-archive", title: "Option 2: GPaste from Debian's own archive" },
      { id: "option-3-copyq-10-0-0-from-debians-archive", title: "Option 3: CopyQ 10.0.0 from Debian's archive" },
      { id: "option-4-clipmer-not-tested-on-debian", title: "Option 4: Clipmer (not tested on Debian)" },
      { id: "which-one-to-pick", title: "Which one to pick" },
      { id: "set-a-super-v-style-shortcut", title: "Set a Super+V-style shortcut" },
      { id: "when-you-move-to-debian-14", title: "When you move to Debian 14" },
      { id: "other-clipboard-problems-on-debian", title: "Other clipboard problems on Debian" },
    ],
  },
  {
    slug: "retyping-text-cost",
    title: "What retyping the same text costs you: work it out",
    seoTitle: "What Retyping the Same Text Costs You: Work It Out",
    metaDescription:
      "A one-week tally, a stopwatch and one sum to estimate the time, and if you like the money, you spend retyping the same text, plus ways to cut it.",
    description:
      "Addresses, replies, commands and reference numbers get typed again and again. A one-week tally, a way to time each one, a worksheet that turns it into hours a year and, if you want, money at your own hourly rate, a worked example with made-up numbers, and the tools that can cut it, with their limits.",
    date: "2026-12-14",
    tags: ["Clipboard", "Productivity", "Linux"],
    readingMinutes: 6,
    related: ["reuse-text-snippets-linux", "canned-responses-linux", "copy-multiple-items-linux"],
    toc: [
      { id: "the-short-answer", title: "The short answer" },
      { id: "step-1-tally-what-you-retype-for-a-week", title: "Step 1: tally what you retype for a week" },
      { id: "step-2-time-a-few-of-them", title: "Step 2: time a few of them" },
      { id: "step-3-do-the-sum", title: "Step 3: do the sum" },
      { id: "a-worked-example-with-made-up-numbers", title: "A worked example, with made-up numbers" },
      { id: "what-the-number-is-and-what-it-isnt", title: "What the number is, and what it isn't" },
      { id: "ways-to-cut-it", title: "Ways to cut it" },
      { id: "where-clipmer-fits", title: "Where Clipmer fits" },
    ],
  },
  {
    slug: "share-clipboard-android-linux",
    title: "Share the clipboard between Android and Linux: KDE Connect and GSConnect",
    seoTitle: "Share the Clipboard Between Android and Linux",
    metaDescription:
      "Copy on Linux, paste on Android, and back, with KDE Connect, or GSConnect on GNOME. Why the phone side needs a tap since Android 10, and the firewall ports.",
    description:
      "KDE Connect, or GSConnect on GNOME, shares the clipboard between an Android phone and a Linux computer. How to set up each, why copies from the phone need one tap since Android 10, why KDE Connect itself can miss copies on GNOME's Wayland session, the firewall ports, and what to keep off a shared clipboard.",
    date: "2026-12-14",
    tags: ["Clipboard", "Linux", "GNOME"],
    readingMinutes: 5,
    related: ["ditto-for-linux", "clipboard-manager-saving-passwords-linux", "best-clipboard-manager-wayland"],
    toc: [
      { id: "the-short-answer", title: "The short answer" },
      { id: "why-the-phone-side-needs-a-tap", title: "Why the phone side needs a tap" },
      { id: "on-gnome-gsconnect", title: "On GNOME: GSConnect" },
      { id: "on-kde-plasma-and-other-desktops-kde-connect", title: "On KDE Plasma and other desktops: KDE Connect" },
      { id: "if-the-phone-and-computer-cant-see-each-other", title: "If the phone and computer can't see each other" },
      { id: "what-to-keep-off-a-shared-clipboard", title: "What to keep off a shared clipboard" },
      { id: "where-a-clipboard-manager-fits", title: "Where a clipboard manager fits" },
    ],
  },
  {
    slug: "best-clipboard-manager-x11",
    title: "The best clipboard manager on X11: i3, Xfce and other window managers",
    seoTitle: "Best Clipboard Manager for i3, Xfce and X11",
    metaDescription:
      "On X11 any clipboard manager can read the clipboard, so pick by fit: clipmenu or greenclip for i3, Clipman for Xfce, CopyQ for Openbox and the rest.",
    description:
      "On X11 every clipboard manager can read the clipboard, so the choice is about fit. clipmenu and greenclip for i3 and other tiling window managers, Clipman for Xfce, CopyQ for Openbox and anything else, with i3 bindings, the defaults worth changing, and where our own Clipmer does and doesn't fit.",
    date: "2026-12-14",
    tags: ["Clipboard", "Linux"],
    readingMinutes: 6,
    related: ["best-clipboard-manager-wayland", "clipboard-history-linux-mint", "copyq-alternatives"],
    toc: [
      { id: "the-short-answer", title: "The short answer" },
      { id: "first-check-that-you-are-on-x11", title: "First, check that you are on X11" },
      { id: "why-x11-makes-this-easy", title: "Why X11 makes this easy" },
      { id: "i3-and-other-tiling-window-managers-clipmenu-or-greenclip", title: "i3 and other tiling window managers: clipmenu or greenclip" },
      { id: "xfce-clipman", title: "Xfce: Clipman" },
      { id: "openbox-and-anything-else-on-x11-copyq", title: "Openbox and anything else on X11: CopyQ" },
      { id: "where-clipmer-fits", title: "Where Clipmer fits" },
      { id: "one-thing-all-of-them-share", title: "One thing all of them share" },
    ],
  },
  {
    slug: "free-vs-paid-clipboard-managers-linux",
    title: "Free and paid clipboard managers on Linux: what the money buys",
    seoTitle: "Free vs Paid Linux Clipboard Managers: What You Get",
    metaDescription:
      "What CopyQ, GPaste, Klipper and other free tools already do, what Clypy, Planck and Clipmer charge for, and a worksheet to decide if paying makes sense.",
    description:
      "Most clipboard managers on Linux are free, and a few charge. What the free ones already do, including encryption, notes and long histories, what the paid ones with a Linux version cost and add, and a worksheet for working out whether paying makes sense for you, with your own numbers.",
    date: "2026-12-07",
    tags: ["Clipboard",  "Linux"],
    readingMinutes: 5,
    related: ["copyq-alternatives",  "clipboard-history-ubuntu",  "ditto-for-linux"],
    toc: [
      { id: "the-short-answer", title: "The short answer" },
      { id: "the-free-ones-and-where-they-ask-for-support", title: "The free ones, and where they ask for support" },
      { id: "what-the-free-ones-already-do", title: "What the free ones already do" },
      { id: "the-paid-ones-with-a-linux-version", title: "The paid ones with a Linux version" },
      { id: "work-out-whether-paying-makes-sense-for-you", title: "Work out whether paying makes sense for you" },
      { id: "where-clipmer-fits", title: "Where Clipmer fits" },
    ],
  },
  {
    slug: "middle-click-paste-linux",
    title: "Middle-click paste on Linux: turn it off, or back on",
    seoTitle: "Middle Click Paste on Linux: Turn It Off or On",
    metaDescription:
      "Middle-click paste is off by default since GNOME 50 (Ubuntu 26.04, Fedora 44). How to switch it on or off in GNOME, Firefox, Chrome, KDE, Hyprland and Sway.",
    description:
      "Highlighting text and middle-clicking pastes it on Linux, and since GNOME 50 that is off by default. How to turn it off or back on in GNOME and Ubuntu, Firefox, Chrome, KDE Plasma, Konsole, Hyprland and Sway, why the xinput tricks don't work on Wayland, and what clipboard managers do with the selection.",
    date: "2026-12-07",
    tags: ["Linux",  "Ubuntu",  "Clipboard"],
    readingMinutes: 4,
    related: ["copy-multiple-items-linux",  "copy-paste-linux-terminal",  "get-back-overwritten-clipboard-linux"],
    toc: [
      { id: "the-short-answer", title: "The short answer" },
      { id: "why-middle-click-pastes-at-all", title: "Why middle-click pastes at all" },
      { id: "gnome-and-ubuntu", title: "GNOME and Ubuntu" },
      { id: "firefox", title: "Firefox" },
      { id: "kde-plasma", title: "KDE Plasma" },
      { id: "hyprland-sway-and-other-compositors", title: "Hyprland, Sway and other compositors" },
      { id: "why-xinput-and-xmodmap-tricks-dont-work-on-wayland", title: "Why xinput and xmodmap tricks don't work on Wayland" },
      { id: "clipboard-managers-and-the-selection", title: "Clipboard managers and the selection" },
    ],
  },
  {
    slug: "ditto-for-linux",
    title: "Ditto for Linux: the clipboard managers closest to it",
    seoTitle: "Ditto for Linux: The Closest Clipboard Managers",
    metaDescription:
      "Ditto doesn't run on Linux. The closest tool on GNOME, KDE and Hyprland, how its groups, pins and shortcut map across, and what has no equivalent.",
    description:
      "Ditto is Windows-only. Which Linux clipboard manager comes closest, desktop by desktop: how Ditto's groups, kept items, history size, shortcut and plain-text paste map to CopyQ, GPaste, Clipboard Indicator and Klipper, and what has no Linux equivalent, such as sending clips to another computer.",
    date: "2026-12-07",
    updated: "2026-12-14",
    tags: ["Clipboard",  "Linux"],
    readingMinutes: 5,
    related: ["win-v-clipboard-history-linux",  "copyq-alternatives",  "best-clipboard-manager-wayland"],
    toc: [
      { id: "the-short-answer", title: "The short answer" },
      { id: "what-each-ditto-feature-maps-to", title: "What each Ditto feature maps to" },
      { id: "groups-and-items-that-stay", title: "Groups and items that stay" },
      { id: "history-size-raise-the-default", title: "History size: raise the default" },
      { id: "the-shortcut", title: "The shortcut" },
      { id: "paste-as-plain-text", title: "Paste as plain text" },
      { id: "sending-clips-to-another-computer", title: "Sending clips to another computer" },
      { id: "if-you-also-use-windows", title: "If you also use Windows" },
      { id: "where-clipmer-fits", title: "Where Clipmer fits" },
    ],
  },
  {
    slug: "api-key-shown-on-screen-share",
    title: "API key shown on a screen share: what to do first",
    seoTitle: "API Key Shown on a Screen Share: What to Do First",
    metaDescription:
      "Revoke or rotate the key before anything else. The order to do it in, what AWS, Stripe, GitHub, OpenAI and Google say, and how to check if it was used.",
    description:
      "A real API key was on your shared screen. Revoke or rotate it first, before the recording or the cleanup. The order to work in, when to revoke at once and when to rotate with an overlap, what each provider's own page says, how to check whether the key was used, which copies to clean up, and what may make it less likely next time.",
    date: "2026-11-30",
    tags: ["Security", "Clipboard", "Linux"],
    readingMinutes: 6,
    related: ["lost-api-key-shown-once", "hide-clipboard-secrets-screen-sharing", "clipboard-manager-saving-passwords-linux"],
    toc: [
      { id: "first-revoke-or-rotate-the-key", title: "First: revoke or rotate the key" },
      { id: "revoke-now-or-rotate-with-an-overlap", title: "Revoke now, or rotate with an overlap?" },
      { id: "what-each-providers-page-says", title: "What each provider's page says" },
      { id: "check-whether-it-was-used", title: "Check whether it was used" },
      { id: "then-clean-up-the-copies", title: "Then clean up the copies" },
      { id: "what-it-costs-you-your-own-sum", title: "What it costs you: your own sum" },
      { id: "making-it-less-likely-next-time", title: "Making it less likely next time" },
      { id: "where-a-clipboard-manager-fits-and-where-it-doesnt", title: "Where a clipboard manager fits, and where it doesn't" },
    ],
  },
  {
    slug: "copy-from-ssh-to-local-clipboard",
    title: "How to copy from an SSH session to your local clipboard on Linux",
    seoTitle: "Copy from SSH to Your Local Clipboard on Linux",
    metaDescription:
      "Pipe ssh into wl-copy, or use OSC 52 in kitty, Alacritty, foot and Konsole. Why OSC 52 does nothing in Ubuntu's terminals, plus tmux and Neovim.",
    description:
      "Running xclip on a server sets the server's clipboard, not yours. Four ways that reach your own: piping ssh output into wl-copy or xclip, selecting with the mouse, OSC 52, and X11 forwarding. Which terminals accept OSC 52 according to their own documentation or source, why it does nothing in Ubuntu's Ptyxis and GNOME Terminal, and what tmux and Neovim need.",
    date: "2026-11-30",
    tags: ["Linux", "Clipboard", "Wayland"],
    readingMinutes: 5,
    related: ["copy-paste-linux-terminal", "xclip-not-working-wayland", "copy-paste-not-working-vm-linux"],
    toc: [
      { id: "the-short-answer", title: "The short answer" },
      { id: "pipe-the-output-to-your-own-clipboard", title: "Pipe the output to your own clipboard" },
      { id: "copy-from-inside-the-session-with-osc-52", title: "Copy from inside the session with OSC 52" },
      { id: "which-terminals-accept-it", title: "Which terminals accept it" },
      { id: "inside-tmux", title: "Inside tmux" },
      { id: "in-neovim-on-the-server", title: "In Neovim on the server" },
      { id: "x11-forwarding-and-why-it-is-the-last-choice", title: "X11 forwarding, and why it is the last choice" },
      { id: "letting-a-server-write-your-clipboard", title: "Letting a server write your clipboard" },
      { id: "keeping-what-you-copied-from-the-server", title: "Keeping what you copied from the server" },
    ],
  },
  {
    slug: "copy-paste-not-working-vm-linux",
    title: "Copy and paste not working between host and VM on Linux: the fix for each one",
    seoTitle: "Copy Paste Not Working in a Linux VM: The Fix",
    metaDescription:
      "VirtualBox, GNOME Boxes, virt-manager and VMware each need a program in the guest to share the clipboard. Which one, the setting, and the Wayland catch.",
    description:
      "A virtual machine has its own clipboard, and a program inside the guest has to connect it to yours: Guest Additions for VirtualBox, spice-vdagent for GNOME Boxes, virt-manager and QEMU, open-vm-tools-desktop for VMware. The setting that is off by default, how to check the SPICE channel, what changed for Wayland and in which VirtualBox version, and SSH for when sharing can't work.",
    date: "2026-11-30",
    tags: ["Linux", "Ubuntu", "Clipboard"],
    readingMinutes: 5,
    related: ["copy-paste-linux-terminal", "copy-from-ssh-to-local-clipboard", "clipboard-shortcut-not-working-wayland"],
    toc: [
      { id: "the-short-answer", title: "The short answer" },
      { id: "first-find-out-which-half-is-broken", title: "First, find out which half is broken" },
      { id: "virtualbox", title: "VirtualBox" },
      { id: "virtualbox-when-the-guest-or-host-uses-wayland", title: "VirtualBox when the guest or host uses Wayland" },
      { id: "gnome-boxes-virt-manager-and-qemu-kvm", title: "GNOME Boxes, virt-manager and QEMU/KVM" },
      { id: "vmware-workstation", title: "VMware Workstation" },
      { id: "when-it-cant-be-made-to-work-use-ssh", title: "When it can't be made to work: use SSH" },
      { id: "think-before-you-leave-it-on", title: "Think before you leave it on" },
      { id: "clipboard-history-and-a-vm", title: "Clipboard history and a VM" },
    ],
  },
  {
    slug: "copy-paste-linux-terminal",
    title: "How to copy and paste in the Linux terminal (and why Ctrl+V doesn't)",
    seoTitle: "Copy and Paste in the Linux Terminal: Every Shortcut",
    metaDescription:
      "Ctrl+Shift+C copies, Ctrl+Shift+V pastes in Ubuntu's terminal, Konsole, kitty and Alacritty. Why Ctrl+V doesn't, middle-click paste, copying output.",
    description:
      "In the Linux terminal, Ctrl+Shift+C copies and Ctrl+Shift+V pastes: in Ptyxis and GNOME Terminal on Ubuntu, Konsole, kitty, Alacritty and the VS Code terminal. Plain Ctrl+C stops the running command and Ctrl+V types the next key literally, which is why they seem broken. The shortcuts for each terminal, highlight-and-middle-click, Shift+Insert, copying a command's output to the clipboard with wl-copy or xclip, what bash does with a multi-line paste, and how to make Ctrl+V paste if you want it to.",
    date: "2026-11-23",
    updated: "2026-12-21",
    tags: ["Linux", "Ubuntu", "Clipboard", "Productivity"],
    readingMinutes: 5,
    related: ["xclip-not-working-wayland", "windows-shortcuts-ubuntu", "copy-multiple-items-linux"],
    toc: [
      { id: "the-shortcuts-in-each-terminal", title: "The shortcuts in each terminal" },
      { id: "why-ctrl-c-and-ctrl-v-dont-work-in-a-terminal", title: "Why Ctrl+C and Ctrl+V don't work in a terminal" },
      { id: "highlight-and-middle-click-the-second-clipboard", title: "Highlight and middle-click: the second clipboard" },
      { id: "how-to-copy-terminal-output-to-the-clipboard", title: "How to copy terminal output to the clipboard" },
      { id: "pasting-several-lines-at-once", title: "Pasting several lines at once" },
      { id: "make-ctrl-v-paste-in-the-terminal", title: "Make Ctrl+V paste in the terminal" },
      { id: "pasting-from-a-clipboard-history-into-the-terminal", title: "Pasting from a clipboard history into the terminal" },
    ],
  },
  {
    slug: "paste-without-formatting-linux",
    title: "Paste without formatting on Linux: the shortcut in every app",
    seoTitle: "Paste Without Formatting on Linux, App by App",
    metaDescription:
      "Ctrl+Shift+V pastes plain text in Chrome, Firefox, Google Docs and Thunderbird; LibreOffice uses Ctrl+Alt+Shift+V. Plus a fix for apps with no shortcut.",
    description:
      "Ctrl+Shift+V pastes plain text in Chrome, Firefox, Google Docs and Thunderbird. LibreOffice is different: Ctrl+Alt+Shift+V pastes unformatted text and Ctrl+Shift+V opens Paste Special. Why formatting comes along at all, the shortcut app by app with where each is documented, how to make it the default in LibreOffice, and a one-line command that strips the formatting off the clipboard for apps with no shortcut.",
    date: "2026-11-23",
    tags: ["Linux", "Clipboard", "Productivity"],
    readingMinutes: 4,
    related: ["copy-multiple-items-linux", "clipboard-empty-after-closing-app-linux", "windows-shortcuts-ubuntu"],
    toc: [
      { id: "why-the-formatting-comes-along", title: "Why the formatting comes along" },
      { id: "the-shortcut-app-by-app", title: "The shortcut, app by app" },
      { id: "libreoffice-two-shortcuts", title: "LibreOffice: two shortcuts" },
      { id: "apps-with-no-plain-paste-shortcut", title: "Apps with no plain-paste shortcut" },
      { id: "plain-text-every-time-from-a-clipboard-history", title: "Plain text every time, from a clipboard history" },
    ],
  },
  {
    slug: "lost-api-key-shown-once",
    title: "The API key was shown once and you copied over it: what now",
    seoTitle: "Lost an API Key That Was Shown Once? Make a New One",
    metaDescription:
      "A key shown once can't be shown again: not by AWS, not by Stripe. Where it might still be, how to replace it safely, and where it should live next time.",
    description:
      "You created an API key, the page showed it once, and before you saved it you copied something else. The provider can't show it again, so the fix is a new key. But first check the few places it may still be, then replace it without breaking what uses it, and put the new one somewhere better than the clipboard.",
    date: "2026-11-16",
    updated: "2026-12-08",
    tags: ["Security", "Clipboard", "Linux"],
    readingMinutes: 6,
    related: ["hide-clipboard-secrets-screen-sharing", "clipboard-manager-saving-passwords-linux", "get-back-overwritten-clipboard-linux"],
    toc: [
      { id: "the-short-answer", title: "The short answer" },
      { id: "look-in-these-places-first", title: "Look in these places first" },
      { id: "what-each-provider-says", title: "What each provider says" },
      { id: "replace-it-without-breaking-anything", title: "Replace it without breaking anything" },
      { id: "where-the-new-key-should-live", title: "Where the new key should live" },
      { id: "what-a-clipboard-history-can-and-cant-do", title: "What a clipboard history can and can't do" },
      { id: "keeping-it-off-a-shared-screen", title: "Keeping it off a shared screen" },
      { id: "when-to-use-something-else", title: "When to use something else" },
    ],
  },
  {
    slug: "windows-shortcuts-ubuntu",
    title: "Windows shortcuts on Ubuntu: what Win+V, Win+. and Win+Shift+S become",
    seoTitle: "Windows Shortcuts on Ubuntu: The Equivalents Table",
    metaDescription:
      "Win+Shift+S is Print, Win+L is Super+L, Win+V has no equivalent until you add one. Every common Windows shortcut on Ubuntu 24.04 and 26.04, in one table.",
    description:
      "Just switched from Windows? The Windows key is Super on Ubuntu, and most shortcuts carry over with it: Super+L locks, Super+D shows the desktop, Super+Left and Right snap windows. A few don't: Win+Shift+S is the Print key, the emoji panel is Ctrl+. in most apps, and Super+V opens notifications because Ubuntu has no clipboard history. Every common shortcut mapped for Ubuntu 24.04 and 26.04, with the ones that have no equivalent and how to add them.",
    date: "2026-11-16",
    tags: ["Ubuntu", "GNOME", "Productivity"],
    readingMinutes: 6,
    related: ["win-v-clipboard-history-linux", "ubuntu-productivity-tips", "clipboard-history-ubuntu"],
    toc: [
      { id: "the-short-answer", title: "The short answer" },
      { id: "the-three-everyone-asks-about", title: "The three everyone asks about" },
      { id: "the-full-table", title: "The full table" },
      { id: "shortcuts-with-no-equivalent-and-how-to-add-one", title: "Shortcuts with no equivalent, and how to add one" },
      { id: "shortcuts-ubuntu-has-that-windows-doesnt", title: "Shortcuts Ubuntu has that Windows doesn't" },
      { id: "when-this-table-doesnt-apply", title: "When this table doesn't apply" },
    ],
  },
  {
    slug: "ubuntu-productivity-tips",
    title: "Ubuntu productivity tips: nine keyboard habits that save about 25 hours a year",
    seoTitle: "Ubuntu Productivity Tips That Save 25 Hours a Year",
    metaDescription:
      "Nine Ubuntu habits, mostly built-in GNOME shortcuts, and the time each saves: about 25 hours a year in all. The working is shown, so use your own numbers.",
    description:
      "Nine keyboard habits for Ubuntu 26.04 and GNOME 50, eight of them already on your machine, each with an honest estimate of the time it saves: launching by typing, Super + number for the dock, Alt + ` between windows of one app, tiling, workspaces, screenshots, Ctrl + L in Files, a custom shortcut, and a clipboard history. About 25 hours a year in total, with the arithmetic shown.",
    date: "2026-11-07",
    updated: "2026-12-08",
    tags: ["Ubuntu", "Productivity", "GNOME", "Linux"],
    readingMinutes: 6,
    related: ["copy-multiple-items-linux", "canned-responses-linux", "clipboard-history-ubuntu"],
    toc: [
      { id: "the-estimate-and-how-it-was-made", title: "The estimate, and how it was made" },
      { id: "1-launch-apps-by-typing", title: "1. Launch apps by typing" },
      { id: "2-super-1-9-for-the-apps-in-your-dock", title: "2. Super + 1–9 for the apps in your dock" },
      { id: "3-alt-between-windows-of-the-same-app", title: "3. Alt + ` between windows of the same app" },
      { id: "4-super-and-super-to-tile", title: "4. Super + ← and Super + → to tile" },
      { id: "5-workspaces-from-the-keyboard", title: "5. Workspaces from the keyboard" },
      { id: "6-print-for-screenshots", title: "6. Print for screenshots" },
      { id: "7-ctrl-l-in-files", title: "7. Ctrl + L in Files" },
      { id: "8-one-custom-shortcut-for-the-thing-you-open-every-day", title: "8. One custom shortcut for the thing you open every day" },
      { id: "9-a-clipboard-history", title: "9. A clipboard history" },
      { id: "building-the-habits", title: "Building the habits" },
    ],
  },
  {
    slug: "copy-multiple-items-linux",
    title: "How to copy multiple items at once on Linux, and get about 5 hours a year back",
    seoTitle: "Copy Multiple Items at Once on Linux: 5 Hours a Year",
    metaDescription:
      "Linux pastes only your last copy. Copy several things, then paste them one by one: the built-in way to carry two, four tools for more, and the time it saves.",
    description:
      "Linux pastes only the last thing you copied, so filling a form from an email means a round trip per field. The primary selection carries a second item, though GNOME 50 switched its middle-click paste off by default; a clipboard history carries all of them, so you can copy every piece first and paste them one by one. The four tools that do it on Ubuntu, compared, and the estimate: about 5 hours a year.",
    date: "2026-11-07",
    updated: "2026-11-20",
    tags: ["Clipboard", "Productivity", "Linux"],
    readingMinutes: 7,
    related: ["get-back-overwritten-clipboard-linux", "ubuntu-productivity-tips", "canned-responses-linux"],
    toc: [
      { id: "why-linux-pastes-only-the-last-thing-you-copied", title: "Why Linux pastes only the last thing you copied" },
      { id: "the-built-in-trick-two-things-at-once", title: "The built-in trick: two things at once" },
      { id: "more-than-two-copy-everything-first", title: "More than two: copy everything first" },
      { id: "a-worked-example-an-email-into-a-web-form", title: "A worked example: an email into a web form" },
      { id: "which-tool-to-use-for-it", title: "Which tool to use for it" },
      { id: "the-estimate", title: "The estimate" },
      { id: "where-else-it-fits", title: "Where else it fits" },
      { id: "when-to-use-something-else", title: "When to use something else" },
    ],
  },
  {
    slug: "canned-responses-linux",
    title: "Canned responses on Linux: saved replies worth about 20 hours a year",
    seoTitle: "Canned Responses on Linux: 20 Hours a Year Back",
    metaDescription:
      "Saved replies that work in every app on Linux, not just your helpdesk: three keys per reply, about 20 hours a year at 30 conversations a day. Math included.",
    description:
      "Helpdesk macros only work inside the helpdesk; the same answers also go into email, chat, GitHub and forums. How to keep saved replies one shortcut away in every app on Linux with a clipboard history, how to keep the rare ones for good, where fixed text falls short, and the estimate: about 20 hours a year at 30 conversations a day.",
    date: "2026-11-07",
    updated: "2026-12-08",
    tags: ["Clipboard", "Productivity", "Linux"],
    readingMinutes: 4,
    related: ["reuse-text-snippets-linux", "copy-multiple-items-linux", "ubuntu-productivity-tips"],
    toc: [
      { id: "use-your-helpdesks-macros-first", title: "Use your helpdesk's macros first" },
      { id: "saved-replies-with-a-clipboard-history", title: "Saved replies with a clipboard history" },
      { id: "keeping-replies-for-good", title: "Keeping replies for good" },
      { id: "the-estimate", title: "The estimate" },
      { id: "starting-a-library-in-a-week", title: "Starting a library in a week" },
    ],
  },
  {
    slug: "clipboard-extension-stopped-working-gnome-upgrade",
    title: "Clipboard extension stopped working after a GNOME upgrade? How to fix it, and why it keeps happening",
    seoTitle: "Clipboard Extension Not Working After a GNOME Upgrade",
    metaDescription:
      "Clipboard extension gone after a GNOME upgrade? Check its state in 30 seconds, update it, and see which ones work on GNOME 51. Clipboard Indicator now does.",
    description:
      "Clipboard history gone from the top bar after a GNOME upgrade? The extension was refused, not broken: its build does not list your Shell version. The 30-second check, the two fixes and when the override is a bad idea, where each extension keeps its history file, and which of Clipboard Indicator, Clipboard History, Copyous, GPaste and Pano work on GNOME 51.",
    date: "2026-11-02",
    updated: "2026-12-28",
    tags: ["Clipboard", "GNOME", "Ubuntu", "Linux"],
    readingMinutes: 9,
    related: ["clipboard-history-fedora", "clipboard-history-ubuntu", "best-clipboard-manager-wayland"],
    toc: [
      { id: "what-you-are-seeing", title: "What you are seeing" },
      { id: "which-clipboard-extensions-work-on-gnome-51", title: "Which clipboard extensions work on GNOME 51" },
      { id: "why-this-happens-every-six-months", title: "Why this happens every six months" },
      { id: "check-in-30-seconds", title: "Check in 30 seconds" },
      { id: "fix-1-update-the-extension-then-look-at-github", title: "Fix 1: update the extension, then look at GitHub" },
      { id: "fix-2-the-version-validation-override-and-when-it-is-a-bad-idea", title: "Fix 2: the version-validation override, and when it is a bad idea" },
      { id: "your-history-file-is-probably-still-there", title: "Your history file is probably still there" },
      { id: "status-today-per-extension", title: "Status today, per extension" },
      { id: "avoiding-the-cycle-capture-that-does-not-run-inside-the-shell", title: "Avoiding the cycle: capture that does not run inside the Shell" },
    ],
  },
  {
    slug: "clipboard-history-fedora",
    title: "Clipboard history on Fedora 44 and 45: which extensions still load on GNOME 50 and 51",
    seoTitle: "Clipboard History on Fedora 44 and 45 (GNOME 50, 51)",
    metaDescription:
      "Fedora ships no clipboard history. Which extensions load on Fedora 44 (GNOME 50) and 45 (GNOME 51), the dnf commands, and the check to run after each upgrade.",
    description:
      "Fedora ships no clipboard history, and because it tracks upstream GNOME every release changes the Shell version your extensions must declare. Which clipboard extensions load on Fedora 44 (GNOME 50) and Fedora 45 (GNOME 51), GPaste and CopyQ from Fedora's own repository with the versions dnf installs, the Clipboard Indicator version you need on 45, and the 30-second check to run after every upgrade.",
    date: "2026-11-02",
    updated: "2026-12-28",
    tags: ["Clipboard", "GNOME", "Linux"],
    readingMinutes: 9,
    related: ["clipboard-extension-stopped-working-gnome-upgrade", "clipboard-history-ubuntu", "best-clipboard-manager-wayland"],
    toc: [
      { id: "check-your-gnome-version-first-fedora-44-is-50-fedora-45-is-51", title: "Check your GNOME version first: Fedora 44 is 50, Fedora 45 is 51" },
      { id: "which-extensions-declare-gnome-50-and-51", title: "Which extensions declare GNOME 50 and 51" },
      { id: "option-1-clipboard-history-extension-declares-gnome-48-to-51", title: "Option 1: Clipboard History extension (declares GNOME 48 to 51)" },
      { id: "what-the-fedora-45-beta-showed-extensions-break-before-their-builds-catch-up", title: "What the Fedora 45 beta showed: extensions break before their builds catch up" },
      { id: "option-2-gpaste-from-fedoras-own-repository", title: "Option 2: GPaste from Fedora's own repository" },
      { id: "option-3-clipboard-indicator-on-fedora-44-and-45", title: "Option 3: Clipboard Indicator on Fedora 44 and 45" },
      { id: "option-4-copyq-from-the-fedora-repository", title: "Option 4: CopyQ from the Fedora repository" },
      { id: "option-5-clipmer-whose-capture-does-not-depend-on-an-extension", title: "Option 5: Clipmer, whose capture does not depend on an extension" },
      { id: "which-one-by-what-you-need", title: "Which one, by what you need" },
      { id: "after-every-fedora-upgrade-the-30-second-check", title: "After every Fedora upgrade: the 30-second check" },
    ],
  },
  {
    slug: "clipboard-manager-saving-passwords-linux",
    title: "Your clipboard manager is keeping your passwords: Bitwarden, KeePassXC and the Linux secret hint",
    seoTitle: "Stop Clipboard Managers Saving Passwords on Linux",
    metaDescription:
      "Bitwarden and KeePassXC clear the clipboard, not your clipboard manager’s history. Which Linux tools honour the secret hint, and what to do if yours doesn’t.",
    description:
      "A password copied from Bitwarden or KeePassXC on Linux is recorded by your clipboard manager before the password manager’s clear timer runs. The hint that keeps it out, x-kde-passwordManagerHint, is set by the KeePassXC and Bitwarden desktop apps but not by the Bitwarden browser extension, keepassxc-cli or GTK 4 apps, and honoured by Klipper, CopyQ, GPaste 51.1, Clipboard History and cliphist but not by Clipboard Indicator or Clipmer. What each gap means, what Clipmer does with the entry instead, and the habits that work with any tool.",
    date: "2026-11-02",
    updated: "2026-12-08",
    tags: ["Clipboard", "Security", "Linux"],
    readingMinutes: 8,
    related: ["hide-clipboard-secrets-screen-sharing", "clear-clipboard-linux", "auditing-our-own-clipboard-manager"],
    toc: [
      { id: "the-short-answer", title: "The short answer" },
      { id: "how-the-secret-hint-works", title: "How the secret hint works" },
      { id: "who-sets-it-and-who-cant", title: "Who sets it, and who can't" },
      { id: "which-clipboard-managers-honour-it", title: "Which clipboard managers honour it" },
      { id: "what-clipmer-does-with-a-copied-password", title: "What Clipmer does with a copied password" },
      { id: "habits-that-keep-passwords-out-of-any-clipboard-history", title: "Habits that keep passwords out of any clipboard history" },
      { id: "if-you-want-no-history-at-all", title: "If you want no history at all" },
    ],
  },
  {
    slug: "clipboard-history-linux-mint",
    title: "Clipboard history on Linux Mint 27 and 22.3: how to get it on Cinnamon",
    seoTitle: "Linux Mint Clipboard History: How to Get It (Mint 27)",
    metaDescription:
      "Linux Mint has no clipboard history of its own. How to add one on Mint 27 and 22.3 with CopyQ or a Cinnamon applet, and open it with Super + V.",
    description:
      "Linux Mint and Cinnamon ship no clipboard history. How to add one on Mint 27 and 22.3: CopyQ from the repositories, the two Cinnamon applets and the problem each one has, Diodon, and our own Clipmer with its limits. What changed in Mint 27, why the Wayland session is not ready for clipboard managers, and how to open your history with Super + V.",
    date: "2026-11-02",
    updated: "2026-12-28",
    tags: ["Clipboard", "Linux", "Tools"],
    readingMinutes: 7,
    related: ["clipboard-history-ubuntu", "copyq-alternatives", "win-v-clipboard-history-linux"],
    toc: [
      { id: "does-linux-mint-have-a-clipboard-history", title: "Does Linux Mint have a clipboard history?" },
      { id: "what-changed-in-mint-27", title: "What changed in Mint 27" },
      { id: "first-check-which-session-you-are-in", title: "First, check which session you are in" },
      { id: "option-1-copyq-the-one-most-people-should-try", title: "Option 1: CopyQ, the one most people should try" },
      { id: "option-2-a-cinnamon-clipboard-applet", title: "Option 2: a Cinnamon clipboard applet" },
      { id: "option-3-diodon-and-the-older-tools", title: "Option 3: Diodon and the older tools" },
      { id: "option-4-clipmer-which-is-ours", title: "Option 4: Clipmer, which is ours" },
      { id: "which-one-to-pick", title: "Which one to pick" },
      { id: "open-clipboard-history-with-super-v-on-linux-mint", title: "Open clipboard history with Super + V on Linux Mint" },
      { id: "clipboard-managers-on-cinnamons-wayland-session", title: "Clipboard managers on Cinnamon's Wayland session" },
      { id: "before-you-install-one", title: "Before you install one" },
    ],
  },
  {
    slug: "xclip-not-working-wayland",
    title: "xclip not working on Wayland? What to use instead for scripts, tmux and Neovim",
    seoTitle: "xclip Not Working on Wayland? Use wl-clipboard",
    metaDescription:
      "xclip half-works on Wayland: fine on GNOME, stale on KDE, silent on Sway and Hyprland. Install wl-clipboard, translate the flags, and fix Neovim and tmux.",
    description:
      "xclip still runs under Wayland through XWayland, but whether its copies reach Wayland apps depends on how each compositor bridges X11 selections: Mutter always, KWin in one direction, wlroots and Hyprland only while an X11 window has focus, all checked against current source. The fix is wl-clipboard. A flag-for-flag translation from xclip and xsel, a detector for scripts that run on both, and the settings that make Neovim and tmux use wl-copy.",
    date: "2026-11-02",
    updated: "2026-12-08",
    tags: ["Clipboard", "Wayland", "Linux", "Tools"],
    readingMinutes: 9,
    related: ["clipboard-managers-on-wayland", "best-clipboard-manager-wayland", "clipboard-empty-after-closing-app-linux"],
    toc: [
      { id: "why-xclip-half-works-on-wayland", title: "Why xclip half-works on Wayland" },
      { id: "install-wl-clipboard-on-ubuntu-fedora-and-arch", title: "Install wl-clipboard on Ubuntu, Fedora and Arch" },
      { id: "xclip-and-xsel-to-wl-copy-and-wl-paste", title: "xclip and xsel to wl-copy and wl-paste" },
      { id: "scripts-that-must-work-on-both", title: "Scripts that must work on both" },
      { id: "neovim-clipboard-on-wayland-unnamedplus-checkhealth-and-the-display-trap", title: "Neovim clipboard on Wayland: unnamedplus, checkhealth and the DISPLAY trap" },
      { id: "tmux-copy-to-the-wayland-clipboard-with-copy-command", title: "tmux: copy to the Wayland clipboard with copy-command" },
      { id: "wl-paste-watch-needs-data-control", title: "wl-paste --watch needs data-control" },
      { id: "what-a-clipboard-history-sees-from-all-this", title: "What a clipboard history sees from all this" },
    ],
  },
  {
    slug: "clear-clipboard-linux",
    title: "How to clear the clipboard on Linux, and the history your clipboard manager kept",
    seoTitle: "Clear the Clipboard on Linux: Commands and History",
    metaDescription:
      "xsel --clipboard --clear on X11, wl-copy --clear on Wayland, why Klipper puts it back, and how to clear the history in GPaste, cliphist, CopyQ and Clipmer.",
    description:
      "Clearing the clipboard and clearing your clipboard manager’s history are two different jobs. Here are the X11 and Wayland commands for the first, the Klipper default that silently undoes it on Plasma, verified clear commands for Klipper, GPaste, Clipboard Indicator, Clipboard History, CopyQ, cliphist and Clipmer, what password managers’ timed clears do and do not remove, and a one-key panic clear for GNOME and Plasma.",
    date: "2026-11-02",
    updated: "2026-12-08",
    tags: ["Clipboard", "Linux", "Security", "KDE"],
    readingMinutes: 8,
    related: ["hide-clipboard-secrets-screen-sharing", "clipboard-manager-saving-passwords-linux", "kde-plasma-clipboard-history-not-working"],
    toc: [
      { id: "clearing-the-clipboard-is-not-clearing-the-history", title: "Clearing the clipboard is not clearing the history" },
      { id: "clear-the-clipboard-from-the-command-line", title: "Clear the clipboard from the command line" },
      { id: "on-plasma-klipper-puts-it-straight-back", title: "On Plasma, Klipper puts it straight back" },
      { id: "clear-the-clipboard-history-tool-by-tool", title: "Clear the clipboard history, tool by tool" },
      { id: "auto-clear-after-a-few-seconds-and-what-a-manager-keeps-anyway", title: "Auto-clear after a few seconds, and what a manager keeps anyway" },
      { id: "a-one-key-panic-clear-on-gnome-and-plasma", title: "A one-key panic clear on GNOME and Plasma" },
      { id: "what-clear-history-keeps-in-clipmer", title: "What Clear History keeps in Clipmer" },
    ],
  },
  {
    slug: "get-back-overwritten-clipboard-linux",
    title: "Copied over something on Linux? Here's what you can still get back",
    seoTitle: "Recover Overwritten Clipboard Text on Linux",
    metaDescription:
      "Copied over something on Linux? Check the primary selection, the source app and your shell history first. Then make sure it never happens again.",
    description:
      "Linux keeps one clipboard item, so a new copy replaces the old one for good. But the primary selection, the app you copied from, your shell history and KDE's built-in history can each still hold what you lost. Here is where to look, in the order that matters, and how to make it the last time.",
    date: "2026-11-02",
    updated: "2026-12-08",
    tags: ["Clipboard", "Linux", "GNOME"],
    readingMinutes: 5,
    related: ["clipboard-empty-after-closing-app-linux", "kde-plasma-clipboard-history-not-working", "clipboard-history-ubuntu"],
    toc: [
      { id: "the-short-answer", title: "The short answer" },
      { id: "check-the-primary-selection-first", title: "Check the primary selection first" },
      { id: "go-back-to-where-you-copied-it-from", title: "Go back to where you copied it from" },
      { id: "on-kde-plasma-you-already-have-a-history", title: "On KDE Plasma, you already have a history" },
      { id: "on-gnome-and-everything-else-nothing-kept-it", title: "On GNOME and everything else, nothing kept it" },
      { id: "make-it-the-last-time", title: "Make it the last time" },
      { id: "why-linux-does-not-keep-it-for-you", title: "Why Linux does not keep it for you" },
    ],
  },
  {
    slug: "clipboard-empty-after-closing-app-linux",
    title: "Why your clipboard empties when you close an app on Linux",
    seoTitle: "Clipboard Empty After Closing an App on Linux",
    metaDescription:
      "On Linux the clipboard dies with the app you copied from, unless something saves it. Which desktops do (GNOME, Plasma) and how to fix Sway and Hyprland.",
    description:
      "On Linux, copying doesn't move your text anywhere: the app you copied from serves it on paste, so closing that app can empty the clipboard. GNOME's compositor and KDE's Klipper quietly save it; Sway, Hyprland and the other wlroots compositors don't. How to tell which you have, the fix for each, and how to keep more than the last copy.",
    date: "2026-11-02",
    updated: "2026-12-08",
    tags: ["Clipboard", "Wayland", "Linux"],
    readingMinutes: 5,
    related: ["get-back-overwritten-clipboard-linux", "clipboard-managers-on-wayland", "best-clipboard-manager-wayland"],
    toc: [
      { id: "the-clipboard-is-a-promise-not-a-copy", title: "The clipboard is a promise, not a copy" },
      { id: "which-desktops-catch-it-for-you", title: "Which desktops catch it for you" },
      { id: "how-to-tell-what-yours-does", title: "How to tell what yours does" },
      { id: "the-fix-for-each-desktop", title: "The fix for each desktop" },
      { id: "keeping-more-than-the-last-copy", title: "Keeping more than the last copy" },
      { id: "why-this-hits-wayland-users-harder", title: "Why this hits Wayland users harder" },
    ],
  },
  {
    slug: "win-v-clipboard-history-linux",
    title: "Win+V on Linux: Windows-style clipboard history on Ubuntu",
    seoTitle: "Win+V Clipboard History on Ubuntu Linux",
    metaDescription:
      "Super+V on Ubuntu opens notifications, not a clipboard. Free the key with one command, put a clipboard history behind it, and see how it compares with Win+V.",
    description:
      "Pressing Super+V on Ubuntu opens GNOME's notification list, and Ubuntu has no clipboard history at all. One gsettings command frees the key without losing the notification shortcut, and a clipboard manager goes behind it. Plus an honest comparison with Windows' Win+V, including the things Linux doesn't match.",
    date: "2026-11-02",
    updated: "2026-12-08",
    tags: ["Ubuntu", "GNOME", "Clipboard"],
    readingMinutes: 4,
    related: ["clipboard-history-ubuntu", "clipboard-shortcut-not-working-wayland", "clipboard-manager-auto-paste-wayland"],
    toc: [
      { id: "what-win-v-actually-does-on-windows", title: "What Win+V actually does on Windows" },
      { id: "what-super-v-does-on-ubuntu-instead", title: "What Super + V does on Ubuntu instead" },
      { id: "step-1-free-super-v", title: "Step 1: free Super + V" },
      { id: "step-2-put-a-clipboard-history-behind-it", title: "Step 2: put a clipboard history behind it" },
      { id: "how-it-compares-with-win-v", title: "How it compares with Win+V" },
      { id: "on-kde-plasma-meta-v-is-already-a-clipboard", title: "On KDE Plasma, Meta + V is already a clipboard" },
      { id: "other-ways-to-get-there", title: "Other ways to get there" },
    ],
  },
  {
    slug: "clipboard-manager-auto-paste-wayland",
    title: "Why your clipboard manager won't paste on Wayland",
    seoTitle: "Clipboard Manager Auto-Paste on Wayland",
    metaDescription:
      "On Wayland, picking a clipboard entry does not paste it. Why apps cannot press Ctrl+V for you, what ydotool and wtype cost, and how auto-paste works on GNOME.",
    description:
      "On Wayland, choosing an entry in a clipboard manager puts it on the clipboard but doesn't paste it, because no ordinary app may type into another app's window. The ways around that (ydotool, wtype, the Remote Desktop portal and a compositor-side helper) and what each costs, with how Clipmer's GNOME paste helper works and where it doesn't.",
    date: "2026-11-02",
    updated: "2026-12-08",
    tags: ["Wayland", "GNOME", "Clipboard"],
    readingMinutes: 5,
    related: ["clipboard-shortcut-not-working-wayland", "clipboard-managers-on-wayland", "clipboard-history-ubuntu"],
    toc: [
      { id: "what-auto-paste-really-is", title: "What \"auto-paste\" really is" },
      { id: "why-wayland-stops-it", title: "Why Wayland stops it" },
      { id: "the-ways-around-it", title: "The ways around it" },
      { id: "how-clipmer-pastes-on-gnome", title: "How Clipmer pastes on GNOME" },
      { id: "turning-it-on", title: "Turning it on" },
      { id: "where-it-wont-work", title: "Where it won't work" },
      { id: "living-without-it", title: "Living without it" },
    ],
  },
  {
    slug: "clipboard-shortcut-not-working-wayland",
    title: "Clipboard manager shortcut not working on Wayland? The fix for each desktop",
    seoTitle: "Clipboard Shortcut Not Working on Wayland",
    metaDescription:
      "A shortcut set inside a clipboard manager never fires on Wayland. Why, the GlobalShortcuts portal, and how to bind it on GNOME, KDE Plasma, Sway and Hyprland.",
    description:
      "Wayland doesn't let an application hear keys pressed in other windows, so a shortcut set inside a clipboard manager often does nothing. Why that happens, where the GlobalShortcuts portal helps, the desktop-level binding that works everywhere (GNOME, KDE Plasma, Sway and Hyprland), and how Clipmer registers its own shortcut on GNOME and Plasma.",
    date: "2026-11-02",
    updated: "2026-12-08",
    tags: ["Wayland", "KDE", "GNOME"],
    readingMinutes: 5,
    related: ["clipboard-manager-auto-paste-wayland", "win-v-clipboard-history-linux", "clipboard-managers-on-wayland"],
    toc: [
      { id: "why-the-shortcut-never-arrives", title: "Why the shortcut never arrives" },
      { id: "two-ways-it-can-work", title: "Two ways it can work" },
      { id: "bind-it-in-your-desktop-settings", title: "Bind it in your desktop settings" },
      { id: "how-clipmer-does-it-without-asking", title: "How Clipmer does it without asking" },
      { id: "if-it-still-does-nothing", title: "If it still does nothing" },
    ],
  },
  {
    slug: "kde-plasma-clipboard-history-not-working",
    title: "KDE Plasma clipboard history not working? Check these first",
    seoTitle: "KDE Plasma Clipboard History Not Working: Fixes",
    metaDescription:
      "Klipper showing one entry, losing history on reboot, or breaking paste after Meta+V? The usual causes, from QT_QPA_PLATFORM to one setting.",
    description:
      "Plasma ships a working clipboard history, so when Klipper misbehaves the fix is usually a setting or an environment variable. Why it can hold only one entry (QT_QPA_PLATFORM=wayland-egl), how to keep history across reboots, a reported Meta+V paste problem, and the three situations where a different clipboard manager makes more sense.",
    date: "2026-11-02",
    updated: "2026-12-08",
    tags: ["KDE", "Wayland", "Clipboard"],
    readingMinutes: 5,
    related: ["clipboard-history-after-reboot-linux", "get-back-overwritten-clipboard-linux", "best-clipboard-manager-wayland"],
    toc: [
      { id: "check-these-first", title: "Check these first" },
      { id: "open-the-right-settings", title: "Open the right settings" },
      { id: "only-one-entry-ever-shows-up", title: "Only one entry ever shows up" },
      { id: "history-is-gone-after-a-reboot", title: "History is gone after a reboot" },
      { id: "paste-stops-working-after-cancelling-meta-v", title: "Paste stops working after cancelling Meta + V" },
      { id: "one-thing-klipper-does-that-most-dont", title: "One thing Klipper does that most don't" },
      { id: "when-an-alternative-makes-sense", title: "When an alternative makes sense" },
    ],
  },
  {
    slug: "hide-clipboard-secrets-screen-sharing",
    title: "Screen sharing with a clipboard manager: how not to show your secrets",
    seoTitle: "Hide Clipboard History Secrets When Screen Sharing",
    metaDescription:
      "Opening clipboard history on a call shows everything you copied today. Habits that help with any tool, how hiding entries works, and what it cannot protect.",
    description:
      "Open your clipboard history during a screen share and everyone sees every password, token and address you copied today. Habits that help with any tool, how hiding individual entries works in Clipmer (masked in the list, out of search, behind Reveal in the viewer) and, just as plainly, what hiding does not protect.",
    date: "2026-11-02",
    updated: "2026-12-08",
    tags: ["Security", "Clipboard", "Linux"],
    readingMinutes: 5,
    related: ["auditing-our-own-clipboard-manager", "clipboard-manager-saving-passwords-linux", "clear-clipboard-linux"],
    toc: [
      { id: "why-a-clipboard-history-is-the-worst-thing-to-have-on-screen", title: "Why a clipboard history is the worst thing to have on screen" },
      { id: "habits-that-help-with-any-tool", title: "Habits that help with any tool" },
      { id: "hiding-individual-entries", title: "Hiding individual entries" },
      { id: "the-window-gets-out-of-the-way", title: "The window gets out of the way" },
      { id: "what-clearing-keeps", title: "What clearing keeps" },
      { id: "what-hiding-does-not-do", title: "What hiding does not do" },
      { id: "if-you-dont-want-a-history-at-all", title: "If you don't want a history at all" },
    ],
  },
  {
    slug: "clipboard-manager-freezes-large-copy",
    title: "Why a huge copy can freeze your clipboard manager",
    seoTitle: "Clipboard Manager Freezes After a Large Copy",
    metaDescription:
      "Copied a big log or SVG and your clipboard manager hung? Why one large entry slows every later copy, how to get out of it, and why a size cap is the fix.",
    description:
      "One large copy (a log, a minified bundle, an 18 MB SVG) can make a clipboard manager crawl long after you made it, because many store the whole history in one file and rewrite it on every copy. The bug reports, how to get out of it now, and how a per-entry size cap prevents it.",
    date: "2026-11-02",
    updated: "2026-12-08",
    tags: ["Clipboard", "Linux", "Performance"],
    readingMinutes: 4,
    related: ["copyq-alternatives", "clipboard-history-after-reboot-linux", "clipboard-empty-after-closing-app-linux"],
    toc: [
      { id: "why-a-big-copy-hurts-long-after-you-made-it", title: "Why a big copy hurts long after you made it" },
      { id: "getting-out-of-it-now", title: "Getting out of it now" },
      { id: "how-clipmer-keeps-it-from-happening", title: "How Clipmer keeps it from happening" },
      { id: "why-a-size-cap-is-the-right-fix", title: "Why a size cap is the right fix" },
      { id: "if-it-isnt-the-clipboard-manager", title: "If it isn't the clipboard manager" },
    ],
  },
  {
    slug: "clipboard-history-after-reboot-linux",
    title: "Keep your clipboard history after a reboot on Linux",
    seoTitle: "Keep Clipboard History After Reboot on Linux",
    metaDescription:
      "Clipboard history empty after a reboot? It is often a privacy setting. What to check in Klipper, GPaste and the GNOME extension, and moving it to a new PC.",
    description:
      "An empty clipboard history after a reboot is often a privacy setting doing what it was designed to do. Windows does the same on purpose. Which setting to check in Klipper, GPaste and the GNOME Clipboard History extension, the autostart problem that looks like data loss, and how to move a history to a new machine.",
    date: "2026-11-02",
    updated: "2026-12-08",
    tags: ["Clipboard", "Linux", "KDE"],
    readingMinutes: 4,
    related: ["kde-plasma-clipboard-history-not-working", "hide-clipboard-secrets-screen-sharing", "reuse-text-snippets-linux"],
    toc: [
      { id: "forgetting-is-often-the-default", title: "Forgetting is often the default" },
      { id: "make-your-clipboard-manager-keep-it", title: "Make your clipboard manager keep it" },
      { id: "or-it-isnt-running-yet", title: "Or it isn't running yet" },
      { id: "how-clipmer-keeps-your-history", title: "How Clipmer keeps your history" },
      { id: "moving-to-a-new-machine", title: "Moving to a new machine" },
    ],
  },
  {
    slug: "reuse-text-snippets-linux",
    title: "Stop retyping the same commands and replies on Linux",
    seoTitle: "Reuse Text Snippets on Linux Without Retyping",
    metaDescription:
      "Shell history, aliases, text expanders or a clipboard history? Where each stops for reusing commands and replies on Linux, and how to keep snippets for good.",
    description:
      "Shell history, aliases, editor snippets, text expanders like espanso and a clipboard history each solve part of retyping the same commands, addresses and replies. Where each one stops, and how to use a clipboard history as a snippet library that keeps the things you reuse.",
    date: "2026-11-02",
    updated: "2026-12-14",
    tags: ["Productivity", "Linux", "Clipboard"],
    readingMinutes: 4,
    related: ["hide-clipboard-secrets-screen-sharing", "get-back-overwritten-clipboard-linux", "clipboard-history-after-reboot-linux"],
    toc: [
      { id: "the-tools-you-already-have-and-where-each-one-stops", title: "The tools you already have, and where each one stops" },
      { id: "using-clipboard-history-as-a-snippet-library", title: "Using clipboard history as a snippet library" },
      { id: "keeping-snippets-for-good", title: "Keeping snippets for good" },
      { id: "what-a-clipboard-history-wont-do", title: "What a clipboard history won't do" },
    ],
  },
  {
    slug: "ubuntu-setup-for-developers",
    title: "Ubuntu setup for developers: the short list",
    seoTitle: "Ubuntu Setup for Developers",
    metaDescription:
      "A fresh Ubuntu install to a working development machine: one apt command, the two tools that install under a different name, and what not to take from apt.",
    description:
      "A fresh Ubuntu install to a working development machine in about four minutes. One apt command for the whole base, the two packages that install under a different binary name, the one category you should never take from apt, and the things people set up the day after they needed them \u2014 backups and a clipboard history.",
    date: "2026-10-25",
    updated: "2026-12-08",
    tags: ["Ubuntu", "Linux", "Tools"],
    readingMinutes: 4,
    related: ["linux-tools-worth-installing", "clipboard-history-ubuntu", "reuse-text-snippets-linux"],
    toc: [
      { id: "the-short-version", title: "The short version" },
      { id: "what-each-of-those-is-for", title: "What each of those is for" },
      {
        id: "the-one-thing-not-to-install-from-apt",
        title: "The one thing not to install from apt",
      },
      { id: "your-editor", title: "Your editor" },
      { id: "docker-if-you-need-it", title: "Docker, if you need it" },
      {
        id: "two-things-people-set-up-too-late",
        title: "Two things people set up too late",
      },
      { id: "what-to-skip", title: "What to skip" },
    ],
  },
  {
    slug: "linux-tools-worth-installing",
    title: "Linux tools worth installing in 2026, and the versions Ubuntu gets wrong",
    seoTitle: "Linux Tools Worth Installing in 2026",
    metaDescription:
      "Every version checked against a real Ubuntu 24.04 box: which tools apt gets right, which are years behind, and the two that install under a different name.",
    description:
      "Every \"must-have Linux tools\" list recommends the same tools and none of them tell you what apt actually installs. Ubuntu 24.04 ships fzf thirty releases behind upstream, a Flameshot that predates its own Wayland fix, and a Node.js that has been end-of-life since April 2025 \u2014 while the docker.io advice everyone still repeats is now wrong. Every version here was read from a real 24.04.4 system and compared against upstream on the same day.",
    date: "2026-08-21",
    updated: "2026-12-08",
    tags: ["Linux", "Ubuntu", "Tools"],
    readingMinutes: 8,
    related: ["ubuntu-setup-for-developers", "clipboard-history-ubuntu", "copyq-alternatives"],
    toc: [
      { id: "why-every-list-like-this-is-wrong", title: "Why every list like this is wrong" },
      { id: "what-ubuntu-actually-ships", title: "What Ubuntu actually ships" },
      { id: "the-terminal-set", title: "The terminal set" },
      { id: "flameshot-predates-its-own-wayland-fix", title: "Flameshot predates its own Wayland fix" },
      { id: "keepassxc-is-six-security-releases-behind", title: "KeePassXC is six security releases behind" },
      { id: "timeshift-and-what-it-does-not-back-up", title: "Timeshift, and what it does not back up" },
      { id: "node-18-has-been-end-of-life-since-april-2025", title: "Node 18 has been end-of-life since April 2025" },
      { id: "the-docker-io-advice-everyone-repeats-is-out-of-date", title: "The docker.io advice everyone repeats is out of date" },
      { id: "clipboard-history-which-ubuntu-does-not-ship", title: "Clipboard history, which Ubuntu does not ship" },
      { id: "how-to-check-any-of-this-yourself", title: "How to check any of this yourself" },
      { id: "what-i-left-off-and-why", title: "What I left off, and why" },
    ],
  },
  {
    slug: "copyq-alternatives",
    title: "CopyQ alternatives on Linux, compared honestly",
    seoTitle: "CopyQ Alternatives on Linux (and CopyQ on Wayland)",
    metaDescription:
      "Leaving CopyQ over Wayland? Check your version first. Then GPaste, Klipper, Clipboard History, Ringboard and Clipmer compared, and when CopyQ still wins.",
    description:
      "CopyQ is not broken — it is the most capable clipboard manager on Linux and 17.0.0 shipped on 6 October 2026. People leave it over the dated Qt interface, the scripting they never use, or Wayland behaviour that is usually their distro shipping a three-year-old build. Here is what each alternative actually is, how it reads your clipboard, what it is licensed under, and when CopyQ is still the right answer.",
    date: "2026-08-08",
    updated: "2026-11-02",
    tags: ["Clipboard", "Linux", "Wayland"],
    readingMinutes: 20,
    related: ["best-clipboard-manager-wayland", "clipboard-manager-freezes-large-copy", "clipboard-history-after-reboot-linux"],
    toc: [
      { id: "why-people-actually-leave-copyq", title: "Why people actually leave CopyQ" },
      { id: "the-version-your-distro-ships-is-probably-the-problem", title: "The version your distro ships is probably the problem" },
      { id: "copyq-on-wayland-what-works-and-what-does-not", title: "CopyQ on Wayland: what works and what does not" },
      { id: "how-copyq-actually-reads-your-clipboard", title: "How CopyQ actually reads your clipboard" },
      { id: "the-alternatives-at-a-glance", title: "The alternatives at a glance" },
      { id: "gpaste", title: "GPaste" },
      { id: "pano", title: "Pano" },
      { id: "clipboard-history", title: "Clipboard History" },
      { id: "clipboard-indicator", title: "Clipboard Indicator" },
      { id: "klipper", title: "Klipper" },
      { id: "the-gtk-old-guard-diodon-parcellite-and-clipit", title: "The GTK old guard: Diodon, Parcellite and ClipIt" },
      { id: "clipmer", title: "Clipmer" },
      { id: "when-copyq-is-still-the-right-answer", title: "When CopyQ is still the right answer" },
      { id: "copyq-or-gpaste-on-gnome", title: "CopyQ or GPaste on GNOME?" },
      { id: "which-one-to-actually-try", title: "Which one to actually try" },
    ],
  },
  {
    slug: "best-clipboard-manager-wayland",
    title: "The best clipboard manager for Wayland depends on your compositor",
    seoTitle: "Wayland Clipboard Manager: GNOME, KDE, Hyprland, niri",
    metaDescription:
      "Pick by compositor: Clipboard History on GNOME, Klipper on KDE, cliphist on Hyprland, Sway and niri, and why cliphist fails on GNOME. Updated November 2026.",
    description:
      "On Wayland, which clipboard manager works is decided by your compositor, because the data-control protocols are not universally implemented. This is the per-compositor answer for GNOME, KDE Plasma, Hyprland, Sway, niri and the rest, checked against the protocol registry, the compositor source trees and the distro package indexes in August 2026 and re-checked in October and November 2026. It also covers the version traps that break the usual advice: wl-clipboard on KDE, Pano's upstream status, and how far behind Ubuntu's GPaste actually is.",
    date: "2026-08-08",
    updated: "2026-11-02",
    tags: ["Wayland", "Clipboard", "Linux"],
    readingMinutes: 14,
    related: ["clipboard-managers-on-wayland", "kde-plasma-clipboard-history-not-working", "xclip-not-working-wayland"],
    featured: true,
    toc: [
      { id: "the-short-answer", title: "The short answer" },
      { id: "why-the-answer-depends-on-your-compositor", title: "Why the answer depends on your compositor" },
      { id: "check-what-your-session-supports-first", title: "Check what your session supports first" },
      { id: "gnome-a-shell-extension-because-there-is-no-protocol", title: "GNOME: a shell extension, because there is no protocol" },
      { id: "kde-plasma-klipper-is-already-running", title: "KDE Plasma: Klipper is already running" },
      { id: "hyprland-cliphist-and-wl-clipboard", title: "Hyprland: cliphist and wl-clipboard" },
      { id: "sway-the-same-stack", title: "Sway: the same stack" },
      { id: "niri-cliphist-but-not-on-mod-v", title: "niri: cliphist, but not on Mod+V" },
      { id: "cosmic-wayfire-river-and-the-rest", title: "COSMIC, Wayfire, river and the rest" },
      { id: "where-clipmer-fits-and-where-it-does-not", title: "Where Clipmer fits, and where it does not" },
      { id: "what-none-of-these-solve", title: "What none of these solve" },
    ],
  },
  {
    slug: "auditing-our-own-clipboard-manager",
    title: "We audited our own clipboard manager",
    seoTitle: "Auditing an Electron Clipboard Manager",
    metaDescription:
      "We audited Clipmer's own secret-masking and found the fastest way past it was the menu item directly above the button that turns it on.",
    description:
      "Clipmer's headline feature is masking secrets before a screen share. An audit found the fastest way past it was the menu item directly above the button that turns it on. It also found a GNOME hotkey signed to a dead PID, a D-Bus check that authenticated nothing, and a three-line fix that was worse than the bug it closed.",
    date: "2026-08-05",
    updated: "2026-12-08",
    tags: ["Security", "Electron", "Linux"],
    readingMinutes: 7,
    related: ["hide-clipboard-secrets-screen-sharing", "clipboard-manager-saving-passwords-linux", "clear-clipboard-linux"],
    toc: [
      { id: "a-feature-that-defeated-a-feature", title: "A feature that defeated a feature" },
      { id: "the-one-that-needed-no-user-action", title: "The one that needed no user action" },
      {
        id: "the-hotkey-that-was-signed-to-a-dead-process",
        title: "The hotkey that was signed to a dead process",
      },
      { id: "the-check-that-authenticated-nothing", title: "The check that authenticated nothing" },
      { id: "the-fix-that-was-worse-than-the-bug", title: "The fix that was worse than the bug" },
      {
        id: "what-actually-changed-about-how-we-work",
        title: "What actually changed about how we work",
      },
      { id: "the-part-that-does-not-get-fixed", title: "The part that does not get fixed" },
    ],
  },
  {
    slug: "clipboard-managers-on-wayland",
    title: "Clipboard managers on Wayland: why it's hard and what actually works",
    seoTitle: "Wayland Clipboard: How It Works, Why Managers Break",
    metaDescription:
      "How the Wayland clipboard works, why wl-paste --watch fails on GNOME, the wlr and ext data-control protocols, and which compositors implement them.",
    description:
      "Wayland deliberately forbids the one thing a clipboard manager needs to do. Here is the security model behind that, the two data-control protocols that work around it, which compositors implement which (GNOME implements neither), and how each Linux clipboard manager actually reads your clipboard.",
    date: "2026-08-01",
    updated: "2026-11-02",
    tags: ["Wayland", "Linux", "Clipboard"],
    readingMinutes: 11,
    related: ["best-clipboard-manager-wayland", "clipboard-manager-auto-paste-wayland", "xclip-not-working-wayland"],
    toc: [
      { id: "the-clipboard-is-not-a-buffer", title: "The clipboard is not a buffer" },
      { id: "what-wayland-actually-changed", title: "What Wayland actually changed" },
      { id: "the-escape-hatches", title: "The escape hatches" },
      { id: "which-compositors-support-what", title: "Which compositors support what" },
      { id: "how-to-tell-what-your-own-session-supports", title: "How to tell what your own session supports" },
      { id: "using-the-wayland-clipboard-from-the-terminal-wl-copy-and-wl-paste", title: "Using the Wayland clipboard from the terminal: wl-copy and wl-paste" },
      { id: "what-this-means-for-the-tools-you-already-know", title: "What this means for the tools you already know" },
      { id: "how-clipmer-does-it-specifically", title: "How Clipmer does it, specifically" },
      { id: "the-trade-off-nobody-advertises", title: "The trade-off nobody advertises" },
    ],
  },
  {
    slug: "clipboard-history-ubuntu",
    title: "Clipboard history on Ubuntu: the complete guide",
    seoTitle: "Clipboard History on Ubuntu 24.04 and 26.04",
    metaDescription:
      "Ubuntu has no built-in clipboard history, and Super+V opens notifications instead. Four tested ways to add one on 24.04 and 26.04, with the shortcuts.",
    description:
      "Ubuntu ships no clipboard history. Four options that work on both Ubuntu 24.04 and 26.04 LTS (Clipboard History, GPaste, CopyQ and Clipmer), with install commands checked on each release, versions re-checked in December 2026, what changes on Ubuntu 26.10, what happened to Pano, and what to do when an extension stops loading after the upgrade.",
    date: "2026-08-01",
    updated: "2026-12-21",
    tags: ["Ubuntu", "GNOME", "Clipboard"],
    readingMinutes: 9,
    related: ["win-v-clipboard-history-linux", "clipboard-extension-stopped-working-gnome-upgrade", "clipboard-history-linux-mint"],
    featured: true,
    toc: [
      { id: "first-check-which-session-you-are-in", title: "First, check which session you are in" },
      { id: "how-to-see-what-is-on-your-clipboard-right-now", title: "How to see what is on your clipboard right now" },
      { id: "option-1-clipboard-history-extension", title: "Option 1: Clipboard History extension" },
      { id: "option-2-gpaste", title: "Option 2: GPaste" },
      { id: "option-3-copyq", title: "Option 3: CopyQ" },
      { id: "option-4-clipmer", title: "Option 4: Clipmer" },
      { id: "which-one-should-you-actually-install", title: "Which one should you actually install" },
      { id: "how-to-open-clipboard-history-on-ubuntu-the-shortcut", title: "How to open clipboard history on Ubuntu (the shortcut)" },
      { id: "what-happened-to-pano", title: "What happened to Pano" },
      { id: "ubuntu-26-10-the-same-four-options-not-tested-by-us", title: "Ubuntu 26.10: the same four options, not tested by us" },
      { id: "upgraded-from-24-04-check-your-extensions-still-load", title: "Upgraded from 24.04? Check your extensions still load" },
      { id: "other-clipboard-problems-on-ubuntu", title: "Other clipboard problems on Ubuntu" },
      { id: "one-thing-worth-knowing-before-you-install-any-of-these", title: "One thing worth knowing before you install any of these" },
    ],
  },
];

/**
 * Explicit slug -> dynamic import. A template-literal import over a directory
 * relies on bundler context modules, which are fragile under Turbopack; this
 * map is fully static and each post page loads only its own MDX chunk.
 */
export const POST_CONTENT: Record<
  string,
  () => Promise<{ default: ComponentType }>
> = {
  "linux-apps-pay-once": () =>
    import("@/content/blog/linux-apps-pay-once.mdx"),
  "clipboard-history-debian": () =>
    import("@/content/blog/clipboard-history-debian.mdx"),
  "clipboard-extension-stopped-working-gnome-upgrade": () =>
    import("@/content/blog/clipboard-extension-stopped-working-gnome-upgrade.mdx"),
  "clipboard-history-fedora": () =>
    import("@/content/blog/clipboard-history-fedora.mdx"),
  "clipboard-manager-saving-passwords-linux": () =>
    import("@/content/blog/clipboard-manager-saving-passwords-linux.mdx"),
  "clipboard-history-linux-mint": () =>
    import("@/content/blog/clipboard-history-linux-mint.mdx"),
  "xclip-not-working-wayland": () =>
    import("@/content/blog/xclip-not-working-wayland.mdx"),
  "clear-clipboard-linux": () =>
    import("@/content/blog/clear-clipboard-linux.mdx"),
  "get-back-overwritten-clipboard-linux": () =>
    import("@/content/blog/get-back-overwritten-clipboard-linux.mdx"),
  "clipboard-empty-after-closing-app-linux": () =>
    import("@/content/blog/clipboard-empty-after-closing-app-linux.mdx"),
  "win-v-clipboard-history-linux": () =>
    import("@/content/blog/win-v-clipboard-history-linux.mdx"),
  "clipboard-manager-auto-paste-wayland": () =>
    import("@/content/blog/clipboard-manager-auto-paste-wayland.mdx"),
  "clipboard-shortcut-not-working-wayland": () =>
    import("@/content/blog/clipboard-shortcut-not-working-wayland.mdx"),
  "kde-plasma-clipboard-history-not-working": () =>
    import("@/content/blog/kde-plasma-clipboard-history-not-working.mdx"),
  "hide-clipboard-secrets-screen-sharing": () =>
    import("@/content/blog/hide-clipboard-secrets-screen-sharing.mdx"),
  "clipboard-manager-freezes-large-copy": () =>
    import("@/content/blog/clipboard-manager-freezes-large-copy.mdx"),
  "clipboard-history-after-reboot-linux": () =>
    import("@/content/blog/clipboard-history-after-reboot-linux.mdx"),
  "reuse-text-snippets-linux": () =>
    import("@/content/blog/reuse-text-snippets-linux.mdx"),
  "ubuntu-setup-for-developers": () =>
    import("@/content/blog/ubuntu-setup-for-developers.mdx"),
  "linux-tools-worth-installing": () =>
    import("@/content/blog/linux-tools-worth-installing.mdx"),
  "copyq-alternatives": () =>
    import("@/content/blog/copyq-alternatives.mdx"),
  "best-clipboard-manager-wayland": () =>
    import("@/content/blog/best-clipboard-manager-wayland.mdx"),
  "auditing-our-own-clipboard-manager": () =>
    import("@/content/blog/auditing-our-own-clipboard-manager.mdx"),
  "clipboard-managers-on-wayland": () =>
    import("@/content/blog/clipboard-managers-on-wayland.mdx"),
  "clipboard-history-ubuntu": () =>
    import("@/content/blog/clipboard-history-ubuntu.mdx"),
  "ubuntu-productivity-tips": () =>
    import("@/content/blog/ubuntu-productivity-tips.mdx"),
  "copy-multiple-items-linux": () =>
    import("@/content/blog/copy-multiple-items-linux.mdx"),
  "canned-responses-linux": () =>
    import("@/content/blog/canned-responses-linux.mdx"),
  "lost-api-key-shown-once": () =>
    import("@/content/blog/lost-api-key-shown-once.mdx"),
  "windows-shortcuts-ubuntu": () =>
    import("@/content/blog/windows-shortcuts-ubuntu.mdx"),
  "copy-paste-linux-terminal": () =>
    import("@/content/blog/copy-paste-linux-terminal.mdx"),
  "paste-without-formatting-linux": () =>
    import("@/content/blog/paste-without-formatting-linux.mdx"),
  "retyping-text-cost": () =>
    import("@/content/blog/retyping-text-cost.mdx"),
  "share-clipboard-android-linux": () =>
    import("@/content/blog/share-clipboard-android-linux.mdx"),
  "best-clipboard-manager-x11": () =>
    import("@/content/blog/best-clipboard-manager-x11.mdx"),
  "free-vs-paid-clipboard-managers-linux": () =>
    import("@/content/blog/free-vs-paid-clipboard-managers-linux.mdx"),
  "middle-click-paste-linux": () =>
    import("@/content/blog/middle-click-paste-linux.mdx"),
  "ditto-for-linux": () =>
    import("@/content/blog/ditto-for-linux.mdx"),
  "api-key-shown-on-screen-share": () =>
    import("@/content/blog/api-key-shown-on-screen-share.mdx"),
  "copy-from-ssh-to-local-clipboard": () =>
    import("@/content/blog/copy-from-ssh-to-local-clipboard.mdx"),
  "copy-paste-not-working-vm-linux": () =>
    import("@/content/blog/copy-paste-not-working-vm-linux.mdx"),
  "best-clipboard-manager-linux": () =>
    import("@/content/blog/best-clipboard-manager-linux.mdx"),
  "clipboard-indicator-alternative": () =>
    import("@/content/blog/clipboard-indicator-alternative.mdx"),
  "copyq-not-pasting-wayland": () =>
    import("@/content/blog/copyq-not-pasting-wayland.mdx"),
  "clipboard-manager-for-developers-linux": () =>
    import("@/content/blog/clipboard-manager-for-developers-linux.mdx"),
};

/** Newest first. */
export const SORTED_POSTS: Post[] = [...POSTS].sort((a, b) =>
  b.date.localeCompare(a.date)
);

export function getPost(slug: string): Post | undefined {
  return POSTS.find((p) => p.slug === slug);
}

export function formatPostDate(iso: string): string {
  return new Date(`${iso}T00:00:00Z`).toLocaleDateString("en-US", {
    year: "numeric",
    month: "long",
    day: "numeric",
    timeZone: "UTC",
  });
}
