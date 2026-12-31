<template>
  <div class="page trash-management">
    <div class="header-section">
      <h2>{{ $t('trash.title') }}</h2>
      <p class="hint">{{ $t('trash.hint') }}</p>
    </div>

    <DataTable
      :columns="columns"
      :data-source="trashBills"
      :loading="loading"
      :pagination="paginationConfig"
      row-key="billId"
      :show-search="false"
      @change="handleTableChange"
    >
      <template #actions="{ selectedRows }">
        <n-space>
          <n-button
            v-if="selectedRows.length > 0"
            type="primary"
            @click="handleBatchRestore(selectedRows)"
          >
            {{ $t('trash.restoreSelected', { n: selectedRows.length }) }}
          </n-button>
          <n-button
            v-if="selectedRows.length > 0"
            type="error"
            secondary
            @click="handleBatchPermanentDelete(selectedRows)"
          >
            {{ $t('trash.permanentDeleteSelected', { n: selectedRows.length }) }}
          </n-button>
          <n-button
            v-if="trashBills.length > 0"
            type="error"
            secondary
            @click="handleEmptyTrash"
          >
            {{ $t('trash.emptyTrash') }}
          </n-button>
        </n-space>
      </template>

      <template #mdTime="{ value }">
        {{ formatDateTime(value) }}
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

      <template #action="{ record }">
        <n-space :size="12" :wrap="false">
          <n-button text type="primary" size="small" @click="handleRestore(record)">
            {{ $t('trash.restore') }}
          </n-button>
          <n-popconfirm @positive-click="handlePermanentDelete(record)">
            <template #trigger>
              <n-button text type="error" size="small">
                {{ $t('trash.permanentDelete') }}
              </n-button>
            </template>
            {{ $t('trash.permanentDeleteTip') }}
          </n-popconfirm>
        </n-space>
      </template>
    </DataTable>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { message, dialog } from '@/utils/naive'
import { useI18n } from 'vue-i18n'
import dayjs from 'dayjs'

import { DataTable } from '@/components'
import { BillApi } from '@/api'
import type { Bill, PageResult } from '@/types'

const { t } = useI18n()
const trashBills = ref<Bill[]>([])
const loading = ref(false)
const pagination = ref({
  current: 1,
  pageSize: 20,
  total: 0
})

const columns = computed(() => [
  {
    title: t('trash.colDeleteTime'),
    dataIndex: 'mdTime',
    key: 'mdTime',
    width: 180
  },
  {
    title: t('bill.colDate'),
    dataIndex: 'billDate',
    key: 'billDate',
    width: 120
  },
  {
    title: t('bill.colNote'),
    dataIndex: 'note',
    key: 'note',
    ellipsis: true,
    width: 150
  },
  {
    title: t('bill.colAmount'),
    dataIndex: 'amount',
    key: 'amount',
    width: 100
  },
  {
    title: t('bill.colCategory'),
    dataIndex: 'categoryName',
    key: 'categoryName',
    width: 100
  },
  {
    title: t('bill.colType'),
    dataIndex: 'transactionType',
    key: 'transactionType',
    width: 80
  }
])

const paginationConfig = computed(() => ({
  current: pagination.value.current,
  pageSize: pagination.value.pageSize,
  total: pagination.value.total
}))

const formatDate = (date: string) => {
  if (!date) return ''
  if (typeof date === 'string' && /^\d{4}-\d{2}-\d{2}$/.test(date)) {
    return date
  }
  return dayjs(date).format('YYYY-MM-DD')
}

const formatDateTime = (datetime: string) => {
  if (!datetime) return ''
  return dayjs(datetime).format('YYYY-MM-DD HH:mm')
}

const fetchTrashBills = async () => {
  try {
    loading.value = true
    const response = await BillApi.getTrashBills({
      current: pagination.value.current,
      size: pagination.value.pageSize
    })

    if (response.code === 200 || response.code === 0) {
      const pageData = response.data as PageResult<Bill>
      trashBills.value = pageData.records
      pagination.value.total = Number(pageData.total)
    } else {
      message.error(response.message || t('trash.fetchFailed'))
    }
  } catch (error) {
    console.error('Failed to fetch trash bills:', error)
    message.error(t('trash.fetchFailed'))
  } finally {
    loading.value = false
  }
}

const handleTableChange = (pag: any) => {
  pagination.value.current = pag.current
  pagination.value.pageSize = pag.pageSize
  fetchTrashBills()
}

const handleRestore = async (record: Bill) => {
  try {
    loading.value = true
    const response = await BillApi.restoreBill(record.billId)
    if (response.code === 200 || response.code === 0) {
      message.success(t('trash.restoreSuccess'))
      await fetchTrashBills()
    } else {
      message.error(response.message || t('trash.restoreFailed'))
    }
  } catch (error) {
    console.error('Failed to restore bill:', error)
    message.error(t('trash.restoreFailed'))
  } finally {
    loading.value = false
  }
}

const handlePermanentDelete = async (record: Bill) => {
  try {
    loading.value = true
    const response = await BillApi.permanentDeleteBill(record.billId)
    if (response.code === 200 || response.code === 0) {
      message.success(t('trash.permanentDeleteSuccess'))
      await fetchTrashBills()
    } else {
      message.error(response.message || t('trash.permanentDeleteFailed'))
    }
  } catch (error) {
    console.error('Failed to permanent delete bill:', error)
    message.error(t('trash.permanentDeleteFailed'))
  } finally {
    loading.value = false
  }
}

const handleBatchRestore = async (rows: Bill[]) => {
  dialog.warning({
    title: t('trash.batchRestoreTitle'),
    content: t('trash.batchRestoreContent', { n: rows.length }),
    positiveText: t('trash.batchRestorePositive'),
    negativeText: t('common.cancel'),
    onPositiveClick: async () => {
      try {
        loading.value = true
        const ids = rows.map(row => row.billId)
        const response = await BillApi.batchRestoreBills(ids)
        if (response.code === 200 || response.code === 0) {
          message.success(t('trash.batchRestoreSuccess', { n: ids.length }))
          await fetchTrashBills()
        } else {
          message.error(response.message || t('trash.batchRestoreFailed'))
        }
      } catch (error) {
        console.error('Failed to batch restore bills:', error)
        message.error(t('trash.batchRestoreFailed'))
      } finally {
        loading.value = false
      }
    }
  })
}

const handleBatchPermanentDelete = (rows: Bill[]) => {
  dialog.error({
    title: t('trash.batchDeleteTitle'),
    content: t('trash.batchDeleteContent', { n: rows.length }),
    positiveText: t('trash.batchDeletePositive'),
    negativeText: t('common.cancel'),
    onPositiveClick: async () => {
      try {
        loading.value = true
        const ids = rows.map(row => row.billId)
        const response = await BillApi.batchPermanentDeleteBills(ids)
        if (response.code === 200 || response.code === 0) {
          message.success(t('trash.batchDeleteSuccess', { n: ids.length }))
          await fetchTrashBills()
        } else {
          message.error(response.message || t('trash.batchDeleteFailed'))
        }
      } catch (error) {
        console.error('Failed to batch permanent delete bills:', error)
        message.error(t('trash.batchDeleteFailed'))
      } finally {
        loading.value = false
      }
    }
  })
}

const handleEmptyTrash = () => {
  dialog.error({
    title: t('trash.emptyTitle'),
    content: t('trash.emptyContent'),
    positiveText: t('trash.emptyPositive'),
    negativeText: t('common.cancel'),
    onPositiveClick: async () => {
      try {
        loading.value = true
        // 获取所有回收站账单的ID
        const allIds = trashBills.value.map(bill => bill.billId)
        if (allIds.length === 0) {
          message.info(t('trash.emptyAlready'))
          return
        }
        const response = await BillApi.batchPermanentDeleteBills(allIds)
        if (response.code === 200 || response.code === 0) {
          message.success(t('trash.emptySuccess'))
          await fetchTrashBills()
        } else {
          message.error(response.message || t('trash.emptyFailed'))
        }
      } catch (error) {
        console.error('Failed to empty trash:', error)
        message.error(t('trash.emptyFailed'))
      } finally {
        loading.value = false
      }
    }
  })
}

onMounted(() => {
  fetchTrashBills()
})
</script>

<style scoped>
.header-section {
  margin-bottom: 20px;
}

.header-section h2 {
  margin: 0 0 6px;
  font-size: 20px;
  font-weight: 700;
  color: var(--text-1);
}

.hint {
  margin: 0;
  color: var(--text-3);
  font-size: 13px;
}

.income {
  color: var(--income);
}

.expense {
  color: var(--expense);
}
</style>
