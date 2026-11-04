<template>
  <n-config-provider :theme="naiveTheme" :theme-overrides="themeOverrides" :locale="naiveLocale" :date-locale="naiveDateLocale">
    <div class="app-container">
      <n-layout has-sider class="app-layout">
        <!-- 侧边栏 -->
        <n-layout-sider
          v-model:collapsed="collapsed"
          collapse-mode="width"
          :collapsed-width="72"
          :width="228"
          :native-scrollbar="false"
          class="sidebar"
        >
          <div class="logo" @click="goHome">
            <div class="logo-badge">L</div>
            <transition name="fade">
              <h2 v-if="!collapsed" class="logo-text">log4M</h2>
            </transition>
          </div>
          <n-menu
            v-model:value="selectedKeys"
            :options="menuOptions"
            :collapsed="collapsed"
            :collapsed-width="72"
            :collapsed-icon-size="20"
            :indent="28"
            class="sidebar-menu"
            @update:value="handleMenuSelect"
          />
        </n-layout-sider>

        <n-layout class="main-layout">
          <!-- 顶部导航 -->
          <header class="app-header">
            <div class="header-left">
              <n-button quaternary circle size="medium" @click="toggleSidebar">
                <template #icon>
                  <n-icon :size="18">
                    <MenuUnfoldOutlined v-if="collapsed" />
                    <MenuFoldOutlined v-else />
                  </n-icon>
                </template>
              </n-button>
              <span class="page-title">{{ pageTitle }}</span>
            </div>
            <div class="header-right">
              <span class="header-date">{{ todayText }}</span>
              <n-tooltip trigger="hover" placement="bottom">
                <template #trigger>
                  <n-button quaternary circle size="medium" class="lang-btn" @click="toggleLocale">
                    {{ isZh ? 'EN' : '中' }}
                  </n-button>
                </template>
                {{ isZh ? $t('layout.switchToEn') : $t('layout.switchToZh') }}
              </n-tooltip>
              <n-tooltip trigger="hover" placement="bottom">
                <template #trigger>
                  <n-button quaternary circle size="medium" @click="toggleTheme">
                    <template #icon>
                      <n-icon :size="18">
                        <SunIcon v-if="isDark" />
                        <MoonIcon v-else />
                      </n-icon>
                    </template>
                  </n-button>
                </template>
                {{ isDark ? $t('layout.switchToLight') : $t('layout.switchToDark') }}
              </n-tooltip>
            </div>
          </header>

          <!-- 主要内容区域 -->
          <n-layout-content class="app-content" :native-scrollbar="false">
            <router-view />
          </n-layout-content>
        </n-layout>
      </n-layout>
    </div>
  </n-config-provider>
</template>

<script setup lang="ts">
import { ref, computed, watch, h } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { useI18n } from 'vue-i18n'
import { NIcon, zhCN, enUS, dateZhCN, dateEnUS } from 'naive-ui'
import type { MenuOption } from 'naive-ui'
import dayjs from 'dayjs'
import {
  HomeOutlined,
  DashboardOutlined,
  UnorderedListOutlined,
  AppstoreOutlined,
  SettingOutlined,
  InfoCircleOutlined,
  MenuUnfoldOutlined,
  MenuFoldOutlined,
  DeleteOutlined,
  ClockCircleOutlined
} from '@ant-design/icons-vue'
import { naiveTheme, themeOverrides, isDark, toggleTheme } from '@/theme'
import { i18n, toggleLocale } from '@/i18n'

// antd 图标集没有太阳/月亮，用内联 SVG 实现
const svgProps = {
  viewBox: '0 0 24 24',
  width: '1em',
  height: '1em',
  fill: 'none',
  stroke: 'currentColor',
  'stroke-width': '2',
  'stroke-linecap': 'round',
  'stroke-linejoin': 'round'
}

const SunIcon = () =>
  h('svg', svgProps, [
    h('circle', { cx: '12', cy: '12', r: '4' }),
    h('path', {
      d: 'M12 2v2M12 20v2M4.93 4.93l1.41 1.41M17.66 17.66l1.41 1.41M2 12h2M20 12h2M4.93 19.07l1.41-1.41M17.66 6.34l1.41-1.41'
    })
  ])

const MoonIcon = () =>
  h('svg', svgProps, [
    h('path', { d: 'M21 12.79A9 9 0 1 1 11.21 3 7 7 0 0 0 21 12.79z' })
  ])

const { t } = useI18n()
const router = useRouter()
const route = useRoute()
const collapsed = ref(false)
// n-menu 的 value 是单值（string | number），不是数组
const selectedKeys = ref<string>(route.path)

const isZh = computed(() => i18n.global.locale.value === 'zh-CN')

const naiveLocale = computed(() => (isZh.value ? zhCN : enUS))
const naiveDateLocale = computed(() => (isZh.value ? dateZhCN : dateEnUS))

const pageTitle = computed(() => {
  const current = route.meta?.title
  return current ? t(String(current)) : 'log4M'
})

const todayText = computed(() =>
  isZh.value
    ? dayjs().format('YYYY年MM月DD日 dddd')
    : dayjs().locale('en').format('dddd, MMM D, YYYY')
)

const renderIcon = (icon: any) => {
  return () => h(NIcon, null, { default: () => h(icon) })
}

// 菜单排序：总览 → 数据 → 分析 → 自动化 → 配置 → 系统
const menuOptions = computed<MenuOption[]>(() => [
  { label: t('layout.dashboard'), key: '/dashboard', icon: renderIcon(DashboardOutlined) },
  { label: t('layout.bills'), key: '/bills', icon: renderIcon(UnorderedListOutlined) },
  { label: t('layout.scheduled'), key: '/scheduled', icon: renderIcon(ClockCircleOutlined) },
  { label: t('layout.categories'), key: '/categories', icon: renderIcon(AppstoreOutlined) },
  { label: t('layout.rules'), key: '/rules', icon: renderIcon(SettingOutlined) },
  { label: t('layout.trash'), key: '/trash', icon: renderIcon(DeleteOutlined) },
  { label: t('layout.about'), key: '/about', icon: renderIcon(InfoCircleOutlined) }
])

// 监听路由变化，更新选中的菜单项
watch(
  () => route.path,
  (newPath) => {
    selectedKeys.value = newPath
  }
)

const goHome = () => {
  router.push('/dashboard')
}

const toggleSidebar = () => {
  collapsed.value = !collapsed.value
}

const handleMenuSelect = (key: string) => {
  router.push(key)
}
</script>

<style scoped>
.app-container {
  height: 100vh;
  overflow: hidden;
}

.app-layout {
  height: 100vh;
}

.sidebar {
  background: var(--bg-surface);
  border-right: 1px solid var(--border);
}

.logo {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 20px 20px 16px;
  cursor: pointer;
  overflow: hidden;
  white-space: nowrap;
}

.logo-badge {
  flex-shrink: 0;
  width: 32px;
  height: 32px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 10px;
  background: linear-gradient(135deg, #6366f1 0%, #8b5cf6 100%);
  color: #fff;
  font-weight: 700;
  font-size: 16px;
  box-shadow: 0 4px 12px rgba(99, 102, 241, 0.35);
}

.logo-text {
  margin: 0;
  font-size: 18px;
  font-weight: 700;
  letter-spacing: 0.5px;
  background: linear-gradient(135deg, #312e81 0%, #6366f1 100%);
  -webkit-background-clip: text;
  background-clip: text;
  -webkit-text-fill-color: transparent;
}

body.dark .logo-text {
  background: linear-gradient(135deg, #c7d2fe 0%, #a78bfa 100%);
  -webkit-background-clip: text;
  background-clip: text;
}

.fade-enter-active,
.fade-leave-active {
  transition: opacity 0.2s ease;
}

.fade-enter-from,
.fade-leave-to {
  opacity: 0;
}

.sidebar-menu {
  padding: 0 12px;
}

.main-layout {
  background: transparent;
}

.app-header {
  height: 60px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 24px;
  background: color-mix(in srgb, var(--bg-surface) 82%, transparent);
  backdrop-filter: blur(8px);
  border-bottom: 1px solid var(--border);
  position: sticky;
  top: 0;
  z-index: 10;
}

.header-left {
  display: flex;
  align-items: center;
  gap: 12px;
}

.page-title {
  font-size: 16px;
  font-weight: 600;
  color: var(--text-1);
}

.header-date {
  font-size: 13px;
  color: var(--text-3);
}

.app-content {
  background: var(--bg-page);
  height: calc(100vh - 60px);
}

@media (max-width: 768px) {
  .app-header {
    padding: 0 16px;
  }

  .header-date {
    display: none;
  }
}
</style>
