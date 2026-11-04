import { defineStore } from 'pinia'
import { ref } from 'vue'
import { message } from '@/utils/naive'
import { i18n } from '@/i18n'

const t = i18n.global.t
import { ScheduledBillApi, type ScheduledBillQueryParams } from '@/api'
import type { ScheduledBill, SaveScheduledBillDto, PageResult } from '@/types'

export const useScheduledBillStore = defineStore('scheduledBill', () => {
  // State
  const scheduledBills = ref<ScheduledBill[]>([])
  const loading = ref(false)
  const pagination = ref({
    current: 1,
    pageSize: 20,
    total: 0
  })
  const filters = ref<ScheduledBillQueryParams>({
    keyword: undefined,
    enabled: undefined
  })

  // Actions
  const fetchScheduledBills = async (params?: ScheduledBillQueryParams) => {
    try {
      loading.value = true

      const queryParams = {
        current: pagination.value.current,
        size: pagination.value.pageSize,
        ...filters.value,
        ...params
      }

      const response = await ScheduledBillApi.pageQuery(queryParams)

      if (response.code === 200 || response.code === 0 || response.code === 1) {
        const pageData = response.data as PageResult<ScheduledBill>
        scheduledBills.value = pageData.records
        pagination.value.total = Number(pageData.total)
        pagination.value.current = Number(pageData.current)
        pagination.value.pageSize = Number(pageData.size)
      } else {
        message.error(response.message || response.msg || t('store.scheduledFetchListFailed'))
      }
    } catch (error) {
      console.error('Failed to fetch scheduled bills:', error)
      message.error(t('store.scheduledFetchListFailed'))
    } finally {
      loading.value = false
    }
  }

  const createScheduledBill = async (data: SaveScheduledBillDto) => {
    try {
      loading.value = true
      const response = await ScheduledBillApi.create(data)

      if (response.code === 200 || response.code === 0 || response.code === 1) {
        message.success(t('store.scheduledCreateSuccess'))
        await fetchScheduledBills()
        return response.data
      } else {
        message.error(response.message || response.msg || t('store.scheduledCreateFailed'))
        return null
      }
    } catch (error) {
      console.error('Failed to create scheduled bill:', error)
      message.error(t('store.scheduledCreateFailed'))
      return null
    } finally {
      loading.value = false
    }
  }

  const updateScheduledBill = async (id: number, data: SaveScheduledBillDto) => {
    try {
      loading.value = true
      const response = await ScheduledBillApi.update(id, data)

      if (response.code === 200 || response.code === 0 || response.code === 1) {
        message.success(t('store.scheduledUpdateSuccess'))
        await fetchScheduledBills()
        return true
      } else {
        message.error(response.message || response.msg || t('store.scheduledUpdateFailed'))
        return false
      }
    } catch (error) {
      console.error('Failed to update scheduled bill:', error)
      message.error(t('store.scheduledUpdateFailed'))
      return false
    } finally {
      loading.value = false
    }
  }

  const deleteScheduledBill = async (id: number) => {
    try {
      loading.value = true
      const response = await ScheduledBillApi.delete(id)

      if (response.code === 200 || response.code === 0 || response.code === 1) {
        message.success(t('store.scheduledDeleteSuccess'))
        await fetchScheduledBills()
        return true
      } else {
        message.error(response.message || response.msg || t('store.scheduledDeleteFailed'))
        return false
      }
    } catch (error) {
      console.error('Failed to delete scheduled bill:', error)
      message.error(t('store.scheduledDeleteFailed'))
      return false
    } finally {
      loading.value = false
    }
  }

  const toggleScheduledBill = async (id: number) => {
    try {
      const response = await ScheduledBillApi.toggle(id)

      if (response.code === 200 || response.code === 0 || response.code === 1) {
        message.success(t('store.scheduledToggleSuccess'))
        await fetchScheduledBills()
        return true
      } else {
        message.error(response.message || response.msg || t('store.scheduledToggleFailed'))
        return false
      }
    } catch (error) {
      console.error('Failed to toggle scheduled bill:', error)
      message.error(t('store.scheduledToggleFailed'))
      return false
    }
  }

  const executeScheduledBill = async (id: number) => {
    try {
      const response = await ScheduledBillApi.executeNow(id)

      if (response.code === 200 || response.code === 0 || response.code === 1) {
        message.success(t('store.scheduledExecuteSuccess'))
        await fetchScheduledBills()
        return true
      } else {
        message.error(response.message || response.msg || t('store.scheduledExecuteFailed'))
        return false
      }
    } catch (error) {
      console.error('Failed to execute scheduled bill:', error)
      message.error(t('store.scheduledExecuteFailed'))
      return false
    }
  }

  const setFilters = (newFilters: Partial<ScheduledBillQueryParams>) => {
    filters.value = { ...filters.value, ...newFilters }
  }

  const resetFilters = () => {
    filters.value = {
      keyword: undefined,
      enabled: undefined
    }
  }

  const setPagination = (current: number, pageSize: number) => {
    pagination.value.current = current
    pagination.value.pageSize = pageSize
  }

  return {
    // State
    scheduledBills,
    loading,
    pagination,
    filters,

    // Actions
    fetchScheduledBills,
    createScheduledBill,
    updateScheduledBill,
    deleteScheduledBill,
    toggleScheduledBill,
    executeScheduledBill,
    setFilters,
    resetFilters,
    setPagination
  }
})
