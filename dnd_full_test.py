"""DND功能完整测试"""
import asyncio
from playwright.async_api import async_playwright
import os

async def run_full_test():
    screenshot_dir = "c:/Users/mh570/Desktop/fengling/dnd_test_screenshots"
    os.makedirs(screenshot_dir, exist_ok=True)

    async with async_playwright() as p:
        browser = await p.chromium.launch(headless=False)
        context = await browser.new_context(viewport={"width": 1920, "height": 1080})
        page = await context.new_page()

        errors = []
        page.on("pageerror", lambda e: errors.append(str(e)))

        try:
            # 1. 打开首页并登录
            print("[1/8] 打开首页并登录...")
            await page.goto("http://localhost:5173", wait_until="networkidle", timeout=60000)
            await page.wait_for_timeout(2000)
            await page.screenshot(path=f"{screenshot_dir}/full_01_login.png", full_page=True)

            # 登录
            await page.locator("input").first.fill("admin")
            await page.locator("input[type='password']").fill("admin123")
            await page.locator("button:has-text('登录')").click()
            await page.wait_for_timeout(3000)
            print("   登录完成")
            await page.screenshot(path=f"{screenshot_dir}/full_02_logged_in.png", full_page=True)

            # 2. 进入DND冒险大厅
            print("[2/8] 进入DND冒险大厅...")
            await page.locator(".el-sub-menu__title:has-text('DND')").click()
            await page.wait_for_timeout(1000)
            await page.locator(".el-menu-item:has-text('冒险大厅')").click()
            await page.wait_for_timeout(2000)
            print(f"   当前URL: {page.url}")
            await page.screenshot(path=f"{screenshot_dir}/full_03_dnd_lobby.png", full_page=True)

            # 3. 创建冒险
            print("[3/8] 创建冒险...")
            create_btn = page.locator("button:has-text('创建冒险')")
            if await create_btn.is_visible(timeout=3000):
                await create_btn.click()
                await page.wait_for_timeout(2000)
                await page.screenshot(path=f"{screenshot_dir}/full_04_create_dialog.png", full_page=True)

                # 填写冒险名称
                name_input = page.locator("input").first
                if await name_input.is_visible():
                    await name_input.fill("自动化测试冒险")
                    await page.wait_for_timeout(500)

                # 点击确认
                confirm = page.locator("button:has-text('确认')")
                if await confirm.is_visible():
                    await confirm.click()
                    await page.wait_for_timeout(3000)
                    print("   冒险创建成功")
                    await page.screenshot(path=f"{screenshot_dir}/full_05_after_create.png", full_page=True)
            else:
                print("   未找到创建按钮")

            # 4. 测试角色管理
            print("[4/8] 测试角色管理...")
            await page.locator(".el-sub-menu__title:has-text('DND')").click()
            await page.wait_for_timeout(1000)
            await page.locator(".el-menu-item:has-text('角色管理')").click()
            await page.wait_for_timeout(2000)
            print("   进入角色管理页面")
            await page.screenshot(path=f"{screenshot_dir}/full_06_characters.png", full_page=True)

            # 5. 测试AI对话
            print("[5/8] 测试AI对话...")
            await page.locator(".el-menu-item:has-text('智能对话')").click()
            await page.wait_for_timeout(2000)
            print("   进入AI对话页面")
            await page.screenshot(path=f"{screenshot_dir}/full_07_chat.png", full_page=True)

            # 发送消息
            msg_box = page.locator("textarea").first
            if await msg_box.is_visible():
                await msg_box.fill("你好，请介绍一下DND跑团系统")
                await page.wait_for_timeout(500)

                send_btn = page.locator("button:has-text('发送')")
                if await send_btn.is_visible():
                    await send_btn.click()
                    await page.wait_for_timeout(5000)
                    print("   消息已发送，等待回复...")
                    await page.screenshot(path=f"{screenshot_dir}/full_08_chat_response.png", full_page=True)

            # 6. 测试系统概览
            print("[6/8] 测试系统概览...")
            await page.locator(".el-menu-item:has-text('系统概览')").click()
            await page.wait_for_timeout(2000)
            print("   进入系统概览页面")
            await page.screenshot(path=f"{screenshot_dir}/full_09_dashboard.png", full_page=True)

            # 7. 测试音乐播放器
            print("[7/8] 测试音乐播放器...")
            await page.locator(".el-menu-item:has-text('音乐播放器')").click()
            await page.wait_for_timeout(2000)
            print("   进入音乐播放器页面")
            await page.screenshot(path=f"{screenshot_dir}/full_10_music.png", full_page=True)

            # 8. 错误总结
            print("[8/8] 测试总结...")
            if errors:
                print(f"   发现 {len(errors)} 个错误:")
                for e in errors[:5]:
                    print(f"     - {e[:100]}")
            else:
                print("   未检测到JavaScript错误!")

            print()
            print("="*60)
            print("所有测试完成!")
            print(f"截图保存在: {screenshot_dir}")
            print("="*60)

        except Exception as e:
            print(f"测试失败: {e}")
            import traceback
            traceback.print_exc()
            await page.screenshot(path=f"{screenshot_dir}/error.png", full_page=True)
        finally:
            await browser.close()

if __name__ == "__main__":
    asyncio.run(run_full_test())
