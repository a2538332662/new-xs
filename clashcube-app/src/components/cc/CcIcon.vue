<template>
  <view class="cc_icon" :style="wrapStyle">
    <!-- #ifdef APP-PLUS || MP-WEIXIN -->
    <text class="cc_icon_fallback" :style="fallbackStyle">{{ fallbackGlyph }}</text>
    <!-- #endif -->
    <!-- #ifndef APP-PLUS -->
    <!-- #ifndef MP-WEIXIN -->
    <svg
      xmlns="http://www.w3.org/2000/svg"
      :width="size"
      :height="size"
      viewBox="0 0 24 24"
      fill="none"
      stroke="currentColor"
      stroke-width="2"
      stroke-linecap="round"
      stroke-linejoin="round"
      :style="svgInlineStyle"
    >
      <!-- layout-grid -->
      <g v-if="name === 'layout-grid'">
        <g v-if="filled">
          <rect width="7" height="7" x="3" y="3" rx="1" fill="currentColor" stroke="none" />
          <rect width="7" height="7" x="14" y="3" rx="1" fill="currentColor" stroke="none" />
          <rect width="7" height="7" x="14" y="14" rx="1" fill="currentColor" stroke="none" />
          <rect width="7" height="7" x="3" y="14" rx="1" fill="currentColor" stroke="none" />
        </g>
        <g v-else>
          <rect width="7" height="7" x="3" y="3" rx="1" />
          <rect width="7" height="7" x="14" y="3" rx="1" />
          <rect width="7" height="7" x="14" y="14" rx="1" />
          <rect width="7" height="7" x="3" y="14" rx="1" />
        </g>
      </g>
      <!-- bot -->
      <g v-else-if="name === 'bot'">
        <path d="M12 8V4H8" stroke="currentColor" fill="none" />
        <rect
          width="16"
          height="12"
          x="4"
          y="8"
          rx="2"
          :fill="filled ? 'currentColor' : 'none'"
          :stroke="filled ? 'none' : 'currentColor'"
        />
        <path d="M2 14h2" :stroke="filled ? '#fff' : 'currentColor'" />
        <path d="M20 14h2" :stroke="filled ? '#fff' : 'currentColor'" />
        <path d="M15 13v2" :stroke="filled ? '#fff' : 'currentColor'" />
        <path d="M9 13v2" :stroke="filled ? '#fff' : 'currentColor'" />
      </g>
      <!-- settings -->
      <g v-else-if="name === 'settings'">
        <path
          d="M12.22 2h-.44a2 2 0 0 0-2 2v.18a2 2 0 0 1-1 1.73l-.43.25a2 2 0 0 1-2 0l-.15-.08a2 2 0 0 0-2.73.73l-.22.38a2 2 0 0 0 .73 2.73l.15.1a2 2 0 0 1 1 1.72v.51a2 2 0 0 1-1 1.74l-.15.09a2 2 0 0 0-.73 2.73l.22.38a2 2 0 0 0 2.73.73l.15-.08a2 2 0 0 1 2 0l.43.25a2 2 0 0 1 1 1.73V20a2 2 0 0 0 2 2h.44a2 2 0 0 0 2-2v-.18a2 2 0 0 1 1-1.73l.43-.25a2 2 0 0 1 2 0l.15.08a2 2 0 0 0 2.73-.73l.22-.39a2 2 0 0 0-.73-2.73l-.15-.09a2 2 0 0 1-1-1.74v-.5a2 2 0 0 1 1-1.74l.15-.09a2 2 0 0 0 .73-2.73l-.22-.38a2 2 0 0 0-2.73-.73l-.15.08a2 2 0 0 1-2 0l-.43-.25a2 2 0 0 1-1-1.73V4a2 2 0 0 0-2-2z"
          :fill="filled ? 'currentColor' : 'none'"
          :stroke="filled ? 'none' : 'currentColor'"
        />
        <circle
          cx="12"
          cy="12"
          r="3"
          :fill="filled ? 'var(--surface, #fff)' : 'none'"
          :stroke="filled ? 'none' : 'currentColor'"
        />
      </g>
      <!-- terminal -->
      <g v-else-if="name === 'terminal'">
        <path d="m4 17 6-6-6-6" />
        <path d="M12 19h8" />
        <rect width="20" height="14" x="2" y="3" rx="2" />
      </g>
      <!-- battery -->
      <g v-else-if="name === 'battery'">
        <path d="M22 14h-2v-4h2z" />
        <path d="M6.53 20H4a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2h12a2 2 0 0 1 2 2v12a2 2 0 0 1-.91 1.68" />
      </g>
      <!-- thermometer -->
      <g v-else-if="name === 'thermometer'">
        <path d="M14 4v10.54a4 4 0 1 1-4 0V4a2 2 0 0 1 4 0Z" />
      </g>
      <!-- rotate-ccw -->
      <g v-else-if="name === 'rotate-ccw'">
        <path d="M3 12a9 9 0 1 0 9-9 9.75 9.75 0 0 0-6.74 2.74L3 8" />
        <path d="M3 3v5h5" />
      </g>
      <!-- plus -->
      <g v-else-if="name === 'plus'">
        <path d="M5 12h14" />
        <path d="M12 5v14" />
      </g>
      <!-- router -->
      <g v-else-if="name === 'router'">
        <rect width="20" height="8" x="2" y="14" rx="2" />
        <path d="M6.01 18H6" />
        <path d="M10.01 18H10" />
        <path d="M15 10v4" />
        <path d="M17.13 7.87l2.83 2.83" />
        <path d="M18.29 4.7 21 7.4" />
        <path d="M2 22h20" />
        <path d="M8 14v-4a4 4 0 0 1 4-4v0a4 4 0 0 1 4 4v4" />
      </g>
      <!-- arrow-left -->
      <g v-else-if="name === 'arrow-left'">
        <path d="m12 19-7-7 7-7" />
        <path d="M19 12H5" />
      </g>
      <!-- user -->
      <g v-else-if="name === 'user'">
        <path d="M19 21v-2a4 4 0 0 0-4-4H9a4 4 0 0 0-4 4v2" />
        <circle cx="12" cy="7" r="4" />
      </g>
      <!-- refresh-cw -->
      <g v-else-if="name === 'refresh-cw'">
        <path d="M3 12a9 9 0 0 1 9-9 9.75 9.75 0 0 1 6.74 2.74L21 8" />
        <path d="M21 3v5h-5" />
        <path d="M21 12a9 9 0 0 1-9 9 9.75 9.75 0 0 1-6.74-2.74L3 16" />
        <path d="M8 16H3v5" />
      </g>
      <!-- globe -->
      <g v-else-if="name === 'globe'">
        <circle cx="12" cy="12" r="10" />
        <path d="M12 2a14.5 14.5 0 0 0 0 20 14.5 14.5 0 0 0 0-20" />
        <path d="M2 12h20" />
      </g>
      <!-- shield -->
      <g v-else-if="name === 'shield'">
        <path d="M20 13c0 5-3.5 7.5-7.66 8.95a1 1 0 0 1-.67-.01C7.5 20.5 4 18 4 13V6a1 1 0 0 1 1-1c2 0 4.5-1.2 6.24-2.72a1.17 1.17 0 0 1 1.52 0C14.51 3.81 17 5 19 5a1 1 0 0 1 1 1z" />
      </g>
      <!-- info -->
      <g v-else-if="name === 'info'">
        <circle cx="12" cy="12" r="10" />
        <path d="M12 16v-4" />
        <path d="M12 8h.01" />
      </g>
      <!-- log-out -->
      <g v-else-if="name === 'log-out'">
        <path d="M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4" />
        <polyline points="16 17 21 12 16 7" />
        <line x1="21" x2="9" y1="12" y2="12" />
      </g>
      <!-- chevron-right -->
      <g v-else-if="name === 'chevron-right'">
        <path d="m9 18 6-6-6-6" />
      </g>
      <!-- credit-card -->
      <g v-else-if="name === 'credit-card'">
        <rect width="20" height="14" x="2" y="5" rx="2" />
        <line x1="2" x2="22" y1="10" y2="10" />
      </g>
      <!-- send -->
      <g v-else-if="name === 'send'">
        <path d="m22 2-7 20-4-9-9-4Z" />
        <path d="M22 2 11 13" />
      </g>
      <!-- sparkles -->
      <g v-else-if="name === 'sparkles'">
        <path d="m12 3-1.9 5.8a2 2 0 0 1-1.3 1.3L3 12l5.8 1.9a2 2 0 0 1 1.3 1.3L12 21l1.9-5.8a2 2 0 0 1 1.3-1.3L21 12l-5.8-1.9a2 2 0 0 1-1.3-1.3L12 3Z" />
        <path d="M5 3v4" />
        <path d="M19 17v4" />
        <path d="M3 5h4" />
        <path d="M17 19h4" />
      </g>
      <!-- more-horizontal -->
      <g v-else-if="name === 'more-horizontal'">
        <circle cx="12" cy="12" r="1" />
        <circle cx="19" cy="12" r="1" />
        <circle cx="5" cy="12" r="1" />
      </g>
      <!-- square (stop) -->
      <g v-else-if="name === 'square'">
        <rect
          width="14"
          height="14"
          x="5"
          y="5"
          rx="1"
          :fill="filled ? 'currentColor' : 'none'"
          :stroke="filled ? 'none' : 'currentColor'"
        />
      </g>
      <!-- brain -->
      <g v-else-if="name === 'brain'">
        <path d="M12 18V5" />
        <path d="M15 13a4.17 4.17 0 0 1-3-4 4.17 4.17 0 0 1-3 4" />
        <path d="M6.87 7.54c-.45.94-.77 1.98-.9 3.06A6.9 6.9 0 0 1 5 15c0 2.41 1.61 4.43 3.82 5.08" />
        <path d="M17.13 7.54c.45.94.77 1.98.9 3.06A6.9 6.9 0 0 0 19 15c0 2.41-1.61 4.43-3.82 5.08" />
      </g>
    </svg>
    <!-- #endif -->
    <!-- #endif -->
  </view>
</template>

<script setup lang="ts">
import { computed } from 'vue';

const props = withDefaults(
  defineProps<{
    name: string;
    size?: number;
    color?: string;
    /** Tab 选中态：实心网格 / 实心机器人 */
    filled?: boolean;
  }>(),
  { size: 20, color: '', filled: false }
);

const wrapStyle = computed(() => {
  const s: Record<string, string> = {
    width: `${props.size}px`,
    height: `${props.size}px`,
  };
  if (props.color) s.color = props.color;
  return s;
});

const svgInlineStyle = computed(() => {
  const c = props.color?.trim();
  return {
    color: c || 'currentColor',
    display: 'block',
    overflow: 'visible',
  } as Record<string, string>;
});

const glyphMap: Record<string, string> = {
  'layout-grid': '▦',
  bot: '🤖',
  settings: '⚙',
  terminal: '⌨',
  battery: '▣',
  thermometer: '🌡',
  'rotate-ccw': '↺',
  plus: '+',
  router: '📶',
  'arrow-left': '←',
  user: '👤',
  'refresh-cw': '↻',
  globe: '🌐',
  shield: '🛡',
  info: 'i',
  'log-out': '↩',
  'chevron-right': '›',
  'credit-card': '💳',
  send: '↑',
  sparkles: '✦',
  'more-horizontal': '⋯',
  square: '■',
  brain: '🧠',
};

const fallbackGlyph = computed(() => glyphMap[props.name] || '•');
const fallbackStyle = computed(() => {
  const c = props.color?.trim() || 'currentColor';
  return {
    color: c,
    fontSize: `${Math.max(12, props.size - 2)}px`,
    lineHeight: `${props.size}px`,
    width: `${props.size}px`,
    height: `${props.size}px`,
    textAlign: 'center',
    fontWeight: '700',
    display: 'block',
  } as Record<string, string>;
});
</script>

<style scoped>
.cc_icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  vertical-align: middle;
}
.cc_icon svg {
  display: block;
}
.cc_icon_fallback {
  display: block;
}
</style>
