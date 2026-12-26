import type { Metadata } from "next";
import Link from "next/link";
import { ALTERNATE_TYPES, AUTHOR, OG_BASE, ORG_ID, canonical } from "@/lib/seo";
import { SiteNav } from "@/components/site-nav";
import { Footer } from "@/components/sections/footer";
import { Fixer } from "@/components/copy-paste/fixer";
import { FIXES_CHECKED_ON } from "@/lib/copy-paste-fixes";

const PATH = "/copy-paste-not-working-linux";
// Targets "copy and paste not working linux", the general search. The VM post
// keeps "copy paste not working" with "VM" in it, and the other posts keep the
// one problem each is about.
const TITLE = "Copy and Paste Not Working on Linux? Find the Fix";
const DESCRIPTION =
  "Copy and paste not working on Linux? Pick your distro, desktop and problem to get the steps and the command, for Wayland, X11, terminals, VMs and SSH.";

export const metadata: Metadata = {
  title: `${TITLE} — Clipmer`,
  description: DESCRIPTION,
  keywords: [
    "copy and paste not working linux",
    "copy paste not working ubuntu",
    "copy paste not working wayland",
    "ctrl c ctrl v not working linux",
    "linux clipboard not working",
  ],
  alternates: { canonical: canonical(PATH), types: ALTERNATE_TYPES },
  openGraph: { ...OG_BASE, url: canonical(PATH), title: TITLE, description: DESCRIPTION },
  twitter: { card: "summary_large_image", title: TITLE, description: DESCRIPTION },
};

const schema = {
  "@context": "https://schema.org",
  "@type": "TechArticle",
  headline: TITLE,
  description: DESCRIPTION,
  url: canonical(PATH),
  mainEntityOfPage: canonical(PATH),
  datePublished: "2026-12-26",
  dateModified: FIXES_CHECKED_ON,
  author: { "@type": "Person", name: AUTHOR.name, url: AUTHOR.url },
  publisher: { "@type": "Organization", "@id": ORG_ID, name: "Clipmer", url: canonical() },
};

const GUIDES = [
  { href: "/blog/clipboard-history-ubuntu", label: "Clipboard history on Ubuntu" },
  { href: "/blog/clipboard-history-fedora", label: "Clipboard history on Fedora" },
  { href: "/blog/clipboard-history-debian", label: "Clipboard history on Debian 13" },
  { href: "/blog/clipboard-history-linux-mint", label: "Clipboard history on Linux Mint" },
  { href: "/blog/clipboard-manager-auto-paste-wayland", label: "Your clipboard manager opens but won't paste" },
  { href: "/blog/clipboard-manager-freezes-large-copy", label: "Your clipboard freezes after a huge copy" },
  { href: "/wayland-clipboard-support", label: "Which Wayland desktops support clipboard managers" },
];

function formatChecked(iso: string) {
  return new Date(`${iso}T00:00:00Z`).toLocaleDateString("en-US", {
    year: "numeric",
    month: "long",
    day: "numeric",
    timeZone: "UTC",
  });
}

export default function CopyPasteFixerPage() {
  return (
    <div className="flex min-h-screen flex-col bg-background text-foreground">
      <script
        type="application/ld+json"
        dangerouslySetInnerHTML={{ __html: JSON.stringify(schema).replace(/</g, "\\u003c") }}
      />
      <SiteNav />

      <main className="mx-auto w-full max-w-3xl flex-1 px-4 py-14 sm:px-6 sm:py-20">
        <h1 className="text-balance text-3xl font-bold tracking-tight sm:text-4xl">
          Copy and paste not working on Linux? Find your fix
        </h1>
        <p className="mt-4 text-lg leading-relaxed text-muted-foreground">
          The fix depends on where it fails. In a terminal, use Ctrl+Shift+C and
          Ctrl+Shift+V. Anywhere else, pick what goes wrong and what you use, and you get the
          steps and the command.
        </p>
        <p className="mt-3 text-sm text-muted-foreground">
          Every fix links to its source and says what we checked ourselves. Last checked on{" "}
          <time dateTime={FIXES_CHECKED_ON}>{formatChecked(FIXES_CHECKED_ON)}</time>.
        </p>

        <div className="mt-8">
          <Fixer />
        </div>

        <section className="mt-16">
          <h2 id="not-covered" className="scroll-mt-20 text-2xl font-bold tracking-tight">
            What is not on this page
          </h2>
          <p className="mt-3 leading-relaxed text-muted-foreground">
            We found no source we trust for these, so we don&rsquo;t guess: GNOME&rsquo;s own
            remote desktop, RustDesk, Windows apps under Wine, apps that fail only as a Snap or
            Flatpak, and the COSMIC desktop. For those, ask in the bug tracker of the app or the
            desktop. Say if you use Wayland or X11, because that is the first thing they will
            ask.
          </p>
        </section>

        <section className="mt-16">
          <h2 id="more-guides" className="scroll-mt-20 text-2xl font-bold tracking-tight">
            More Linux clipboard guides
          </h2>
          <ul className="mt-4 space-y-2">
            {GUIDES.map((g) => (
              <li key={g.href}>
                <Link
                  href={g.href}
                  className="text-orange underline decoration-orange/40 underline-offset-[3px] hover:decoration-orange"
                >
                  {g.label}
                </Link>
              </li>
            ))}
          </ul>
        </section>
      </main>

      <Footer />
    </div>
  );
}
