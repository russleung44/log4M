<template>
  <div class="page category-management">
    <DataTable
      :columns="columns"
      :data-source="categoryStore.categories"
      :loading="categoryStore.loading"
      :pagination="paginationConfig"
      row-key="categoryId"
      :action-width="200"
      :selectable="false"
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
          {{ $t('category.create') }}
        </n-button>
      </template>

      <template #categoryName="{ record }">
        <div class="category-name">
          <span v-if="record.parentCategoryId" class="sub-category">└ </span>
          {{ record.categoryName }}
        </div>
      </template>

      <template #billCount="{ record }">
        <n-tag size="small" round :bordered="false">{{ billCounts[record.categoryId] ?? 0 }}</n-tag>
      </template>

      <template #parentCategoryName="{ value }">
        <span v-if="value" class="parent-category">{{ value }}</span>
        <span v-else class="root-category">{{ $t('category.rootCategory') }}</span>
      </template>

      <template #isDefault="{ value }">
        <n-tag v-if="value" type="success" size="small" round :bordered="false">{{ $t('category.isDefault') }}</n-tag>
        <span v-else class="muted-text">-</span>
      </template>

      <template #action="{ record }">
        <n-space :size="12" :wrap="false">
          <n-button text type="info" size="small" @click="handleKeywords(record)">
            {{ $t('category.keywords') }}
          </n-button>
          <n-button text type="primary" size="small" @click="handleEdit(record)">
            {{ $t('common.edit') }}
          </n-button>
          <n-popconfirm @positive-click="handleDelete(record)">
            <template #trigger>
              <n-button text type="error" size="small">{{ $t('common.delete') }}</n-button>
            </template>
            {{ $t('common.deleteConfirmTip') }}
          </n-popconfirm>
        </n-space>
      </template>
    </DataTable>

    <!-- 编辑弹窗 -->
    <n-modal
      v-model:show="editModalVisible"
      :title="editMode === 'create' ? t('category.createTitle') : t('category.editTitle')"
      preset="card"
      style="width: 500px; max-width: 92vw;"
      :bordered="false"
    >
      <BaseForm
        ref="formRef"
        :form="formData"
        :rules="formRules"
        :loading="saving"
        :show-buttons="false"
      >
        <n-form-item :label="$t('category.name')" path="categoryName">
          <n-input
            v-model:value="formData.categoryName"
            :placeholder="$t('category.namePlaceholder')"
          />
        </n-form-item>

        <n-form-item :label="$t('category.parent')" path="parentCategoryId">
          <n-tree-select
            v-model:value="formData.parentCategoryId"
            :options="categoryTreeData"
            :placeholder="$t('category.parentPlaceholder')"
            clearable
            default-expand-all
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

    <n-modal
      v-model:show="keywordModalVisible"
      :title="t('category.keywordModalTitle', { name: keywordCategory?.categoryName || '' })"
      preset="card"
      style="width: 520px; max-width: 92vw;"
      :bordered="false"
    >
      <n-spin :show="keywordLoading">
        <div class="keyword-list">
          <n-tag
            v-for="item in categoryKeywords"
            :key="item.categoryKeywordId"
            size="small"
            round
            :bordered="false"
            class="keyword-tag"
          >
            {{ item.keyword }}
          </n-tag>
          <n-empty v-if="!keywordLoading && categoryKeywords.length === 0" :description="$t('category.noKeywords')" />
        </div>
        <n-input-group>
          <n-input
            v-model:value="newKeyword"
            :placeholder="$t('category.keywordPlaceholder')"
            :maxlength="255"
            :disabled="keywordSaving"
            @keydown.enter="handleAddKeyword"
          />
          <n-button type="primary" :loading="keywordSaving" @click="handleAddKeyword">
            {{ $t('category.addKeyword') }}
          </n-button>
        </n-input-group>
        <div class="keyword-tip">{{ $t('category.keywordTip') }}</div>
      </n-spin>
    </n-modal>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed, onMounted } from 'vue'
import { message } from '@/utils/naive'
import { useI18n } from 'vue-i18n'
import { PlusOutlined } from '@ant-design/icons-vue'

import { DataTable, BaseForm } from '@/components'
import { useCategoryStore } from '@/stores'
import { CategoryApi } from '@/api'
import type { Category, CategoryKeyword, CreateCategoryDto, UpdateCategoryDto } from '@/types'

const { t } = useI18n()
const categoryStore = useCategoryStore()

// 表格配置
const columns = computed(() => [
  {
    title: t('category.colName'),
    dataIndex: 'categoryName',
    key: 'categoryName'
  },
  {
    title: t('category.colParent'),
    dataIndex: 'parentCategoryName',
    key: 'parentCategoryName'
  },
  {
    title: t('category.colBillCount'),
    key: 'billCount',
    width: 100,
    sorter: true
  },
  {
    title: t('category.colSort'),
    dataIndex: 'sort',
    key: 'sort'
  },
  {
    title: t('category.colIsDefault'),
    dataIndex: 'isDefault',
    key: 'isDefault'
  },
  {
    title: t('common.creationTime'),
    dataIndex: 'crTime',
    key: 'crTime'
  }
])

// 响应式数据
const editModalVisible = ref(false)
const editMode = ref<'create' | 'edit'>('create')
const currentRecord = ref<Category | null>(null)
const saving = ref(false)
const formRef = ref()
const keywordModalVisible = ref(false)
const keywordLoading = ref(false)
const keywordSaving = ref(false)
const keywordCategory = ref<Category | null>(null)
const categoryKeywords = ref<CategoryKeyword[]>([])
const newKeyword = ref('')
const billCounts = ref<Record<string, number>>({})

const formData = reactive({
  categoryName: '',
  parentCategoryId: undefined as number | undefined
})

const formRules = {
  categoryName: [
    { required: true, message: t('category.nameRequired') },
    { min: 1, max: 50, message: t('category.nameLength') }
  ]
}

// 计算属性
const categoryTreeData = computed(() => {
  if (!categoryStore.allCategories || categoryStore.allCategories.length === 0) {
    return []
  }

  const buildTree = (categories: Category[], parentId?: number | string | null): any[] => {
    // 判断是否为根节点：parentCategoryId 为 "0"、0 或 null
    const isRoot = (cat: Category) => {
      const pid = cat.parentCategoryId
      return pid === '0' || pid === 0 || pid === null || pid === undefined
    }

    return categories
      .filter(cat => {
        if (!parentId || parentId === '0' || parentId === 0) {
          return isRoot(cat)
        }
        return cat.parentCategoryId == parentId // 使用 == 而不是 ===，兼容字符串和数字
      })
      .map(cat => {
        const children = buildTree(categories, cat.categoryId)
        return {
          label: cat.categoryName,
          key: cat.categoryId,
          ...(children.length > 0 && { children })
        }
      })
  }

  return buildTree(categoryStore.allCategories)
})

const paginationConfig = computed(() => ({
  current: categoryStore.pagination.current,
  pageSize: categoryStore.pagination.pageSize,
  total: categoryStore.pagination.total
}))

// 方法
const fetchBillCounts = async () => {
  try {
    const response = await CategoryApi.getBillCounts()
    if (response.code === 200 || response.code === 0 || response.code === 1) {
      billCounts.value = response.data || {}
    }
  } catch (error) {
    console.error('获取分类账单数失败:', error)
  }
}

const handleSearch = (keyword: string) => {
  // 实现搜索逻辑
  console.log('搜索分类:', keyword)
}

const sortState = ref<{ field: string | null; order: 'asc' | 'desc' | null }>({ field: null, order: null })

const handleTableChange = (pagination: any, _filters: any, sorter: any) => {
  if (sorter && sorter.field) {
    sortState.value = {
      field: sorter.field,
      order: sorter.order === 'ascend' ? 'asc' : sorter.order === 'descend' ? 'desc' : null
    }
  } else {
    sortState.value = { field: null, order: null }
  }
  // 排序变化时重置到第一页
  const page = sortState.value.field ? 1 : pagination.current
  categoryStore.setPagination(page, pagination.pageSize)
  categoryStore.fetchCategories({
    sortField: sortState.value.field ?? undefined,
    sortOrder: sortState.value.order ?? undefined
  })
}

const handleCreate = async () => {
  editMode.value = 'create'
  currentRecord.value = null
  resetForm()
  // 获取所有分类用于父分类选择
  await categoryStore.fetchAllCategories()
  editModalVisible.value = true
}

const handleEdit = async (record: Category) => {
  editMode.value = 'edit'
  currentRecord.value = record
  formData.categoryName = record.categoryName
  formData.parentCategoryId = record.parentCategoryId !== null ? record.parentCategoryId : undefined
  // 获取所有分类用于父分类选择
  await categoryStore.fetchAllCategories()
  editModalVisible.value = true
}

const handleDelete = (record: Category) => {
  categoryStore.deleteCategory(record.categoryId).then(fetchBillCounts)
}

const handleKeywords = async (record: Category) => {
  keywordCategory.value = record
  newKeyword.value = ''
  keywordModalVisible.value = true
  keywordLoading.value = true
  try {
    const response = await CategoryApi.getKeywords(record.categoryId)
    if (response.code === 200 || response.code === 0 || response.code === 1) {
      categoryKeywords.value = response.data || []
    }
  } catch (error) {
    console.error('获取分类关键词失败:', error)
  } finally {
    keywordLoading.value = false
  }
}

const handleAddKeyword = async () => {
  const keyword = newKeyword.value.trim()
  if (!keywordCategory.value || !keyword) {
    message.warning(t('category.keywordRequired'))
    return
  }

  keywordSaving.value = true
  try {
    const response = await CategoryApi.addKeyword(keywordCategory.value.categoryId, keyword)
    if (response.code === 200 || response.code === 0 || response.code === 1) {
      const exists = categoryKeywords.value.some(item => item.categoryKeywordId === response.data.categoryKeywordId)
      if (!exists) {
        categoryKeywords.value.push(response.data)
      }
      newKeyword.value = ''
      message.success(response.msg || t('category.keywordAdded'))
    }
  } catch (error) {
    console.error('添加分类关键词失败:', error)
  } finally {
    keywordSaving.value = false
  }
}

const handleSave = async () => {
  try {
    await formRef.value?.validate()
  } catch (error) {
    return
  }

  saving.value = true
  try {
    const data: CreateCategoryDto | UpdateCategoryDto = {
      categoryName: formData.categoryName,
      parentCategoryId: formData.parentCategoryId || null, // undefined 转为 null
      categoryType: 'EXPENSE' // 默认使用支出类型
    }

    if (editMode.value === 'create') {
      await categoryStore.createCategory(data as CreateCategoryDto)
    } else {
      await categoryStore.updateCategory(currentRecord.value!.categoryId, data as UpdateCategoryDto)
    }

    await fetchBillCounts()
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
  formData.categoryName = ''
  formData.parentCategoryId = undefined
  formRef.value?.resetFields()
}

// 生命周期
onMounted(async () => {
  await Promise.all([
    categoryStore.fetchCategories(),
    fetchBillCounts()
  ])
})
</script>

<style scoped>
.category-name {
  display: flex;
  align-items: center;
}

.sub-category {
  color: var(--text-3);
  margin-right: 4px;
}

.parent-category {
  color: var(--accent);
}

.root-category,
.muted-text {
  color: var(--text-3);
}

.keyword-list {
  min-height: 64px;
  margin-bottom: 20px;
}

.keyword-tag {
  margin: 0 8px 8px 0;
}

.keyword-tip {
  margin-top: 8px;
  color: var(--text-3);
  font-size: 12px;
}
</style>
