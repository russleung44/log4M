import { ref, computed, watch } from 'vue'
import { darkTheme } from 'naive-ui'
import type { GlobalThemeOverrides } from 'naive-ui'

/**
 * 黑白主题切换：状态 + localStorage 持久化 + Naive 主题配置。
 * 自定义样式通过 global.css 中的 CSS 变量（body.dark）跟随切换。
 */

export type ThemeMode = 'light' | 'dark'

const STORAGE_KEY = 'log4m-theme'

const stored = localStorage.getItem(STORAGE_KEY) as ThemeMode | null
const prefersDark = window.matchMedia?.('(prefers-color-scheme: dark)').matches ?? false

const mode = ref<ThemeMode>(stored ?? (prefersDark ? 'dark' : 'light'))

export const isDark = computed(() => mode.value === 'dark')

export function toggleTheme() {
  mode.value = mode.value === 'dark' ? 'light' : 'dark'
}

watch(
  mode,
  (m) => {
    localStorage.setItem(STORAGE_KEY, m)
    document.body.classList.toggle('dark', m === 'dark')
  },
  { immediate: true }
)

/** Naive 主题：null 表示浅色默认主题 */
export const naiveTheme = computed(() => (isDark.value ? darkTheme : null))

const lightThemeOverrides: GlobalThemeOverrides = {
  common: {
    primaryColor: '#6366F1',
    primaryColorHover: '#7C7FF3',
    primaryColorPressed: '#4F46E5',
    primaryColorSuppl: '#6366F1',
    infoColor: '#6366F1',
    successColor: '#10B981',
    errorColor: '#EF4444',
    warningColor: '#F59E0B',
    borderRadius: '8px',
    borderRadiusSmall: '6px',
    fontWeightStrong: '600'
  },
  Card: {
    borderRadius: '14px'
  },
  DataTable: {
    borderRadius: '12px',
    thColor: '#F9FAFB',
    thTextColor: '#4B5563',
    thFontWeight: '600',
    tdColorHover: '#F5F6FF'
  },
  Menu: {
    itemBorderRadius: '10px',
    itemColorActive: 'rgba(99, 102, 241, 0.12)',
    itemColorActiveHover: 'rgba(99, 102, 241, 0.18)',
    itemColorHover: 'rgba(15, 23, 42, 0.05)',
    itemTextColorActive: '#6366F1',
    itemTextColorActiveHover: '#6366F1',
    itemIconColorActive: '#6366F1'
  },
  Dialog: {
    borderRadius: '14px'
  },
  Modal: {
    borderRadius: '14px'
  }
}

const darkThemeOverrides: GlobalThemeOverrides = {
  common: {
    primaryColor: '#818CF8',
    primaryColorHover: '#99A1FA',
    primaryColorPressed: '#6366F1',
    primaryColorSuppl: '#818CF8',
    infoColor: '#818CF8',
    successColor: '#34D399',
    errorColor: '#F87171',
    warningColor: '#FBBF24',
    borderRadius: '8px',
    borderRadiusSmall: '6px',
    fontWeightStrong: '600'
  },
  Card: {
    borderRadius: '14px'
  },
  DataTable: {
    borderRadius: '12px',
    thColor: 'rgba(255, 255, 255, 0.04)',
    thFontWeight: '600',
    tdColorHover: 'rgba(129, 140, 248, 0.08)'
  },
  Menu: {
    itemBorderRadius: '10px',
    itemColorActive: 'rgba(129, 140, 248, 0.18)',
    itemColorActiveHover: 'rgba(129, 140, 248, 0.26)',
    itemColorHover: 'rgba(255, 255, 255, 0.06)',
    itemTextColorActive: '#A5B0FC',
    itemTextColorActiveHover: '#A5B0FC',
    itemIconColorActive: '#A5B0FC'
  },
  Dialog: {
    borderRadius: '14px'
  },
  Modal: {
    borderRadius: '14px'
  }
}

export const themeOverrides = computed<GlobalThemeOverrides>(() =>
  isDark.value ? darkThemeOverrides : lightThemeOverrides
)
