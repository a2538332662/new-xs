<script setup lang="ts">
import { onLaunch, onShow, onHide } from '@dcloudio/uni-app';
import { initLocaleFromStorage, syncTabBarTexts } from '@/locale/appLocale';
import { getStoredBearerToken } from '@/utils/authToken';

function ensureLoginRedirect() {
  const token = getStoredBearerToken();
  if (token) return;

  const pages = getCurrentPages();
  const currentRoute = pages[pages.length - 1]?.route || '';
  const whiteList = new Set(['pages/login/index', 'pages/register/index']);
  if (whiteList.has(currentRoute)) return;

  uni.reLaunch({ url: '/pages/login/index' });
}

onLaunch(() => {
  initLocaleFromStorage();
  ensureLoginRedirect();
});
onShow(() => {
  syncTabBarTexts();
  ensureLoginRedirect();
});
onHide(() => {});
</script>

<style>
@import "./uni.css";
</style>

