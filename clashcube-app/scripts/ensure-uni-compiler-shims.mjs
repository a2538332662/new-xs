import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const root = path.resolve(__dirname, '..');

const targets = [
  '@dcloudio/uni-mp-weixin',
  '@dcloudio/uni-h5',
  '@dcloudio/uni-app',
];

for (const pkg of targets) {
  const pkgRoot = path.join(root, 'node_modules', ...pkg.split('/'));
  const distCompiler = path.join(pkgRoot, 'dist', 'uni.compiler.js');
  const libDir = path.join(pkgRoot, 'lib');
  const libCompiler = path.join(libDir, 'uni.compiler.js');

  if (!fs.existsSync(distCompiler)) {
    console.warn(`[ensure-uni-compiler-shims] skip ${pkg}: missing dist/uni.compiler.js`);
    continue;
  }

  fs.mkdirSync(libDir, { recursive: true });
  if (!fs.existsSync(libCompiler)) {
    fs.writeFileSync(
      libCompiler,
      "'use strict';\nmodule.exports = require('../dist/uni.compiler.js');\n",
      'utf8'
    );
    console.log(`[ensure-uni-compiler-shims] created ${pkg}/lib/uni.compiler.js`);
  }
}
