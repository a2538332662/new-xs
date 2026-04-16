<script setup lang="ts">
import { onLaunch, onShow, onHide } from '@dcloudio/uni-app';
import { initLocaleFromStorage, syncTabBarTexts } from '@/locale/appLocale';

onLaunch(() => {
  initLocaleFromStorage();
});
onShow(() => {
  syncTabBarTexts();
});
onHide(() => {});
</script>

<style>
@import "./uni.css";
</style>

