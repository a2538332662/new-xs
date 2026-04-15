/**
 * HBuilderX「发行 / 云打包」从项目根目录读取 manifest.json、pages.json、androidPrivacy.json；
 * 本工程规范写在 src/ 下，此处镜像到根目录。
 */
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const root = path.resolve(__dirname, '..');

const pairs = [
  ['src/manifest.json', 'manifest.json'],
  ['src/pages.json', 'pages.json'],
  ['src/androidPrivacy.json', 'androidPrivacy.json'],
];

for (const [relSrc, relDest] of pairs) {
  const from = path.join(root, relSrc);
  const to = path.join(root, relDest);
  if (!fs.existsSync(from)) {
    console.warn(`[sync-hbuilder-root] skip: missing ${relSrc}`);
    continue;
  }
  fs.copyFileSync(from, to);
}

console.log('[sync-hbuilder-root] manifest.json + pages.json + androidPrivacy.json → project root (HBuilderX)');
