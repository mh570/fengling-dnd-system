<template>
  <div class="character-form-dialog">
    <el-dialog
      v-model="dialogVisible"
      :title="isEditing ? '编辑角色' : '创建角色'"
      width="950px"
      :close-on-click-modal="false"
      destroy-on-close
    >
      <div class="form-container">
        <el-tabs type="border-card" v-model="activeTab">
          
          <!-- ==================== Tab 1: 基础信息 ==================== -->
          <el-tab-pane label="基础信息" name="basic">
            <el-form :model="formData" label-width="100px" class="character-form">
              <el-row :gutter="20">
                <el-col :span="12">
                  <el-form-item label="角色名称" required>
                    <el-input v-model="formData.name" placeholder="输入角色名" />
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item label="角色类型" required>
                    <el-select v-model="formData.type" style="width: 100%">
                      <el-option label="玩家主角" value="PLAYER" />
                      <el-option label="DM" value="DM" />
                      <el-option label="NPC" value="NPC" />
                      <el-option label="AI伙伴" value="PARTNER" />
                    </el-select>
                  </el-form-item>
                </el-col>
              </el-row>

              <el-row :gutter="20">
                <el-col :span="12">
                  <el-form-item label="种族">
                    <el-select v-model="formData.race" style="width: 100%" placeholder="选择种族" filterable allow-create>
                      <el-option label="人类" value="人类" />
                      <el-option label="精灵" value="精灵" />
                      <el-option label="矮人" value="矮人" />
                      <el-option label="半身人" value="半身人" />
                      <el-option label="侏儒" value="侏儒" />
                      <el-option label="兽人" value="兽人" />
                      <el-option label="龙裔" value="龙裔" />
                      <el-option label="提夫林" value="提夫林" />
                      <el-option label="半精灵" value="半精灵" />
                      <el-option label="半兽人" value="半兽人" />
                    </el-select>
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item label="职业">
                    <el-select v-model="formData.characterClass" style="width: 100%" placeholder="选择职业" filterable allow-create>
                      <el-option label="战士" value="战士" />
                      <el-option label="法师" value="法师" />
                      <el-option label="牧师" value="牧师" />
                      <el-option label="游侠" value="游侠" />
                      <el-option label="盗贼" value="盗贼" />
                      <el-option label="吟游诗人" value="吟游诗人" />
                      <el-option label="野蛮人" value="野蛮人" />
                      <el-option label="圣武士" value="圣武士" />
                      <el-option label="术士" value="术士" />
                      <el-option label="德鲁伊" value="德鲁伊" />
                      <el-option label="武僧" value="武僧" />
                      <el-option label="契术师" value="契术师" />
                    </el-select>
                  </el-form-item>
                </el-col>
              </el-row>

              <el-row :gutter="20">
                <el-col :span="8">
                  <el-form-item label="等级">
                    <el-input-number v-model="formData.level" :min="1" :max="20" style="width: 100%" />
                  </el-form-item>
                </el-col>
                <el-col :span="8">
                  <el-form-item label="阵营">
                    <el-select v-model="formData.alignment" style="width: 100%">
                      <el-option label="守善" value="守善" />
                      <el-option label="中立善" value="中立善" />
                      <el-option label="混乱善" value="混乱善" />
                      <el-option label="守序中立" value="守序中立" />
                      <el-option label="绝对中立" value="绝对中立" />
                      <el-option label="混乱中立" value="混乱中立" />
                      <el-option label="守序恶" value="守序恶" />
                      <el-option label="中立恶" value="中立恶" />
                      <el-option label="混乱恶" value="混乱恶" />
                    </el-select>
                  </el-form-item>
                </el-col>
                <el-col :span="8">
                  <el-form-item label="性别">
                    <el-select v-model="formData.gender" style="width: 100%">
                      <el-option label="男" value="男" />
                      <el-option label="女" value="女" />
                      <el-option label="无性别" value="无性别" />
                    </el-select>
                  </el-form-item>
                </el-col>
              </el-row>

              <el-row :gutter="20">
                <el-col :span="12">
                  <el-form-item label="头像URL">
                    <el-input v-model="formData.avatar" placeholder="输入头像URL或点击AI生成">
                      <template #append>
                        <el-button @click="generateAvatar" :loading="generatingAvatar">AI生成</el-button>
                      </template>
                    </el-input>
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item label="年龄">
                    <el-input v-model="formData.age" placeholder="如：24岁" />
                  </el-form-item>
                </el-col>
              </el-row>

              <el-row :gutter="20">
                <el-col :span="12">
                  <el-form-item label="情感分类">
                    <el-select v-model="formData.emotionalCategory" style="width: 100%">
                      <el-option label="陪伴" value="COMPANION" />
                      <el-option label="恋爱" value="ROMANCE" />
                      <el-option label="朋友" value="FRIEND" />
                      <el-option label="幻想" value="FANTASY" />
                    </el-select>
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item label="恋人标记">
                    <el-switch v-model="formData.isLover" active-text="是" inactive-text="否" />
                  </el-form-item>
                </el-col>
              </el-row>

              <el-row :gutter="20">
                <el-col :span="12">
                  <el-form-item label="偏好模型">
                    <el-select v-model="formData.preferredModel" style="width: 100%" placeholder="使用默认模型" clearable>
                      <el-option label="通义千问" value="qwen" />
                      <el-option label="DeepSeek" value="deepseek" />
                      <el-option label="Dolphin" value="dolphin-mistral" />
                      <el-option label="Hermes3" value="hermes3" />
                    </el-select>
                  </el-form-item>
                </el-col>
              </el-row>
            </el-form>
          </el-tab-pane>

          <!-- ==================== Tab 2: 外貌描写 ==================== -->
          <el-tab-pane label="外貌描写" name="appearance">
            <el-form :model="formData" label-width="100px" class="character-form">
              <el-form-item label="整体外貌">
                <el-input
                  v-model="formData.overallAppearance"
                  type="textarea"
                  :rows="4"
                  placeholder="详细描述角色的外貌特征、体态、气质等，用于AI理解和对话..."
                />
              </el-form-item>

              <el-form-item label="SD提示词">
                <el-input
                  v-model="formData.appearancePrompt"
                  type="textarea"
                  :rows="3"
                  placeholder="用于AI绘图的Stable Diffusion提示词"
                />
              </el-form-item>

              <el-divider content-position="left">身体尺寸</el-divider>

              <el-row :gutter="20">
                <el-col :span="8">
                  <el-form-item label="体型">
                    <el-select v-model="formData.bodySize" style="width: 100%">
                      <el-option label="娇小" value="娇小" />
                      <el-option label="小巧" value="小巧" />
                      <el-option label="中等" value="中等" />
                      <el-option label="丰满" value="丰满" />
                      <el-option label="高大" value="高大" />
                    </el-select>
                  </el-form-item>
                </el-col>
                <el-col :span="8">
                  <el-form-item label="身高(cm)">
                    <el-input-number v-model="formData.height" :min="100" :max="250" style="width: 100%" />
                  </el-form-item>
                </el-col>
                <el-col :span="8">
                  <el-form-item label="体重(kg)">
                    <el-input-number v-model="formData.weight" :min="30" :max="200" style="width: 100%" />
                  </el-form-item>
                </el-col>
              </el-row>

              <el-row :gutter="20">
                <el-col :span="8">
                  <el-form-item label="胸部">
                    <el-select v-model="formData.chestSize" style="width: 100%">
                      <el-option label="平坦" value="平坦" />
                      <el-option label="微隆" value="微隆" />
                      <el-option label="适中" value="适中" />
                      <el-option label="饱满" value="饱满" />
                      <el-option label="硕大" value="硕大" />
                    </el-select>
                  </el-form-item>
                </el-col>
                <el-col :span="8">
                  <el-form-item label="腰围(cm)">
                    <el-input-number v-model="formData.waistSize" :min="40" :max="150" style="width: 100%" />
                  </el-form-item>
                </el-col>
                <el-col :span="8">
                  <el-form-item label="臀部">
                    <el-select v-model="formData.hipSize" style="width: 100%">
                      <el-option label="纤巧" value="纤巧" />
                      <el-option label="适中" value="适中" />
                      <el-option label="圆润" value="圆润" />
                      <el-option label="丰满" value="丰满" />
                    </el-select>
                  </el-form-item>
                </el-col>
              </el-row>

              <el-divider content-position="left">面部特征</el-divider>

              <el-row :gutter="20">
                <el-col :span="8">
                  <el-form-item label="瞳色">
                    <el-input v-model="formData.eyeColor" placeholder="如：异瞳-左黄右红、金色" />
                  </el-form-item>
                </el-col>
                <el-col :span="8">
                  <el-form-item label="发色">
                    <el-input v-model="formData.hairColor" placeholder="如：银灰长发、金色短发" />
                  </el-form-item>
                </el-col>
                <el-col :span="8">
                  <el-form-item label="发型">
                    <el-input v-model="formData.hairStyle" placeholder="如：波浪长发、刘海" />
                  </el-form-item>
                </el-col>
              </el-row>

              <el-divider content-position="left">穿着打扮</el-divider>

              <el-row :gutter="20">
                <el-col :span="12">
                  <el-form-item label="主要服装">
                    <el-input v-model="formData.mainOutfit" placeholder="如：深蓝星纹法师袍" />
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item label="服装风格">
                    <el-select v-model="formData.outfitStyle" style="width: 100%">
                      <el-option label="日常" value="日常" />
                      <el-option label="法师正装" value="法师正装" />
                      <el-option label="战斗装" value="战斗装" />
                      <el-option label="礼服" value="礼服" />
                      <el-option label="休闲" value="休闲" />
                    </el-select>
                  </el-form-item>
                </el-col>
              </el-row>

              <el-form-item label="配饰">
                <el-input v-model="formData.accessories" placeholder="用逗号分隔，如：法杖,魔法书,项链" />
              </el-form-item>
            </el-form>
          </el-tab-pane>

          <!-- ==================== Tab 3: 性格设定 ==================== -->
          <el-tab-pane label="性格设定" name="personality">
            <el-form :model="formData" label-width="100px" class="character-form">
              <el-form-item label="性格标签">
                <el-select
                  v-model="formData.personalityTagsArray"
                  multiple
                  filterable
                  allow-create
                  default-first-option
                  placeholder="输入或选择性格标签"
                  style="width: 100%"
                >
                  <el-option label="温柔" value="温柔" />
                  <el-option label="傲娇" value="傲娇" />
                  <el-option label="腹黑" value="腹黑" />
                  <el-option label="阳光" value="阳光" />
                  <el-option label="高冷" value="高冷" />
                  <el-option label="呆萌" value="呆萌" />
                  <el-option label="成熟" value="成熟" />
                  <el-option label="活泼" value="活泼" />
                  <el-option label="内向" value="内向" />
                  <el-option label="占有欲强" value="占有欲强" />
                  <el-option label="忠诚" value="忠诚" />
                  <el-option label="狡黠" value="狡黠" />
                  <el-option label="善良" value="善良" />
                  <el-option label="冷漠" value="冷漠" />
                  <el-option label="狂野" value="狂野" />
                  <el-option label="好奇心强" value="好奇心强" />
                  <el-option label="坚毅果敢" value="坚毅果敢" />
                </el-select>
              </el-form-item>

              <el-row :gutter="20">
                <el-col :span="12">
                  <el-form-item label="表层性格">
                    <el-input v-model="formData.surfacePersonality" type="textarea" :rows="3" placeholder="外在表现出的性格特征" />
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item label="内在性格">
                    <el-input v-model="formData.innerPersonality" type="textarea" :rows="3" placeholder="隐藏的真实性格" />
                  </el-form-item>
                </el-col>
              </el-row>

              <el-form-item label="矛盾点">
                <el-input v-model="formData.contradiction" type="textarea" :rows="2" placeholder="角色的内在矛盾，如：渴望被爱却害怕亲密" />
              </el-form-item>

              <el-form-item label="说话风格">
                <el-input v-model="formData.speakingStyle" placeholder="如：轻声细语、豪爽冷淡" />
              </el-form-item>

              <el-row :gutter="20">
                <el-col :span="12">
                  <el-form-item label="口头禅">
                    <el-input v-model="formData.catchphrase" placeholder="角色的口头禅" />
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item label="语气">
                    <el-select v-model="formData.toneOfVoice" style="width: 100%">
                      <el-option label="温和文雅" value="温和文雅" />
                      <el-option label="豪爽" value="豪爽" />
                      <el-option label="冷淡" value="冷淡" />
                      <el-option label="热情" value="热情" />
                      <el-option label="成熟稳重" value="成熟稳重" />
                      <el-option label="俏皮可爱" value="俏皮可爱" />
                    </el-select>
                  </el-form-item>
                </el-col>
              </el-row>

              <el-row :gutter="20">
                <el-col :span="12">
                  <el-form-item label="喜欢">
                    <el-input v-model="formData.likes" placeholder="用逗号分隔" />
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item label="讨厌">
                    <el-input v-model="formData.dislikes" placeholder="用逗号分隔" />
                  </el-form-item>
                </el-col>
              </el-row>
            </el-form>
          </el-tab-pane>

          <!-- ==================== Tab 4: 背景故事 ==================== -->
          <el-tab-pane label="背景故事" name="background">
            <el-form :model="formData" label-width="100px" class="character-form">
              <el-form-item label="背景故事">
                <el-input
                  v-model="formData.backstory"
                  type="textarea"
                  :rows="8"
                  placeholder="详细描述角色的背景故事、经历、出身等（300-500字）..."
                />
              </el-form-item>

              <el-row :gutter="20">
                <el-col :span="12">
                  <el-form-item label="出生地">
                    <el-input v-model="formData.birthplace" placeholder="角色的出生地" />
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item label="现所在地">
                    <el-input v-model="formData.currentLocation" placeholder="角色现在生活的地方" />
                  </el-form-item>
                </el-col>
              </el-row>

              <el-row :gutter="20">
                <el-col :span="12">
                  <el-form-item label="所属势力">
                    <el-input v-model="formData.faction" placeholder="角色所属的势力或派系" />
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item label="宗教信仰">
                    <el-input v-model="formData.religion" placeholder="角色的宗教信仰" />
                  </el-form-item>
                </el-col>
              </el-row>

              <el-form-item label="掌握语言">
                <el-input v-model="formData.languages" placeholder="角色掌握的语言，用逗号分隔" />
              </el-form-item>
            </el-form>
          </el-tab-pane>

          <!-- ==================== Tab 5: DND属性 ==================== -->
          <el-tab-pane label="DND属性" name="dnd">
            <el-form :model="formData" label-width="80px" class="character-form">
              <el-divider content-position="left">六维属性</el-divider>

              <el-row :gutter="16">
                <el-col :span="4">
                  <el-form-item label="力量">
                    <el-input-number v-model="formData.strength" :min="1" :max="30" size="small" style="width: 100%" />
                  </el-form-item>
                </el-col>
                <el-col :span="4">
                  <el-form-item label="敏捷">
                    <el-input-number v-model="formData.dexterity" :min="1" :max="30" size="small" style="width: 100%" />
                  </el-form-item>
                </el-col>
                <el-col :span="4">
                  <el-form-item label="体质">
                    <el-input-number v-model="formData.constitution" :min="1" :max="30" size="small" style="width: 100%" />
                  </el-form-item>
                </el-col>
                <el-col :span="4">
                  <el-form-item label="智力">
                    <el-input-number v-model="formData.intelligence" :min="1" :max="30" size="small" style="width: 100%" />
                  </el-form-item>
                </el-col>
                <el-col :span="4">
                  <el-form-item label="感知">
                    <el-input-number v-model="formData.wisdom" :min="1" :max="30" size="small" style="width: 100%" />
                  </el-form-item>
                </el-col>
                <el-col :span="4">
                  <el-form-item label="魅力">
                    <el-input-number v-model="formData.charisma" :min="1" :max="30" size="small" style="width: 100%" />
                  </el-form-item>
                </el-col>
              </el-row>

              <el-divider content-position="left">战斗属性</el-divider>

              <el-row :gutter="20">
                <el-col :span="6">
                  <el-form-item label="HP">
                    <el-input-number v-model="formData.maxHp" :min="1" :max="999" style="width: 100%" />
                  </el-form-item>
                </el-col>
                <el-col :span="6">
                  <el-form-item label="AC">
                    <el-input-number v-model="formData.armorClass" :min="1" :max="30" style="width: 100%" />
                  </el-form-item>
                </el-col>
                <el-col :span="6">
                  <el-form-item label="速度">
                    <el-input v-model="formData.speed" placeholder="30ft." />
                  </el-form-item>
                </el-col>
                <el-col :span="6">
                  <el-form-item label="先攻">
                    <el-input-number v-model="formData.initiativeBonus" :min="-10" :max="20" style="width: 100%" />
                  </el-form-item>
                </el-col>
              </el-row>

              <el-divider content-position="left">法术属性</el-divider>

              <el-row :gutter="20">
                <el-col :span="8">
                  <el-form-item label="施法属性">
                    <el-select v-model="formData.spellcastingAbility" style="width: 100%">
                      <el-option label="智力(INT)" value="INT" />
                      <el-option label="感知(WIS)" value="WIS" />
                      <el-option label="魅力(CHA)" value="CHA" />
                    </el-select>
                  </el-form-item>
                </el-col>
                <el-col :span="8">
                  <el-form-item label="法术DC">
                    <el-input-number v-model="formData.spellSaveDc" :min="1" :max="30" style="width: 100%" />
                  </el-form-item>
                </el-col>
                <el-col :span="8">
                  <el-form-item label="法术攻击">
                    <el-input-number v-model="formData.spellAttackBonus" :min="-10" :max="20" style="width: 100%" />
                  </el-form-item>
                </el-col>
              </el-row>

              <el-form-item label="技能熟练">
                <el-input v-model="formData.skills" type="textarea" :rows="2" placeholder="角色熟练的技能，如：隐匿,观察,说服" />
              </el-form-item>
            </el-form>
          </el-tab-pane>

          <!-- ==================== Tab 6: AI Prompt ==================== -->
          <el-tab-pane label="AI Prompt" name="prompt">
            <el-form :model="formData" label-width="100px" class="character-form">
              <el-form-item label="打招呼消息">
                <el-input
                  v-model="formData.greetingMessage"
                  type="textarea"
                  :rows="2"
                  placeholder="角色首次对话时的问候语..."
                />
              </el-form-item>

              <el-form-item label="前置词">
                <el-input
                  v-model="formData.frontPrompt"
                  type="textarea"
                  :rows="4"
                  placeholder="AI输出前思考的内容，如角色专属世界观、人物设定..."
                />
              </el-form-item>

              <el-form-item label="系统提示词">
                <el-input
                  v-model="formData.systemPrompt"
                  type="textarea"
                  :rows="4"
                  placeholder="回复格式和约束规则..."
                />
              </el-form-item>

              <el-form-item label="后置词">
                <el-input
                  v-model="formData.backPrompt"
                  type="textarea"
                  :rows="3"
                  placeholder="AI输出时最后看到的内容，如破甲指令..."
                />
              </el-form-item>

              <el-divider content-position="left">示例对话</el-divider>

              <div class="example-dialogue">
                <div
                  v-for="(dialogue, index) in formData.exampleDialogue"
                  :key="index"
                  class="dialogue-item"
                >
                  <el-row :gutter="10" align="middle">
                    <el-col :span="4">
                      <el-select v-model="dialogue.role" size="small">
                        <el-option label="用户" value="user" />
                        <el-option label="角色" value="assistant" />
                      </el-select>
                    </el-col>
                    <el-col :span="18">
                      <el-input v-model="dialogue.content" size="small" placeholder="对话内容..." />
                    </el-col>
                    <el-col :span="2">
                      <el-button size="small" type="danger" @click="removeDialogue(index)">删除</el-button>
                    </el-col>
                  </el-row>
                </div>
                <el-button type="primary" plain size="small" @click="addDialogue">+ 添加示例</el-button>
              </div>
            </el-form>
          </el-tab-pane>

          <!-- ==================== Tab 7: 核心属性 ==================== -->
          <el-tab-pane label="核心属性" name="core">
            <div class="core-attr-notice">
              <el-alert type="info" :closable="false" show-icon>
                <template #title>
                  <strong>与DND规则整合说明</strong>
                </template>
                <ul class="attr-integration-list">
                  <li><strong>外貌</strong> → 影响角色魅力(CHA)表现，关联社交检定</li>
                  <li><strong>天真度</strong> → 影响意志(WIS)检定，天真度低更难抵抗诱惑</li>
                  <li><strong>认知广度</strong> → 影响洞察/感知，配合WIS使用</li>
                  <li><strong>解放度</strong> → 影响社交场合主动性，关联魅力检定</li>
                  <li><strong>展示欲</strong> → 影响表演(Performance)检定</li>
                  <li><strong>探索欲</strong> → 影响对禁忌/非人类事物的知识检定</li>
                </ul>
              </el-alert>
            </div>

            <el-form :model="formData" label-width="90px" class="character-form">
              <el-row :gutter="16">
                <el-col :span="12">
                  <el-form-item label="外貌">
                    <el-slider v-model="formData.beauty" :min="0" :max="6" :step="1" show-stops />
                    <div class="attr-value-display">{{ getBeautyDesc(formData.beauty) }}</div>
                  </el-form-item>
                </el-col>
              </el-row>

              <el-row :gutter="16">
                <el-col :span="12">
                  <el-form-item label="天真度">
                    <el-slider v-model="formData.purity" :min="0" :max="7" :step="1" show-stops />
                    <div class="attr-value-display">{{ getPurityDesc(formData.purity) }}</div>
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item label="意识">
                    <el-slider v-model="formData.awareness" :min="0" :max="7" :step="1" show-stops />
                    <div class="attr-value-display">{{ getAwarenessDesc(formData.awareness) }}</div>
                  </el-form-item>
                </el-col>
              </el-row>

              <el-row :gutter="16">
                <el-col :span="12">
                  <el-form-item label="解放度">
                    <el-slider v-model="formData.lewdness" :min="0" :max="6" :step="1" show-stops />
                    <div class="attr-value-display">{{ getLewdnessDesc(formData.lewdness) }}</div>
                  </el-form-item>
                </el-col>
              </el-row>

              <el-row :gutter="16">
                <el-col :span="12">
                  <el-form-item label="展示欲">
                    <el-slider v-model="formData.exhibitionism" :min="0" :max="6" :step="1" show-stops />
                    <div class="attr-value-display">{{ getExhibitionismDesc(formData.exhibitionism) }}</div>
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item label="探索欲">
                    <el-slider v-model="formData.xenophilia" :min="0" :max="6" :step="1" show-stops />
                    <div class="attr-value-display">{{ getXenophiliaDesc(formData.xenophilia) }}</div>
                  </el-form-item>
                </el-col>
              </el-row>
            </el-form>
          </el-tab-pane>

        </el-tabs>
      </div>

      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleSubmit" :loading="submitting">
          {{ isEditing ? '保存' : '创建' }}
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { unifiedCharacterApi, type UnifiedCharacter, type ExampleDialogue } from '@/api/dndUnified'

// Props
const props = defineProps<{
  modelValue: boolean
  character?: Partial<UnifiedCharacter>
}>()

// Emits
const emit = defineEmits<{
  (e: 'update:modelValue', value: boolean): void
  (e: 'success', character: UnifiedCharacter): void
}>()

// 状态
const dialogVisible = computed({
  get: () => props.modelValue,
  set: (val) => emit('update:modelValue', val)
})

const activeTab = ref('basic')
const submitting = ref(false)
const generatingAvatar = ref(false)
const isEditing = computed(() => !!props.character?.characterId)

// 表单数据
const formData = ref<Partial<UnifiedCharacter>>({
  type: 'PARTNER',
  emotionalCategory: 'COMPANION',
  isLover: false,
  level: 1,
  strength: 10,
  dexterity: 10,
  constitution: 10,
  intelligence: 10,
  wisdom: 10,
  charisma: 10,
  maxHp: 10,
  currentHp: 10,
  armorClass: 10,
  speed: '30ft.',
  initiativeBonus: 0,
  proficiencyBonus: 2,
  // 核心属性默认值
  purity: 5,
  beauty: 3,
  physique: 3,
  willpower: 3,
  awareness: 4,
  lewdness: 0,
  exhibitionism: 0,
  xenophilia: 0,
  // 敏感度默认值
  mouthSensitivity: 1.0,
  chestSensitivity: 1.0,
  analSensitivity: 1.0,
  genitalSensitivity: 1.0,
  // 示例对话
  exampleDialogue: []
})

// 性格标签数组
const formData_personalityTagsArray = computed({
  get: () => {
    if (!formData.value.personalityTags) return []
    if (Array.isArray(formData.value.personalityTags)) return formData.value.personalityTags
    try {
      return JSON.parse(formData.value.personalityTags as string)
    } catch {
      return (formData.value.personalityTags as string).split(',').map(t => t.trim()).filter(Boolean)
    }
  },
  set: (val) => {
    formData.value.personalityTags = val
  }
})

// 监听编辑对象变化
watch(() => props.character, (char) => {
  if (char) {
    formData.value = {
      ...formData.value,
      ...char,
      personalityTagsArray: formData_personalityTagsArray.value
    }
  }
}, { immediate: true, deep: true })

// 属性描述函数
function getBeautyDesc(val: number | undefined): string {
  if (!val) return '其貌不扬'
  if (val <= 1) return '可爱动人'
  if (val <= 3) return '容貌出众'
  if (val <= 5) return '美丽动人'
  return '惊为天人'
}

function getPurityDesc(val: number | undefined): string {
  if (!val) return '阅历丰富'
  if (val <= 2) return '有所经历'
  if (val <= 5) return '天真无邪'
  return '如白纸纯净'
}

function getAwarenessDesc(val: number | undefined): string {
  if (!val) return '懵懂无知'
  if (val <= 2) return '天真单纯'
  if (val <= 4) return '心思细腻'
  if (val <= 6) return '洞察秋毫'
  return '超然于世'
}

function getLewdnessDesc(val: number | undefined): string {
  if (!val) return '克制内敛'
  if (val <= 2) return '略显被动'
  if (val <= 4) return '主动热情'
  return '彻底解放'
}

function getExhibitionismDesc(val: number | undefined): string {
  if (!val) return '腼腆害羞'
  if (val <= 2) return '小有胆量'
  if (val <= 4) return '大胆开放'
  return '坦然展示'
}

function getXenophiliaDesc(val: number | undefined): string {
  if (!val) return '循规蹈矩'
  if (val <= 2) return '保守接受'
  if (val <= 4) return '充满好奇'
  return '勇于探索'
}

// 示例对话操作
function addDialogue() {
  if (!formData.value.exampleDialogue) {
    formData.value.exampleDialogue = []
  }
  formData.value.exampleDialogue.push({ role: 'user', content: '' })
}

function removeDialogue(index: number) {
  formData.value.exampleDialogue?.splice(index, 1)
}

// AI生成头像
function generateAvatar() {
  if (!formData.value.appearancePrompt) {
    ElMessage.warning('请先填写SD提示词')
    return
  }
  generatingAvatar.value = true
  // TODO: 调用AI生成头像接口
  setTimeout(() => {
    generatingAvatar.value = false
    ElMessage.info('AI生成头像功能开发中')
  }, 1000)
}

// 提交表单
async function handleSubmit() {
  if (!formData.value.name) {
    ElMessage.warning('请输入角色名')
    return
  }

  submitting.value = true
  try {
    // 处理提交数据
    const submitData = {
      ...formData.value,
      personalityTags: Array.isArray(formData.value.personalityTags)
        ? JSON.stringify(formData.value.personalityTags)
        : formData.value.personalityTags
    }

    if (isEditing.value) {
      await unifiedCharacterApi.update(props.character!.characterId!, submitData)
      ElMessage.success('保存成功')
    } else {
      await unifiedCharacterApi.create(submitData)
      ElMessage.success('创建成功')
    }
    
    dialogVisible.value = false
    emit('success', submitData as UnifiedCharacter)
  } catch (e: any) {
    ElMessage.error(e.message || (isEditing.value ? '保存失败' : '创建失败'))
  } finally {
    submitting.value = false
  }
}

// 暴露方法
defineExpose({
  openForWizard: () => {
    // 加载默认法师角色
    const { getDefaultElaraWizard } = require('@/api/dndUnified')
    formData.value = {
      ...getDefaultElaraWizard(),
      characterId: undefined
    }
    dialogVisible.value = true
  }
})
</script>

<style scoped>
.form-container {
  max-height: 65vh;
  overflow-y: auto;
}

.character-form :deep(.el-form-item) {
  margin-bottom: 14px;
}

.character-form :deep(.el-divider__text) {
  font-weight: bold;
  color: #409eff;
}

.attr-value-display {
  text-align: center;
  font-size: 12px;
  color: #409eff;
  margin-top: 4px;
  font-weight: 500;
}

.core-attr-notice {
  margin-bottom: 16px;
}

.attr-integration-list {
  margin: 8px 0 0 0;
  padding-left: 20px;
  font-size: 13px;
  line-height: 1.8;
}

.attr-integration-list li {
  margin-bottom: 4px;
}

.example-dialogue {
  padding: 12px;
  background: #f5f7fa;
  border-radius: 8px;
}

.dialogue-item {
  margin-bottom: 12px;
}
</style>
