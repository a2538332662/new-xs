/**
 * 从 Cursor assets 复制 6 张图到 static/tab/（请使用小尺寸 PNG，单张建议 < 30KB）。
 */
import fs from 'fs';
import path from 'path';
import { fileURLToPath } from 'url';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const root = path.resolve(__dirname, '..');
const destStatic = path.join(root, 'static', 'tab');

const defaultSource = path.join(
  process.env.HOME || '',
  '.cursor/projects/Users-alfredtianbang-Desktop-ClashCube/assets'
);
const sourceDir = process.env.ASSETS || defaultSource;

const map = [
  ['computer_1231846-7b1468d6-913f-4d15-b5a8-171295be44d9.png', 'home-off.png'],
  ['computer_1231744-d6725b46-bf5c-4aa8-b163-3b1f50ad2314.png', 'home-on.png'],
  ['ai-assistant_13298309-96bd3c5e-7d8a-4d97-9226-0d2597bd2f5e.png', 'ai-off.png'],
  ['ai-assistant_13298257-7da37308-2166-4faf-a575-6444e157c4c3.png', 'ai-on.png'],
  ['setting_1186306-054c69d8-a141-4fb2-b516-8930243f5760.png', 'settings-off.png'],
  ['setting_1186255-19aca8fe-f90a-4908-9f00-fff4d93aa761.png', 'settings-on.png'],
];

fs.mkdirSync(destStatic, { recursive: true });

let ok = true;
for (const [from, to] of map) {
  const src = path.join(sourceDir, from);
  const out = path.join(destStatic, to);
  if (!fs.existsSync(src)) {
    console.error('Missing:', src);
    ok = false;
    continue;
  }
  fs.copyFileSync(src, out);
  const kb = (fs.statSync(out).size / 1024).toFixed(1);
  console.log('OK', to, `${kb}KB`);
  if (fs.statSync(out).size > 80 * 1024) {
    console.warn('  警告: 文件较大，底栏用图建议压缩到 30KB 以下。');
  }
}

if (!ok) {
  console.error('Set ASSETS to the folder containing the six PNGs.');
  process.exit(1);
}
