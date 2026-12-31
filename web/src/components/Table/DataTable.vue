<template>
  <div class="data-table">
    <!-- 搜索和操作区域 -->
    <div v-if="showSearch || showActions" class="table-header">
      <div class="search-area">
        <n-input-group v-if="showSearch" class="search-group">
          <n-input
            v-model:value="searchValue"
            :placeholder="searchPlaceholder ?? $t('common.searchPlaceholder')"
            clearable
            @keydown.enter="handleSearch"
          />
          <n-button type="primary" ghost @click="handleSearch">
            {{ $t('common.search') }}
          </n-button>
        </n-input-group>
      </div>
      <div class="action-area">
        <slot name="actions" :selected-rows="selectedRows" />
      </div>
    </div>

    <!-- 表格 -->
    <n-data-table
      :columns="naiveColumns"
      :data="dataSource"
      :loading="loading"
      :pagination="paginationProps"
      :row-key="(row: any) => row[rowKey]"
      :checked-row-keys="checkedRowKeys"
      :scroll-x="scrollX"
      remote
      class="table-body"
      @update:checked-row-keys="handleCheckedChange"
      @update:sorter="handleSorterChange"
    />
  </div>
</template>

<script setup lang="ts">
import { ref, computed, useSlots, h } from 'vue'
import { useI18n } from 'vue-i18n'
import { NButton, NPopconfirm, NSpace } from 'naive-ui'

interface ColumnDef {
  title: string
  dataIndex?: string
  key?: string
  width?: number
  ellipsis?: boolean
  sorter?: boolean
  align?: string
}

interface Props {
  columns: ColumnDef[]
  dataSource?: any[]
  loading?: boolean
  showSearch?: boolean
  searchPlaceholder?: string
  showActions?: boolean
  actionWidth?: number
  selectable?: boolean
  rowKey?: string
  pagination?: false | { current?: number; pageSize?: number; total?: number }
  scroll?: { x?: number }
}

const props = withDefaults(defineProps<Props>(), {
  dataSource: () => [],
  loading: false,
  showSearch: true,
  searchPlaceholder: undefined,
  showActions: true,
  actionWidth: 140,
  selectable: true,
  rowKey: 'id',
  pagination: false,
  scroll: undefined
})

const { t } = useI18n()

const emit = defineEmits<{
  search: [keyword: string]
  change: [pagination: any, filters: any, sorter: any]
  edit: [record: any]
  delete: [record: any]
  selectionChange: [selectedRowKeys: (string | number)[], selectedRows: any[]]
}>()

const slots = useSlots()

const searchValue = ref('')
const checkedRowKeys = ref<(string | number)[]>([])
const selectedRows = ref<any[]>([])
const currentSorter = ref<any>(null)

const colKeyOf = (col: ColumnDef) => col.key ?? col.dataIndex ?? ''

const naiveColumns = computed(() => {
  const cols: any[] = []
  if (props.selectable) {
    cols.push({ type: 'selection' })
  }
  for (const col of props.columns) {
    const key = colKeyOf(col)
    cols.push({
      title: col.title,
      key,
      width: col.width,
      align: col.align,
      sorter: col.sorter ? true : undefined,
      ellipsis: col.ellipsis ? { tooltip: true } : undefined,
      render: (row: any, index: number) => {
        const slot = slots[key]
        if (slot) {
          return slot({ record: row, value: row[col.dataIndex ?? key], index })
        }
        return row[col.dataIndex ?? key] ?? ''
      }
    })
  }
  if (props.showActions && !props.columns.find(col => colKeyOf(col) === 'action')) {
    cols.push({
      title: t('common.action'),
      key: 'action',
      width: props.actionWidth,
      fixed: 'right',
      render: (row: any, index: number) => {
        const slot = slots.action
        if (slot) {
          return slot({ record: row, index })
        }
        return h(NSpace, {}, {
          default: () => [
            h(NButton, {
              text: true,
              type: 'primary',
              size: 'small',
              onClick: () => emit('edit', row)
            }, { default: () => '编辑' }),
            h(NPopconfirm, {
              onPositiveClick: () => emit('delete', row)
            }, {
              trigger: () => h(NButton, { text: true, type: 'error', size: 'small' }, { default: () => t('common.delete') }),
              default: () => t('common.deleteConfirmTip')
            })
          ]
        })
      }
    })
  }
  return cols
})

const paginationProps = computed(() => {
  if (props.pagination === false) return false
  return {
    page: Number(props.pagination?.current) || 1,
    pageSize: Number(props.pagination?.pageSize) || 20,
    itemCount: Number(props.pagination?.total) || 0,
    showSizePicker: true,
    pageSizes: [10, 20, 50, 100, 200],
    prefix: ({ itemCount }: { itemCount: number }) => t('common.totalItems', { n: itemCount }),
    onChange: (page: number) => {
      emit('change', { current: page, pageSize: paginationPageSize() }, {}, currentSorter.value)
    },
    'onUpdate:pageSize': (pageSize: number) => {
      emit('change', { current: 1, pageSize }, {}, currentSorter.value)
    }
  }
})

const paginationPageSize = () => Number(props.pagination?.pageSize) || 20

const handleSearch = () => {
  emit('search', searchValue.value)
}

const handleCheckedChange = (keys: (string | number)[]) => {
  checkedRowKeys.value = keys
  selectedRows.value = props.dataSource.filter(row => keys.includes(row[props.rowKey]))
  emit('selectionChange', keys, selectedRows.value)
}

const handleSorterChange = (options: any) => {
  currentSorter.value = options.order
    ? { field: options.columnKey, order: options.order }
    : { field: null, sortOrder: null, order: null }
  emit('change', { current: props.pagination?.current ?? 1, pageSize: paginationPageSize() }, {}, currentSorter.value)
}

defineExpose({
  selectedRowKeys: checkedRowKeys,
  selectedRows
})
</script>

<style scoped>
.data-table {
  background: var(--bg-surface);
  padding: 16px 20px 20px;
  border-radius: 14px;
  border: 1px solid var(--border);
  box-shadow: var(--shadow-sm);
}

.table-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 16px;
  gap: 12px;
  flex-wrap: wrap;
}

.search-area {
  display: flex;
  align-items: center;
}

.search-group {
  width: 300px;
}

.action-area {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}
</style>
