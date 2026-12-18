<template>
  <svg :width="size" :height="size" viewBox="0 0 48 48" fill="none" xmlns="http://www.w3.org/2000/svg" class="tian-logo" aria-label="高校 AI 创新大赛">
    <!-- 田字格：外框 + 阡陌十字，细线墨蓝 -->
    <rect x="4" y="4" width="40" height="40" rx="3" :stroke="color" stroke-width="2.4" />
    <path d="M24 4V44M4 24H44" :stroke="color" stroke-width="2.4" />
    <!-- 麦金像素点：AI 之意，落在右下格 -->
    <rect x="29.5" y="29.5" width="9" height="9" rx="1.5" :fill="accent" />
  </svg>
</template>

<script>
export default {
  name: 'ContestLogo',
  props: {
    size: { type: [Number, String], default: 32 },
    color: { type: String, default: '#3B82F6' },
    accent: { type: String, default: '#34D399' }
  }
}
</script>