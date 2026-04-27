import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const root = path.resolve(__dirname, '..');
const src = path.join(root, 'static');
const mpRoot = path.join(root, 'dist', 'dev', 'mp-weixin');
const dest = path.join(mpRoot, 'static');

let lastCopiedAt = 0;

function copyStatic(reason) {
  if (!fs.existsSync(src)) return;
  if (!fs.existsSync(mpRoot)) return;

  const now = Date.now();
  if (now - lastCopiedAt < 800) return;

  fs.mkdirSync(mpRoot, { recursive: true });
  fs.cpSync(src, dest, { recursive: true, force: true });
  lastCopiedAt = now;
  console.log(`[watch-mp-weixin-dev-static] synced static/ -> dist/dev/mp-weixin/static/ (${reason})`);
}

copyStatic('startup');

const interval = setInterval(() => {
  copyStatic('poll');
}, 1200);

interval.unref();

if (fs.existsSync(src)) {
  fs.watch(src, { recursive: true }, () => {
    copyStatic('src-watch');
  });
}

fs.watch(root, { recursive: false }, (_eventType, filename) => {
  if (filename === 'dist') {
    copyStatic('dist-watch');
  }
});

