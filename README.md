# log4M

个人记账系统，包含 Telegram Bot（Spring Boot 3）和 Web 管理后台（Vue 3）。日常在 Telegram 发一句话记账，统计与管理在 Web 端完成。

## 功能

- **Telegram Bot**：自然语言记账、快捷规则与关键词自动分类、定时记账、每周/每月消费总结推送、预算提醒、按日/月/年统计与搜索、H2 数据库导出。
- **Web 管理后台**：收支仪表板、账单管理与回收站、分类与规则维护、定时记账管理、Excel 导出、深浅主题与中英文切换。

## 快速开始

需要 Java 21+、Maven 3.6+、Node.js 18+ 以及从 [@BotFather](https://t.me/botfather) 获取的 `BOT_TOKEN`。

```bash
# 后端（端口 9001，需先配置环境变量 BOT_TOKEN）
cd server && mvn spring-boot:run -Dspring-boot.run.profiles=local

# 前端（端口 3000，按需检查 web/vite.config.ts 中的代理地址）
cd web && npm install && npm run dev
```

## Bot 使用

直接发文本即可记账：

```text
午餐 30
#餐饮 麦当劳 35
+工资 10000
```

常用命令（发送 `/help` 可打开快捷按钮菜单）：

- 查询统计：`/today`、`/this_month_summary`、`/last_month_summary`、`/year`、`/s <关键词>`
- 管理配置：`/categories`、`/rules`、`/scheduled`、`/budget`、`/export`

## 技术栈

- **后端**：Java 21、Spring Boot 3.4、MyBatis-Plus、H2 / MySQL、java-telegram-bot-api
- **前端**：Vue 3、TypeScript、Vite、Naive UI、Pinia、ECharts
