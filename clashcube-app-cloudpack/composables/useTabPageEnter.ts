import { nextTick, ref } from 'vue';
import { onShow } from '@dcloudio/uni-app';

/**
 * Tab 页每次 onShow 触发一次进入动效（对齐 React motion 的轻量版）。
 * 将返回的 class 绑在非 position:fixed 的容器上，避免破坏子级 fixed 布局。
 */
export function useTabPageEnter() {
  const enterClass = ref('');
  let timer: ReturnType<typeof setTimeout> | undefined;

  onShow(() => {
    if (timer) clearTimeout(timer);
    enterClass.value = '';
    nextTick(() => {
      enterClass.value = 'cc_tab_enter';
      timer = setTimeout(() => {
        enterClass.value = '';
      }, 480);
    });
  });

  return enterClass;
}
