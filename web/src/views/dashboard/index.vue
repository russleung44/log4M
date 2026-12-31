<template>
  <div class="page dashboard">
    <!-- 页头 -->
    <div class="page-header">
      <h2>{{ $t('dashboard.title') }}</h2>
      <p>{{ $t('dashboard.welcome') }}</p>
    </div>

    <!-- 统计卡片区域 -->
    <n-grid :x-gap="16" :y-gap="16" :cols="24" item-responsive class="stats-row">
      <n-gi span="24 480:12 1024:6">
        <StatisticCard
          :title="$t('dashboard.yesterdayExpense')"
          :value="yesterdayExpense"
          :icon="CalendarOutlined"
          color="#EF4444"
          :suffix="$t('dashboard.yuan')"
          :precision="2"
          :loading="statsLoading"
        />
      </n-gi>

      <n-gi span="24 480:12 1024:6">
        <StatisticCard
          :title="$t('dashboard.monthExpense')"
          :value="monthExpense"
          :icon="CalendarOutlined"
          color="#F59E0B"
          :suffix="$t('dashboard.yuan')"
          :precision="2"
          :loading="statsLoading"
        />
      </n-gi>

      <n-gi span="24 480:12 1024:6">
        <StatisticCard
          :title="$t('dashboard.lastMonthExpense')"
          :value="lastMonthExpense"
          :icon="CalendarOutlined"
          color="#6366F1"
          :suffix="$t('dashboard.yuan')"
          :precision="2"
          :loading="statsLoading"
        />
      </n-gi>

      <n-gi span="24 480:12 1024:6">
        <StatisticCard
          :title="$t('dashboard.yearExpense')"
          :value="yearExpense"
          :icon="CalendarOutlined"
          color="#10B981"
          :suffix="$t('dashboard.yuan')"
          :precision="2"
          :loading="statsLoading"
        />
      </n-gi>
    </n-grid>

    <!-- 图表区域 -->
    <n-grid :x-gap="16" :y-gap="16" :cols="24" item-responsive class="charts-row">
      <n-gi span="24 1024:12">
        <n-card :title="$t('dashboard.trend7')" :loading="chartsLoading" class="chart-card">
          <EChart
            ref="trendChartRef"
            :option="trendChartOption"
            height="300px"
            :loading="chartsLoading"
            @chart-click="handleTrendClick"
            :key="`trend-chart-${trendChartKey}`"
          />
        </n-card>
      </n-gi>

      <n-gi span="24 1024:12">
        <n-card :loading="categoryChartLoading" class="chart-card">
          <template #header>
            <span>{{ $t('dashboard.categorySpend') }}</span>
          </template>
          <template #header-extra>
            <n-date-picker
              v-model:formatted-value="selectedMonth"
              type="month"
              value-format="yyyy-MM"
              size="small"
              :clearable="false"
              :disabled="categoryChartLoading"
              @update:formatted-value="handleMonthChange"
              class="month-picker"
            />
          </template>
          <n-grid :cols="24" :x-gap="16" item-responsive>
            <n-gi span="24 480:14">
              <EChart
                ref="categoryChartRef"
                :option="categoryChartOption"
                height="300px"
                :loading="categoryChartLoading"
                @chart-click="handleCategoryClick"
                :key="`category-chart-${categoryChartKey}`"
              />
            </n-gi>
            <n-gi span="24 480:10">
              <div class="category-data-container">
                <!-- 总支出统计 -->
                <div class="category-total-item">
                  <span class="category-total-label">总支出</span>
                  <span class="category-total-amount">¥{{ formatAmount(totalCategoryExpense) }}</span>
                </div>
                <!-- 分类支出数据 -->
                <div
                  v-for="item in categoryData"
                  :key="item.name"
                  class="category-data-item"
                >
                  <span class="category-name">{{ item.name }}</span>
                  <span class="category-amount">¥{{ formatAmount(item.value) }}</span>
                </div>
              </div>
            </n-gi>
          </n-grid>
        </n-card>
      </n-gi>
    </n-grid>

    <!-- 年度支出趋势 -->
    <n-grid :x-gap="16" :y-gap="16" :cols="24" item-responsive class="charts-row">
      <n-gi span="24">
        <n-card :loading="yearlyChartLoading" class="chart-card">
          <template #header>
            <span>{{ $t('dashboard.yearlyTrend') }}</span>
          </template>
          <template #header-extra>
            <n-date-picker
              v-model:formatted-value="selectedYear"
              type="year"
              value-format="yyyy"
              size="small"
              :clearable="false"
              :disabled="yearlyChartLoading"
              @update:formatted-value="handleYearChange"
              class="year-picker"
            />
          </template>
          <EChart
            ref="yearlyChartRef"
            :option="yearlyChartOption"
            height="350px"
            :loading="yearlyChartLoading"
            @chart-click="handleYearlyClick"
            :key="`yearly-chart-${yearlyChartKey}`"
          />
        </n-card>
      </n-gi>
    </n-grid>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, computed, nextTick } from 'vue'
import { useRouter } from 'vue-router'
import { message } from '@/utils/naive'
import { CalendarOutlined } from '@ant-design/icons-vue'
import dayjs from 'dayjs'
import type { EChartsOption } from 'echarts'

import EChart from '@/components/Chart/EChart.vue'
import StatisticCard from '@/components/StatisticCard/index.vue'
import { useBillStore, useCategoryStore } from '@/stores'
import { BillApi } from '@/api'
import type { TrendStatistics, CategoryStatistics, YearlyMonthlyStatistics } from '@/types'
import { TransactionType } from '@/types'
import { isDark } from '@/theme'
import { useI18n } from 'vue-i18n'

const { t } = useI18n()
// 图表文字颜色跟随主题
const chartTextColor = computed(() => (isDark.value ? '#9ca3af' : '#4b5563'))

const router = useRouter()
const billStore = useBillStore()
const categoryStore = useCategoryStore()

// 响应式数据
const statsLoading = ref(false)
const chartsLoading = ref(false)
const categoryChartLoading = ref(false) // 专门用于分类图表的加载状态
const yearlyChartLoading = ref(false) // 年度图表加载状态
const trendChartKey = ref(0) // 用于强制重新渲染趋势图表
const categoryChartKey = ref(0) // 用于强制重新渲染分类图表
const yearlyChartKey = ref(0) // 用于强制重新渲染年度图表

// 支出统计数据
const yesterdayExpense = ref(0)
const monthExpense = ref(0)
const lastMonthExpense = ref(0)
const yearExpense = ref(0)

const trendData = ref<TrendStatistics[]>([])
const categoryData = ref<{ name: string; value: number }[]>([])
const yearlyData = ref<YearlyMonthlyStatistics[]>([])

// 月份和年份选择器数据（formatted-value 字符串）
const selectedMonth = ref<string>(dayjs().format('YYYY-MM'))
const selectedYear = ref<string>(dayjs().format('YYYY'))

// 图表引用
const trendChartRef = ref()
const categoryChartRef = ref()
const yearlyChartRef = ref()

// 计算总分类支出
const totalCategoryExpense = computed(() => {
  return categoryData.value.reduce((total, item) => total + item.value, 0)
})

// 图表配置
const trendChartOption = computed<EChartsOption>(() => {
  return {
    tooltip: {
      trigger: 'axis',
      axisPointer: {
        type: 'cross',
        label: {
          backgroundColor: '#6a7985'
        }
      }
    },
    legend: {
      data: [t('dashboard.income'), t('dashboard.expense')],
      textStyle: { color: chartTextColor.value }
    },
    grid: { left: 16, right: 16, top: 40, bottom: 24, containLabel: true },
    xAxis: {
      type: 'category',
      boundaryGap: false,
      axisLabel: { color: chartTextColor.value },
      data: trendData.value.map(item => dayjs(item.date).format('MM-DD'))
    },
    yAxis: {
      type: 'value',
      axisLabel: { color: chartTextColor.value }
    },
    series: [
      {
        name: t('dashboard.income'),
        type: 'line',
        stack: 'Total',
        smooth: true,
        areaStyle: {
          color: {
            type: 'linear',
            x: 0, y: 0, x2: 0, y2: 1,
            colorStops: [
              { offset: 0, color: 'rgba(16, 185, 129, 0.25)' },
              { offset: 1, color: 'rgba(16, 185, 129, 0.02)' }
            ]
          }
        },
        data: trendData.value.map(item => item.income),
        itemStyle: { color: '#10B981' }
      },
      {
        name: t('dashboard.expense'),
        type: 'line',
        stack: 'Total',
        smooth: true,
        areaStyle: {
          color: {
            type: 'linear',
            x: 0, y: 0, x2: 0, y2: 1,
            colorStops: [
              { offset: 0, color: 'rgba(99, 102, 241, 0.25)' },
              { offset: 1, color: 'rgba(99, 102, 241, 0.02)' }
            ]
          }
        },
        data: trendData.value.map(item => item.expense),
        itemStyle: { color: '#6366F1' }
      }
    ]
  }
})

const categoryChartOption = computed<EChartsOption>(() => {
  return {
    tooltip: {
      trigger: 'item',
      formatter: '{a} <br/>{b}: {c} ({d}%)'
    },
    legend: {
      orient: 'vertical',
      left: 'left',
      textStyle: { color: chartTextColor.value }
    },
    series: [
      {
        name: '支出分类',
        type: 'pie',
        radius: ['38%', '62%'],
        data: categoryData.value,
        itemStyle: {
          borderRadius: 6,
          borderColor: isDark.value ? '#18181c' : '#fff',
          borderWidth: 2
        },
        emphasis: {
          itemStyle: {
            shadowBlur: 10,
            shadowOffsetX: 0,
            shadowColor: 'rgba(0, 0, 0, 0.3)'
          }
        }
      }
    ]
  }
})

const yearlyChartOption = computed<EChartsOption>(() => {
  return {
    tooltip: {
      trigger: 'axis',
      axisPointer: {
        type: 'cross',
        label: {
          backgroundColor: '#6a7985'
        }
      }
    },
    legend: {
      data: [t('dashboard.income'), t('dashboard.expense')],
      textStyle: { color: chartTextColor.value }
    },
    grid: { left: 16, right: 16, top: 40, bottom: 24, containLabel: true },
    xAxis: {
      type: 'category',
      boundaryGap: false,
      axisLabel: { color: chartTextColor.value },
      data: yearlyData.value.map(item => t('dashboard.monthSuffix', { n: item.month }))
    },
    yAxis: {
      type: 'value',
      axisLabel: {
        formatter: '¥{value}',
        color: chartTextColor.value
      }
    },
    series: [
      {
        name: t('dashboard.income'),
        type: 'line',
        data: yearlyData.value.map(item => item.income),
        smooth: true,
        itemStyle: { color: '#10B981' },
        areaStyle: {
          color: {
            type: 'linear',
            x: 0,
            y: 0,
            x2: 0,
            y2: 1,
            colorStops: [
              { offset: 0, color: 'rgba(16, 185, 129, 0.25)' },
              { offset: 1, color: 'rgba(16, 185, 129, 0.05)' }
            ]
          }
        }
      },
      {
        name: t('dashboard.expense'),
        type: 'line',
        data: yearlyData.value.map(item => item.expense),
        smooth: true,
        itemStyle: { color: '#6366F1' },
        areaStyle: {
          color: {
            type: 'linear',
            x: 0,
            y: 0,
            x2: 0,
            y2: 1,
            colorStops: [
              { offset: 0, color: 'rgba(99, 102, 241, 0.25)' },
              { offset: 1, color: 'rgba(99, 102, 241, 0.05)' }
            ]
          }
        }
      }
    ]
  }
})

// 方法
const handleTrendClick = (params: any) => {
  console.log('趋势图点击：', params)
}

const handleCategoryClick = (params: any) => {
  console.log('分类图点击：', params)
}

const handleYearlyClick = (params: any) => {
  console.log('年度图点击：', params)
}

const formatAmount = (amount: number) => {
  return amount.toFixed(2)
}

// 月份改变处理函数
const handleMonthChange = async () => {
  await loadCategoryData()
  // 只增加分类图表的key
  categoryChartKey.value++

  // 手动触发分类图表更新
  await nextTick()
  if (categoryChartRef.value) {
    categoryChartRef.value.updateChart()
  }
}

// 年份改变处理函数
const handleYearChange = async () => {
  await loadYearlyData()
  // 增加年度图表的key
  yearlyChartKey.value++

  // 手动触发年度图表更新
  await nextTick()
  if (yearlyChartRef.value) {
    yearlyChartRef.value.updateChart()
  }
}

// 加载支出统计
const loadExpenseStats = async () => {
  try {
    statsLoading.value = true

    // 获取需要的日期格式
    const yesterday = dayjs().subtract(1, 'day').format('YYYY-MM-DD')
    const currentMonth = dayjs().format('YYYY-MM')
    const lastMonth = dayjs().subtract(1, 'month').format('YYYY-MM')
    const currentYear = dayjs().format('YYYY')

    // 并行获取所有统计数据
    const [yesterdayResponse, monthResponse, lastMonthResponse, yearResponse] = await Promise.all([
      BillApi.getDailyStatistics(yesterday),
      BillApi.getMonthlyStatistics(currentMonth),
      BillApi.getMonthlyStatistics(lastMonth),
      BillApi.getYearlyExpenseStatistics(currentYear)
    ])

    // 处理昨日支出
    if (yesterdayResponse.code === 200 || yesterdayResponse.code === 0) {
      yesterdayExpense.value = yesterdayResponse.data.expense || 0
    } else {
      message.error(yesterdayResponse.message || t('dashboard.fetchYesterdayFailed'))
    }

    // 处理本月支出
    if (monthResponse.code === 200 || monthResponse.code === 0) {
      monthExpense.value = monthResponse.data.expense || 0
    } else {
      message.error(monthResponse.message || t('dashboard.fetchMonthFailed'))
    }

    // 处理上月支出
    if (lastMonthResponse.code === 200 || lastMonthResponse.code === 0) {
      lastMonthExpense.value = lastMonthResponse.data.expense || 0
    } else {
      message.error(lastMonthResponse.message || t('dashboard.fetchLastMonthFailed'))
    }

    // 处理本年支出
    if (yearResponse.code === 200 || yearResponse.code === 0) {
      yearExpense.value = yearResponse.data.expense || 0
    } else {
      message.error(yearResponse.message || t('dashboard.fetchYearFailed'))
    }
  } catch (error) {
    console.error('加载支出统计数据失败：', error)
    message.error(t('dashboard.loadStatsFailed'))
  } finally {
    statsLoading.value = false
  }
}

const loadChartData = async () => {
  try {
    chartsLoading.value = true

    // 获取最近7天趋势数据
    const trendResponse = await BillApi.getTrendStatistics(7)

    // 获取最近7天的分类统计（支出）- 与趋势图保持一致的时间范围
    const endDate = dayjs().format('YYYY-MM-DD')
    const startDate = dayjs().subtract(6, 'day').format('YYYY-MM-DD')
    const categoryResponse = await BillApi.getCategoryStatistics(startDate, endDate, TransactionType.EXPENSE)

    if (trendResponse.code === 200 || trendResponse.code === 0) {
      // 处理趋势数据 - 确保数据格式正确，兼容大小写字段名
      const trendResult = (trendResponse.data || []).map((item: any) => ({
        date: item.date || item.DATE || item.billDate || item.BILLDATE || '',
        income: parseFloat(item.income || item.INCOME || 0),
        expense: parseFloat(item.expense || item.EXPENSE || 0)
      }))

      // 确保有7天的数据，缺失的日期用0填充
      const trendMap = new Map<string, { income: number; expense: number }>()
      trendResult.forEach(item => {
        // 格式化日期为 YYYY-MM-DD 格式
        const formattedDate = dayjs(item.date).format('YYYY-MM-DD')
        trendMap.set(formattedDate, { income: item.income, expense: item.expense })
      })

      // 生成完整的7天数据
      trendData.value = Array.from({ length: 7 }, (_, i) => {
        const date = dayjs().subtract(6 - i, 'day').format('YYYY-MM-DD')
        const data = trendMap.get(date) || { income: 0, expense: 0 }
        return {
          date,
          income: data.income,
          expense: data.expense
        }
      })

      // 数据更新后，确保图表重新渲染
      await nextTick()
    } else {
      message.error(trendResponse.message || t('dashboard.fetchTrendFailed'))
    }

    if (categoryResponse.code === 200 || categoryResponse.code === 0) {
      // 处理分类数据 - 确保数据格式正确，兼容大小写字段名
      const categoryResult = (categoryResponse.data || []).map((item: any) => ({
        categoryName: item.categoryName || item.CATEGORYNAME || item.name || '未分类',
        amount: parseFloat(item.amount || item.AMOUNT || 0),
        count: parseInt(item.count || item.COUNT || 0)
      }))

      categoryData.value = categoryResult
        .filter(item => item.amount > 0) // 只显示有金额的分类
        .map(item => ({
          name: item.categoryName,
          value: item.amount
        }))

      // 数据更新后，确保图表重新渲染
      await nextTick()
    } else {
      message.error(categoryResponse.message || t('dashboard.fetchCategoryFailed'))
    }

    // 只增加趋势图表的key，分类图表的key由handleMonthChange函数控制
    trendChartKey.value++

    // 手动触发趋势图表更新
    await nextTick()
    if (trendChartRef.value) {
      trendChartRef.value.updateChart()
    }
  } catch (error) {
    console.error('加载图表数据失败：', error)
    message.error(t('dashboard.loadChartsFailed'))
  } finally {
    chartsLoading.value = false
  }
}

// 加载指定月份的分类数据
const loadCategoryData = async () => {
  try {
    categoryChartLoading.value = true

    // 获取选择月份的第一天和最后一天
    const startDate = dayjs(selectedMonth.value).startOf('month').format('YYYY-MM-DD')
    const endDate = dayjs(selectedMonth.value).endOf('month').format('YYYY-MM-DD')

    // 获取分类统计（支出）
    const categoryResponse = await BillApi.getCategoryStatistics(startDate, endDate, TransactionType.EXPENSE)

    if (categoryResponse.code === 200 || categoryResponse.code === 0) {
      // 处理分类数据 - 确保数据格式正确，兼容大小写字段名
      const categoryResult = (categoryResponse.data || []).map((item: any) => ({
        categoryName: item.categoryName || item.CATEGORYNAME || item.name || '未分类',
        amount: parseFloat(item.amount || item.AMOUNT || 0),
        count: parseInt(item.count || item.COUNT || 0)
      }))

      // 更新分类数据
      categoryData.value = categoryResult
        .filter(item => item.amount > 0) // 只显示有金额的分类
        .map(item => ({
          name: item.categoryName,
          value: item.amount
        }))

      // 数据更新后，确保图表重新渲染
      await nextTick()
    } else {
      message.error(categoryResponse.message || t('dashboard.fetchCategoryFailed'))
    }
  } catch (error) {
    console.error('加载分类数据失败：', error)
    message.error('加载分类数据失败')
  } finally {
    categoryChartLoading.value = false
  }
}

// 加载年度月度统计数据
const loadYearlyData = async () => {
  try {
    yearlyChartLoading.value = true

    const year = selectedYear.value

    const yearlyResponse = await BillApi.getYearlyMonthlyStatistics(year)

    if (yearlyResponse.code === 200 || yearlyResponse.code === 0) {
      // 处理年度数据 - bill_month 格式为 "202601"
      const result = (yearlyResponse.data || []).map((item: any) => ({
        month: item.bill_month || item.BILL_MONTH || '',
        income: parseFloat(item.income || item.INCOME || 0),
        expense: parseFloat(item.expense || item.EXPENSE || 0)
      }))

      // 创建月份映射 - 从 "202601" 提取月份 1
      const monthlyMap = new Map<number, { income: number; expense: number }>()
      result.forEach(item => {
        const monthNum = parseInt(item.month.substring(4, 6))
        monthlyMap.set(monthNum, { income: item.income, expense: item.expense })
      })

      // 确保包含12个月的数据，缺失的月份用0填充
      yearlyData.value = Array.from({ length: 12 }, (_, i) => {
        const monthNum = i + 1
        const data = monthlyMap.get(monthNum) || { income: 0, expense: 0 }
        return {
          month: monthNum,
          income: data.income,
          expense: data.expense
        }
      })

      await nextTick()
    } else {
      message.error(yearlyResponse.message || t('dashboard.fetchYearlyFailed'))
    }
  } catch (error) {
    console.error('加载年度数据失败：', error)
    message.error(t('dashboard.loadYearlyFailed'))
  } finally {
    yearlyChartLoading.value = false
  }
}

onMounted(async () => {
  // 并发加载数据
  await Promise.all([
    loadExpenseStats(),
    loadChartData(),
    loadYearlyData()
  ])
})
</script>

<style scoped>
.page-header {
  margin-bottom: 20px;
}

.page-header h2 {
  margin: 0 0 4px;
  font-size: 22px;
  font-weight: 700;
  color: var(--text-1);
}

.page-header p {
  margin: 0;
  color: var(--text-3);
  font-size: 13px;
}

.stats-row {
  margin-bottom: 20px;
}

.charts-row {
  margin-bottom: 20px;
}

.chart-card {
  height: 100%;
}

.month-picker,
.year-picker {
  width: 110px;
}

/* 分类数据容器样式 */
.category-data-container {
  height: 300px;
  overflow-y: auto;
  padding: 10px 0;
}

/* 总支出统计样式 */
.category-total-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 8px 0;
  font-size: 13px;
  font-weight: 600;
  border-bottom: 2px solid var(--border);
  margin-bottom: 8px;
}

.category-total-label {
  color: var(--text-1);
}

.category-total-amount {
  color: var(--expense);
}

/* 分类支出数据样式 */
.category-data-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 6px 0;
  font-size: 12px;
  border-bottom: 1px dashed var(--border);
}

.category-data-item:last-child {
  border-bottom: none;
}

.category-name {
  color: var(--text-2);
  max-width: 70%;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.category-amount {
  color: var(--expense);
  font-weight: 500;
  flex-shrink: 0;
}

@media (max-width: 768px) {
  .category-data-container {
    height: auto;
    max-height: 150px;
  }
}
</style>
