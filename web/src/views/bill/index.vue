<template>
  <div class="page bill-management">
    <!-- 筛选区域 -->
    <div class="filter-section">
      <n-space :size="16" :wrap="true" align="center">
        <div class="filter-item">
          <label>{{ $t('bill.filterCategory') }}</label>
          <n-select
            v-model:value="selectedCategoryId"
            :options="categoryFilterOptions"
            :placeholder="$t('bill.allCategories')"
            class="filter-category"
            clearable
            filterable
            @update:value="handleCategoryChange"
          />
        </div>

        <div class="filter-item">
          <label>{{ $t('bill.filterType') }}</label>
          <n-select
            v-model:value="selectedTransactionType"
            :options="transactionTypeOptions"
            :placeholder="$t('bill.allTypes')"
            style="width: 120px"
            clearable
            @update:value="handleTransactionTypeChange"
          />
        </div>

        <div class="filter-item">
          <label>{{ $t('bill.filterDateRange') }}</label>
          <n-date-picker
            v-model:formatted-value="dateRange"
            type="daterange"
            value-format="yyyy-MM-dd"
            clearable
            style="width: 260px"
            @update:formatted-value="handleDateRangeChange"
          />
        </div>

        <div class="filter-item">
          <label>{{ $t('bill.filterAmountRange') }}</label>
          <n-input-number
            v-model:value="minAmount"
            :placeholder="$t('bill.minAmount')"
            :min="0"
            :precision="2"
            style="width: 110px"
            clearable
            @update:value="handleAmountChange"
          />
          <span class="range-separator">~</span>
          <n-input-number
            v-model:value="maxAmount"
            :placeholder="$t('bill.maxAmount')"
            :min="0"
            :precision="2"
            style="width: 110px"
            clearable
            @update:value="handleAmountChange"
          />
        </div>
      </n-space>
    </div>

    <DataTable
      :columns="columns"
      :data-source="billStore.bills"
      :loading="billStore.loading"
      :pagination="paginationConfig"
      row-key="billId"
      @search="handleSearch"
      @change="handleTableChange"
      @edit="handleEdit"
      @delete="handleDelete"
      @selection-change="handleSelectionChange"
    >
      <template #actions="{ selectedRows }">
        <n-space>
          <n-button type="primary" @click="handleCreate">
            <template #icon>
              <n-icon><PlusOutlined /></n-icon>
            </template>
            {{ $t('bill.create') }}
          </n-button>
          <n-button
            v-if="hasActiveFilters"
            @click="handleResetFilters"
          >
            <template #icon>
              <n-icon><ReloadOutlined /></n-icon>
            </template>
            {{ $t('bill.resetFilters') }}
          </n-button>
          <n-button
            v-if="selectedRows.length > 0"
            type="error"
            secondary
            @click="handleBatchDelete(selectedRows)"
          >
            {{ $t('bill.batchDelete', { n: selectedRows.length }) }}
          </n-button>
          <n-button @click="handleExport">
            <template #icon>
              <n-icon><ExportOutlined /></n-icon>
            </template>
            {{ $t('bill.export') }}
          </n-button>
        </n-space>
      </template>

      <template #transactionType="{ value }">
        <n-tag :type="value === 'INCOME' ? 'success' : 'error'" size="small" round :bordered="false">
          {{ value === 'INCOME' ? $t('common.income') : $t('common.expense') }}
        </n-tag>
      </template>

      <template #amount="{ value, record }">
        <span :class="['amount-text', record.transactionType === 'INCOME' ? 'income' : 'expense']">
          {{ record.transactionType === 'INCOME' ? '+' : '-' }}¥{{ value }}
        </span>
      </template>

      <template #billDate="{ value }">
        {{ formatDate(value) }}
      </template>

      <template #crTime="{ value }">
        {{ formatDateTime(value) }}
      </template>
    </DataTable>

    <!-- 编辑弹窗 -->
    <n-modal
      v-model:show="editModalVisible"
      :title="editMode === 'create' ? t('bill.createTitle') : t('bill.editTitle')"
      preset="card"
      class="form-modal"
      :bordered="false"
    >
      <BaseForm
        ref="formRef"
        :form="formData"
        :rules="formRules"
        :loading="saving"
        :show-buttons="false"
      >
        <n-form-item :label="$t('bill.date')" path="billDate">
          <n-date-picker
            v-model:formatted-value="formData.billDate"
            type="date"
            value-format="yyyy-MM-dd"
            class="full-width"
            clearable
          />
        </n-form-item>

        <n-form-item :label="$t('bill.type')" path="transactionType">
          <n-radio-group v-model:value="formData.transactionType">
            <n-radio-button value="EXPENSE">{{ $t("common.expense") }}</n-radio-button>
            <n-radio-button value="INCOME">{{ $t("common.income") }}</n-radio-button>
          </n-radio-group>
        </n-form-item>

        <n-form-item :label="$t('bill.amount')" path="amount">
          <n-input-number
            v-model:value="formData.amount"
            :min="0"
            :precision="2"
            class="full-width"
            :placeholder="$t('bill.amountPlaceholder')"
          />
        </n-form-item>

        <n-form-item :label="$t('bill.category')" path="categoryId">
          <n-select
            v-model:value="formData.categoryId"
            :options="categoryOptions"
            :placeholder="$t('bill.selectCategory')"
            filterable
          />
        </n-form-item>

        <n-form-item :label="$t('bill.account')" path="accountId">
          <n-select
            v-model:value="formData.accountId"
            :options="accountOptions"
            :placeholder="$t('bill.selectAccount')"
          />
        </n-form-item>

        <n-form-item :label="$t('bill.note')" path="note">
          <n-input
            v-model:value="formData.note"
            type="textarea"
            :placeholder="$t('bill.notePlaceholder')"
            :autos="{ minRows: 3, maxRows: 5 }"
          />
        </n-form-item>
      </BaseForm>

      <template #footer>
        <n-space justify="end">
          <n-button @click="handleCancel">{{ $t('common.cancel') }}</n-button>
          <n-button type="primary" :loading="saving" @click="handleSave">{{ $t('common.save') }}</n-button>
        </n-space>
      </template>
    </n-modal>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed, onMounted } from 'vue'
import { message, dialog } from '@/utils/naive'
import { useI18n } from 'vue-i18n'
import { PlusOutlined, ExportOutlined, ReloadOutlined } from '@ant-design/icons-vue'
import dayjs from 'dayjs'

import { DataTable, BaseForm } from '@/components'
import { useBillStore, useCategoryStore, useAccountStore } from '@/stores'
import type { Bill, CreateBillDto, UpdateBillDto } from '@/types'

const { t } = useI18n()
const billStore = useBillStore()
const categoryStore = useCategoryStore()
const accountStore = useAccountStore()

// 表格配置
const columns = computed(() => [
  {
    title: t('bill.colDate'),
    dataIndex: 'billDate',
    key: 'billDate',
    sorter: true
  },
  {
    title: t('bill.colNote'),
    dataIndex: 'note',
    key: 'note',
    ellipsis: true
  },
  {
    title: t('bill.colAmount'),
    dataIndex: 'amount',
    key: 'amount',
    sorter: true
  },
  {
    title: t('bill.colCategory'),
    dataIndex: 'categoryName',
    key: 'categoryName'
  },
  {
    title: t('bill.colType'),
    dataIndex: 'transactionType',
    key: 'transactionType'
  },
  {
    title: t('bill.colCreateTime'),
    dataIndex: 'crTime',
    key: 'crTime',
    width: 170
  }
])

// 响应式数据
const editModalVisible = ref(false)
const editMode = ref<'create' | 'edit'>('create')
const currentRecord = ref<Bill | null>(null)
const saving = ref(false)
const formRef = ref()
const selectedCategoryId = ref<number | undefined>()
const selectedTransactionType = ref<'INCOME' | 'EXPENSE' | undefined>()
const dateRange = ref<[string, string] | null>(null)
const minAmount = ref<number | undefined>()
const maxAmount = ref<number | undefined>()

const formData = reactive({
  billDate: null as string | null,
  transactionType: 'EXPENSE',
  amount: undefined as number | undefined,
  categoryId: undefined as number | undefined,
  accountId: undefined as number | undefined,
  note: ''
})

const formRules = {
  billDate: [{ required: true, message: t('bill.dateRequired') }],
  transactionType: [{ required: true, message: t('bill.typeRequired') }],
  amount: [{ required: true, message: t('bill.amountRequired'), type: 'number' }],
  categoryId: [{ required: true, message: t('bill.categoryRequired') }],
  accountId: [{ required: true, message: t('bill.accountRequired') }]
}

// 计算属性
const paginationConfig = computed(() => ({
  current: billStore.pagination.current,
  pageSize: billStore.pagination.pageSize,
  total: billStore.pagination.total
}))

const hasActiveFilters = computed(() => {
  return selectedCategoryId.value !== undefined ||
         selectedTransactionType.value !== undefined ||
         dateRange.value !== null ||
         minAmount.value !== undefined ||
         maxAmount.value !== undefined
})

const categoryFilterOptions = computed(() => [
  { label: t('bill.uncategorized'), value: -1 },
  ...categoryStore.categories.map(c => ({ label: c.categoryName, value: c.categoryId }))
])

const categoryOptions = computed(() =>
  categoryStore.categories.map(c => ({ label: c.categoryName, value: c.categoryId }))
)

const accountOptions = computed(() =>
  accountStore.accounts.map(a => ({ label: a.accountName, value: a.accountId }))
)

const transactionTypeOptions = computed(() => [
  { label: t('common.expense'), value: 'EXPENSE' },
  { label: t('common.income'), value: 'INCOME' }
])

// 方法
const formatDate = (date: string) => {
  if (!date) return ''
  if (typeof date === 'string' && /^\d{4}-\d{2}-\d{2}$/.test(date)) {
    return date
  }
  if (typeof date === 'string' && date.includes('T')) {
    return date.split('T')[0]
  }
  try {
    return dayjs(date).format('YYYY-MM-DD')
  } catch (error) {
    return date
  }
}

const formatDateTime = (datetime: string) => {
  if (!datetime) return ''
  if (/^\d{4}-\d{2}-\d{2} \d{2}:\d{2}:\d{2}$/.test(datetime)) {
    return datetime
  }
  return dayjs(datetime).format('YYYY-MM-DD HH:mm:ss')
}

const handleSearch = (keyword: string) => {
  billStore.setFilters({ keyword })
  billStore.fetchBills()
}

const handleCategoryChange = (value: number | undefined) => {
  // -1 表示筛选未分类，undefined 表示不筛选（显示所有）
  // 直接传递 value 给后端，后端会处理 -1 的情况
  billStore.setFilters({ categoryId: value })
  billStore.setPagination(1, billStore.pagination.pageSize) // 重置到第一页
  billStore.fetchBills()
}

const handleTransactionTypeChange = (value: 'INCOME' | 'EXPENSE' | undefined) => {
  billStore.setFilters({ transactionType: value })
  billStore.setPagination(1, billStore.pagination.pageSize) // 重置到第一页
  billStore.fetchBills()
}

const handleDateRangeChange = (dates: [string, string] | null) => {
  if (dates && dates.length === 2) {
    billStore.setFilters({
      startDate: dates[0],
      endDate: dates[1]
    })
  } else {
    // 清空日期范围
    billStore.setFilters({
      startDate: undefined,
      endDate: undefined
    })
  }
  billStore.setPagination(1, billStore.pagination.pageSize) // 重置到第一页
  billStore.fetchBills()
}

const handleAmountChange = () => {
  billStore.setFilters({
    minAmount: minAmount.value ?? undefined,
    maxAmount: maxAmount.value ?? undefined
  })
  billStore.setPagination(1, billStore.pagination.pageSize) // 重置到第一页
  billStore.fetchBills()
}

// 重置筛选条件
const resetFilters = () => {
  // 重置本地筛选状态
  selectedCategoryId.value = undefined
  selectedTransactionType.value = undefined
  dateRange.value = null
  minAmount.value = undefined
  maxAmount.value = undefined

  // 重置 store 中的筛选条件
  billStore.resetFilters()
}

const handleResetFilters = async () => {
  resetFilters()
  await billStore.fetchBills()
  message.success(t('bill.filtersReset'))
}

const handleTableChange = (pagination: any, filters: any, sorter: any) => {
  billStore.setPagination(pagination.current, pagination.pageSize)

  // 处理排序
  if (sorter && sorter.field) {
    const sortField = sorter.field
    const sortOrder = sorter.order === 'ascend' ? 'asc' : sorter.order === 'descend' ? 'desc' : null
    billStore.setSort({ sortField, sortOrder })
  } else {
    billStore.setSort({ sortField: null, sortOrder: null })
  }

  billStore.fetchBills()
}

const handleCreate = () => {
  editMode.value = 'create'
  currentRecord.value = null
  resetForm()
  editModalVisible.value = true
}

const handleEdit = (record: Bill) => {
  editMode.value = 'edit'
  currentRecord.value = record
  formData.billDate = formatDate(record.billDate)
  formData.transactionType = record.transactionType
  formData.amount = record.amount
  formData.categoryId = record.categoryId
  formData.accountId = record.accountId
  formData.note = record.note || ''
  editModalVisible.value = true
}

const handleDelete = async (record: Bill) => {
  await billStore.deleteBill(record.billId)
}

const handleBatchDelete = (rows: Bill[]) => {
  dialog.warning({
    title: t('bill.batchDeleteTitle'),
    content: t('bill.batchDeleteContent', { n: rows.length }),
    positiveText: t('common.delete'),
    negativeText: t('common.cancel'),
    onPositiveClick: async () => {
      const ids = rows.map(row => row.billId)
      await billStore.batchDeleteBills(ids)
    }
  })
}

const handleSave = async () => {
  try {
    await formRef.value?.validate()
  } catch (error) {
    return
  }

  if (!formData.billDate || formData.amount === undefined ||
      formData.categoryId === undefined || formData.accountId === undefined) {
    message.error(t('bill.fillRequired'))
    return
  }

  saving.value = true
  try {
    const data = {
      billDate: formData.billDate,
      transactionType: formData.transactionType,
      amount: formData.amount,
      categoryId: formData.categoryId,
      accountId: formData.accountId,
      note: formData.note
    }

    if (editMode.value === 'create') {
      await billStore.createBill(data as CreateBillDto)
    } else {
      await billStore.updateBill(currentRecord.value!.billId, data as UpdateBillDto)
    }

    editModalVisible.value = false
    resetForm()
  } catch (error) {
    console.error('保存失败:', error)
  } finally {
    saving.value = false
  }
}

const handleCancel = () => {
  editModalVisible.value = false
  resetForm()
}

const handleExport = () => {
  message.info(t('bill.exportWip'))
}

const resetForm = () => {
  formData.billDate = null
  formData.transactionType = 'EXPENSE'
  formData.amount = undefined
  formData.categoryId = undefined
  formData.accountId = undefined
  formData.note = ''
  formRef.value?.resetFields()
}

// 生命周期
onMounted(async () => {
  // 重置筛选条件
  resetFilters()

  await Promise.all([
    billStore.fetchBills(),
    categoryStore.fetchAllCategories(),
    accountStore.fetchAllAccounts()
  ])
})
</script>

<style scoped>
.filter-section {
  background: var(--bg-surface);
  padding: 14px 20px;
  border-radius: 14px;
  border: 1px solid var(--border);
  box-shadow: var(--shadow-sm);
  margin-bottom: 16px;
}

.filter-item {
  display: flex;
  align-items: center;
  gap: 8px;
}

.filter-item label {
  font-weight: 500;
  color: var(--text-2);
  white-space: nowrap;
  font-size: 13px;
}

.filter-category {
  width: 180px;
}

.range-separator {
  padding: 0 2px;
  color: var(--text-3);
}

.income {
  color: var(--income);
}

.expense {
  color: var(--expense);
}

.full-width {
  width: 100%;
}
</style>
