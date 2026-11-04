import { createApp } from 'vue'
import { createPinia } from 'pinia'
import router from './router'
import App from './App.vue'
import i18n from './i18n'
import './styles/global.css'

// Naive UI
import naive from 'naive-ui'
import dayjs from 'dayjs'
import 'dayjs/locale/zh-cn'

dayjs.locale('zh-cn')

// 导入所有Ant Design Icons
import * as Icons from '@ant-design/icons-vue'

// 创建应用实例
const app = createApp(App)

// 注册所有图标组件
Object.keys(Icons).forEach(key => {
  app.component(key, Icons[key as keyof typeof Icons])
})

// 使用插件
app.use(createPinia())
app.use(router)
app.use(i18n)
app.use(naive)

// 挂载应用
app.mount('#app')
