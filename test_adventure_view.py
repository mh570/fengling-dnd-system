"""冒险界面功能测试"""
import asyncio
from playwright.async_api import async_playwright
import os

async def test_adventure():
    screenshot_dir = "c:/Users/mh570/Desktop/fengling/dnd_test_screenshots"
    os.makedirs(screenshot_dir, exist_ok=True)

    async with async_playwright() as p:
        browser = await p.chromium.launch(headless=False)
        context = await browser.new_context(viewport={"width": 1920, "height": 1080})
        page = await context.new_page()

        errors = []
        page.on("pageerror", lambda e: errors.append(str(e)))

        try:
            # 1. 登录
            print("[1] 登录...")
            await page.goto("http://localhost:5173", wait_until="networkidle")
            await page.locator("input").first.fill("admin")
            await page.locator("input[type='password']").fill("admin123")
            await page.locator("button:has-text('登录')").click()
            await page.wait_for_timeout(3000)
            print(f"   URL: {page.url}")

            # 2. 进入冒险
            print("[2] 进入Test Session冒险...")
            # 先进入DND冒险大厅
            await page.locator(".el-sub-menu__title:has-text('DND')").click()
            await page.wait_for_timeout(1000)
            await page.locator(".el-menu-item:has-text('冒险大厅')").click()
            await page.wait_for_timeout(2000)
            await page.screenshot(path=f"{screenshot_dir}/adv_01_lobby.png", full_page=True)

            # 点击进入冒险
            adventure_btns = page.locator("text=进入冒险")
            if await adventure_btns.count() > 0:
                await adventure_btns.first.click()
                await page.wait_for_timeout(3000)
            print(f"   URL: {page.url}")
            await page.screenshot(path=f"{screenshot_dir}/adv_02_adventure.png", full_page=True)

            # 3. 测试发送消息
            print("[3] 测试发送对话消息...")
            msg_box = page.locator("textarea").first
            if await msg_box.is_visible():
                await msg_box.fill("你好 DM，我准备好了！")
                await page.wait_for_timeout(500)
                await page.locator("button:has-text('发送')").click()
                await page.wait_for_timeout(5000)
                print("   消息已发送")
                await page.screenshot(path=f"{screenshot_dir}/adv_03_after_msg.png", full_page=True)

            # 4. 测试侧边栏
            print("[4] 测试侧边栏切换...")
            tabs = ["冒险", "角色", "地图"]
            for tab in tabs:
                try:
                    tab_btn = page.locator(f"text={tab}").first
                    if await tab_btn.is_visible():
                        await tab_btn.click()
                        await page.wait_for_timeout(1500)
                        print(f"   切换到{tab}标签")
                        await page.screenshot(path=f"{screenshot_dir}/adv_04_{tab}.png", full_page=True)
                except Exception as e:
                    print(f"   {tab}标签: {e}")

            # 5. 错误总结
            print("[5] 测试总结...")
            if errors:
                print(f"   错误数量: {len(errors)}")
                for e in errors[:3]:
                    print(f"   - {e[:100]}")
            else:
                print("   无JavaScript错误")

            print("\n冒险界面测试完成!")

        except Exception as e:
            print(f"测试失败: {e}")
            await page.screenshot(path=f"{screenshot_dir}/adv_error.png", full_page=True)
        finally:
            await browser.close()

if __name__ == "__main__":
    asyncio.run(test_adventure())
