<template>
  <n-card :loading="loading" class="statistic-card" :bordered="false">
    <div class="statistic-header">
      <div class="statistic-icon" :style="{ background: iconBackground }">
        <n-icon :size="18" color="#ffffff">
          <component :is="icon" />
        </n-icon>
      </div>
      <span class="statistic-title">{{ title }}</span>
    </div>

    <div class="statistic-value" :style="{ color: valueColor }">
      <span v-if="prefix" class="value-prefix">{{ prefix }}</span>{{ displayValue }}<span v-if="suffix" class="value-suffix">{{ suffix }}</span>
    </div>

    <div v-if="trend !== undefined" class="trend-info">
      <span :class="['trend-indicator', trendClass]">
        <n-icon :size="13">
          <ArrowUpOutlined v-if="trend > 0" />
          <ArrowDownOutlined v-if="trend < 0" />
          <MinusOutlined v-if="trend === 0" />
        </n-icon>
        {{ Math.abs(trend) }}%
      </span>
      <span class="trend-label">{{ trendLabel ?? $t('common.trendLabel') }}</span>
    </div>

    <div v-if="extra || $slots.extra" class="extra-info">
      <slot name="extra">
        <span class="extra-text">{{ extra }}</span>
      </slot>
    </div>
  </n-card>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { ArrowUpOutlined, ArrowDownOutlined, MinusOutlined } from '@ant-design/icons-vue'

interface Props {
  title: string
  value: number | string
  icon?: any
  color?: string
  precision?: number
  suffix?: string
  prefix?: string
  trend?: number
  trendLabel?: string
  extra?: string
  loading?: boolean
  valueStyle?: Record<string, any>
}

const props = withDefaults(defineProps<Props>(), {
  color: '#6366F1',
  precision: 0,
  loading: false,
  trendLabel: undefined,
  valueStyle: () => ({})
})

const iconBackground = computed(() => {
  return `linear-gradient(135deg, ${props.color} 0%, ${props.color}B3 100%)`
})

const displayValue = computed(() => {
  if (typeof props.value === 'number') {
    return props.value.toFixed(props.precision)
  }
  return props.value
})

const valueColor = computed(() => {
  return (props.valueStyle as any)?.color || 'var(--text-1)'
})

const trendClass = computed(() => {
  if (props.trend === undefined) return ''
  if (props.trend > 0) return 'trend-up'
  if (props.trend < 0) return 'trend-down'
  return 'trend-stable'
})
</script>

<style scoped>
.statistic-card {
  height: 100%;
  border-radius: 14px;
  border: 1px solid var(--border);
  box-shadow: var(--shadow-sm);
  transition: box-shadow 0.2s ease, transform 0.2s ease;
}

.statistic-card:hover {
  box-shadow: var(--shadow-md);
  transform: translateY(-1px);
}

.statistic-header {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 14px;
}

.statistic-icon {
  width: 34px;
  height: 34px;
  border-radius: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.statistic-title {
  font-size: 13px;
  font-weight: 500;
  color: var(--text-2);
}

.statistic-value {
  font-size: 26px;
  font-weight: 700;
  line-height: 1.2;
  letter-spacing: -0.5px;
}

.value-prefix,
.value-suffix {
  font-size: 14px;
  font-weight: 500;
  margin: 0 2px;
  color: var(--text-3);
}

.trend-info {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-top: 10px;
}

.trend-indicator {
  display: flex;
  align-items: center;
  gap: 2px;
  font-size: 13px;
  font-weight: 600;
  padding: 1px 8px;
  border-radius: 999px;
}

.trend-up {
  color: var(--income);
  background: rgba(16, 185, 129, 0.1);
}

.trend-down {
  color: var(--expense);
  background: rgba(239, 68, 68, 0.1);
}

.trend-stable {
  color: var(--text-2);
  background: rgba(107, 114, 128, 0.1);
}

.trend-label {
  font-size: 12px;
  color: var(--text-3);
}

.extra-info {
  margin-top: 10px;
}

.extra-text {
  font-size: 12px;
  color: var(--text-3);
}
</style>
