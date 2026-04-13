// DND功能测试脚本
const { chromium } = require('playwright');

async function runDndTests() {
  console.log('开始DND功能测试...\n');

  const browser = await chromium.launch({ headless: false });
  const context = await browser.newContext();
  const page = await context.newPage();

  // 监听控制台错误
  page.on('console', msg => {
    if (msg.type() === 'error') {
      console.log(`[Console Error] ${msg.text()}`);
    }
  });

  page.on('pageerror', err => {
    console.log(`[Page Error] ${err.message}`);
  });

  try {
    // 1. 打开前端页面
    console.log('1. 打开前端页面...');
    await page.goto('http://localhost:5173', { waitUntil: 'networkidle', timeout: 30000 });
    await page.waitForTimeout(2000);
    console.log('   首页加载成功\n');

    // 2. 截图首页
    await page.screenshot({ path: 'dnd_test_01_home.png', fullPage: true });
    console.log('   已保存截图: dnd_test_01_home.png\n');

    // 3. 获取页面快照，查找登录入口
    console.log('2. 查找登录入口...');
    const loginBtn = await page.locator('text=登录').first();
    if (await loginBtn.isVisible()) {
      console.log('   找到登录按钮，尝试登录...');
      await loginBtn.click();
      await page.waitForTimeout(1000);

      // 查找用户名和密码输入框
      const usernameInput = await page.locator('input').first();
      const passwordInput = await page.locator('input[type="password"]').first();

      if (await usernameInput.isVisible()) {
        await usernameInput.fill('admin');
        await passwordInput.fill('admin123');
        console.log('   已填写登录信息');

        // 点击登录
        const submitBtn = await page.locator('button[type="submit"]').first();
        await submitBtn.click();
        await page.waitForTimeout(2000);
        console.log('   登录完成\n');

        // 截图登录后页面
        await page.screenshot({ path: 'dnd_test_02_after_login.png', fullPage: true });
        console.log('   已保存截图: dnd_test_02_after_login.png\n');
      }
    } else {
      console.log('   未找到登录按钮，可能已登录\n');
    }

    // 4. 查找DND入口
    console.log('3. 查找DND入口...');
    await page.waitForTimeout(1000);

    // 尝试多种方式查找DND菜单
    const dndSelectors = [
      'text=DND',
      'text=跑团',
      'text=DnD',
      '[href*="dnd"]',
      'a:has-text("DND")',
      'a:has-text("跑团")'
    ];

    let foundDnd = false;
    for (const selector of dndSelectors) {
      const element = await page.locator(selector).first();
      if (await element.isVisible({ timeout: 1000 }).catch(() => false)) {
        console.log(`   找到DND入口: ${selector}`);
        await element.click();
        foundDnd = true;
        await page.waitForTimeout(2000);
        break;
      }
    }

    if (!foundDnd) {
      console.log('   未在页面找到DND入口，检查侧边栏...');
      // 尝试查找侧边栏
      const sidebarItems = await page.locator('.el-menu-item, .el-sub-menu').all();
      console.log(`   侧边栏菜单项数量: ${sidebarItems.length}`);
      for (let i = 0; i < Math.min(sidebarItems.length, 20); i++) {
        const text = await sidebarItems[i].textContent();
        console.log(`   菜单项 ${i + 1}: ${text?.trim()}`);
      }
    } {
      // 截图DND页面
      await page.screenshot({ path: 'dnd_test_03_dnd_page.png', fullPage: true });
      console.log('   已保存截图: dnd_test_03_dnd_page.png\n');

      // 5. 测试创建冒险
      console.log('4. 测试创建冒险...');
      await page.waitForTimeout(1000);

      const createBtnSelectors = [
        'text=创建冒险',
        'text=新建冒险',
        'button:has-text("创建")',
        'text=创建'
      ];

      for (const selector of createBtnSelectors) {
        const btn = await page.locator(selector).first();
        if (await btn.isVisible({ timeout: 1000 }).catch(() => false)) {
          console.log(`   找到创建按钮: ${selector}`);
          await btn.click();
          await page.waitForTimeout(1500);
          break;
        }
      }

      // 截图创建冒险弹窗
      await page.screenshot({ path: 'dnd_test_04_create_dialog.png', fullPage: true });
      console.log('   已保存截图: dnd_test_04_create_dialog.png\n');

      // 6. 测试创建角色
      console.log('5. 测试创建角色...');
      await page.keyboard.press('Escape');
      await page.waitForTimeout(500);

      const charTabSelectors = [
        'text=角色',
        'text=角色管理',
        '[tabindex]:has-text("角色")'
      ];

      for (const selector of charTabSelectors) {
        const tab = await page.locator(selector).first();
        if (await tab.isVisible({ timeout: 1000 }).catch(() => false)) {
          console.log(`   找到角色Tab: ${selector}`);
          await tab.click();
          await page.waitForTimeout(1500);
          break;
        }
      }

      // 截图角色管理页面
      await page.screenshot({ path: 'dnd_test_05_characters.png', fullPage: true });
      console.log('   已保存截图: dnd_test_05_characters.png\n');

      // 7. 测试地图功能
      console.log('6. 测试地图功能...');
      const mapTabSelectors = [
        'text=地图',
        'text=地图管理'
      ];

      for (const selector of mapTabSelectors) {
        const tab = await page.locator(selector).first();
        if (await tab.isVisible({ timeout: 1000 }).catch(() => false)) {
          console.log(`   找到地图Tab: ${selector}`);
          await tab.click();
          await page.waitForTimeout(1500);
          break;
        }
      }

      // 截图地图页面
      await page.screenshot({ path: 'dnd_test_06_maps.png', fullPage: true });
      console.log('   已保存截图: dnd_test_06_maps.png\n');
    }

    // 8. 总结
    console.log('='.repeat(50));
    console.log('测试完成！请查看生成的截图文件');
    console.log('='.repeat(50));

  } catch (error) {
    console.error('测试过程中发生错误:', error.message);
    await page.screenshot({ path: 'dnd_test_error.png', fullPage: true });
  } finally {
    await browser.close();
  }
}

runDndTests();
