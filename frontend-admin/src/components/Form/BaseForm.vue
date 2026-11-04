<template>
  <div class="form-container">
    <n-form
      ref="formRef"
      :model="form"
      :rules="rules"
      :label-placement="layout === 'vertical' ? 'top' : 'left'"
      :label-width="labelWidth"
      :show-require-mark="true"
      require-mark-placement="left"
    >
      <slot :form="form" />

      <n-form-item v-if="showButtons" :show-label="false">
        <n-space>
          <n-button
            type="primary"
            attr-type="submit"
            :loading="loading"
            :disabled="disabled"
          >
            {{ submitText ?? $t('common.submit') }}
          </n-button>
          <n-button @click="handleCancel" :disabled="loading">
            {{ cancelText ?? $t('common.cancel') }}
          </n-button>
          <n-button v-if="showReset" quaternary @click="handleReset" :disabled="loading">
            {{ resetText ?? $t('common.reset') }}
          </n-button>
        </n-space>
      </n-form-item>
    </n-form>
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import type { FormInst } from 'naive-ui'

interface Props {
  form: Record<string, any>
  rules?: Record<string, any>
  layout?: 'horizontal' | 'vertical'
  labelWidth?: number | string
  loading?: boolean
  disabled?: boolean
  showButtons?: boolean
  showReset?: boolean
  submitText?: string
  cancelText?: string
  resetText?: string
}

withDefaults(defineProps<Props>(), {
  layout: 'horizontal',
  labelWidth: 90,
  loading: false,
  disabled: false,
  showButtons: true,
  showReset: false,
  submitText: undefined,
  cancelText: undefined,
  resetText: undefined
})

const emit = defineEmits<{
  submit: [values: any]
  cancel: []
  reset: []
}>()

const formRef = ref<FormInst>()

const handleCancel = () => {
  emit('cancel')
}

const handleReset = () => {
  formRef.value?.restoreValidation()
  emit('reset')
}

const validate = () => {
  return formRef.value?.validate()
}

const resetFields = () => {
  formRef.value?.restoreValidation()
}

const clearValidate = () => {
  formRef.value?.restoreValidation()
}

defineExpose({
  validate,
  resetFields,
  clearValidate,
  formRef
})
</script>

<style scoped>
.form-container {
  background: transparent;
}
</style>
