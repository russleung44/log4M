<template>
  <div class="page rule-management">
    <DataTable
      :columns="columns"
      :data-source="ruleStore.rules"
      :loading="ruleStore.loading"
      :pagination="paginationConfig"
      row-key="ruleId"
      :selectable="false"
      @search="handleSearch"
      @change="handleTableChange"
      @edit="handleEdit"
      @delete="handleDelete"
    >
      <template #actions>
        <n-space>
          <n-button type="primary" @click="handleCreate">
            <template #icon>
              <n-icon><PlusOutlined /></n-icon>
            </template>
            {{ $t('rule.create') }}
          </n-button>
          <n-button @click="showTestModal">
            <template #icon>
              <n-icon><ExperimentOutlined /></n-icon>
            </template>
            {{ $t('rule.testRule') }}
          </n-button>
        </n-space>
      </template>

      <template #transactionType="{ value }">
        <n-tag :type="value === 'INCOME' ? 'success' : 'error'" size="small" round :bordered="false">
          {{ value === 'INCOME' ? $t('common.income') : $t('common.expense') }}
        </n-tag>
      </template>

      <template #keywords="{ value }">
        <n-tooltip trigger="hover">
          <template #trigger>
            <span class="keywords-text">{{ value }}</span>
          </template>
          {{ value }}
        </n-tooltip>
      </template>

      <template #amount="{ value }">
        <span v-if="value" class="amount-text">¥{{ value }}</span>
        <span v-else class="no-amount">{{ $t('rule.notSet') }}</span>
      </template>
    </DataTable>

    <!-- 编辑弹窗 -->
    <n-modal
      v-model:show="editModalVisible"
      :title="editMode === 'create' ? t('rule.createTitle') : t('rule.editTitle')"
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
        <n-form-item :label="$t('rule.name')" path="ruleName">
          <n-input
            v-model:value="formData.ruleName"
            :placeholder="$t('rule.namePlaceholder')"
          />
        </n-form-item>

        <n-form-item :label="$t('rule.keywords')" path="keywords">
          <n-input
            v-model:value="formData.keywords"
            type="textarea"
            :placeholder="$t('rule.keywordsPlaceholder')"
            :autos="{ minRows: 3, maxRows: 5 }"
          />
        </n-form-item>

        <n-form-item :label="$t('rule.type')" path="transactionType">
          <n-radio-group v-model:value="formData.transactionType">
            <n-radio-button value="EXPENSE">{{ $t("common.expense") }}</n-radio-button>
            <n-radio-button value="INCOME">{{ $t("common.income") }}</n-radio-button>
          </n-radio-group>
        </n-form-item>

        <n-form-item :label="$t('rule.category')" path="categoryId">
          <n-select
            v-model:value="formData.categoryId"
            :options="categoryOptions"
            :placeholder="$t('rule.categoryPlaceholder')"
            filterable
          />
        </n-form-item>

        <n-form-item :label="$t('rule.amount')" path="amount">
          <n-input-number
            v-model:value="formData.amount"
            :min="0"
            :precision="2"
            class="full-width"
            :placeholder="$t('rule.amountPlaceholder')"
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

    <!-- 测试规则弹窗 -->
    <n-modal
      v-model:show="testModalVisible"
      :title="$t('rule.testTitle')"
      preset="card"
      style="width: 500px; max-width: 92vw;"
      :bordered="false"
    >
      <n-form label-placement="top">
        <n-form-item :label="$t('rule.testText')">
          <n-input
            v-model:value="testText"
            type="textarea"
            :placeholder="$t('rule.testTextPlaceholder')"
            :autos="{ minRows: 3, maxRows: 5 }"
          />
        </n-form-item>
      </n-form>

      <div v-if="testResult" class="test-result">
        <n-divider>{{ $t('rule.testResult') }}</n-divider>
        <n-descriptions :column="1" size="small" label-placement="left">
          <n-descriptions-item :label="$t('rule.testMatched')">
            <n-tag :type="testResult.matched ? 'success' : 'error'" size="small" round :bordered="false">
              {{ testResult.matched ? $t('rule.matched') : $t('rule.notMatched') }}
            </n-tag>
          </n-descriptions-item>
          <n-descriptions-item v-if="testResult.matchedRule" :label="$t('rule.matchedRule')">
            {{ testResult.matchedRule.ruleName }}
          </n-descriptions-item>
          <n-descriptions-item :label="$t('rule.resultMessage')">
            {{ testResult.message }}
          </n-descriptions-item>
        </n-descriptions>
      </div>

      <template #footer>
        <n-space justify="end">
          <n-button @click="testModalVisible = false">{{ $t('common.close') }}</n-button>
          <n-button type="primary" :loading="testing" @click="handleTest">{{ $t('common.test') }}</n-button>
        </n-space>
      </template>
    </n-modal>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed, onMounted } from 'vue'
import { message, dialog } from '@/utils/naive'
import { useI18n } from 'vue-i18n'
import { PlusOutlined, ExperimentOutlined } from '@ant-design/icons-vue'

import { DataTable, BaseForm } from '@/components'
import { useRuleStore, useCategoryStore } from '@/stores'
import type { Rule, CreateRuleDto, UpdateRuleDto } from '@/types'

const { t } = useI18n()
const ruleStore = useRuleStore()
const categoryStore = useCategoryStore()

// 表格配置
const columns = computed(() => [
  {
    title: t('rule.colName'),
    dataIndex: 'ruleName',
    key: 'ruleName'
  },
  {
    title: t('rule.colKeywords'),
    dataIndex: 'keywords',
    key: 'keywords',
    ellipsis: true
  },
  {
    title: t('rule.colType'),
    dataIndex: 'transactionType',
    key: 'transactionType'
  },
  {
    title: t('rule.colAmount'),
    dataIndex: 'amount',
    key: 'amount'
  },
  {
    title: t('common.creationTime'),
    dataIndex: 'crTime',
    key: 'crTime'
  }
])

// 响应式数据
const editModalVisible = ref(false)
const testModalVisible = ref(false)
const editMode = ref<'create' | 'edit'>('create')
const currentRecord = ref<Rule | null>(null)
const saving = ref(false)
const testing = ref(false)
const testText = ref('')
const testResult = ref<any>(null)
const formRef = ref()

const formData = reactive({
  ruleName: '',
  keywords: '',
  transactionType: 'EXPENSE',
  categoryId: undefined as number | undefined,
  amount: undefined as number | undefined
})

const formRules = {
  ruleName: [
    { required: true, message: t('rule.nameRequired') },
    { min: 1, max: 50, message: t('rule.nameLength') }
  ],
  keywords: [
    { required: true, message: t('rule.keywordsRequired') },
    { min: 1, max: 200, message: t('rule.keywordsLength') }
  ],
  transactionType: [{ required: true, message: t('rule.typeRequired') }],
  categoryId: [{ required: true, message: t('rule.categoryRequired') }]
}

// 计算属性
const paginationConfig = computed(() => ({
  current: ruleStore.pagination.current,
  pageSize: ruleStore.pagination.pageSize,
  total: ruleStore.pagination.total
}))

const categoryOptions = computed(() =>
  categoryStore.allCategories.map(c => ({ label: c.categoryName, value: c.categoryId }))
)

// 方法
const handleSearch = (keyword: string) => {
  ruleStore.setFilters({ keyword })
  ruleStore.fetchRules()
}

const handleTableChange = (pagination: any) => {
  ruleStore.setPagination(pagination.current, pagination.pageSize)
  ruleStore.fetchRules()
}

const handleCreate = () => {
  editMode.value = 'create'
  currentRecord.value = null
  resetForm()
  editModalVisible.value = true
}

const handleEdit = (record: Rule) => {
  editMode.value = 'edit'
  currentRecord.value = record
  formData.ruleName = record.ruleName
  formData.keywords = record.keywords
  formData.transactionType = record.transactionType
  formData.categoryId = record.categoryId !== null ? record.categoryId : undefined
  formData.amount = record.amount !== null ? record.amount : undefined
  editModalVisible.value = true
}

const handleDelete = (record: Rule) => {
  dialog.warning({
    title: t('rule.deleteTitle'),
    content: t('rule.deleteContent', { name: record.ruleName }),
    positiveText: t('rule.deletePositive'),
    negativeText: t('common.cancel'),
    onPositiveClick: async () => {
      await ruleStore.deleteRule(record.ruleId)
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
    message.error(t('rule.categoryRequired'))
    return
  }

  saving.value = true
  try {
    const data = {
      ruleName: formData.ruleName,
      keywords: formData.keywords,
      transactionType: formData.transactionType,
      categoryId: formData.categoryId,
      amount: formData.amount
    }

    if (editMode.value === 'create') {
      await ruleStore.createRule(data as CreateRuleDto)
    } else {
      await ruleStore.updateRule(currentRecord.value!.ruleId, data as UpdateRuleDto)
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

const showTestModal = () => {
  testText.value = ''
  testResult.value = null
  testModalVisible.value = true
}

const handleTest = async () => {
  if (!testText.value.trim()) {
    message.warning(t('rule.testTextRequired'))
    return
  }

  try {
    testing.value = true
    const result = await ruleStore.testRule({ text: testText.value })
    testResult.value = result
  } catch (error) {
    console.error('测试失败:', error)
  } finally {
    testing.value = false
  }
}

const resetForm = () => {
  formData.ruleName = ''
  formData.keywords = ''
  formData.transactionType = 'EXPENSE'
  formData.categoryId = undefined
  formData.amount = undefined
  formRef.value?.resetFields()
}

// 生命周期
onMounted(async () => {
  await Promise.all([
    ruleStore.fetchRules(),
    categoryStore.fetchAllCategories()
  ])
})
</script>

<style scoped>
.keywords-text {
  display: inline-block;
  max-width: 200px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  cursor: default;
}

.no-amount {
  color: var(--text-3);
  font-style: italic;
}

.test-result {
  margin-top: 16px;
}

.full-width {
  width: 100%;
}
</style>
