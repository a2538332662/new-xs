import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const root = path.resolve(__dirname, '..');
const src = path.join(root, 'static');
const mpRoot = path.join(root, 'dist', 'build', 'mp-weixin');
const dest = path.join(mpRoot, 'static');

if (!fs.existsSync(mpRoot)) {
  console.error('[copy-mp-weixin-static] dist/build/mp-weixin not found; run `uni build -p mp-weixin` first');
  process.exit(1);
}
if (!fs.existsSync(src)) {
  console.warn('[copy-mp-weixin-static] static/ missing, skip');
  process.exit(0);
}

fs.mkdirSync(path.dirname(dest), { recursive: true });
fs.cpSync(src, dest, { recursive: true, force: true });
console.log('[copy-mp-weixin-static] static/ -> dist/build/mp-weixin/static/');
