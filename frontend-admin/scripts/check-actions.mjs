import { chromium } from 'playwright'
const browser = await chromium.launch()
const page = await browser.newPage({ viewport: { width: 1440, height: 900 } })
await page.goto('http://localhost:3000/scheduled', { waitUntil: 'networkidle' })
await page.waitForTimeout(2500)
// 测量操作列三个按钮的间距
const gap = await page.evaluate(() => {
  const btns = [...document.querySelectorAll('.n-data-table-tbody .n-space .n-button')].slice(0, 3)
  if (btns.length < 2) return 'buttons not found'
  const rects = btns.map(b => b.getBoundingClientRect())
  return {
    gap1: Math.round(rects[1].left - rects[0].right),
    gap2: Math.round(rects[2].left - rects[1].right),
    texts: btns.map(b => b.textContent.trim())
  }
})
console.log(JSON.stringify(gap, null, 2))
// 滚动表格让操作列进入视野再截图
await page.evaluate(() => { document.querySelector('.n-data-table-base-table-body')?.scrollTo?.(200, 0) })
await page.waitForTimeout(400)
await page.screenshot({ path: 'scripts/actions.png', clip: { x: 700, y: 100, width: 740, height: 320 } })
await browser.close()
