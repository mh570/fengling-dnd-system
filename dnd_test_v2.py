"""
DND功能完整测试脚本 - 改进版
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
        # 启动浏览器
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
            await page.wait_for_timeout(2000)
            print("   首页加载成功")

            await page.screenshot(path=f"{screenshot_dir}/01_home.png", full_page=True)
            print(f"   截图已保存: 01_home.png")

            # 2. 登录
            print("\n2. 执行登录...")
            # 找到用户名输入框
            username_box = page.locator("input").first
            password_box = None

            # 查找所有input
            all_inputs = await page.locator("input").all()
            print(f"   找到 {len(all_inputs)} 个输入框")

            for i, inp in enumerate(all_inputs):
                placeholder = await inp.get_attribute("placeholder")
                inp_type = await inp.get_attribute("type")
                print(f"   输入框 {i}: type={inp_type}, placeholder={placeholder}")

            # 假设第一个是用户名，第二个是密码
            if len(all_inputs) >= 1:
                await all_inputs[0].fill("admin")
                print("   已填写用户名: admin")

            if len(all_inputs) >= 2:
                password_box = all_inputs[1]
                await password_box.fill("admin123")
                print("   已填写密码: admin123")

            await page.wait_for_timeout(500)
            await page.screenshot(path=f"{screenshot_dir}/02_login_form.png", full_page=True)

            # 查找登录按钮
            print("\n3. 查找登录按钮...")
            button_selectors = [
                "button[type='submit']",
                "button:has-text('登录')",
                ".el-button--primary",
                "button:has-text('登 录')",
            ]

            login_success = False
            for selector in button_selectors:
                try:
                    btn = page.locator(selector).first
                    if await btn.is_visible(timeout=1000):
                        print(f"   找到按钮: {selector}")
                        await btn.click()
                        await page.wait_for_timeout(3000)
                        login_success = True
                        break
                except:
                    continue

            await page.screenshot(path=f"{screenshot_dir}/03_after_login.png", full_page=True)
            print(f"   截图: 03_after_login.png")

            # 4. 获取当前URL和页面状态
            current_url = page.url
            print(f"\n4. 当前URL: {current_url}")

            # 等待页面稳定
            await page.wait_for_timeout(2000)

            # 5. 查找侧边栏菜单
            print("\n5. 查找侧边栏菜单...")
            # 尝试查找Element Plus菜单
            menu_items = await page.locator(".el-menu-item, .el-sub-menu__title").all()
            print(f"   找到 {len(menu_items)} 个菜单项")

            menu_texts = []
            for i, item in enumerate(menu_items):
                text = await item.text_content()
                menu_texts.append(text.strip())
                if i < 30:
                    print(f"   {i+1}. {text.strip()}")

            # 6. 查找DND入口
            print("\n6. 查找DND入口...")
            dnd_keywords = ["DND", "dnd", "跑团", "DnD"]

            for keyword in dnd_keywords:
                for i, text in enumerate(menu_texts):
                    if keyword.lower() in text.lower():
                        print(f"   找到DND入口: '{text}' (索引 {i})")
                        # 点击对应的菜单项
                        if i < len(menu_items):
                            await menu_items[i].click()
                            await page.wait_for_timeout(3000)
                            break

            current_url = page.url
            print(f"   当前URL: {current_url}")
            await page.screenshot(path=f"{screenshot_dir}/04_after_nav.png", full_page=True)

            # 7. 检查是否在DND页面
            if "dnd" in current_url.lower():
                print("\n7. 成功进入DND页面，开始功能测试...")

                await page.wait_for_timeout(2000)

                # 7.1 创建冒险
                print("\n7.1 测试创建冒险...")
                create_btn_selectors = [
                    "text=创建冒险",
                    "text=新建冒险",
                    "button:has-text('创建')",
                    ".el-button:has-text('创建')",
                ]

                for selector in create_btn_selectors:
                    try:
                        btn = page.locator(selector).first
                        if await btn.is_visible(timeout=1000):
                            print(f"   找到创建按钮: {selector}")
                            await btn.click()
                            await page.wait_for_timeout(2000)
                            break
                    except:
                        continue

                await page.screenshot(path=f"{screenshot_dir}/05_create_dialog.png", full_page=True)

                # 填写冒险名称
                try:
                    name_input = page.locator("input").first
                    await name_input.fill("测试冒险-自动化")
                    await page.wait_for_timeout(500)

                    # 查找确认按钮
                    confirm_btn = page.locator("button:has-text('确认'), button:has-text('创建')").first
                    if await confirm_btn.is_visible(timeout=1000):
                        await confirm_btn.click()
                        print("   点击确认按钮")
                        await page.wait_for_timeout(2000)
                except Exception as e:
                    print(f"   填写冒险信息: {e}")

                await page.screenshot(path=f"{screenshot_dir}/06_after_create.png", full_page=True)

                # 7.2 测试角色管理
                print("\n7.2 测试角色管理...")
                await page.keyboard.press("Escape")
                await page.wait_for_timeout(1000)

                # 点击角色Tab
                try:
                    char_tab = page.locator("text=角色").first
                    if await char_tab.is_visible(timeout=1000):
                        await char_tab.click()
                        await page.wait_for_timeout(2000)
                        print("   点击角色Tab")
                except:
                    pass

                await page.screenshot(path=f"{screenshot_dir}/07_characters.png", full_page=True)

                # 7.3 测试地图功能
                print("\n7.3 测试地图功能...")
                try:
                    map_tab = page.locator("text=地图").first
                    if await map_tab.is_visible(timeout=1000):
                        await map_tab.click()
                        await page.wait_for_timeout(2000)
                        print("   点击地图Tab")
                except:
                    pass

                await page.screenshot(path=f"{screenshot_dir}/08_maps.png", full_page=True)

                # 7.4 测试AI对话
                print("\n7.4 测试AI对话...")
                try:
                    # 返回主布局
                    await page.goto("http://localhost:5173", wait_until="networkidle")
                    await page.wait_for_timeout(2000)

                    # 查找AI/Chat入口
                    chat_keywords = ["AI", "chat", "Chat", "对话"]
                    for keyword in chat_keywords:
                        chat_btn = page.locator(f"text={keyword}").first
                        if await chat_btn.is_visible(timeout=1000):
                            await chat_btn.click()
                            await page.wait_for_timeout(2000)
                            print(f"   进入{kkeyword}页面")
                            break

                    await page.screenshot(path=f"{screenshot_dir}/09_ai_chat.png", full_page=True)
                except Exception as e:
                    print(f"   AI对话测试: {e}")

            else:
                print("\n未找到DND入口，请手动检查菜单")

            # 8. 错误报告
            print("\n" + "=" * 60)
            if errors:
                print("控制台错误:")
                for err in errors[:15]:
                    print(f"   {err}")
                if len(errors) > 15:
                    print(f"   ... 还有 {len(errors) - 15} 个错误")
            else:
                print("未检测到控制台错误!")
            print("=" * 60)

            print("\n测试完成!")
            print(f"截图保存在: {screenshot_dir}")
            print("=" * 60)

            await asyncio.sleep(3)

        except Exception as e:
            print(f"\n测试过程中发生错误: {e}")
            await page.screenshot(path=f"{screenshot_dir}/error.png", full_page=True)
            import traceback
            traceback.print_exc()
        finally:
            await browser.close()

if __name__ == "__main__":
    asyncio.run(run_dnd_tests())
