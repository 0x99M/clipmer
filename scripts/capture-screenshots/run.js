#!/usr/bin/env node
// Launcher for the screenshot harness (main.js in this folder).
//
//   node scripts/capture-screenshots/run.js [out-dir]
//
// Owns the temporary demo profile so it can delete it after Electron has fully
// exited: Chromium keeps writing its cache into userData during shutdown, after
// any hook main.js could clean up from.

const { spawnSync } = require('child_process');
const fs = require('fs');
const os = require('os');
const path = require('path');

const REPO = path.resolve(__dirname, '..', '..');
// Under node, the electron package exports the path to its binary.
const electron = require(path.join(REPO, 'linux', 'node_modules', 'electron'));

const demoDir = fs.mkdtempSync(path.join(os.tmpdir(), 'clipmer-demo-'));
let status = 1;
try {
  const result = spawnSync(
    electron,
    // --no-sandbox for the same reason `npm start` passes it: the chrome-sandbox
    // helper in node_modules is not setuid root. Only local files are loaded.
    [__dirname, '--no-sandbox', ...process.argv.slice(2)],
    { stdio: 'inherit', env: { ...process.env, CLIPMER_DEMO_DIR: demoDir } }
  );
  status = result.status ?? 1;
} finally {
  fs.rmSync(demoDir, { recursive: true, force: true });
}
process.exit(status);
