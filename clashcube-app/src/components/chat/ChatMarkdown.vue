<template>
  <view class="md_root">
    <template v-for="(b, bi) in blocks" :key="bi">
      <view v-if="b.type === 'hr'" class="md_hr" />

      <text v-else-if="b.type === 'h2'" class="md_h2" user-select>{{ b.text }}</text>
      <text v-else-if="b.type === 'h3'" class="md_h3" user-select>{{ b.text }}</text>

      <view v-else-if="b.type === 'img'" class="md_img_block">
        <image class="md_img" :src="b.src" mode="widthFix" show-menu-by-longpress />
        <text v-if="b.alt" class="md_meta" user-select>{{ b.alt }}</text>
      </view>

      <scroll-view
        v-else-if="b.type === 'table'"
        class="md_table_scroll"
        scroll-x
        enable-flex
        :show-scrollbar="false"
      >
        <view class="md_table">
          <view class="md_tr md_tr_head">
            <view v-for="(h, hi) in b.headers" :key="'th' + hi" class="md_th">
              <text class="md_cell_txt" user-select>
                <text
                  v-for="(s, si) in parseInline(h)"
                  :key="si"
                  :class="segClass(s)"
                  @click="s.kind === 'link' ? openLink(s.href) : undefined"
                >{{ s.text }}</text>
              </text>
            </view>
          </view>
          <view v-for="(row, ri) in b.rows" :key="'tr' + ri" class="md_tr">
            <view v-for="(cell, ci) in row" :key="ri + '-' + ci" class="md_td">
              <text class="md_cell_txt" user-select>
                <text
                  v-for="(s, si) in parseInline(cell)"
                  :key="si"
                  :class="segClass(s)"
                  @click="s.kind === 'link' ? openLink(s.href) : undefined"
                >{{ s.text }}</text>
              </text>
            </view>
          </view>
        </view>
      </scroll-view>

      <view v-else-if="b.type === 'ul'" class="md_ul">
        <view v-for="(item, ii) in b.items" :key="ii" class="md_li">
          <text class="md_li_wrap" user-select>
            <text class="md_bullet">• </text>
            <text
              v-for="(s, si) in item"
              :key="si"
              :class="segClass(s)"
              @click="s.kind === 'link' ? openLink(s.href) : undefined"
            >{{ s.text }}</text>
          </text>
        </view>
      </view>

      <view v-else-if="b.type === 'ol'" class="md_ol">
        <view v-for="(item, ii) in b.items" :key="ii" class="md_oli">
          <text class="md_ol_idx" user-select>{{ ii + 1 }}.</text>
          <text class="md_oli_wrap" user-select>
            <text
              v-for="(s, si) in item"
              :key="si"
              :class="segClass(s)"
              @click="s.kind === 'link' ? openLink(s.href) : undefined"
            >{{ s.text }}</text>
          </text>
        </view>
      </view>

      <view v-else-if="b.type === 'code'" class="md_fence">
        <view class="md_fence_head">
          <text class="md_fence_lang">{{ fenceLangLabel(b.lang) }}</text>
          <text class="md_fence_copy" @click.stop="copyCode(b.body)">{{ t('common.md_copy') }}</text>
        </view>
        <view class="md_fence_body">
          <text class="md_fence_pre" user-select>{{ b.body }}</text>
        </view>
      </view>

      <text v-else-if="b.type === 'p'" class="md_p" user-select>
        <text
          v-for="(s, si) in b.segs"
          :key="si"
          :class="segClass(s)"
          @click="s.kind === 'link' ? openLink(s.href) : undefined"
        >{{ s.text }}</text>
      </text>
    </template>
  </view>
</template>

<script setup lang="ts">
import { computed } from 'vue';
import {
  isSafeMarkdownHref,
  parseInline,
  parseMarkdownBlocks,
  type InlineSeg,
  type MdBlock,
} from '@/utils/chatMarkdown';
import { t } from '@/locale/appLocale';

const props = defineProps<{ text: string }>();

const blocks = computed<MdBlock[]>(() => parseMarkdownBlocks(props.text || ''));

function segClass(s: InlineSeg): string {
  switch (s.kind) {
    case 'bold':
      return 'md_b';
    case 'code':
      return 'md_code';
    case 'link':
      return 'md_a';
    default:
      return 'md_t';
  }
}

function fenceLangLabel(lang: string): string {
  const s = (lang || '').trim().toLowerCase();
  if (!s || s === 'text') return 'code';
  return s;
}

function copyCode(body: string) {
  uni.setClipboardData({
    data: body,
    success() {
      uni.showToast({ title: t('common.md_copied'), icon: 'none' });
    },
  });
}

function openLink(href: string) {
  const u = href.trim();
  if (!isSafeMarkdownHref(u)) {
    uni.showToast({ title: t('common.md_bad_link'), icon: 'none' });
    return;
  }
  // #ifdef H5
  window.open(u, '_blank', 'noopener,noreferrer');
  // #endif
  // #ifndef H5
  uni.setClipboardData({
    data: u,
    success() {
      uni.showToast({ title: t('common.md_link_copied'), icon: 'none' });
    },
  });
  // #endif
}
</script>

<style scoped>
.md_root {
  font-size: 14px;
  line-height: 1.65;
  color: #334155;
  word-break: break-word;
}

.md_h2 {
  display: block;
  font-size: 17px;
  font-weight: 800;
  color: #111827;
  margin-top: 20px;
  margin-bottom: 10px;
  line-height: 1.35;
  letter-spacing: -0.01em;
}

.md_root > .md_h2:first-child {
  margin-top: 0;
}

.md_h3 {
  display: block;
  font-size: 16px;
  font-weight: 800;
  color: #1f2937;
  margin-top: 16px;
  margin-bottom: 8px;
  line-height: 1.4;
}

.md_hr {
  height: 1px;
  background: #e2e8f0;
  margin: 14px 0;
  border-radius: 1px;
}

.md_table_scroll {
  width: 100%;
  max-width: 100%;
  margin: 12px 0;
  border-radius: 12px;
  border: 1px solid #e2e8f0;
  background: #fff;
  box-sizing: border-box;
}

.md_table {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  width: max-content;
  min-width: 100%;
  box-sizing: border-box;
  padding-bottom: 2px;
}

.md_tr {
  display: flex;
  flex-direction: row;
  flex-wrap: nowrap;
  align-items: stretch;
  width: max-content;
  min-width: 100%;
  box-sizing: border-box;
  border-bottom: 1px solid #eef2f7;
}

.md_tr:last-child {
  border-bottom: none;
}

.md_tr_head {
  border-bottom: 1px solid #e2e8f0;
}

.md_th {
  flex: 0 0 auto;
  flex-shrink: 0;
  min-width: 56px;
  max-width: 200px;
  padding: 9px 8px;
  font-size: 11px;
  font-weight: 800;
  color: #475569;
  background: #f1f5f9;
  text-align: center;
  box-sizing: border-box;
  word-break: break-word;
}

.md_td {
  flex: 0 0 auto;
  flex-shrink: 0;
  min-width: 56px;
  max-width: 200px;
  padding: 9px 8px;
  font-size: 11px;
  color: #334155;
  text-align: center;
  box-sizing: border-box;
  word-break: break-word;
  line-height: 1.45;
}

.md_th:nth-child(1),
.md_td:nth-child(1) {
  flex: 0 0 44px;
  min-width: 44px;
  max-width: 48px;
}

.md_th:nth-child(2),
.md_td:nth-child(2) {
  flex: 0 0 168px;
  min-width: 168px;
  max-width: 220px;
  text-align: left;
}

.md_th:nth-child(3),
.md_td:nth-child(3) {
  flex: 0 0 80px;
  min-width: 80px;
  max-width: 96px;
}

.md_th:nth-child(4),
.md_td:nth-child(4) {
  flex: 0 0 76px;
  min-width: 76px;
  max-width: 88px;
}

.md_th:nth-child(5),
.md_td:nth-child(5) {
  flex: 0 0 56px;
  min-width: 56px;
  max-width: 64px;
}

.md_th:nth-child(n + 6),
.md_td:nth-child(n + 6) {
  flex: 0 0 72px;
  min-width: 72px;
  max-width: 120px;
}

.md_cell_txt {
  font-size: inherit;
}

.md_p {
  display: block;
  margin-bottom: 12px;
  font-size: 14px;
  line-height: 1.7;
  color: #374151;
}

.md_t {
  font-size: 14px;
  color: #374151;
}

.md_b {
  font-size: 14px;
  font-weight: 800;
  color: #0f172a;
}

.md_code {
  font-size: 12.5px;
  font-family: ui-monospace, SFMono-Regular, Menlo, Monaco, Consolas, 'Courier New', monospace;
  background: #f0f0f0;
  color: #111827;
  padding: 2px 7px;
  border-radius: 5px;
}

/** 围栏代码块：与文档站一致（顶栏语言 + 复制 + 浅灰正文区） */
.md_fence {
  margin: 14px 0 16px;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
  overflow: hidden;
  background: #fff;
}

.md_fence_head {
  display: flex;
  flex-direction: row;
  align-items: center;
  justify-content: space-between;
  padding: 8px 12px;
  background: #ebebeb;
  border-bottom: 1px solid #e5e7eb;
  box-sizing: border-box;
}

.md_fence_lang {
  font-size: 12px;
  font-weight: 600;
  color: #374151;
  font-family: ui-monospace, SFMono-Regular, Menlo, Monaco, Consolas, monospace;
}

.md_fence_copy {
  font-size: 13px;
  font-weight: 600;
  color: #2563eb;
  padding: 4px 2px;
}

.md_fence_body {
  padding: 12px 14px;
  background: #f8f8f8;
  box-sizing: border-box;
  overflow-x: auto;
  -webkit-overflow-scrolling: touch;
}

.md_fence_pre {
  display: block;
  font-size: 12.5px;
  line-height: 1.55;
  color: #111827;
  font-family: ui-monospace, SFMono-Regular, Menlo, Monaco, Consolas, 'Courier New', monospace;
  white-space: pre-wrap;
  word-break: break-word;
}

.md_a {
  font-size: 14px;
  color: #dc2626;
  text-decoration: underline;
  text-underline-offset: 2px;
}

.md_img_block {
  margin: 10px 0;
}

.md_img {
  width: 100%;
  display: block;
  border-radius: 12px;
}

.md_meta {
  display: block;
  margin-top: 6px;
  font-size: 12px;
  color: #64748b;
  font-weight: 600;
  line-height: 1.45;
}

.md_ul {
  margin: 8px 0 10px;
}

.md_li {
  display: block;
  margin-bottom: 6px;
}

.md_li_wrap {
  font-size: 14px;
  line-height: 1.65;
}

.md_bullet {
  font-size: 14px;
  color: #64748b;
}

.md_ol {
  margin: 8px 0 12px;
  padding-left: 0;
}

.md_oli {
  display: flex;
  flex-direction: row;
  align-items: flex-start;
  margin-bottom: 8px;
}

.md_ol_idx {
  flex-shrink: 0;
  width: 22px;
  font-size: 14px;
  font-weight: 600;
  color: #6b7280;
  line-height: 1.65;
}

.md_oli_wrap {
  flex: 1;
  min-width: 0;
  font-size: 14px;
  line-height: 1.65;
  color: #374151;
}
</style>
