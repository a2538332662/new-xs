import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const root = path.resolve(__dirname, '..');
const src = path.join(root, 'static');
const dest = path.join(root, 'dist', 'build', 'h5', 'static');
const h5Root = path.join(root, 'dist', 'build', 'h5');

if (!fs.existsSync(h5Root)) {
  console.error('[copy-h5-static] dist/build/h5 not found; run `uni build -p h5` first');
  process.exit(1);
}
if (!fs.existsSync(src)) {
  console.warn('[copy-h5-static] static/ missing, skip');
  process.exit(0);
}

fs.mkdirSync(path.dirname(dest), { recursive: true });
fs.cpSync(src, dest, { recursive: true, force: true });
console.log('[copy-h5-static] static/ -> dist/build/h5/static/');
