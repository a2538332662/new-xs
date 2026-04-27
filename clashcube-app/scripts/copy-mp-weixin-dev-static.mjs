import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const root = path.resolve(__dirname, '..');
const src = path.join(root, 'static');
const mpRoot = path.join(root, 'dist', 'dev', 'mp-weixin');
const dest = path.join(mpRoot, 'static');

if (!fs.existsSync(src)) {
  console.warn('[copy-mp-weixin-dev-static] static/ missing, skip');
  process.exit(0);
}

fs.mkdirSync(mpRoot, { recursive: true });
fs.cpSync(src, dest, { recursive: true, force: true });
console.log('[copy-mp-weixin-dev-static] static/ -> dist/dev/mp-weixin/static/');
