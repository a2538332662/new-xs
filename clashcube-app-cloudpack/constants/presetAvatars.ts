/**
 * 内置像素头像资源：项目根目录 `static/avatars/`。
 * 提交给后端的 avatarUrl 使用 {@link presetAvatarPath}，客户端展示时可直接作 image src。
 */
export const PRESET_AVATAR_FILES = [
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
] as const;

export type PresetAvatarFile = (typeof PRESET_AVATAR_FILES)[number];

export function presetAvatarPath(file: string): string {
  return `/static/avatars/${file}`;
}
