<template>
  <view class="picker">
    <text class="picker_label">{{ label }}</text>
    <view class="grid">
      <view
        v-for="f in PRESET_AVATAR_FILES"
        :key="f"
        :class="['cell', modelValue === presetAvatarPath(f) ? 'cell_on' : '']"
        @click="onPick(f)"
      >
        <image class="img" :src="presetAvatarDisplayUrl(f)" mode="aspectFill" />
      </view>
    </view>
    <text class="picker_hint">点选切换；再点已选可取消。</text>
  </view>
</template>

<script setup lang="ts">
import { PRESET_AVATAR_FILES, presetAvatarDisplayUrl, presetAvatarPath } from '@/constants/presetAvatars';

const props = withDefaults(
  defineProps<{
    modelValue: string;
    label?: string;
  }>(),
  { label: '自选头像（可选）' }
);

const emit = defineEmits<{
  'update:modelValue': [v: string];
}>();

function onPick(f: string) {
  const p = presetAvatarPath(f);
  emit('update:modelValue', props.modelValue === p ? '' : p);
}
</script>

<style scoped>
.picker {
  display: flex;
  flex-direction: column;
  gap: 10px;
}
.picker_label {
  font-size: 11px;
  font-weight: 900;
  color: rgba(65, 71, 84, 0.6);
  letter-spacing: 0.18em;
  text-transform: uppercase;
  margin-left: 6px;
}
.grid {
  display: flex;
  flex-direction: row;
  flex-wrap: wrap;
  gap: 10px;
}
.cell {
  width: 68px;
  height: 68px;
  border-radius: 14px;
  overflow: hidden;
  border: 2px solid transparent;
  background: var(--surfaceLow, #f1f5f9);
  box-sizing: border-box;
}
.cell_on {
  border-color: var(--primary, #0059bb);
  box-shadow: 0 0 0 2px rgba(0, 89, 187, 0.15);
}
.img {
  width: 100%;
  height: 100%;
  display: block;
}
.picker_hint {
  font-size: 11px;
  color: var(--onSurfaceVariant, #64748b);
  margin-left: 6px;
  line-height: 1.4;
}
</style>
