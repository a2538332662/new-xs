import { ref } from 'vue';
import { messages, type LocaleCode } from './messages';

/** 与语言页 `language/index.vue` 历史 key 一致 */
export const LOCALE_STORAGE_KEY = 'clawos_lang_v1';

export const locale = ref<LocaleCode>('zh');

function pick(lang: LocaleCode, key: string): string | undefined {
  return messages[lang][key];
}

/** 读取当前语言的文案；英文缺 key 时回退中文 */
export function t(key: string, params?: Record<string, string | number>): string {
  void locale.value;
  let s = pick(locale.value, key);
  if (s == null && locale.value !== 'zh') s = pick('zh', key);
  if (s == null) s = key;
  if (params) {
    for (const [k, val] of Object.entries(params)) {
      s = s.replace(new RegExp(`\\{${k}\\}`, 'g'), String(val));
    }
  }
  return s;
}

export function initLocaleFromStorage(): void {
  try {
    const v = uni.getStorageSync(LOCALE_STORAGE_KEY);
    if (v === 'en' || v === 'zh') locale.value = v;
  } catch {
    /* ignore */
  }
  syncTabBarTexts();
}

export function setAppLocale(v: LocaleCode): void {
  locale.value = v;
  try {
    uni.setStorageSync(LOCALE_STORAGE_KEY, v);
  } catch {
    /* ignore */
  }
  syncTabBarTexts();
}

/** 在 Tab 页调用可刷新底部文案；非 Tab 页会静默失败 */
export function syncTabBarTexts(): void {
  try {
    uni.setTabBarItem({ index: 0, text: t('tab.device') });
    uni.setTabBarItem({ index: 1, text: t('tab.ai') });
    uni.setTabBarItem({ index: 2, text: t('tab.settings') });
  } catch {
    /* custom tab bar / not tab context */
  }
}
