// node --test tests/ — the fixer's data and filtering.
import { test } from "node:test";
import assert from "node:assert/strict";
import { existsSync } from "node:fs";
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
} from "../lib/copy-paste-fixes.ts";

const ids = (fixes: { id: string }[]) => fixes.map((f) => f.id);

test("every combination of answers gets at least one fix", () => {
  for (const s of SYMPTOMS)
    for (const os of [undefined, ...OSES.map((o) => o.value)])
      for (const desktop of [undefined, ...DESKTOPS.map((d) => d.value)])
        for (const session of [undefined, ...SESSIONS.map((x) => x.value)]) {
          const found = fixesFor({ symptom: s.value, os, desktop, session });
          assert.ok(found.length > 0, [s.value, os, desktop, session].join(" "));
        }
});

test("no answers shows every fix, which is what the server renders", () => {
  assert.equal(fixesFor({}).length, FIXES.length);
});

test("ids are unique and every fix has steps and an https source", () => {
  assert.equal(new Set(ids(FIXES)).size, FIXES.length);
  for (const f of FIXES) {
    assert.ok(f.steps.length > 0, f.id);
    assert.ok(f.sources.length > 0, f.id);
    for (const s of f.sources) assert.match(s.href, /^https:\/\//, f.id);
  }
});

test("a fix that lists commands never loses all of them to an answer it covers", () => {
  // Commands for one distro only, or one session only, may leave none.
  const mayBeEmpty = new Set(["app-closed-cinnamon"]);
  for (const f of FIXES) {
    if (!f.commands || mayBeEmpty.has(f.id)) continue;
    for (const desktop of f.for?.desktops ?? [undefined])
      for (const session of f.for?.sessions ?? SESSIONS.map((x) => x.value))
        assert.ok(commandsFor(f, { desktop, session }).length > 0, `${f.id} ${desktop} ${session}`);
  }
});

test("internal links exist and never point at a title-test page", () => {
  const held = ["best-clipboard-manager-wayland", "copyq-alternatives", "clipboard-managers-on-wayland"];
  for (const f of FIXES) {
    if (!f.more) continue;
    assert.ok(!held.some((h) => f.more!.href.endsWith(`/${h}`)), f.id);
    const file = f.more.href.startsWith("/blog/")
      ? `../content${f.more.href}.mdx`
      : `../app${f.more.href}/page.tsx`;
    assert.ok(existsSync(new URL(file, import.meta.url)), f.more.href);
  }
});

test("Clipmer is named in one fix only", () => {
  const named = FIXES.filter((f) =>
    JSON.stringify([f.title, f.answer, f.steps, f.note]).includes("Clipmer")
  );
  assert.deepEqual(ids(named), ["gnome-has-no-history"]);
});

test("the reader's text has no semicolons, dash pauses or unbalanced backticks", () => {
  for (const f of FIXES) {
    for (const t of [f.title, f.appliesTo, f.answer, f.note, f.tested, ...f.steps]) {
      if (!t) continue;
      assert.doesNotMatch(t, /;|—| – /, `${f.id}: ${t}`);
      assert.equal(t.split("`").length % 2, 1, `${f.id}: ${t}`);
    }
  }
});

test("install commands follow the distro", () => {
  const xclip = FIXES.find((f) => f.id === "xclip-on-wayland")!;
  const first = (os: "ubuntu-26-04" | "fedora" | "arch") => commandsFor(xclip, { os })[0].code;
  assert.equal(first("ubuntu-26-04"), "sudo apt install wl-clipboard");
  assert.equal(first("fedora"), "sudo dnf install wl-clipboard");
  assert.equal(first("arch"), "sudo pacman -S wl-clipboard");
});

test("Wayland-only desktops settle the session and say so", () => {
  assert.equal(settle({ desktop: "sway" }).answers.session, "wayland");
  assert.equal(settle({ desktop: "sway" }).note, undefined);
  assert.match(settle({ desktop: "sway", session: "x11" }).note ?? "", /^Sway only runs on Wayland/);
  assert.match(
    settle({ desktop: "gnome", os: "ubuntu-26-04", session: "x11" }).note ?? "",
    /^GNOME 50 and later/
  );
  assert.equal(settle({ desktop: "gnome", os: "ubuntu-24-04", session: "x11" }).answers.session, "x11");
});

test("middle click follows the GNOME version", () => {
  const at = (os: "ubuntu-26-04" | "ubuntu-24-04") =>
    ids(fixesFor({ symptom: "middle-click", desktop: "gnome", os }));
  assert.deepEqual(at("ubuntu-26-04"), ["middle-click-gnome-50", "middle-click-firefox"]);
  assert.deepEqual(at("ubuntu-24-04"), ["middle-click-gnome-49", "middle-click-firefox"]);
});

test("answers survive the URL hash, and junk is ignored", () => {
  const answers = { symptom: "app-closed", os: "arch", desktop: "sway", session: "wayland" } as const;
  assert.deepEqual(fromHash(`#${toHash(answers)}`), answers);
  assert.deepEqual(fromHash("#virtualbox"), {});
  assert.deepEqual(fromHash("#problem=<script>&desktop=kde"), { desktop: "kde" });
  assert.equal(toHash({}), "");
});
