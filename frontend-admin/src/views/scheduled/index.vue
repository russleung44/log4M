<template>
  <div class="page scheduled-management">
    <DataTable
      :columns="columns"
      :data-source="scheduledBillStore.scheduledBills"
      :loading="scheduledBillStore.loading"
      :pagination="paginationConfig"
      row-key="scheduledBillId"
      :selectable="false"
      :scroll="{ x: 1200 }"
      @search="handleSearch"
      @change="handleTableChange"
      @edit="handleEdit"
      @delete="handleDelete"
    >
      <template #actions>
        <n-button type="primary" @click="handleCreate">
          <template #icon>
            <n-icon><PlusOutlined /></n-icon>
          </template>
          {{ $t('scheduled.create') }}
        </n-button>
      </template>

      <template #transactionType="{ value }">
        <n-tag :type="value === 'INCOME' ? 'success' : 'error'" size="small" round :bordered="false">
          {{ value === 'INCOME' ? $t('common.income') : $t('common.expense') }}
        </n-tag>
      </template>

      <template #amount="{ value }">
        <span class="amount-text">¥{{ value }}</span>
      </template>

      <template #categoryId="{ record }">
        {{ categoryName(record.categoryId) }}
      </template>

      <template #frequency="{ record }">
        <n-tag size="small" :bordered="false">{{ frequencyText(record) }}</n-tag>
      </template>

      <template #nextExecuteDate="{ value, record }">
        <span v-if="record.enabled">{{ value || '-' }}</span>
        <span v-else class="muted-text">{{ $t('common.disabled') }}</span>
      </template>

      <template #enabled="{ record }">
        <n-switch
          :value="record.enabled"
          size="small"
          @update:value="handleToggle(record)"
        />
      </template>

      <template #action="{ record }">
        <n-space :size="12" :wrap="false">
          <n-button text type="primary" size="small" @click="handleEdit(record)">
            {{ $t('common.edit') }}
          </n-button>
          <n-button text type="info" size="small" @click="handleExecute(record)">
            {{ $t('scheduled.executeNow') }}
          </n-button>
          <n-popconfirm @positive-click="scheduledBillStore.deleteScheduledBill(record.scheduledBillId)">
            <template #trigger>
              <n-button text type="error" size="small">
                {{ $t('common.delete') }}
              </n-button>
            </template>
            {{ $t('common.deleteConfirmTip') }}
          </n-popconfirm>
        </n-space>
      </template>
    </DataTable>

    <!-- 编辑弹窗 -->
    <n-modal
      v-model:show="editModalVisible"
      :title="editMode === 'create' ? t('scheduled.createTitle') : t('scheduled.editTitle')"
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
        <n-form-item :label="$t('scheduled.name')" path="name">
          <n-input
            v-model:value="formData.name"
            :placeholder="$t('scheduled.namePlaceholder')"
          />
        </n-form-item>

        <n-form-item :label="$t('scheduled.type')" path="transactionType">
          <n-radio-group v-model:value="formData.transactionType">
            <n-radio-button value="EXPENSE">{{ $t("common.expense") }}</n-radio-button>
            <n-radio-button value="INCOME">{{ $t("common.income") }}</n-radio-button>
          </n-radio-group>
        </n-form-item>

        <n-form-item :label="$t('scheduled.amount')" path="amount">
          <n-input-number
            v-model:value="formData.amount"
            :min="0.01"
            :precision="2"
            class="full-width"
            :placeholder="$t('scheduled.amountPlaceholder')"
          />
        </n-form-item>

        <n-form-item :label="$t('scheduled.category')" path="categoryId">
          <n-select
            v-model:value="formData.categoryId"
            :options="categoryOptions"
            :placeholder="$t('scheduled.categoryPlaceholder')"
            filterable
          />
        </n-form-item>

        <n-form-item :label="$t('scheduled.account')" path="accountId">
          <n-select
            v-model:value="formData.accountId"
            :options="accountOptions"
            :placeholder="$t('scheduled.accountPlaceholder')"
            clearable
          />
        </n-form-item>

        <n-form-item :label="$t('scheduled.note')" path="note">
          <n-input
            v-model:value="formData.note"
            type="textarea"
            :placeholder="$t('scheduled.notePlaceholder')"
            :autos="{ minRows: 2, maxRows: 4 }"
          />
        </n-form-item>

        <n-form-item :label="$t('scheduled.frequency')" path="frequencyType">
          <n-radio-group v-model:value="formData.frequencyType">
            <n-radio-button value="DAILY">每天</n-radio-button>
            <n-radio-button value="WORKDAYS">工作日</n-radio-button>
            <n-radio-button value="WEEKLY">每周</n-radio-button>
            <n-radio-button value="MONTHLY">每月</n-radio-button>
          </n-radio-group>
        </n-form-item>

        <n-form-item v-if="formData.frequencyType === 'WEEKLY'" :label="$t('scheduled.weekdayLabel')" path="dayOfWeek">
          <n-select v-model:value="formData.dayOfWeek" :options="weekdayOptions" :placeholder="$t('scheduled.weekdayPlaceholder')" />
        </n-form-item>

        <n-form-item
          v-if="formData.frequencyType === 'MONTHLY'"
          :label="$t('scheduled.monthDayLabel')"
          path="dayOfMonth"
        >
          <n-select v-model:value="formData.dayOfMonth" :options="monthDayOptions" :placeholder="$t('scheduled.monthDayPlaceholder')" />
          <template #feedback>
            <span class="field-tip">{{ $t('scheduled.monthEndTip') }}</span>
          </template>
        </n-form-item>

        <n-form-item :label="$t('scheduled.time')" path="executeTime">
          <n-time-picker
            v-model:formatted-value="formData.executeTime"
            value-format="HH:mm"
            class="full-width"
            :placeholder="$t('scheduled.timePlaceholder')"
            :allow-input="true"
          />
        </n-form-item>

        <n-form-item :label="$t('scheduled.enable')" path="enabled">
          <n-switch v-model:value="formData.enabled" />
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
import { PlusOutlined } from '@ant-design/icons-vue'

import { DataTable, BaseForm } from '@/components'
import { useScheduledBillStore, useCategoryStore, useAccountStore } from '@/stores'
import { FrequencyType } from '@/types'
import type { ScheduledBill, SaveScheduledBillDto, TransactionType } from '@/types'

const { t } = useI18n()
const scheduledBillStore = useScheduledBillStore()
const categoryStore = useCategoryStore()
const accountStore = useAccountStore()

const weekdayOptions = computed(() => [
  { value: 1, label: t('scheduled.wd1') },
  { value: 2, label: t('scheduled.wd2') },
  { value: 3, label: t('scheduled.wd3') },
  { value: 4, label: t('scheduled.wd4') },
  { value: 5, label: t('scheduled.wd5') },
  { value: 6, label: t('scheduled.wd6') },
  { value: 7, label: t('scheduled.wd7') }
])

const monthDayOptions = computed(() =>
  Array.from({ length: 31 }, (_, i) => ({ value: i + 1, label: t('scheduled.daySuffix', { n: i + 1 }) }))
)

// 表格配置
const columns = computed(() => [
  {
    title: t('scheduled.colName'),
    dataIndex: 'name',
    key: 'name',
    width: 140,
    ellipsis: true
  },
  {
    title: t('scheduled.colType'),
    dataIndex: 'transactionType',
    key: 'transactionType',
    width: 80
  },
  {
    title: t('scheduled.colAmount'),
    dataIndex: 'amount',
    key: 'amount',
    width: 100
  },
  {
    title: t('scheduled.colCategory'),
    dataIndex: 'categoryId',
    key: 'categoryId',
    width: 100
  },
  {
    title: t('scheduled.colFrequency'),
    key: 'frequency',
    width: 110
  },
  {
    title: t('scheduled.colTime'),
    dataIndex: 'executeTime',
    key: 'executeTime',
    width: 90
  },
  {
    title: t('scheduled.colNext'),
    dataIndex: 'nextExecuteDate',
    key: 'nextExecuteDate',
    width: 110
  },
  {
    title: t('scheduled.colLast'),
    dataIndex: 'lastExecuteDate',
    key: 'lastExecuteDate',
    width: 110
  },
  {
    title: t('scheduled.colStatus'),
    dataIndex: 'enabled',
    key: 'enabled',
    width: 80
  },
  {
    title: t('common.creationTime'),
    dataIndex: 'crTime',
    key: 'crTime',
    width: 160
  }
])

// 响应式数据
const editModalVisible = ref(false)
const editMode = ref<'create' | 'edit'>('create')
const currentRecord = ref<ScheduledBill | null>(null)
const saving = ref(false)
const formRef = ref()

const formData = reactive({
  name: '',
  transactionType: 'EXPENSE' as TransactionType,
  amount: undefined as number | undefined,
  categoryId: undefined as number | undefined,
  accountId: undefined as number | undefined,
  note: '',
  frequencyType: 'DAILY',
  dayOfWeek: undefined as number | undefined,
  dayOfMonth: undefined as number | undefined,
  executeTime: '09:00',
  enabled: true
})

const formRules = {
  name: [
    { required: true, message: t('scheduled.nameRequired') },
    { min: 1, max: 50, message: t('scheduled.nameLength') }
  ],
  transactionType: [{ required: true, message: t('scheduled.typeRequired') }],
  amount: [{ required: true, message: t('scheduled.amountRequired'), type: 'number' }],
  categoryId: [{ required: true, message: t('scheduled.categoryRequired') }],
  frequencyType: [{ required: true, message: t('scheduled.frequencyRequired') }],
  executeTime: [{ required: true, message: t('scheduled.timeRequired') }]
}

// 计算属性
const paginationConfig = computed(() => ({
  current: scheduledBillStore.pagination.current,
  pageSize: scheduledBillStore.pagination.pageSize,
  total: scheduledBillStore.pagination.total
}))

const categoryOptions = computed(() =>
  categoryStore.allCategories.map(c => ({ label: c.categoryName, value: c.categoryId }))
)

const accountOptions = computed(() =>
  accountStore.accounts.map(a => ({ label: a.accountName, value: a.accountId }))
)

// 方法
const categoryName = (categoryId: number) => {
  return categoryStore.allCategories.find(c => c.categoryId === categoryId)?.categoryName || '-'
}

const frequencyText = (record: ScheduledBill) => {
  switch (record.frequencyType) {
    case FrequencyType.DAILY:
      return t('scheduled.freqDaily')
    case FrequencyType.WORKDAYS:
      return t('scheduled.freqWorkdays')
    case FrequencyType.WEEKLY:
      return t('scheduled.weeklyEvery', { day: weekdayOptions.value.find(w => w.value === record.dayOfWeek)?.label ?? '' })
    case FrequencyType.MONTHLY:
      return t('scheduled.freqMonthlyDay', { n: record.dayOfMonth })
    default:
      return '-'
  }
}

const handleSearch = (keyword: string) => {
  scheduledBillStore.setFilters({ keyword })
  scheduledBillStore.fetchScheduledBills()
}

const handleTableChange = (pagination: any) => {
  scheduledBillStore.setPagination(pagination.current, pagination.pageSize)
  scheduledBillStore.fetchScheduledBills()
}

const handleCreate = () => {
  editMode.value = 'create'
  currentRecord.value = null
  resetForm()
  editModalVisible.value = true
}

const handleEdit = (record: ScheduledBill) => {
  editMode.value = 'edit'
  currentRecord.value = record
  formData.name = record.name
  formData.transactionType = record.transactionType
  formData.amount = record.amount
  formData.categoryId = record.categoryId
  formData.accountId = record.accountId || undefined
  formData.note = record.note || ''
  formData.frequencyType = record.frequencyType
  formData.dayOfWeek = record.dayOfWeek || undefined
  formData.dayOfMonth = record.dayOfMonth || undefined
  formData.executeTime = record.executeTime
  formData.enabled = record.enabled
  editModalVisible.value = true
}

const handleDelete = (record: ScheduledBill) => {
  dialog.warning({
    title: t('scheduled.deleteTitle'),
    content: t('scheduled.deleteContent', { name: record.name }),
    positiveText: t('scheduled.deletePositive'),
    negativeText: t('common.cancel'),
    onPositiveClick: async () => {
      await scheduledBillStore.deleteScheduledBill(record.scheduledBillId)
    }
  })
}

const handleToggle = (record: ScheduledBill) => {
  scheduledBillStore.toggleScheduledBill(record.scheduledBillId)
}

const handleExecute = (record: ScheduledBill) => {
  dialog.warning({
    title: t('scheduled.executeTitle'),
    content: t('scheduled.executeContent', { name: record.name }),
    positiveText: t('scheduled.executePositive'),
    negativeText: t('common.cancel'),
    onPositiveClick: async () => {
      await scheduledBillStore.executeScheduledBill(record.scheduledBillId)
    }
  })
}

const handleSave = async () => {
  try {
    await formRef.value?.validate()
  } catch (error) {
    return
  }

  if (formData.categoryId === undefined) {
    message.error(t('scheduled.categoryRequired'))
    return
  }
  if (formData.amount === undefined || formData.amount <= 0) {
    message.error(t('scheduled.amountInvalid'))
    return
  }
  if (formData.frequencyType === 'WEEKLY' && formData.dayOfWeek === undefined) {
    message.error(t('scheduled.weekdayRequired'))
    return
  }
  if (formData.frequencyType === 'MONTHLY' && formData.dayOfMonth === undefined) {
    message.error(t('scheduled.monthDayRequired'))
    return
  }

  saving.value = true
  try {
    const data: SaveScheduledBillDto = {
      name: formData.name,
      transactionType: formData.transactionType,
      amount: formData.amount,
      categoryId: formData.categoryId,
      accountId: formData.accountId,
      note: formData.note,
      frequencyType: formData.frequencyType as FrequencyType,
      dayOfWeek: formData.frequencyType === 'WEEKLY' ? formData.dayOfWeek : undefined,
      dayOfMonth: formData.frequencyType === 'MONTHLY' ? formData.dayOfMonth : undefined,
      executeTime: formData.executeTime,
      enabled: formData.enabled
    }

    if (editMode.value === 'create') {
      await scheduledBillStore.createScheduledBill(data)
    } else {
      await scheduledBillStore.updateScheduledBill(currentRecord.value!.scheduledBillId, data)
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

const resetForm = () => {
  formData.name = ''
  formData.transactionType = 'EXPENSE'
  formData.amount = undefined
  formData.categoryId = undefined
  formData.accountId = undefined
  formData.note = ''
  formData.frequencyType = 'DAILY'
  formData.dayOfWeek = undefined
  formData.dayOfMonth = undefined
  formData.executeTime = '09:00'
  formData.enabled = true
  formRef.value?.resetFields()
}

// 生命周期
onMounted(async () => {
  await Promise.all([
    scheduledBillStore.fetchScheduledBills(),
    categoryStore.fetchAllCategories(),
    accountStore.fetchAccounts({ size: 100 })
  ])
})
</script>

<style scoped>
.muted-text {
  color: var(--text-3);
  font-style: italic;
}

.field-tip {
  color: var(--text-3);
  font-size: 12px;
}

.full-width {
  width: 100%;
}
</style>
