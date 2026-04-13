import asyncio
from playwright.async_api import async_playwright
import os

async def test_ai_chars_page():
    print("测试AI角色库页面...")

    async with async_playwright() as p:
        browser = await p.chromium.launch(headless=False)
        context = await browser.new_context(viewport={'width': 1920, 'height': 1080})
        page = await context.new_page()

        errors = []
        page.on('pageerror', lambda err: errors.append(str(err)))

        try:
            # 1. 登录
            print("1. 登录...")
            await page.goto('http://localhost:5173', wait_until='networkidle')
            await page.locator('input').first.fill('admin')
            await page.locator('input[type="password"]').fill('admin123')
            await page.locator('button:has-text("登录")').click()
            await page.wait_for_timeout(3000)
            print(f"   登录后URL: {page.url}")

            # 2. 进入AI角色库
            print("2. 进入AI角色库...")
            # 先展开DND菜单
            dnd_menu = page.locator('.el-sub-menu__title:has-text("DND")')
            await dnd_menu.click()
            await page.wait_for_timeout(500)

            # 点击AI角色库
            ai_chars_item = page.locator('.el-menu-item:has-text("AI角色库")')
            if await ai_chars_item.is_visible():
                await ai_chars_item.click()
                await page.wait_for_timeout(2000)
                print(f"   当前URL: {page.url}")
                await page.screenshot(path='c:/Users/mh570/Desktop/fengling/dnd_test_screenshots/ai_chars_01.png', full_page=True)
                print("   截图: ai_chars_01.png")

                # 3. 检查页面内容
                print("3. 检查页面元素...")
                page_content = await page.content()
                if 'AI角色库' in page_content:
                    print("   页面标题正确显示")

                # 检查是否有角色卡片
                cards = await page.locator('.character-card').count()
                print(f"   找到 {cards} 个角色卡片")

                if cards > 0:
                    print("   角色列表加载成功！")

                # 4. 测试角色详情
                print("4. 测试角色详情...")
                first_card = page.locator('.character-card').first
                detail_btn = first_card.locator('button:has-text("详情")')
                if await detail_btn.is_visible():
                    await detail_btn.click()
                    await page.wait_for_timeout(1000)
                    await page.screenshot(path='c:/Users/mh570/Desktop/fengling/dnd_test_screenshots/ai_chars_02_detail.png', full_page=True)
                    print("   截图: ai_chars_02_detail.png (角色详情)")

            else:
                print("   未找到AI角色库菜单项")

            # 5. 测试召唤按钮
            print("5. 测试召唤按钮...")
            summon_btn = page.locator('button:has-text("召唤")').first
            if await summon_btn.is_visible():
                await summon_btn.click()
                await page.wait_for_timeout(1000)
                await page.screenshot(path='c:/Users/mh570/Desktop/fengling/dnd_test_screenshots/ai_chars_03_summon.png', full_page=True)
                print("   截图: ai_chars_03_summon.png (召唤对话框)")

        except Exception as e:
            print(f"错误: {e}")

        if errors:
            print(f"\nJavaScript错误: {len(errors)}")
            for e in errors[:3]:
                print(f"   {e[:100]}")

        print("\n测试完成!")
        await browser.close()

asyncio.run(test_ai_chars_page())
