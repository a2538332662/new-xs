/**
 * 保证 static/tab/ 下有 6 个 PNG（缺失或过小时写入占位图）。
 * 底栏图标请用「小图」（建议 ≤128px、单文件 < 30KB），勿把整页截图当 tab 图。
 */
import fs from 'fs';
import path from 'path';
import { fileURLToPath } from 'url';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const root = path.resolve(__dirname, '..');
const staticDir = path.join(root, 'static', 'tab');

const names = ['home-on', 'home-off', 'ai-on', 'ai-off', 'settings-on', 'settings-off'];
const tinyPng = Buffer.from(
  'iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mP8z8BQDwAEhQGAhKmMIQAAAABJRU5ErkJggg==',
  'base64'
);

const MIN_REAL = 400;

fs.mkdirSync(staticDir, { recursive: true });

let placeholder = false;
for (const n of names) {
  const sp = path.join(staticDir, `${n}.png`);
  if (!fs.existsSync(sp) || fs.statSync(sp).size < MIN_REAL) {
    fs.writeFileSync(sp, tinyPng);
    placeholder = true;
  }
}

if (placeholder) {
  console.warn('[tab-icons] static/tab 使用占位图。请 npm run tab-icons 导入真实小图标。');
}
