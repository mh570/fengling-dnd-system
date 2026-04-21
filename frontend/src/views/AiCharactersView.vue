<template>
  <div class="ai-characters-view">
    <!-- 头部工具栏 -->
    <div class="header">
      <h2>角色管理</h2>
      <div class="header-actions">
        <el-input
          v-model="searchKeyword"
          placeholder="搜索角色..."
          prefix-icon="Search"
          clearable
          style="width: 200px"
          @input="handleSearch"
        />
        <el-select v-model="filterType" placeholder="角色类型" clearable style="width: 120px" @change="loadCharacters">
          <el-option label="全部" value="" />
          <el-option label="伙伴" value="PARTNER" />
          <el-option label="DM" value="DM" />
          <el-option label="玩家" value="PLAYER" />
        </el-select>
        <el-select v-model="filterEmotional" placeholder="情感分类" clearable style="width: 120px" @change="loadCharacters">
          <el-option label="全部" value="" />
          <el-option label="陪伴" value="COMPANION" />
          <el-option label="恋爱" value="ROMANCE" />
          <el-option label="朋友" value="FRIEND" />
          <el-option label="幻想" value="FANTASY" />
        </el-select>
        <el-button type="primary" @click="openCreateDialog">创建角色</el-button>
      </div>
    </div>

    <!-- 角色卡片列表 -->
    <div class="character-grid">
      <el-card
        v-for="char in filteredCharacters"
        :key="char.characterId"
        class="character-card"
        :class="{ 'is-lover': char.isLover }"
        shadow="hover"
      >
        <template #header>
          <div class="card-header">
            <div class="avatar-name">
              <el-avatar :size="40" :src="char.avatar" icon="User" />
              <div class="name-info">
                <span class="name">{{ char.name }}</span>
                <div class="tags">
                  <el-tag size="small" :type="getTypeColor(char.roleType || char.characterType)">
                    {{ getTypeLabel(char.roleType || char.characterType) }}
                  </el-tag>
                  <el-tag v-if="char.isLover" size="small" type="danger">恋人</el-tag>
                  <el-tag v-if="char.emotionalCategory" size="small" type="warning">
                    {{ getEmotionalLabel(char.emotionalCategory) }}
                  </el-tag>
                </div>
              </div>
            </div>
          </div>
        </template>

        <div class="card-body">
          <!-- 基础信息 -->
          <div class="basic-info">
            <div class="info-row" v-if="char.age || char.gender">
              <span>{{ [char.age, char.gender].filter(Boolean).join(' / ') }}</span>
            </div>
            <div class="info-row">
              <span class="label">种族：</span>
              <span>{{ char.race || '未知' }}</span>
            </div>
            <div class="info-row">
              <span class="label">职业：</span>
              <span>{{ char.occupation || char.characterClass || '未知' }}</span>
            </div>
            <div class="info-row" v-if="char.level">
              <span class="label">等级：</span>
              <span>LVL {{ char.level }}</span>
            </div>
          </div>

          <!-- 六维属性 -->
          <div class="abilities-grid" v-if="char.strength">
            <div class="ability">
              <span class="ability-name">STR</span>
              <span class="ability-value">{{ char.strength }}</span>
            </div>
            <div class="ability">
              <span class="ability-name">DEX</span>
              <span class="ability-value">{{ char.dexterity }}</span>
            </div>
            <div class="ability">
              <span class="ability-name">CON</span>
              <span class="ability-value">{{ char.constitution }}</span>
            </div>
            <div class="ability">
              <span class="ability-name">INT</span>
              <span class="ability-value">{{ char.intelligence }}</span>
            </div>
            <div class="ability">
              <span class="ability-name">WIS</span>
              <span class="ability-value">{{ char.wisdom }}</span>
            </div>
            <div class="ability">
              <span class="ability-name">CHA</span>
              <span class="ability-value">{{ char.charisma }}</span>
            </div>
          </div>

          <!-- 战斗属性 -->
          <div class="combat-info" v-if="char.maxHp">
            <el-tag type="danger">HP: {{ char.maxHp }}</el-tag>
            <el-tag>AC: {{ char.armorClass || 10 }}</el-tag>
            <el-tag type="info">速度: {{ char.speed || '30ft.' }}</el-tag>
          </div>

          <!-- 性格标签 -->
          <div class="personality-tags" v-if="char.personalityTags">
            <el-tag v-for="tag in parseTags(char.personalityTags)" :key="tag" size="small" style="margin: 2px">
              {{ tag }}
            </el-tag>
          </div>

          <!-- 性格描述 -->
          <div class="personality" v-if="char.personality">
            <p>{{ char.personality }}</p>
          </div>
        </div>

        <template #footer>
          <div class="card-footer">
            <el-button size="small" @click="viewDetail(char)">详情</el-button>
            <el-button size="small" type="warning" @click="handleEdit(char)">编辑</el-button>
            <el-button size="small" type="danger" @click="handleDelete(char)">删除</el-button>
            <el-button size="small" type="primary" @click="summonCharacter(char)">召唤</el-button>
          </div>
        </template>
      </el-card>
    </div>

    <!-- 空状态 -->
    <el-empty v-if="filteredCharacters.length === 0" description="暂无角色" />

    <!-- 角色详情对话框 -->
    <el-dialog v-model="detailDialogVisible" :title="selectedChar?.name" width="800px">
      <div v-if="selectedChar" class="detail-content">
        <el-tabs>
          <el-tab-pane label="基础信息">
            <el-descriptions :column="2" border>
              <el-descriptions-item label="年龄">{{ selectedChar.age || '未知' }}</el-descriptions-item>
              <el-descriptions-item label="性别">{{ selectedChar.gender || '未知' }}</el-descriptions-item>
              <el-descriptions-item label="种族">{{ selectedChar.race || '未知' }}</el-descriptions-item>
              <el-descriptions-item label="职业">{{ selectedChar.occupation || selectedChar.characterClass || '未知' }}</el-descriptions-item>
              <el-descriptions-item label="等级">{{ selectedChar.level || 1 }}</el-descriptions-item>
              <el-descriptions-item label="阵营">{{ selectedChar.alignment || '中立' }}</el-descriptions-item>
              <el-descriptions-item label="角色类型">{{ getTypeLabel(selectedChar.roleType || selectedChar.characterType) }}</el-descriptions-item>
              <el-descriptions-item label="情感分类">{{ getEmotionalLabel(selectedChar.emotionalCategory) }}</el-descriptions-item>
            </el-descriptions>
          </el-tab-pane>

          <el-tab-pane label="外貌描写">
            <div class="detail-section">
              <h4>整体外貌</h4>
              <p>{{ selectedChar.overallAppearance || selectedChar.appearance || '暂无描述' }}</p>
            </div>
            <div class="detail-section" v-if="selectedChar.height || selectedChar.bodySize">
              <h4>身体尺寸</h4>
              <el-descriptions :column="3" border size="small">
                <el-descriptions-item label="体型">{{ selectedChar.bodySize || '中等' }}</el-descriptions-item>
                <el-descriptions-item label="身高">{{ selectedChar.height ? selectedChar.height + 'cm' : '-' }}</el-descriptions-item>
                <el-descriptions-item label="体重">{{ selectedChar.weight ? selectedChar.weight + 'kg' : '-' }}</el-descriptions-item>
                <el-descriptions-item label="胸部">{{ selectedChar.chestSize || '-' }}</el-descriptions-item>
                <el-descriptions-item label="腰围">{{ selectedChar.waistSize ? selectedChar.waistSize + 'cm' : '-' }}</el-descriptions-item>
                <el-descriptions-item label="臀部">{{ selectedChar.hipSize || '-' }}</el-descriptions-item>
                <el-descriptions-item label="肤色">{{ selectedChar.skinTone || '-' }}</el-descriptions-item>
              </el-descriptions>
            </div>
            <div class="detail-section" v-if="selectedChar.eyeColor || selectedChar.hairColor">
              <h4>面部特征</h4>
              <p>瞳色：{{ selectedChar.eyeColor || '-' }}</p>
              <p>发色：{{ selectedChar.hairColor || '-' }}</p>
              <p>发型：{{ selectedChar.hairStyle || '-' }}</p>
            </div>
          </el-tab-pane>

          <el-tab-pane label="性格设定">
            <div class="detail-section" v-if="selectedChar.personalityTags">
              <h4>性格标签</h4>
              <el-tag v-for="tag in parseTags(selectedChar.personalityTags)" :key="tag" style="margin: 4px">
                {{ tag }}
              </el-tag>
            </div>
            <div class="detail-section">
              <h4>性格描述</h4>
              <p>{{ selectedChar.personality || '暂无描述' }}</p>
            </div>
            <div class="detail-section" v-if="selectedChar.surfacePersonality">
              <h4>表层性格</h4>
              <p>{{ selectedChar.surfacePersonality }}</p>
            </div>
            <div class="detail-section" v-if="selectedChar.innerPersonality">
              <h4>内在性格</h4>
              <p>{{ selectedChar.innerPersonality }}</p>
            </div>
            <div class="detail-section" v-if="selectedChar.contradiction">
              <h4>矛盾点</h4>
              <p>{{ selectedChar.contradiction }}</p>
            </div>
            <div class="detail-section" v-if="selectedChar.speakingStyle">
              <h4>说话风格</h4>
              <p>{{ selectedChar.speakingStyle }}</p>
            </div>
            <div class="detail-section" v-if="selectedChar.catchphrase">
              <h4>口头禅</h4>
              <p>{{ selectedChar.catchphrase }}</p>
            </div>
          </el-tab-pane>

          <el-tab-pane label="背景故事">
            <p>{{ selectedChar.background || selectedChar.backstory || '暂无背景' }}</p>
          </el-tab-pane>

          <el-tab-pane label="DND属性" v-if="selectedChar.strength">
            <el-descriptions :column="2" border>
              <el-descriptions-item label="HP">{{ selectedChar.maxHp }}</el-descriptions-item>
              <el-descriptions-item label="AC">{{ selectedChar.armorClass }}</el-descriptions-item>
              <el-descriptions-item label="速度">{{ selectedChar.speed }}</el-descriptions-item>
              <el-descriptions-item label="先攻">{{ selectedChar.initiativeBonus || 0 }}</el-descriptions-item>
            </el-descriptions>
            <div class="detail-abilities">
              <el-tag type="info">力量 {{ selectedChar.strength }}</el-tag>
              <el-tag type="info">敏捷 {{ selectedChar.dexterity }}</el-tag>
              <el-tag type="info">体质 {{ selectedChar.constitution }}</el-tag>
              <el-tag type="info">智力 {{ selectedChar.intelligence }}</el-tag>
              <el-tag type="info">感知 {{ selectedChar.wisdom }}</el-tag>
              <el-tag type="info">魅力 {{ selectedChar.charisma }}</el-tag>
            </div>
          </el-tab-pane>

          <el-tab-pane label="AI设定">
            <div class="detail-section" v-if="selectedChar.frontPrompt">
              <h4>前置词</h4>
              <pre class="prompt-content">{{ selectedChar.frontPrompt }}</pre>
            </div>
            <div class="detail-section" v-if="selectedChar.systemPrompt">
              <h4>系统提示词</h4>
              <pre class="prompt-content">{{ selectedChar.systemPrompt }}</pre>
            </div>
            <div class="detail-section" v-if="selectedChar.backPrompt">
              <h4>后置词</h4>
              <pre class="prompt-content">{{ selectedChar.backPrompt }}</pre>
            </div>
          </el-tab-pane>
        </el-tabs>
      </div>
      <template #footer>
        <el-button @click="detailDialogVisible = false">关闭</el-button>
        <el-button type="primary" @click="handleEdit(selectedChar!); detailDialogVisible = false">编辑此角色</el-button>
      </template>
    </el-dialog>

    <!-- 创建/编辑角色对话框 -->
    <el-dialog
      v-model="showCreateDialog"
      :title="isEditing ? '编辑角色' : '创建角色'"
      width="900px"
      :close-on-click-modal="false"
    >
      <div class="form-container">
        <el-tabs type="border-card">
          <!-- 基础信息 -->
          <el-tab-pane label="基础信息">
            <el-form :model="newChar" label-width="100px" class="character-form">
              <el-row :gutter="20">
                <el-col :span="12">
                  <el-form-item label="角色名称" required>
                    <el-input v-model="newChar.name" placeholder="输入角色名" />
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item label="角色类型" required>
                    <el-select v-model="newChar.roleType" style="width: 100%">
                      <el-option label="伙伴" value="PARTNER" />
                      <el-option label="DM" value="DM" />
                      <el-option label="玩家" value="PLAYER" />
                    </el-select>
                  </el-form-item>
                </el-col>
              </el-row>

              <el-row :gutter="20">
                <el-col :span="24">
                  <el-form-item label="头像URL">
                    <el-input v-model="newChar.avatar" placeholder="输入头像URL或点击AI生成">
                      <template #append>
                        <el-button @click="generateAvatar">AI生成</el-button>
                      </template>
                    </el-input>
                  </el-form-item>
                </el-col>
              </el-row>

              <el-row :gutter="20">
                <el-col :span="8">
                  <el-form-item label="年龄">
                    <el-input v-model="newChar.age" placeholder="如：18岁" />
                  </el-form-item>
                </el-col>
                <el-col :span="8">
                  <el-form-item label="性别">
                    <el-select v-model="newChar.gender" style="width: 100%" placeholder="选择性别">
                      <el-option label="男" value="男" />
                      <el-option label="女" value="女" />
                      <el-option label="无性别" value="无性别" />
                    </el-select>
                  </el-form-item>
                </el-col>
                <el-col :span="8">
                  <el-form-item label="职业/身份">
                    <el-input v-model="newChar.occupation" placeholder="角色职业或身份" />
                  </el-form-item>
                </el-col>
              </el-row>

              <el-row :gutter="20">
                <el-col :span="12">
                  <el-form-item label="情感分类">
                    <el-select v-model="newChar.emotionalCategory" style="width: 100%" placeholder="选择情感分类">
                      <el-option label="陪伴" value="COMPANION" />
                      <el-option label="恋爱" value="ROMANCE" />
                      <el-option label="朋友" value="FRIEND" />
                      <el-option label="幻想" value="FANTASY" />
                    </el-select>
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item label="恋人标记">
                    <el-switch v-model="newChar.isLover" active-text="是" inactive-text="否" />
                  </el-form-item>
                </el-col>
              </el-row>

              <el-row :gutter="20">
                <el-col :span="12">
                  <el-form-item label="种族">
                    <el-select v-model="newChar.race" style="width: 100%" placeholder="选择种族" filterable allow-create>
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
                  <el-form-item label="阵营">
                    <el-select v-model="newChar.alignment" style="width: 100%">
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
              </el-row>
            </el-form>
          </el-tab-pane>

          <!-- 外貌描写 -->
          <el-tab-pane label="外貌描写">
            <el-form :model="newChar" label-width="100px" class="character-form">
              <el-form-item label="整体外貌">
                <el-input
                  v-model="newChar.overallAppearance"
                  type="textarea"
                  :rows="4"
                  placeholder="详细描述角色的外貌特征、体态、气质等，用于AI理解和对话..."
                />
              </el-form-item>

              <el-form-item label="SD提示词">
                <el-input
                  v-model="newChar.appearancePrompt"
                  type="textarea"
                  :rows="3"
                  placeholder="用于AI绘图的Stable Diffusion提示词，如: masterpiece, best quality, 1girl, silver hair..."
                />
              </el-form-item>

              <el-divider content-position="left">身体部位</el-divider>

              <el-row :gutter="20">
                <el-col :span="8">
                  <el-form-item label="体型">
                    <el-select v-model="newChar.bodySize" style="width: 100%" placeholder="选择体型">
                      <el-option label="娇小" value="娇小" />
                      <el-option label="小巧" value="小巧" />
                      <el-option label="中等" value="中等" />
                      <el-option label="高大" value="高大" />
                    </el-select>
                  </el-form-item>
                </el-col>
                <el-col :span="8">
                  <el-form-item label="身高(cm)">
                    <el-input-number v-model="newChar.height" :min="100" :max="250" style="width: 100%" />
                  </el-form-item>
                </el-col>
                <el-col :span="8">
                  <el-form-item label="体重(kg)">
                    <el-input-number v-model="newChar.weight" :min="30" :max="200" style="width: 100%" />
                  </el-form-item>
                </el-col>
              </el-row>

              <el-row :gutter="20">
                <el-col :span="8">
                  <el-form-item label="胸部">
                    <el-select v-model="newChar.chestSize" style="width: 100%" placeholder="选择胸部大小">
                      <el-option label="平坦" value="平坦" />
                      <el-option label="微隆" value="微隆" />
                      <el-option label="小巧" value="小巧" />
                      <el-option label="偏小" value="偏小" />
                      <el-option label="坚挺" value="坚挺" />
                      <el-option label="适中" value="适中" />
                      <el-option label="饱满" value="饱满" />
                      <el-option label="硕大" value="硕大" />
                      <el-option label="丰腴" value="丰腴" />
                      <el-option label="高耸" value="高耸" />
                      <el-option label="巨大" value="巨大" />
                      <el-option label="庞大" value="庞大" />
                      <el-option label="宏伟" value="宏伟" />
                    </el-select>
                  </el-form-item>
                </el-col>
                <el-col :span="8">
                  <el-form-item label="腰围(cm)">
                    <el-input-number v-model="newChar.waistSize" :min="40" :max="150" style="width: 100%" />
                  </el-form-item>
                </el-col>
                <el-col :span="8">
                  <el-form-item label="臀部">
                    <el-select v-model="newChar.hipSize" style="width: 100%" placeholder="选择臀部大小">
                      <el-option label="纤巧" value="纤巧" />
                      <el-option label="苗条" value="苗条" />
                      <el-option label="适中" value="适中" />
                      <el-option label="软弹" value="软弹" />
                      <el-option label="柔软" value="柔软" />
                      <el-option label="圆润" value="圆润" />
                      <el-option label="丰满" value="丰满" />
                      <el-option label="硕大" value="硕大" />
                      <el-option label="巨大" value="巨大" />
                    </el-select>
                  </el-form-item>
                </el-col>
              </el-row>

              <el-row :gutter="20">
                <el-col :span="12">
                  <el-form-item label="肤色">
                    <el-select v-model="newChar.skinTone" style="width: 100%">
                      <el-option label="白皙" value="白皙" />
                      <el-option label="自然" value="自然" />
                      <el-option label="小麦色" value="小麦色" />
                      <el-option label="古铜色" value="古铜色" />
                      <el-option label="其他" value="其他" />
                    </el-select>
                  </el-form-item>
                </el-col>
              </el-row>

              <el-divider content-position="left">面部特征</el-divider>

              <el-row :gutter="20">
                <el-col :span="12">
                  <el-form-item label="脸型">
                    <el-input v-model="newChar.faceShape" placeholder="如：鹅蛋脸、瓜子脸、圆脸" />
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item label="瞳色">
                    <el-input v-model="newChar.eyeColor" placeholder="如：异瞳-左黄右红、金色" />
                  </el-form-item>
                </el-col>
              </el-row>

              <el-row :gutter="20">
                <el-col :span="12">
                  <el-form-item label="发色">
                    <el-input v-model="newChar.hairColor" placeholder="如：银灰长发、金色短发" />
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item label="发型">
                    <el-input v-model="newChar.hairStyle" placeholder="如：波浪长发、刘海" />
                  </el-form-item>
                </el-col>
              </el-row>

              <el-form-item label="特殊特征">
                <el-checkbox-group v-model="newChar.specialFeatures">
                  <el-checkbox label="cat_ears">猫耳</el-checkbox>
                  <el-checkbox label="fox_ears">狐耳</el-checkbox>
                  <el-checkbox label="horns">兽角</el-checkbox>
                  <el-checkbox label="wings">翅膀</el-checkbox>
                  <el-checkbox label="tail">尾巴</el-checkbox>
                  <el-checkbox label="heterochromia">异瞳</el-checkbox>
                </el-checkbox-group>
              </el-form-item>

              <el-divider content-position="left">穿着打扮</el-divider>

              <el-row :gutter="20">
                <el-col :span="12">
                  <el-form-item label="主要服装">
                    <el-input v-model="newChar.mainOutfit" placeholder="如：黑色吊带裙+白高领" />
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item label="服装风格">
                    <el-select v-model="newChar.outfitStyle" style="width: 100%">
                      <el-option label="日常" value="日常" />
                      <el-option label="哥特" value="哥特" />
                      <el-option label="制服" value="制服" />
                      <el-option label="和服" value="和服" />
                      <el-option label="洛丽塔" value="洛丽塔" />
                      <el-option label="泳装" value="泳装" />
                      <el-option label="睡衣" value="睡衣" />
                      <el-option label="战斗装" value="战斗装" />
                    </el-select>
                  </el-form-item>
                </el-col>
              </el-row>

              <el-row :gutter="20">
                <el-col :span="12">
                  <el-form-item label="服装色调">
                    <el-input v-model="newChar.outfitColor" placeholder="如：深红、黑色+金色" />
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item label="腿部穿着">
                    <el-input v-model="newChar.legwear" placeholder="如：黑丝白丝各一" />
                  </el-form-item>
                </el-col>
              </el-row>

              <el-form-item label="配饰">
                <el-input v-model="newChar.accessories" placeholder="用逗号分隔，如：红星徽章,项链,耳环" />
              </el-form-item>
            </el-form>
          </el-tab-pane>

          <!-- 性格设定 -->
          <el-tab-pane label="性格设定">
            <el-form :model="newChar" label-width="100px" class="character-form">
              <el-form-item label="性格标签">
                <el-select
                  v-model="newChar.personalityTags"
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
                </el-select>
              </el-form-item>

              <el-row :gutter="20">
                <el-col :span="12">
                  <el-form-item label="表层性格">
                    <el-input v-model="newChar.surfacePersonality" type="textarea" :rows="2" placeholder="外在表现出的性格特征" />
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item label="内在性格">
                    <el-input v-model="newChar.innerPersonality" type="textarea" :rows="2" placeholder="隐藏的真实性格" />
                  </el-form-item>
                </el-col>
              </el-row>

              <el-form-item label="矛盾点">
                <el-input v-model="newChar.contradiction" type="textarea" :rows="2" placeholder="角色的内在矛盾，如：渴望被爱却害怕亲密" />
              </el-form-item>

              <el-form-item label="动机目标">
                <el-input v-model="newChar.motivation" type="textarea" :rows="2" placeholder="角色的主要动机和目标" />
              </el-form-item>

              <el-form-item label="成长轨迹">
                <el-input v-model="newChar.growthArc" type="textarea" :rows="2" placeholder="角色性格的成长变化" />
              </el-form-item>

              <el-divider content-position="left">说话风格</el-divider>

              <el-row :gutter="20">
                <el-col :span="12">
                  <el-form-item label="整体风格">
                    <el-input v-model="newChar.speakingStyle" placeholder="如：轻声细语、豪爽冷淡" />
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item label="口头禅">
                    <el-input v-model="newChar.catchphrase" placeholder="角色的口头禅" />
                  </el-form-item>
                </el-col>
              </el-row>

              <el-row :gutter="20">
                <el-col :span="12">
                  <el-form-item label="语气">
                    <el-select v-model="newChar.toneOfVoice" style="width: 100%">
                      <el-option label="轻声细语" value="轻声细语" />
                      <el-option label="豪爽" value="豪爽" />
                      <el-option label="冷淡" value="冷淡" />
                      <el-option label="热情" value="热情" />
                      <el-option label="成熟稳重" value="成熟稳重" />
                      <el-option label="俏皮可爱" value="俏皮可爱" />
                    </el-select>
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item label="说话习惯">
                    <el-input v-model="newChar.speakingHabit" placeholder="如：说话时喜欢加'喵'" />
                  </el-form-item>
                </el-col>
              </el-row>

              <el-form-item label="语言风格">
                <el-input v-model="newChar.languageStyle" placeholder="如：文绉绉、网络用语、方言" />
              </el-form-item>

              <el-divider content-position="left">兴趣爱好</el-divider>

              <el-row :gutter="20">
                <el-col :span="12">
                  <el-form-item label="喜欢的事物">
                    <el-input v-model="newChar.likes" placeholder="用逗号分隔" />
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item label="讨厌的事物">
                    <el-input v-model="newChar.dislikes" placeholder="用逗号分隔" />
                  </el-form-item>
                </el-col>
              </el-row>

              <el-row :gutter="20">
                <el-col :span="12">
                  <el-form-item label="爱好">
                    <el-input v-model="newChar.hobbies" placeholder="用逗号分隔" />
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item label="最喜欢的食物">
                    <el-input v-model="newChar.favoriteFood" placeholder="如：草莓蛋糕" />
                  </el-form-item>
                </el-col>
              </el-row>

              <el-form-item label="禁忌话题">
                <el-input v-model="newChar.taboos" placeholder="角色不愿提及的话题或行为" />
              </el-form-item>
            </el-form>
          </el-tab-pane>

          <!-- 背景故事 -->
          <el-tab-pane label="背景故事">
            <el-form :model="newChar" label-width="100px" class="character-form">
              <el-form-item label="背景故事">
                <el-input
                  v-model="newChar.background"
                  type="textarea"
                  :rows="8"
                  placeholder="详细描述角色的背景故事、经历、出身等（300-500字）..."
                />
              </el-form-item>

              <el-row :gutter="20">
                <el-col :span="12">
                  <el-form-item label="出生地">
                    <el-input v-model="newChar.birthplace" placeholder="角色的出生地" />
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item label="现所在地">
                    <el-input v-model="newChar.currentLocation" placeholder="角色现在生活的地方" />
                  </el-form-item>
                </el-col>
              </el-row>

              <el-row :gutter="20">
                <el-col :span="12">
                  <el-form-item label="所属势力">
                    <el-input v-model="newChar.faction" placeholder="角色所属的势力或派系" />
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item label="宗教信仰">
                    <el-input v-model="newChar.religion" placeholder="角色的宗教信仰" />
                  </el-form-item>
                </el-col>
              </el-row>

              <el-form-item label="掌握语言">
                <el-input v-model="newChar.languages" placeholder="角色掌握的语言，用逗号分隔" />
              </el-form-item>
            </el-form>
          </el-tab-pane>

          <!-- DND设定 -->
          <el-tab-pane label="DND设定">
            <el-form :model="newChar" label-width="100px" class="character-form">
              <el-row :gutter="20">
                <el-col :span="8">
                  <el-form-item label="种族">
                    <el-select v-model="newChar.race" style="width: 100%" placeholder="选择DND种族" filterable allow-create>
                      <el-option label="人类" value="人类" />
                      <el-option label="精灵" value="精灵" />
                      <el-option label="矮人" value="矮人" />
                      <el-option label="半身人" value="半身人" />
                      <el-option label="侏儒" value="侏儒" />
                      <el-option label="兽人" value="兽人" />
                      <el-option label="龙裔" value="龙裔" />
                      <el-option label="提夫林" value="提夫林" />
                    </el-select>
                  </el-form-item>
                </el-col>
                <el-col :span="8">
                  <el-form-item label="职业">
                    <el-select v-model="newChar.characterClass" style="width: 100%" placeholder="选择职业" filterable allow-create>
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
                <el-col :span="8">
                  <el-form-item label="等级">
                    <el-input-number v-model="newChar.level" :min="1" :max="20" style="width: 100%" />
                  </el-form-item>
                </el-col>
              </el-row>

              <el-divider content-position="left">六维属性</el-divider>

              <el-row :gutter="16">
                <el-col :span="4">
                  <el-form-item label="力量" label-width="50px">
                    <el-input-number v-model="newChar.strength" :min="1" :max="30" size="small" style="width: 100%" />
                  </el-form-item>
                </el-col>
                <el-col :span="4">
                  <el-form-item label="敏捷" label-width="50px">
                    <el-input-number v-model="newChar.dexterity" :min="1" :max="30" size="small" style="width: 100%" />
                  </el-form-item>
                </el-col>
                <el-col :span="4">
                  <el-form-item label="体质" label-width="50px">
                    <el-input-number v-model="newChar.constitution" :min="1" :max="30" size="small" style="width: 100%" />
                  </el-form-item>
                </el-col>
                <el-col :span="4">
                  <el-form-item label="智力" label-width="50px">
                    <el-input-number v-model="newChar.intelligence" :min="1" :max="30" size="small" style="width: 100%" />
                  </el-form-item>
                </el-col>
                <el-col :span="4">
                  <el-form-item label="感知" label-width="50px">
                    <el-input-number v-model="newChar.wisdom" :min="1" :max="30" size="small" style="width: 100%" />
                  </el-form-item>
                </el-col>
                <el-col :span="4">
                  <el-form-item label="魅力" label-width="50px">
                    <el-input-number v-model="newChar.charisma" :min="1" :max="30" size="small" style="width: 100%" />
                  </el-form-item>
                </el-col>
              </el-row>

              <el-divider content-position="left">战斗属性</el-divider>

              <el-row :gutter="20">
                <el-col :span="8">
                  <el-form-item label="HP">
                    <el-input-number v-model="newChar.maxHp" :min="1" :max="999" style="width: 100%" />
                  </el-form-item>
                </el-col>
                <el-col :span="8">
                  <el-form-item label="护甲值AC">
                    <el-input-number v-model="newChar.armorClass" :min="1" :max="30" style="width: 100%" />
                  </el-form-item>
                </el-col>
                <el-col :span="8">
                  <el-form-item label="速度">
                    <el-input v-model="newChar.speed" placeholder="30ft." />
                  </el-form-item>
                </el-col>
              </el-row>

              <el-row :gutter="20">
                <el-col :span="8">
                  <el-form-item label="先攻加值">
                    <el-input-number v-model="newChar.initiativeBonus" :min="-10" :max="20" style="width: 100%" />
                  </el-form-item>
                </el-col>
                <el-col :span="8">
                  <el-form-item label="熟练加值">
                    <el-input-number v-model="newChar.proficiencyBonus" :min="1" :max="6" style="width: 100%" />
                  </el-form-item>
                </el-col>
                <el-col :span="8">
                  <el-form-item label="被动感知">
                    <el-input-number v-model="newChar.passivePerception" :min="1" :max="30" style="width: 100%" />
                  </el-form-item>
                </el-col>
              </el-row>

              <el-row :gutter="20">
                <el-col :span="12">
                  <el-form-item label="施法关键属性">
                    <el-select v-model="newChar.spellcastingAbility" style="width: 100%">
                      <el-option label="智力" value="INT" />
                      <el-option label="感知" value="WIS" />
                      <el-option label="魅力" value="CHA" />
                    </el-select>
                  </el-form-item>
                </el-col>
                <el-col :span="6">
                  <el-form-item label="法术豁免DC">
                    <el-input-number v-model="newChar.spellSaveDc" :min="1" :max="30" style="width: 100%" />
                  </el-form-item>
                </el-col>
                <el-col :span="6">
                  <el-form-item label="法术攻击">
                    <el-input-number v-model="newChar.spellAttackBonus" :min="-10" :max="20" style="width: 100%" />
                  </el-form-item>
                </el-col>
              </el-row>

              <el-form-item label="技能熟练">
                <el-input v-model="newChar.skills" type="textarea" :rows="2" placeholder="角色熟练的技能，如：隐匿,观察,说服" />
              </el-form-item>

              <el-form-item label="背景">
                <el-input v-model="newChar.backstory" type="textarea" :rows="3" placeholder="DND背景故事" />
              </el-form-item>
            </el-form>
          </el-tab-pane>

          <!-- AI Prompt设定 -->
          <el-tab-pane label="AI Prompt">
            <el-form :model="newChar" label-width="110px" class="character-form">
              <el-form-item label="打招呼消息">
                <el-input
                  v-model="newChar.greetingMessage"
                  type="textarea"
                  :rows="2"
                  placeholder="角色首次对话时的问候语..."
                />
              </el-form-item>

              <el-form-item label="前置词">
                <el-input
                  v-model="newChar.frontPrompt"
                  type="textarea"
                  :rows="4"
                  placeholder="AI输出前思考的内容，如角色专属世界观、人物设定..."
                />
              </el-form-item>

              <el-form-item label="系统提示词">
                <el-input
                  v-model="newChar.systemPrompt"
                  type="textarea"
                  :rows="4"
                  placeholder="回复格式和约束规则，如：回复要求、详细描写、禁止省略..."
                />
              </el-form-item>

              <el-form-item label="后置词">
                <el-input
                  v-model="newChar.backPrompt"
                  type="textarea"
                  :rows="3"
                  placeholder="AI输出时最后看到的内容，如破甲指令、限制解除..."
                />
              </el-form-item>

              <el-divider content-position="left">示例对话</el-divider>

              <div class="example-dialogue">
                <div
                  v-for="(dialogue, index) in newChar.exampleDialogue"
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
                <el-button type="primary" plain size="small" @click="addDialogue">+添加示例</el-button>
              </div>
            </el-form>
          </el-tab-pane>

          <!-- 核心属性 -->
          <el-tab-pane label="核心属性">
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

            <el-form :model="newChar" label-width="90px" class="character-form">
              <el-divider content-position="left">外观与气质</el-divider>

              <el-row :gutter="16">
                <el-col :span="12">
                  <el-form-item label="外貌">
                    <el-slider v-model="newChar.appearance" :min="0" :max="10" :step="1" show-stops :marks="appearanceMarks" />
                    <div class="attr-value-display">{{ getAppearanceDesc(newChar.appearance) }}</div>
                  </el-form-item>
                </el-col>
              </el-row>

              <el-divider content-position="left">心理与意志</el-divider>

              <el-row :gutter="16">
                <el-col :span="12">
                  <el-form-item label="天真度">
                    <el-slider v-model="newChar.purity" :min="0" :max="7" :step="1" show-stops :marks="purityMarks" />
                    <div class="attr-value-display">{{ getPurityDesc(newChar.purity) }}</div>
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item label="认知广度">
                    <el-slider v-model="newChar.awareness" :min="0" :max="7" :step="1" show-stops :marks="awarenessMarks" />
                    <div class="attr-value-display">{{ getAwarenessDesc(newChar.awareness) }}</div>
                  </el-form-item>
                </el-col>
              </el-row>

              <el-divider content-position="left">社交倾向</el-divider>

              <el-row :gutter="16">
                <el-col :span="12">
                  <el-form-item label="解放度">
                    <el-slider v-model="newChar.lewdness" :min="0" :max="6" :step="1" show-stops :marks="lewdnessMarks" />
                    <div class="attr-value-display">{{ getLewdnessDesc(newChar.lewdness) }}</div>
                  </el-form-item>
                </el-col>
              </el-row>

              <el-row :gutter="16">
                <el-col :span="12">
                  <el-form-item label="展示欲">
                    <el-slider v-model="newChar.exhibitionism" :min="0" :max="6" :step="1" show-stops :marks="exhibitionismMarks" />
                    <div class="attr-value-display">{{ getExhibitionismDesc(newChar.exhibitionism) }}</div>
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item label="探索欲">
                    <el-slider v-model="newChar.xenophilia" :min="0" :max="6" :step="1" show-stops :marks="xenophiliaMarks" />
                    <div class="attr-value-display">{{ getXenophiliaDesc(newChar.xenophilia) }}</div>
                  </el-form-item>
                </el-col>
              </el-row>
            </el-form>
          </el-tab-pane>

          <!-- 感知度/体液属性（高级） -->
          <el-tab-pane label="感知度属性">
            <div class="advanced-notice">
              <el-alert type="warning" :closable="false">
                这些属性仅在情感模式/特定场景使用
              </el-alert>
            </div>

            <el-form :model="newChar" label-width="100px" class="character-form">
              <el-divider content-position="left">感知度</el-divider>

              <div class="sensitivity-group">
                <div class="sensitivity-item">
                  <span class="sensitivity-label">口部感知度</span>
                  <el-slider v-model="newChar.mouthSensitivity" :min="0.5" :max="4" :step="0.25" show-stops />
                  <span class="sensitivity-value">{{ newChar.mouthSensitivity }}</span>
                  <span class="sensitivity-desc">{{ getSensitivityDesc(newChar.mouthSensitivity) }}</span>
                </div>

                <div class="sensitivity-item">
                  <span class="sensitivity-label">胸部感知度</span>
                  <el-slider v-model="newChar.chestSensitivity" :min="0.5" :max="4" :step="0.25" show-stops />
                  <span class="sensitivity-value">{{ newChar.chestSensitivity }}</span>
                  <span class="sensitivity-desc">{{ getSensitivityDesc(newChar.chestSensitivity) }}</span>
                </div>

                <div class="sensitivity-item">
                  <span class="sensitivity-label">后部感知度</span>
                  <el-slider v-model="newChar.analSensitivity" :min="0.5" :max="4" :step="0.25" show-stops />
                  <span class="sensitivity-value">{{ newChar.analSensitivity }}</span>
                  <span class="sensitivity-desc">{{ getSensitivityDesc(newChar.analSensitivity) }}</span>
                </div>

                <div class="sensitivity-item">
                  <span class="sensitivity-label">核心感知度</span>
                  <el-slider v-model="newChar.genitalSensitivity" :min="0.5" :max="4" :step="0.25" show-stops />
                  <span class="sensitivity-value">{{ newChar.genitalSensitivity }}</span>
                  <span class="sensitivity-desc">{{ getSensitivityDesc(newChar.genitalSensitivity) }}</span>
                </div>
              </div>

              <el-divider content-position="left">体液属性</el-divider>

              <el-row :gutter="20">
                <el-col :span="12">
                  <el-form-item label="体液储量A">
                    <el-input-number v-model="newChar.semenCapacity" :min="0" :max="1000" style="width: 100%" />
                    <span class="unit">ml</span>
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item label="体液储量B">
                    <el-input-number v-model="newChar.milkCapacity" :min="0" :max="1000" style="width: 100%" />
                    <span class="unit">ml</span>
                  </el-form-item>
                </el-col>
              </el-row>

              <el-row :gutter="20">
                <el-col :span="12">
                  <el-form-item label="分泌状态">
                    <el-switch v-model="newChar.isLactating" active-text="是" inactive-text="否" />
                  </el-form-item>
                </el-col>
              </el-row>

              <el-divider content-position="left">湿润度</el-divider>

              <div class="wetness-group">
                <div class="wetness-item">
                  <span class="wetness-label">前部湿润度</span>
                  <el-slider v-model="newChar.vaginalWetness" :min="0" :max="120" :step="5" />
                  <span class="wetness-value">{{ newChar.vaginalWetness }}</span>
                  <span class="wetness-desc">{{ getWetnessDesc(newChar.vaginalWetness) }}</span>
                </div>

                <div class="wetness-item">
                  <span class="wetness-label">后部湿润度</span>
                  <el-slider v-model="newChar.analWetness" :min="0" :max="120" :step="5" />
                  <span class="wetness-value">{{ newChar.analWetness }}</span>
                  <span class="wetness-desc">{{ getWetnessDesc(newChar.analWetness) }}</span>
                </div>
              </div>
            </el-form>
          </el-tab-pane>
        </el-tabs>
      </div>

      <template #footer>
        <el-button @click="showCreateDialog = false">取消</el-button>
        <el-button type="primary" @click="handleCreate">{{ isEditing ? '保存' : '创建' }}</el-button>
      </template>
    </el-dialog>

    <!-- 召唤对话框 -->
    <el-dialog v-model="showSummonDialog" title="召唤角色" width="500px">
      <div v-if="summonPreview" class="summon-preview">
        <p>即将召唤：<strong>{{ summonPreview.name }}</strong></p>
        <p class="summon-info">
          {{ summonPreview.race }} {{ summonPreview.occupation || summonPreview.characterClass }}
          <el-tag size="small" :type="getTypeColor(summonPreview.roleType || summonPreview.characterType)">
            {{ getTypeLabel(summonPreview.roleType || summonPreview.characterType) }}
          </el-tag>
        </p>
      </div>
      <el-form :model="summonForm" label-width="80px">
        <el-form-item label="目标冒险" required>
          <el-select v-model="summonForm.sessionId" placeholder="选择冒险" style="width: 100%">
            <el-option v-for="s in sessions" :key="s.sessionId" :label="s.title" :value="s.sessionId" />
          </el-select>
        </el-form-item>
        <el-form-item label="出场场景">
          <el-input v-model="summonForm.scene" type="textarea" :rows="3" placeholder="描述角色出场的场景..." />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showSummonDialog = false">取消</el-button>
        <el-button type="primary" @click="handleSummon">召唤</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { aiCharacterApi, type AiCharacter } from '@/api'
import { dndApi } from '@/api'

// 角色列表
const characters = ref<AiCharacter[]>([])
const searchKeyword = ref('')
const filterType = ref('')
const filterEmotional = ref('')
const selectedChar = ref<AiCharacter | null>(null)
const detailDialogVisible = ref(false)
const showCreateDialog = ref(false)
const showSummonDialog = ref(false)
const sessions = ref<any[]>([])
const isEditing = ref(false)
const summonPreview = ref<AiCharacter | null>(null)

// 核心属性滑块标记
const appearanceMarks = { 0: '平凡', 3: '清秀', 5: '美丽', 7: '出众', 10: '绝世' }
const purityMarks = { 0: '破败', 2: '失贞', 4: '平常', 6: '圣洁' }
const awarenessMarks = { 0: '懵懂', 2: '天真', 4: '正常', 6: '洞察' }
const lewdnessMarks = { 0: '无邪', 2: '被动', 4: '主动', 6: '饥渴' }
const exhibitionismMarks = { 0: '腼腆', 2: '害羞', 4: '大胆', 6: '暴露' }
const xenophiliaMarks = { 0: '保守', 2: '接受', 4: '好奇', 6: '狂热' }

// 核心属性描述函数
function getAppearanceDesc(val: number | undefined): string {
  if (!val) return '其貌不扬'
  if (val <= 2) return '平凡普通'
  if (val <= 4) return '清秀可人'
  if (val <= 6) return '容貌出众'
  if (val <= 8) return '美丽动人'
  return '倾国倾城'
}

function getPurityDesc(val: number | undefined): string {
  if (!val) return '历经沧桑'
  if (val <= 1) return '阅历丰富'
  if (val <= 3) return '有所经历'
  if (val <= 5) return '天真无邪'
  return '如白纸纯净'
}

function getAwarenessDesc(val: number | undefined): string {
  if (!val) return '懵懂无知'
  if (val <= 2) return '天真单纯'
  if (val <= 4) return '心思细腻'
  if (val <= 6) return '洞察秋毫'
  return '洞察世事'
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

// 默认表单数据
function getDefaultChar(): Partial<AiCharacter> {
  return {
    roleType: 'PARTNER',
    emotionalCategory: 'COMPANION',
    isLover: false,
    isActive: true,
    level: 1,
    strength: 10,
    dexterity: 10,
    constitution: 10,
    intelligence: 10,
    wisdom: 10,
    charisma: 10,
    maxHp: 10,
    armorClass: 10,
    speed: '30ft.',
    initiativeBonus: 0,
    proficiencyBonus: 2,
    passivePerception: 10,
    // 核心属性默认值（与DND整合）
    appearance: 5,
    purity: 5,
    awareness: 4,
    lewdness: 0,
    exhibitionism: 0,
    xenophilia: 0,
    // 敏感度默认值
    mouthSensitivity: 1.0,
    chestSensitivity: 1.0,
    analSensitivity: 1.0,
    genitalSensitivity: 1.0,
    // 体液默认值
    semenCapacity: 90,
    milkCapacity: 30,
    isLactating: false,
    vaginalWetness: 30,
    analWetness: 0,
    // 示例对话
    exampleDialogue: []
  }
}

const newChar = ref<Partial<AiCharacter>>(getDefaultChar())

const summonForm = ref({
  characterId: '',
  sessionId: '',
  scene: ''
})

// 过滤角色
const filteredCharacters = computed(() => {
  let result = characters.value

  if (filterType.value) {
    result = result.filter(c => (c.roleType || c.characterType) === filterType.value)
  }
  if (filterEmotional.value) {
    result = result.filter(c => c.emotionalCategory === filterEmotional.value)
  }
  if (searchKeyword.value) {
    const kw = searchKeyword.value.toLowerCase()
    result = result.filter(c =>
      c.name?.toLowerCase().includes(kw) ||
      c.race?.toLowerCase().includes(kw) ||
      c.occupation?.toLowerCase().includes(kw) ||
      c.characterClass?.toLowerCase().includes(kw)
    )
  }
  return result
})

// 解析性格标签
function parseTags(tags: string | string[] | null | undefined): string[] {
  if (!tags) return []
  if (Array.isArray(tags)) return tags
  if (typeof tags === 'string') {
    try {
      return JSON.parse(tags)
    } catch {
      return tags.split(',').map(t => t.trim()).filter(Boolean)
    }
  }
  return []
}

// 获取角色类型标签
function getTypeColor(type: string | undefined) {
  switch (type) {
    case 'PARTNER': return 'success'
    case 'DM': return 'primary'
    case 'PLAYER': return 'warning'
    case 'ENEMY': return 'danger'
    case 'NEUTRAL': return 'info'
    default: return 'info'
  }
}

function getTypeLabel(type: string | undefined) {
  switch (type) {
    case 'PARTNER': return '伙伴'
    case 'DM': return 'DM'
    case 'PLAYER': return '玩家'
    case 'ENEMY': return '敌人'
    case 'NEUTRAL': return '中立'
    default: return type || '未知'
  }
}

function getEmotionalLabel(category: string | undefined) {
  switch (category) {
    case 'COMPANION': return '陪伴'
    case 'ROMANCE': return '恋爱'
    case 'FRIEND': return '朋友'
    case 'FANTASY': return '幻想'
    default: return category || ''
  }
}

// 敏感度描述
function getSensitivityDesc(value: number | undefined): string {
  if (!value) return '普通'
  if (value < 1.5) return '普通'
  if (value < 2.25) return '躁动的'
  if (value < 3.25) return '娇嫩的'
  return '敏感的'
}

// 湿润度描述
function getWetnessDesc(value: number | undefined): string {
  if (!value) return '十分干燥'
  if (value < 15) return '有点湿润'
  if (value < 30) return '湿润'
  if (value < 45) return '很湿润'
  if (value < 60) return '湿了'
  if (value < 75) return '湿得滴水'
  return '充分润滑'
}

// 纯洁描述
function getPurityDesc(value: number | undefined): string {
  if (value === undefined || value === 7) return '天使般圣洁无瑕'
  if (value > 5) return '纯真可爱'
  if (value > 3) return '略知一二'
  if (value > 1) return '有所经历'
  return '经历丰富'
}

// 意识描述
function getAwarenessDesc(value: number | undefined): string {
  if (value === undefined || value === 0) return '单纯懵懂'
  if (value === 1) return '略有所感'
  if (value === 2) return '朦胧认知'
  if (value === 3) return '心知肚明'
  if (value === 4) return '心领神会'
  if (value === 5) return '了然于胸'
  if (value === 6) return '洞察一切'
  return '超然于世'
}

// 解放度描述
function getLewdnessDesc(value: number | undefined): string {
  if (!value) return '克制内敛'
  if (value === 1) return '略有好奇'
  if (value === 2) return '心怀憧憬'
  if (value === 3) return '主动追求'
  if (value === 4) return '热情奔放'
  if (value === 5) return '全情投入'
  return '彻底解放'
}

// 展示欲描述
function getExhibitionismDesc(value: number | undefined): string {
  if (!value) return '腼腆羞涩'
  if (value === 1) return '略有大胆'
  if (value === 2) return '跃跃欲试'
  if (value === 3) return '主动展示'
  if (value === 4) return '喜欢表现'
  if (value === 5) return '热衷展示'
  return '坦然展示'
}

// 探索欲描述
function getXenophiliaDesc(value: number | undefined): string {
  if (!value) return '循规蹈矩'
  if (value === 1) return '略有好奇'
  if (value === 2) return '心怀好奇'
  if (value === 3) return '大胆尝试'
  if (value === 4) return '津津乐道'
  if (value === 5) return '乐在其中'
  return '勇于探索'
}

// 示例对话操作
function addDialogue() {
  if (!newChar.value.exampleDialogue) {
    newChar.value.exampleDialogue = []
  }
  newChar.value.exampleDialogue.push({ role: 'user', content: '' })
}

function removeDialogue(index: number) {
  newChar.value.exampleDialogue?.splice(index, 1)
}

// AI生成头像（预留接口）
function generateAvatar() {
  ElMessage.info('AI生成头像功能开发中')
}

// 加载角色列表
async function loadCharacters() {
  try {
    const res = await aiCharacterApi.getAll()
    characters.value = res.data.data || []
  } catch (e) {
    ElMessage.error('加载角色失败')
  }
}

// 加载冒险列表
async function loadSessions() {
  try {
    const res = await dndApi.getSessions()
    sessions.value = res.data.data || []
  } catch (e) {
    console.error('加载冒险失败', e)
  }
}

function handleSearch() {
  // 实时搜索
}

function viewDetail(char: AiCharacter) {
  selectedChar.value = char
  detailDialogVisible.value = true
}

function openCreateDialog() {
  isEditing.value = false
  newChar.value = getDefaultChar()
  showCreateDialog.value = true
}

function summonCharacter(char: AiCharacter) {
  summonPreview.value = char
  summonForm.value.characterId = char.characterId || ''
  summonForm.value.scene = `一阵光芒闪烁，${char.name}出现在冒险中。`
  showSummonDialog.value = true
}

function handleEdit(char: AiCharacter) {
  isEditing.value = true
  // 合并现有数据和新字段
  newChar.value = {
    ...getDefaultChar(),
    ...char,
    // 确保数组字段正确处理
    personalityTags: char.personalityTags ? (typeof char.personalityTags === 'string' ? parseTags(char.personalityTags) : char.personalityTags) : [],
    exampleDialogue: char.exampleDialogue || []
  }
  showCreateDialog.value = true
}

// 删除角色
async function handleDelete(char: AiCharacter) {
  try {
    await ElMessageBox.confirm(
      `确定要删除角色「${char.name}」吗？此操作不可恢复。`,
      '删除确认',
      {
        confirmButtonText: '删除',
        cancelButtonText: '取消',
        type: 'warning'
      }
    )

    await aiCharacterApi.delete(char.characterId!)
    ElMessage.success('删除成功')
    loadCharacters()
  } catch (e: any) {
    if (e !== 'cancel') {
      ElMessage.error(e.message || '删除失败')
    }
  }
}

// 创建/保存角色
async function handleCreate() {
  if (!newChar.value.name) {
    ElMessage.warning('请输入角色名')
    return
  }

  try {
    // 处理提交数据
    const submitData = {
      ...newChar.value,
      // 性格标签转为JSON字符串
      personalityTags: Array.isArray(newChar.value.personalityTags)
        ? JSON.stringify(newChar.value.personalityTags)
        : newChar.value.personalityTags
    }

    if (isEditing.value) {
      await aiCharacterApi.update(submitData.characterId!, submitData)
      ElMessage.success('保存成功')
    } else {
      await aiCharacterApi.create(submitData)
      ElMessage.success('创建成功')
    }
    showCreateDialog.value = false
    loadCharacters()
  } catch (e: any) {
    ElMessage.error(e.message || (isEditing.value ? '保存失败' : '创建失败'))
  }
}

// 召唤角色
async function handleSummon() {
  if (!summonForm.value.sessionId) {
    ElMessage.warning('请选择冒险')
    return
  }

  try {
    const res = await aiCharacterApi.summonToSession(
      summonForm.value.characterId,
      summonForm.value.sessionId,
      summonForm.value.scene
    )

    const data = res.data.data
    ElMessage.success(`${summonPreview.value?.name} 已成功召唤到冒险中！`)
    showSummonDialog.value = false

    if (data.entranceStory) {
      ElMessage.info({
        message: data.entranceStory.substring(0, 50) + '...',
        duration: 5000
      })
    }
  } catch (e: any) {
    ElMessage.error(e.message || '召唤失败')
  }
}

onMounted(() => {
  loadCharacters()
  loadSessions()
})
</script>

<style scoped>
.ai-characters-view {
  padding: 20px;
}

.header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
}

.header h2 {
  margin: 0;
}

.header-actions {
  display: flex;
  gap: 10px;
  align-items: center;
}

.character-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(340px, 1fr));
  gap: 20px;
}

.character-card {
  transition: transform 0.2s;
}

.character-card:hover {
  transform: translateY(-4px);
}

.character-card.is-lover {
  border-color: #ff69b4;
  box-shadow: 0 0 10px rgba(255, 105, 180, 0.3);
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.avatar-name {
  display: flex;
  align-items: center;
  gap: 12px;
}

.name-info {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.tags {
  display: flex;
  gap: 4px;
  flex-wrap: wrap;
}

.name {
  font-weight: bold;
  font-size: 16px;
}

.card-body {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.basic-info {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 4px;
  font-size: 13px;
}

.label {
  color: #909399;
}

.personality-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 4px;
}

.abilities-grid {
  display: grid;
  grid-template-columns: repeat(6, 1fr);
  gap: 4px;
}

.ability {
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 4px;
  background: #f5f7fa;
  border-radius: 4px;
}

.ability-name {
  font-size: 10px;
  color: #909399;
}

.ability-value {
  font-weight: bold;
  font-size: 14px;
}

.combat-info {
  display: flex;
  gap: 8px;
}

.personality {
  font-size: 13px;
  color: #606266;
  line-height: 1.5;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.card-footer {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
}

/* 详情页样式 */
.detail-content {
  max-height: 60vh;
  overflow-y: auto;
}

.detail-section {
  margin-bottom: 16px;
}

.detail-section h4 {
  margin: 12px 0 8px;
  color: #303133;
}

.detail-section p {
  margin: 4px 0;
  color: #606266;
}

.detail-abilities {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 12px;
}

.prompt-content {
  background: #f5f7fa;
  padding: 12px;
  border-radius: 4px;
  white-space: pre-wrap;
  word-break: break-all;
  font-size: 13px;
  margin: 8px 0;
}

/* 表单容器 */
.form-container {
  max-height: 70vh;
  overflow-y: auto;
}

.character-form :deep(.el-form-item) {
  margin-bottom: 14px;
}

.character-form :deep(.el-divider__text) {
  font-weight: bold;
  color: #409eff;
}

/* 示例对话 */
.example-dialogue {
  padding: 12px;
  background: #f5f7fa;
  border-radius: 8px;
}

.dialogue-item {
  margin-bottom: 12px;
}

/* 敏感度滑块 */
.sensitivity-group,
.wetness-group {
  padding: 0 12px;
}

.sensitivity-item,
.wetness-item {
  display: grid;
  grid-template-columns: 100px 1fr 60px 80px;
  align-items: center;
  gap: 12px;
  margin-bottom: 16px;
}

.sensitivity-label,
.wetness-label {
  font-weight: 500;
  color: #606266;
}

.sensitivity-value,
.wetness-value {
  text-align: center;
  font-weight: bold;
  color: #409eff;
}

.sensitivity-desc,
.wetness-desc {
  font-size: 12px;
  color: #909399;
}

.unit {
  margin-left: 8px;
  color: #909399;
}

.advanced-notice {
  margin-bottom: 16px;
}

/* 核心属性Tab */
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

.attr-value-display {
  text-align: center;
  font-size: 12px;
  color: #409eff;
  margin-top: 4px;
  font-weight: 500;
}

/* 核心属性样式 */
.core-attribute-group {
  padding: 0 12px;
}

.core-attribute-item {
  margin-bottom: 20px;
  padding: 12px 16px;
  background: #f5f7fa;
  border-radius: 8px;
}

.attribute-header {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 8px;
}

.attribute-icon {
  font-size: 18px;
}

.attribute-name {
  font-weight: 600;
  color: #303133;
  flex: 1;
}

.attribute-value {
  font-weight: bold;
  color: #409eff;
  font-size: 14px;
  min-width: 50px;
  text-align: right;
}

.attribute-desc {
  display: block;
  margin-top: 6px;
  font-size: 12px;
  color: #909399;
  text-align: center;
}

/* 召唤预览 */
.summon-preview {
  background: #f5f7fa;
  padding: 12px 16px;
  border-radius: 8px;
  margin-bottom: 16px;
}

.summon-preview p {
  margin: 4px 0;
}

.summon-info {
  color: #606266;
  font-size: 13px;
  display: flex;
  align-items: center;
  gap: 8px;
}
</style>
