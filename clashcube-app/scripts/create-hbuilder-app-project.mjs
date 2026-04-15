import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const root = path.resolve(__dirname, '..');
const outDir = path.resolve(root, '..', 'clashcube-app-cloudpack');

const copyItems = [
  'src/App.vue',
  'src/main.ts',
  'src/pages.json',
  'src/manifest.json',
  'src/androidPrivacy.json',
  'src/uni.css',
  'src/pages',
  'src/components',
  'src/composables',
  'src/config',
  'src/constants',
  'src/custom-tab-bar',
  'src/api',
  'src/utils',
  'src/generated',
  'src/types.ts',
  'static',
];

function ensureDir(dir) {
  fs.mkdirSync(dir, { recursive: true });
}

function copyRecursive(from, to) {
  const stat = fs.statSync(from);
  if (stat.isDirectory()) {
    ensureDir(to);
    for (const name of fs.readdirSync(from)) {
      copyRecursive(path.join(from, name), path.join(to, name));
    }
    return;
  }
  ensureDir(path.dirname(to));
  fs.copyFileSync(from, to);
}

if (fs.existsSync(outDir)) {
  fs.rmSync(outDir, { recursive: true, force: true });
}
ensureDir(outDir);

for (const rel of copyItems) {
  const from = path.join(root, rel);
  if (!fs.existsSync(from)) {
    console.warn(`[create-hbuilder-app-project] skip missing: ${rel}`);
    continue;
  }
  const to = path.join(outDir, rel.replace(/^src\//, ''));
  copyRecursive(from, to);
}

const readme = [
  '# HBuilderX Cloud Packaging Project',
  '',
  'This folder is generated from clashcube-app source for HBuilderX cloud packaging.',
  '',
  '## Usage',
  '1. Open HBuilderX.',
  `2. Import folder: ${outDir}`,
  '3. Choose: Publish -> Native App Cloud Packaging -> Android(APK).',
  '',
  '## Notes',
  '- This project is packaging-only and decoupled from Vite CLI node_modules.',
  '- If source changes, run `npm run prepare:hbuilder-app` again to regenerate.',
  '',
].join('\n');

fs.writeFileSync(path.join(outDir, 'README.md'), readme, 'utf8');

console.log(`[create-hbuilder-app-project] generated: ${outDir}`);
