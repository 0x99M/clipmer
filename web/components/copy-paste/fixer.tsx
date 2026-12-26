"use client";

import { useEffect, useMemo, useRef, useSyncExternalStore, type ReactNode } from "react";
import Link from "next/link";
import { ChevronDown } from "lucide-react";
import { CommandBlock } from "@/components/copy-button";
import {
  DESKTOPS,
  FIXES,
  OSES,
  SESSIONS,
  SYMPTOMS,
  commandsFor,
  fixesFor,
  fromHash,
  settle,
  toHash,
  type Answers,
  type Fix,
} from "@/lib/copy-paste-fixes";
import { cn } from "@/lib/utils";

/*
 * The chosen answers live in the URL hash, so a link carries them and the
 * browser never sends them to a server. A plain anchor (#virtualbox) is not a
 * set of answers and leaves the current ones alone.
 *
 * The server renders with no answers, which is every fix. That is what a
 * reader without JavaScript and a crawler get.
 */
let current = "";
const listeners = new Set<() => void>();

function readHash() {
  const hash = window.location.hash;
  if (hash === "" || hash.includes("=")) current = hash;
  return current;
}

function subscribe(onChange: () => void) {
  listeners.add(onChange);
  window.addEventListener("hashchange", onChange);
  return () => {
    listeners.delete(onChange);
    window.removeEventListener("hashchange", onChange);
  };
}

function writeAnswers(answers: Answers) {
  const hash = toHash(answers);
  const { pathname, search } = window.location;
  window.history.replaceState(null, "", `${pathname}${search}${hash ? `#${hash}` : ""}`);
  listeners.forEach((l) => l());
}

/** Turns `backticks` in the data into <code>. */
function Text({ children }: { children: string }) {
  const parts = children.split("`");
  return parts.map((part, i): ReactNode =>
    i % 2 ? (
      <code key={i} className="break-words font-mono text-[0.95em] text-foreground">
        {part}
      </code>
    ) : (
      part
    )
  );
}

function FixCard({ fix, answers, open }: { fix: Fix; answers: Answers; open: boolean }) {
  const commands = commandsFor(fix, answers);
  return (
    <article
      id={fix.id}
      aria-labelledby={`${fix.id}-title`}
      className="scroll-mt-20 rounded-xl border border-border bg-card/50 p-4 sm:p-5"
    >
      <h3 id={`${fix.id}-title`} className="text-lg font-semibold leading-snug text-foreground">
        {fix.title}
      </h3>
      <p className="mt-1 text-sm text-muted-foreground">For: {fix.appliesTo}</p>
      <p className="mt-3 leading-relaxed text-foreground/85">
        <Text>{fix.answer}</Text>
      </p>

      <details open={open} className="group mt-4">
        <summary className="flex cursor-pointer list-none items-center gap-1.5 rounded-md py-1 text-sm font-medium text-orange [&::-webkit-details-marker]:hidden">
          <ChevronDown
            className="size-4 shrink-0 transition-transform group-open:rotate-180"
            aria-hidden
          />
          Steps and source
          <span className="sr-only">: {fix.title}</span>
        </summary>

        <ol className="mt-3 list-decimal space-y-2 pl-5 text-[0.9375rem] leading-relaxed text-foreground/80 marker:text-muted-foreground">
          {fix.steps.map((step) => (
            <li key={step} className="pl-1">
              <Text>{step}</Text>
            </li>
          ))}
        </ol>

        {commands.length > 0 ? (
          <div className="mt-5 space-y-4">
            {commands.map((c) => (
              <CommandBlock key={`${c.label}${c.code}`} command={c.code} label={c.label} />
            ))}
          </div>
        ) : null}

        {fix.note ? (
          <p className="mt-4 text-sm leading-relaxed text-foreground/75">
            <Text>{fix.note}</Text>
          </p>
        ) : null}

        <div className="mt-5 space-y-2 border-t border-border/60 pt-4 text-sm leading-relaxed text-muted-foreground">
          <p>
            <span className="font-medium text-foreground">
              {fix.tested ? "What we checked:" : "Not tested by us."}
            </span>{" "}
            {fix.tested ?? "The main fix comes from the source below."}
          </p>
          <p>
            <span className="font-medium text-foreground">
              {fix.sources.length === 1 ? "Source: " : "Sources: "}
            </span>
            {fix.sources.map((s, i) => (
              <span key={s.href}>
                {i > 0 ? ", " : null}
                <a
                  href={s.href}
                  target="_blank"
                  rel="noopener noreferrer"
                  className="text-foreground/80 underline decoration-border underline-offset-4 transition-colors hover:decoration-orange"
                >
                  {s.label}
                </a>
              </span>
            ))}
          </p>
          {fix.more ? (
            <p>
              <span className="font-medium text-foreground">More: </span>
              <Link
                href={fix.more.href}
                className="text-orange underline decoration-orange/40 underline-offset-[3px] hover:decoration-orange"
              >
                {fix.more.label}
              </Link>
            </p>
          ) : null}
        </div>
      </details>
    </article>
  );
}

function Select<T extends string>({
  id,
  label,
  value,
  options,
  onChange,
  children,
}: {
  id: string;
  label: string;
  value: T | undefined;
  options: { value: T; label: string }[];
  onChange: (value: T | undefined) => void;
  children?: ReactNode;
}) {
  return (
    <div className="min-w-0">
      <label htmlFor={id} className="block text-sm font-medium text-foreground">
        {label}
      </label>
      <select
        id={id}
        value={value ?? ""}
        onChange={(e) => onChange((e.target.value || undefined) as T | undefined)}
        className="mt-2 w-full rounded-lg border border-border bg-background px-3 py-2.5 text-base text-foreground [color-scheme:dark] focus:border-orange focus:outline-none focus:ring-1 focus:ring-orange sm:text-sm"
      >
        <option value="">Not sure</option>
        {options.map((o) => (
          <option key={o.value} value={o.value}>
            {o.label}
          </option>
        ))}
      </select>
      {children}
    </div>
  );
}

export function Fixer() {
  const hash = useSyncExternalStore(subscribe, readHash, () => "");
  const answers = useMemo(() => fromHash(hash), [hash]);
  const { note } = settle(answers);
  const fixes = fixesFor(answers);
  const resultsRef = useRef<HTMLDivElement>(null);

  const set = (change: Partial<Answers>) => writeAnswers({ ...answers, ...change });

  // A link straight to one fix has to show its steps on arrival. Same approach
  // as the Wayland matrix: <details> keeps its own state, so open it directly.
  useEffect(() => {
    const id = decodeURIComponent(window.location.hash.slice(1));
    if (!FIXES.some((f) => f.id === id)) return;
    const card = document.getElementById(id);
    card?.querySelector("details")?.setAttribute("open", "");
    card?.scrollIntoView({ block: "start" });
  }, []);

  const answered = hash !== "" && Object.keys(answers).length > 0;
  const count = `${fixes.length} ${fixes.length === 1 ? "fix" : "fixes"}`;

  return (
    <div>
      <div className="rounded-xl border border-border bg-card/50 p-4 sm:p-6">
        <fieldset>
          <legend className="text-base font-semibold text-foreground">What goes wrong?</legend>
          <div className="mt-3 grid gap-2 sm:grid-cols-2">
            {SYMPTOMS.map((s) => (
              <label
                key={s.value}
                className={cn(
                  "flex cursor-pointer items-start gap-3 rounded-lg border px-3 py-2.5 text-sm leading-snug transition-colors focus-within:ring-2 focus-within:ring-orange",
                  answers.symptom === s.value
                    ? "border-orange/60 bg-orange/10 text-foreground"
                    : "border-border text-foreground/85 hover:bg-surface/50"
                )}
              >
                <input
                  type="radio"
                  name="symptom"
                  value={s.value}
                  checked={answers.symptom === s.value}
                  onChange={() => set({ symptom: s.value })}
                  className="mt-0.5 size-4 shrink-0 accent-orange outline-none [color-scheme:dark]"
                />
                {s.label}
              </label>
            ))}
          </div>
        </fieldset>

        <div className="mt-6 grid gap-5 sm:grid-cols-3">
          <Select
            id="fixer-os"
            label="Your Linux"
            value={answers.os}
            options={OSES}
            onChange={(os) => set({ os })}
          />
          <Select
            id="fixer-desktop"
            label="Your desktop"
            value={answers.desktop}
            options={DESKTOPS}
            onChange={(desktop) => set({ desktop })}
          />
          <Select
            id="fixer-session"
            label="Wayland or X11"
            value={answers.session}
            options={SESSIONS}
            onChange={(session) => set({ session })}
          />
        </div>

        <div className="mt-5 border-t border-border/60 pt-4">
          <p className="text-sm text-muted-foreground">
            Not sure? Run this in a terminal. It prints your desktop, then wayland or x11.
          </p>
          <CommandBlock
            className="mt-2"
            command="echo $XDG_CURRENT_DESKTOP $XDG_SESSION_TYPE"
          />
        </div>

        <noscript>
          <p className="mt-4 text-sm text-foreground">
            These choices need JavaScript. Every fix is in the list below without it.
          </p>
        </noscript>

        <div className="mt-5 flex flex-wrap items-center gap-3">
          <button
            type="button"
            onClick={() => {
              resultsRef.current?.scrollIntoView({ block: "start" });
              resultsRef.current?.focus({ preventScroll: true });
            }}
            className="rounded-lg border border-orange/50 bg-orange/10 px-4 py-2 text-sm font-medium text-foreground transition-colors hover:bg-orange/20"
          >
            Show {count}
          </button>
          {answered ? (
            <button
              type="button"
              onClick={() => writeAnswers({})}
              className="rounded-lg px-3 py-2 text-sm text-muted-foreground underline underline-offset-4 transition-colors hover:text-foreground"
            >
              Clear my answers
            </button>
          ) : null}
        </div>
        {answered ? (
          <p className="mt-3 text-sm text-muted-foreground">
            Your answers are in the page address, so you can share the link. They stay in your
            browser.
          </p>
        ) : null}
      </div>

      <div
        ref={resultsRef}
        tabIndex={-1}
        role="region"
        aria-label="Fixes"
        className="scroll-mt-20 pt-6 outline-none"
      >
        <p className="text-sm text-muted-foreground" aria-live="polite">
          {answered ? `${count} for your answers.` : `All ${count}. Pick an answer above to shorten the list.`}
          {note ? ` ${note}` : null}
        </p>

        {SYMPTOMS.map((s) => {
          const own = fixes.filter((f) => f.symptom === s.value);
          if (own.length === 0) return null;
          return (
            <section key={s.value} className="mt-10">
              <h2
                id={`${s.value}-heading`}
                className="scroll-mt-20 text-2xl font-bold tracking-tight"
              >
                {s.heading}
              </h2>
              <p className="mt-3 leading-relaxed text-muted-foreground">{s.intro}</p>
              <div className="mt-5 space-y-4">
                {own.map((f) => (
                  <FixCard key={f.id} fix={f} answers={answers} open={Boolean(answers.symptom)} />
                ))}
              </div>
            </section>
          );
        })}
      </div>
    </div>
  );
}
