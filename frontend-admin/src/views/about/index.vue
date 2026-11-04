<template>
  <div class="page about-container">
    <n-card class="about-card" :bordered="false">
      <template #header>
        <div class="card-title">
          <n-icon :size="20" color="var(--accent)"><RocketOutlined /></n-icon>
          <span>{{ $t('about.title') }}</span>
        </div>
      </template>

      <div class="about-content">
        <!-- 项目简介 -->
        <section class="section">
          <h2>{{ $t('about.introTitle') }}</h2>
          <p class="description">
            {{ $t('about.intro') }}
          </p>
          <n-alert
            :title="$t('about.ideaTitle')"
            type="info"
            show-icon
            class="idea-alert"
          >
            {{ $t('about.idea') }}
          </n-alert>
        </section>

        <!-- 核心特性 -->
        <section class="section">
          <h2>{{ $t('about.featuresTitle') }}</h2>
          <n-grid :x-gap="16" :y-gap="16" :cols="24" item-responsive>
            <n-gi span="24 1024:12">
              <div class="feature-box">
                <h3><RobotOutlined /> {{ $t('about.botFeaturesTitle') }}</h3>
                <ul class="feature-list">
                  <li v-for="item in botFeatures" :key="item"><CheckCircleOutlined /> {{ item }}</li>
                </ul>
              </div>
            </n-gi>
            <n-gi span="24 1024:12">
              <div class="feature-box">
                <h3><DashboardOutlined /> {{ $t('about.webFeaturesTitle') }}</h3>
                <ul class="feature-list">
                  <li v-for="item in webFeatures" :key="item"><CheckCircleOutlined /> {{ item }}</li>
                </ul>
              </div>
            </n-gi>
          </n-grid>
        </section>

        <!-- Bot 使用指南 -->
        <section class="section">
          <h2><MessageOutlined /> {{ $t('about.guideTitle') }}</h2>

          <div class="guide-box">
            <h3>{{ $t('about.basicCommands') }}</h3>
            <n-data-table
              :columns="commandColumns"
              :data="commands"
              :pagination="false"
              size="small"
              class="command-table"
            />
          </div>

          <div class="guide-box">
            <h3>{{ $t('about.examples') }}</h3>
            <div class="example-card">
              <div class="example-item">
                <code>午餐 30</code>
                <span class="example-desc">{{ $t('about.exampleBasic') }}</span>
              </div>
              <div class="example-item">
                <code>#餐饮 麦当劳 35</code>
                <span class="example-desc">{{ $t('about.exampleCategory') }}</span>
              </div>
              <div class="example-item">
                <code>房租 3000 5月1日</code>
                <span class="example-desc">{{ $t('about.exampleDate') }}</span>
              </div>
              <div class="example-item">
                <code>+工资 10000</code>
                <span class="example-desc">{{ $t('about.exampleIncome') }}</span>
              </div>
              <div class="example-item">
                <code>早餐 10，地铁 5，午餐 25</code>
                <span class="example-desc">{{ $t('about.exampleMulti') }}</span>
              </div>
            </div>
          </div>
        </section>

        <!-- 技术栈 -->
        <section class="section">
          <h2><CodeOutlined /> {{ $t('about.techTitle') }}</h2>
          <n-grid :x-gap="16" :y-gap="16" :cols="24" item-responsive>
            <n-gi span="24 768:12">
              <n-card :title="$t('about.backend')" size="small" class="tech-card">
                <div class="tech-tags">
                  <n-tag size="small" round :bordered="false">Java 21</n-tag>
                  <n-tag size="small" round :bordered="false" type="success">Spring Boot 3.4.4</n-tag>
                  <n-tag size="small" round :bordered="false" type="info">MyBatis-Plus 3.5.11</n-tag>
                  <n-tag size="small" round :bordered="false" type="warning">H2 / MySQL</n-tag>
                  <n-tag size="small" round :bordered="false" type="error">java-telegram-bot-api 8.3.0</n-tag>
                  <n-tag size="small" round :bordered="false">Hutool 5.8.36</n-tag>
                </div>
              </n-card>
            </n-gi>
            <n-gi span="24 768:12">
              <n-card :title="$t('about.frontend')" size="small" class="tech-card">
                <div class="tech-tags">
                  <n-tag size="small" round :bordered="false" type="success">Vue 3.3.0</n-tag>
                  <n-tag size="small" round :bordered="false" type="info">TypeScript 5.0.0</n-tag>
                  <n-tag size="small" round :bordered="false" type="warning">Vite 4.4.0</n-tag>
                  <n-tag size="small" round :bordered="false" type="primary">Naive UI 2.45</n-tag>
                  <n-tag size="small" round :bordered="false">Pinia 2.1.0</n-tag>
                  <n-tag size="small" round :bordered="false" type="error">ECharts 5.4.0</n-tag>
                </div>
              </n-card>
            </n-gi>
          </n-grid>
        </section>

        <!-- 快速开始 -->
        <section class="section">
          <h2><ThunderboltOutlined /> {{ $t('about.quickStartTitle') }}</h2>
          <n-card size="small" class="tech-card">
            <h3>{{ $t('about.envTitle') }}</h3>
            <ul>
              <li v-for="item in envItems" :key="item">{{ item }}</li>
            </ul>

            <h3>{{ $t('about.runTitle') }}</h3>
            <pre class="code-block"><code># 克隆项目
git clone https://github.com/your-username/log4M.git
cd log4M

# 启动后端
cd backend
mvn clean package
java -jar target/log4M.jar

# 启动前端
cd frontend-admin
npm install
npm run dev</code></pre>
          </n-card>
        </section>

        <!-- 开源协议 -->
        <section class="section">
          <h2><FileTextOutlined /> {{ $t('about.licenseTitle') }}</h2>
          <n-card size="small" class="tech-card license-card">
            <i18n-t keypath="about.licenseText" tag="p">
              <template #mit>
                <a href="https://opensource.org/licenses/MIT" target="_blank">MIT</a>
              </template>
            </i18n-t>
            <p class="github-link">
              <GithubOutlined />
              <a href="https://github.com/your-username/log4M" target="_blank">{{ $t('about.repoLink') }}</a>
            </p>
          </n-card>
        </section>

        <!-- 致谢 -->
        <section class="section">
          <h2><HeartOutlined /> {{ $t('about.thanksTitle') }}</h2>
          <n-card size="small" class="tech-card">
            <p>{{ $t('about.thanksPrefix') }}</p>
            <n-space vertical style="width: 100%">
              <a href="https://github.com/pengrad/java-telegram-bot-api" target="_blank">
                java-telegram-bot-api - Telegram Bot API for Java
              </a>
              <a href="https://baomidou.com/" target="_blank">
                MyBatis-Plus - 强大的 MyBatis 增强工具
              </a>
              <a href="https://www.naiveui.com/" target="_blank">
                Naive UI - Vue 3 组件库
              </a>
              <a href="https://echarts.apache.org/" target="_blank">
                ECharts - 强大的数据可视化库
              </a>
            </n-space>
          </n-card>
        </section>
      </div>
    </n-card>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, h } from 'vue'
import { useI18n } from 'vue-i18n'
import { NTag } from 'naive-ui'
import {
  RocketOutlined,
  RobotOutlined,
  DashboardOutlined,
  CheckCircleOutlined,
  MessageOutlined,
  CodeOutlined,
  ThunderboltOutlined,
  FileTextOutlined,
  HeartOutlined,
  GithubOutlined
} from '@ant-design/icons-vue'

interface Command {
  command: string
  description: string
}

const { t } = useI18n()

const botFeatures = computed(() => t('about.botFeatures').split(','))
const webFeatures = computed(() => t('about.webFeatures').split(','))
const envItems = computed(() => t('about.envList').split(','))

const commandColumns = computed(() => [
  {
    title: t('about.colCommand'),
    key: 'command',
    width: 240,
    render: (row: Command) =>
      h(NTag, { size: 'small', type: 'info', round: true, bordered: false }, { default: () => row.command })
  },
  {
    title: t('about.colDescription'),
    key: 'description'
  }
])

const commands = computed<Command[]>(() => [
  { command: '/start', description: t('about.cmdStart') },
  { command: '/help', description: t('about.cmdHelp') },
  { command: '/bill [金额] [备注]', description: t('about.cmdBill') },
  { command: '/stat', description: t('about.cmdStat') },
  { command: '/stat [月份]', description: t('about.cmdStatMonth') },
  { command: '/export', description: t('about.cmdExport') },
  { command: '/category', description: t('about.cmdCategory') },
  { command: '/account', description: t('about.cmdAccount') },
  { command: '/rule', description: t('about.cmdRule') },
  { command: '/tag', description: t('about.cmdTag') }
])
</script>

<style scoped>
.about-container {
  max-width: 1000px;
}

.card-title {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 17px;
  font-weight: 600;
}

.about-content .section {
  margin-bottom: 32px;
}

.about-content .section:last-child {
  margin-bottom: 0;
}

.about-content h2 {
  font-size: 19px;
  font-weight: 700;
  margin-bottom: 16px;
  padding-bottom: 8px;
  border-bottom: 1px solid var(--border);
  display: flex;
  align-items: center;
  gap: 8px;
  color: var(--text-1);
}

.description {
  font-size: 14px;
  color: var(--text-2);
  line-height: 1.8;
  margin-bottom: 16px;
}

.idea-alert {
  margin-top: 16px;
  border-radius: 12px;
}

.feature-box {
  background: var(--bg-subtle);
  padding: 18px;
  border-radius: 12px;
  height: 100%;
  border: 1px solid var(--border);
}

.feature-box h3 {
  font-size: 15px;
  font-weight: 600;
  margin: 0 0 12px;
  display: flex;
  align-items: center;
  gap: 8px;
  color: var(--text-1);
}

.feature-list {
  list-style: none;
  padding: 0;
  margin: 0;
}

.feature-list li {
  padding: 6px 0;
  color: var(--text-2);
  display: flex;
  align-items: center;
  gap: 8px;
}

.feature-list li :deep(.anticon) {
  color: #10b981;
}

.guide-box {
  margin-bottom: 20px;
}

.guide-box:last-child {
  margin-bottom: 0;
}

.guide-box h3 {
  font-size: 15px;
  font-weight: 600;
  margin: 0 0 12px;
  color: var(--text-1);
}

.command-table {
  border-radius: 12px;
}

.example-card {
  background: #f0fdf4;
  border: 1px solid #bbf7d0;
  border-radius: 12px;
  padding: 8px 16px;
}

body.dark .example-card {
  background: rgba(52, 211, 153, 0.08);
  border-color: rgba(52, 211, 153, 0.25);
}

.example-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 8px 0;
  border-bottom: 1px dashed var(--border);
}

.example-item:last-child {
  border-bottom: none;
}

.example-item code {
  background: var(--bg-surface);
  padding: 4px 10px;
  border-radius: 6px;
  font-family: 'SF Mono', Menlo, Consolas, monospace;
  color: var(--expense);
  font-size: 13px;
}

.example-desc {
  color: var(--text-3);
  font-size: 12px;
}

.tech-card {
  height: 100%;
}

.tech-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.tech-card h3 {
  font-size: 15px;
  font-weight: 600;
  margin: 16px 0 8px;
  color: var(--text-1);
}

.tech-card h3:first-child {
  margin-top: 0;
}

.tech-card ul {
  padding-left: 20px;
  margin: 0;
  color: var(--text-2);
}

.tech-card ul li {
  padding: 4px 0;
}

.code-block {
  background: var(--bg-subtle);
  border: 1px solid var(--border);
  padding: 14px;
  border-radius: 10px;
  overflow-x: auto;
}

.code-block code {
  font-family: 'SF Mono', Menlo, Consolas, monospace;
  font-size: 13px;
  line-height: 1.7;
  color: var(--text-2);
}

.license-card {
  text-align: center;
}

.license-card a {
  color: var(--accent);
}

.github-link {
  margin-top: 12px;
  font-size: 15px;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
}

.tech-card p a {
  color: var(--accent);
  display: block;
  padding: 4px 0;
}

@media (max-width: 768px) {
  .example-item {
    flex-direction: column;
    align-items: flex-start;
    gap: 4px;
  }
}
</style>
