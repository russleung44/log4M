import { computed } from 'vue'
import { createDiscreteApi } from 'naive-ui'
import { naiveTheme, themeOverrides } from '@/theme'

/**
 * 独立的 message / dialog 实例，
 * 供 Pinia store、axios 拦截器等非组件环境使用，
 * 组件内也统一使用这里导出的实例，保证全局风格一致。
 * 主题跟随全局黑白切换（configProviderProps 响应式）。
 */
const { message, dialog } = createDiscreteApi(['message', 'dialog'], {
  configProviderProps: computed(() => ({
    theme: naiveTheme.value,
    themeOverrides: themeOverrides.value
  }))
})

export { message, dialog }
