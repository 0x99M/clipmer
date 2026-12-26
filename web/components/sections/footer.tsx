import Link from "next/link";
import { VERSION } from "@/lib/release";
import { Bug } from "lucide-react";
import { GitHubIcon } from "@/components/icons";

/** Our other products. Clipmer leaves itself out; every link opens a new tab. */
const MORE_FROM = [
  { name: "Shadowkit", href: "https://shadowkit.app", line: "habits, money and notes on Android" },
  { name: "Dotpane", href: "https://dotpane.com", line: "dashboards from small panes" },
  { name: "ShadowWidget", href: "https://shadowwidget.com", line: "your own Android widgets" },
  { name: "0x99M", href: "https://www.0x99m.com/portfolio", line: "all apps, built solo" },
] as const;

export function Footer() {
  return (
    <footer className="border-t border-border py-8">
      <div className="mx-auto max-w-5xl px-6">
        <div className="flex flex-col items-center gap-6">
          <div className="flex flex-wrap items-center justify-center gap-6">
            <div className="flex items-center gap-2">
              <span className="font-semibold">Clipmer</span>
              <span className="text-sm text-muted-foreground">v{VERSION}</span>
            </div>
            <a
              href="https://github.com/0x99M/clipmer"
              target="_blank"
              rel="noopener noreferrer"
              className="flex items-center gap-1.5 text-sm text-muted-foreground transition-colors hover:text-foreground"
            >
              <GitHubIcon className="size-4" />
              GitHub
            </a>
            <a
              href="https://github.com/0x99M/clipmer/issues"
              target="_blank"
              rel="noopener noreferrer"
              className="flex items-center gap-1.5 text-sm text-muted-foreground transition-colors hover:text-foreground"
            >
              <Bug className="size-4" />
              Report a Bug
            </a>
          </div>
          <div className="flex flex-wrap items-center justify-center gap-4 text-xs text-muted-foreground">
            <Link href="/blog" className="hover:text-foreground transition-colors">Blog</Link>
            <Link href="/changelog" className="hover:text-foreground transition-colors">Changelog</Link>
            <Link href="/wayland-clipboard-support" className="hover:text-foreground transition-colors">Wayland Support</Link>
            <Link href="/copy-paste-not-working-linux" className="hover:text-foreground transition-colors">Copy and Paste Fixes</Link>
            <Link href="/pro" className="hover:text-foreground transition-colors">Pro</Link>
            <Link href="/privacy" className="hover:text-foreground transition-colors">Privacy</Link>
            <Link href="/terms" className="hover:text-foreground transition-colors">Terms</Link>
            <Link href="/refund" className="hover:text-foreground transition-colors">Refunds</Link>
            <Link href="/contact" className="hover:text-foreground transition-colors">Contact</Link>
            <span>&copy; 0x99M</span>
          </div>
          <nav aria-label="More from 0x99M" className="text-center text-xs text-muted-foreground">
            <p aria-hidden="true" className="mb-2 font-semibold text-foreground">
              More from 0x99M
            </p>
            <ul className="flex flex-col items-center gap-1.5 sm:flex-row sm:flex-wrap sm:justify-center sm:gap-x-6">
              {MORE_FROM.map((item) => (
                <li key={item.href}>
                  <a
                    href={item.href}
                    target="_blank"
                    rel="noopener"
                    className="underline underline-offset-2 hover:text-foreground transition-colors"
                  >
                    {item.name}
                    <span className="sr-only"> (opens in a new tab)</span>
                  </a>
                  : {item.line}
                </li>
              ))}
            </ul>
          </nav>
        </div>
      </div>
    </footer>
  );
}
