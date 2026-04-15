import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const root = path.resolve(__dirname, '..');
const h5Root = path.join(root, 'dist', 'build', 'h5');
const tabDir = path.join(h5Root, 'static', 'tab');
const requiredTab = [
  'home-off.png',
  'home-on.png',
  'ai-off.png',
  'ai-on.png',
  'settings-off.png',
  'settings-on.png',
];

if (!fs.existsSync(h5Root)) {
  console.error('[check-h5-deploy] 缺少 dist/build/h5，请先执行: npm run build:h5');
  process.exit(1);
}
if (!fs.existsSync(tabDir)) {
  console.error(
    '[check-h5-deploy] 缺少 dist/build/h5/static/tab（build:h5 末尾应运行 copy-h5-static）。\n' +
      '  请先: npm run build:h5\n' +
      '  若仍没有，检查项目根目录是否存在 static/tab/'
  );
  process.exit(1);
}

const missing = requiredTab.filter((f) => !fs.existsSync(path.join(tabDir, f)));
if (missing.length) {
  console.error('[check-h5-deploy] static/tab 内缺少文件:', missing.join(', '));
  process.exit(1);
}

console.log('[check-h5-deploy] OK：dist/build/h5 含 static/tab，可以 rsync 到服务器。');
