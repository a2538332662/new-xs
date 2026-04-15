import fs from 'node:fs';
import path from 'node:path';
import zlib from 'node:zlib';
import { fileURLToPath } from 'node:url';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const root = path.resolve(__dirname, '..');
const PRESET_AVATAR_FILES = [
  'pixelArt-1775359120521.png',
  'pixelArt-1775359131251.png',
  'pixelArt-1775359134545.png',
  'pixelArt-1775359136946.png',
  'pixelArt-1775359140842.png',
  'pixelArt-1775359143855.png',
  'pixelArt-1775359146601.png',
  'pixelArt-1775359149813.png',
  'pixelArt-1775359153179.png',
  'pixelArt-1775359156142.png',
  'pixelArt-1775359158239.png',
  'pixelArt-1775359160509.png',
  'pixelArt-1775359163926.png',
  'pixelArt-1775359166278.png',
  'pixelArt-1775359168539.png',
  'pixelArt-1775359171252.png',
];

function crc32(buf) {
  let c = 0xffffffff;
  for (let i = 0; i < buf.length; i++) {
    c ^= buf[i];
    for (let k = 0; k < 8; k++) c = (c >>> 1) ^ (0xedb88320 & -(c & 1));
  }
  return (c ^ 0xffffffff) >>> 0;
}

function chunk(type, data) {
  const t = Buffer.from(type, 'ascii');
  const len = Buffer.alloc(4);
  len.writeUInt32BE(data.length, 0);
  const crcIn = Buffer.concat([t, data]);
  const crc = Buffer.alloc(4);
  crc.writeUInt32BE(crc32(crcIn), 0);
  return Buffer.concat([len, t, data, crc]);
}

function solidPng(width, height, r, g, b, a = 255) {
  const signature = Buffer.from([137, 80, 78, 71, 13, 10, 26, 10]);
  const ihdr = Buffer.alloc(13);
  ihdr.writeUInt32BE(width, 0);
  ihdr.writeUInt32BE(height, 4);
  ihdr[8] = 8;
  ihdr[9] = 6;
  ihdr[10] = 0;
  ihdr[11] = 0;
  ihdr[12] = 0;
  const row = Buffer.alloc(1 + width * 4);
  row[0] = 0;
  for (let x = 0; x < width; x++) {
    const p = 1 + x * 4;
    row[p] = r;
    row[p + 1] = g;
    row[p + 2] = b;
    row[p + 3] = a;
  }
  const raw = Buffer.alloc(row.length * height);
  for (let y = 0; y < height; y++) row.copy(raw, y * row.length);
  const idat = zlib.deflateSync(raw, { level: 9 });
  return Buffer.concat([signature, chunk('IHDR', ihdr), chunk('IDAT', idat), chunk('IEND', Buffer.alloc(0))]);
}

function writeIfMissing(file, pngBuffer) {
  if (fs.existsSync(file) && fs.statSync(file).size > 400) return;
  fs.mkdirSync(path.dirname(file), { recursive: true });
  fs.writeFileSync(file, pngBuffer);
}

const tabDir = path.join(root, 'static', 'tab');
writeIfMissing(path.join(tabDir, 'home-on.png'), solidPng(64, 64, 0, 86, 210));
writeIfMissing(path.join(tabDir, 'home-off.png'), solidPng(64, 64, 142, 158, 173));
writeIfMissing(path.join(tabDir, 'ai-on.png'), solidPng(64, 64, 0, 86, 210));
writeIfMissing(path.join(tabDir, 'ai-off.png'), solidPng(64, 64, 142, 158, 173));
writeIfMissing(path.join(tabDir, 'settings-on.png'), solidPng(64, 64, 0, 86, 210));
writeIfMissing(path.join(tabDir, 'settings-off.png'), solidPng(64, 64, 142, 158, 173));

writeIfMissing(path.join(root, 'static', 'clashcraw-ai-avatar.png'), solidPng(256, 256, 0, 86, 210));

for (const f of PRESET_AVATAR_FILES) {
  writeIfMissing(path.join(root, 'static', 'avatars', f), solidPng(256, 256, 37, 99, 235));
}

console.log('[ensure-static-assets] static icons and avatars ready');
