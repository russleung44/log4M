// 用 Playwright 真实浏览器加载首页，收集控制台错误 + 截图
import { chromium } from 'playwright'

const browser = await chromium.launch()
const page = await browser.newPage({ viewport: { width: 1440, height: 900 } })

const errors = []
page.on('console', (msg) => {
  if (msg.type() === 'error' || msg.type() === 'warning') {
    errors.push(`[${msg.type()}] ${msg.text()}`)
  }
})
page.on('pageerror', (err) => {
  errors.push('[pageerror] ' + err.stack)
})

await page.goto('http://localhost:3000/', { waitUntil: 'networkidle' })
await page.waitForTimeout(3000)

const info = await page.evaluate(() => ({
  appChildren: document.getElementById('app')?.children.length ?? -1,
  menuItems: document.querySelectorAll('.n-menu-item').length,
  bodyText: document.body.innerText.slice(0, 200)
}))

console.log('=== page state ===')
console.log(JSON.stringify(info, null, 2))
console.log('=== console entries:', errors.length)
errors.slice(0, 8).forEach((e, i) => console.log(`--- ${i + 1} ---\n${e.slice(0, 2000)}`))

await page.screenshot({ path: 'scripts/home.png' })
console.log('screenshot: scripts/home.png')

await browser.close()
