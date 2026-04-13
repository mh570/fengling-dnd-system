"""
DND功能完整测试脚本
使用Python Playwright进行浏览器自动化测试
"""
import asyncio
from playwright.async_api import async_playwright
import os

async def run_dnd_tests():
    print("=" * 60)
    print("DND功能测试开始")
    print("=" * 60)

    # 确保截图目录存在
    screenshot_dir = "c:/Users/mh570/Desktop/fengling/dnd_test_screenshots"
    os.makedirs(screenshot_dir, exist_ok=True)

    async with async_playwright() as p:
        # 启动带界面的浏览器
        browser = await p.chromium.launch(headless=False)
        context = await browser.new_context(viewport={"width": 1920, "height": 1080})
        page = await context.new_page()

        # 收集控制台错误
        errors = []
        page.on("console", lambda msg: errors.append(f"[{msg.type}] {msg.text}") if msg.type == "error" else None)
        page.on("pageerror", lambda err: errors.append(f"[PageError] {err}"))

        try:
            # 1. 打开前端页面
            print("\n1. 打开前端页面...")
            await page.goto("http://localhost:5173", wait_until="networkidle", timeout=60000)
            await page.wait_for_timeout(3000)
            print("   首页加载成功")

            # 截图首页
            await page.screenshot(path=f"{screenshot_dir}/01_home.png", full_page=True)
            print(f"   截图已保存: 01_home.png")

            # 2. 查找并点击登录按钮
            print("\n2. 查找登录入口...")
            login_selectors = [
                "text=登录",
                "text=登录",
                "button:has-text('登录')",
                "a:has-text('登录')",
            ]

            logged_in = False
            for selector in login_selectors:
                try:
                    element = page.locator(selector).first
                    if await element.is_visible(timeout=2000):
                        print(f"   找到登录元素: {selector}")
                        await element.click()
                        await page.wait_for_timeout(2000)
                        logged_in = True
                        break
                except:
                    continue

            if not logged_in:
                print("   未找到登录按钮，可能已登录")

            await page.screenshot(path=f"{screenshot_dir}/02_before_login.png", full_page=True)
            print(f"   截图: 02_before_login.png")

            # 尝试登录
            try:
                username_input = page.locator("input").first
                password_input = page.locator("input[type='password']").first

                if await username_input.is_visible(timeout=2000):
                    print("   填写登录信息...")
                    await username_input.fill("admin")
                    await password_input.fill("admin123")

                    # 点击提交按钮
                    submit_btn = page.locator("button[type='submit']").first
                    await submit_btn.click()
                    await page.wait_for_timeout(3000)
                    print("   登录完成")

                    await page.screenshot(path=f"{screenshot_dir}/03_after_login.png", full_page=True)
                    print(f"   截图: 03_after_login.png")
            except Exception as e:
                print(f"   登录尝试: {e}")

            # 3. 查找DND菜单入口
            print("\n3. 查找DND入口...")
            await page.wait_for_timeout(1000)

            dnd_selectors = [
                "text=DND",
                "text=跑团",
                "a:has-text('DND')",
                "a:has-text('跑团')",
                "[href*='dnd']",
                "[href*='DND']",
            ]

            found_dnd = False
            for selector in dnd_selectors:
                try:
                    element = page.locator(selector).first
                    if await element.is_visible(timeout=2000):
                        print(f"   找到DND入口: {selector}")
                        await element.click()
                        await page.wait_for_timeout(3000)
                        found_dnd = True
                        break
                except:
                    continue

            if not found_dnd:
                print("   未在主菜单找到DND入口，检查侧边栏...")
                # 打印所有菜单项
                menu_items = await page.locator(".el-menu-item, .el-menu-item span, .el-sub-menu__title").all_text_contents()
                print(f"   菜单项数量: {len(menu_items)}")
                for i, item in enumerate(menu_items[:20]):
                    print(f"   {i+1}. {item.strip()}")

            await page.screenshot(path=f"{screenshot_dir}/04_dnd_page.png", full_page=True)
            print(f"   截图: 04_dnd_page.png")

            # 4. 测试创建冒险
            print("\n4. 测试创建冒险...")
            await page.wait_for_timeout(1000)

            create_selectors = [
                "text=创建冒险",
                "text=新建冒险",
                "text=创建",
                "button:has-text('创建')",
            ]

            for selector in create_selectors:
                try:
                    element = page.locator(selector).first
                    if await element.is_visible(timeout=2000):
                        print(f"   找到创建按钮: {selector}")
                        await element.click()
                        await page.wait_for_timeout(2000)
                        break
                except:
                    continue

            await page.screenshot(path=f"{screenshot_dir}/05_create_dialog.png", full_page=True)
            print(f"   截图: 05_create_dialog.png")

            # 尝试填写冒险信息
            try:
                inputs = await page.locator("input").all()
                if len(inputs) > 0:
                    print(f"   找到 {len(inputs)} 个输入框")
                    # 填写冒险名称
                    await inputs[0].fill("测试冒险-自动化")
                    await page.wait_for_timeout(500)
                    await page.screenshot(path=f"{screenshot_dir}/06_filled_form.png", full_page=True)
                    print(f"   截图: 06_filled_form.png")
            except Exception as e:
                print(f"   填写表单: {e}")

            # 5. 测试角色管理
            print("\n5. 测试角色管理...")
            await page.keyboard.press("Escape")
            await page.wait_for_timeout(1000)

            char_tab_selectors = ["text=角色", "text=角色管理"]
            for selector in char_tab_selectors:
                try:
                    element = page.locator(selector).first
                    if await element.is_visible(timeout=2000):
                        print(f"   点击角色Tab: {selector}")
                        await element.click()
                        await page.wait_for_timeout(2000)
                        break
                except:
                    continue

            await page.screenshot(path=f"{screenshot_dir}/07_characters.png", full_page=True)
            print(f"   截图: 07_characters.png")

            # 6. 测试地图功能
            print("\n6. 测试地图功能...")
            map_tab_selectors = ["text=地图", "text=地图管理"]
            for selector in map_tab_selectors:
                try:
                    element = page.locator(selector).first
                    if await element.is_visible(timeout=2000):
                        print(f"   点击地图Tab: {selector}")
                        await element.click()
                        await page.wait_for_timeout(2000)
                        break
                except:
                    continue

            await page.screenshot(path=f"{screenshot_dir}/08_maps.png", full_page=True)
            print(f"   截图: 08_maps.png")

            # 7. 进入冒险界面测试
            print("\n7. 进入冒险界面测试...")
            # 尝试点击一个冒险进入
            session_items = await page.locator("[class*='session'], [class*='adventure'], .el-card").all()
            if session_items:
                print(f"   找到 {len(session_items)} 个冒险/卡片元素")
                try:
                    await session_items[0].click()
                    await page.wait_for_timeout(3000)
                    await page.screenshot(path=f"{screenshot_dir}/09_adventure_view.png", full_page=True)
                    print(f"   截图: 09_adventure_view.png")
                except:
                    pass

            # 8. 报告错误
            if errors:
                print("\n" + "=" * 60)
                print("控制台错误:")
                for err in errors[:10]:  # 只显示前10个
                    print(f"   {err}")
                if len(errors) > 10:
                    print(f"   ... 还有 {len(errors) - 10} 个错误")
            else:
                print("\n" + "=" * 60)
                print("未检测到控制台错误!")

            print("\n" + "=" * 60)
            print("测试完成！")
            print(f"截图保存在: {screenshot_dir}")
            print("=" * 60)

            # 等待用户查看
            await asyncio.sleep(5)

        except Exception as e:
            print(f"\n测试过程中发生错误: {e}")
            await page.screenshot(path=f"{screenshot_dir}/error.png", full_page=True)
            import traceback
            traceback.print_exc()
        finally:
            await browser.close()

if __name__ == "__main__":
    asyncio.run(run_dnd_tests())
