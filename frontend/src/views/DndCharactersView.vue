<template>
  <div class="dnd-chars-view">
    <!-- 页头 -->
    <div class="page-header">
      <div class="page-title">
        <button class="back-btn" @click="$router.push('/dnd')">
          <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><polyline points="15 18 9 12 15 6"/></svg>
        </button>
        <h2>AI角色库</h2>
      </div>
      <div class="page-actions">
        <el-button type="primary" @click="openCreateDialog">
          <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><line x1="12" y1="5" x2="12" y2="19"/><line x1="5" y1="12" x2="19" y2="12"/></svg>
          创建角色
        </el-button>
      </div>
    </div>

    <!-- AI角色库 Tab -->
    <div v-if="activeTab === 'ai'" class="ai-chars-section">
      <!-- 搜索和筛选 -->
      <div class="ai-header-actions">
        <el-input
          v-model="aiSearchKeyword"
          placeholder="搜索角色..."
          prefix-icon="Search"
          clearable
          style="width: 200px"
          @input="filterAiChars"
        />
        <el-select v-model="aiFilterType" placeholder="角色类型" clearable style="width: 130px" @change="filterAiChars">
          <el-option label="全部" value="" />
          <el-option label="DM" value="DM" />
          <el-option label="主角" value="PLAYER" />
          <el-option label="伙伴" value="PARTNER" />
          <el-option label="敌人" value="ENEMY" />
          <el-option label="中立" value="NEUTRAL" />
        </el-select>
        <el-select v-model="aiFilterPhase" placeholder="剧情推荐" clearable style="width: 140px" @change="handlePhaseChange">
          <el-option label="全部" value="" />
          <el-option label="DM推荐" value="DM" />
          <el-option label="主角推荐" value="PLAYER" />
          <el-option label="伙伴推荐" value="PARTNER" />
          <el-option label="序章推荐" value="PROLOGUE" />
          <el-option label="战斗推荐" value="COMBAT" />
          <el-option label="社交推荐" value="SOCIAL" />
          <el-option label="悬疑推荐" value="MYSTERY" />
        </el-select>
      </div>

      <!-- AI角色卡片列表 -->
      <div class="ai-chars-grid" v-if="filteredAiChars.length > 0">
        <div v-for="char in filteredAiChars" :key="char.characterId" class="ai-char-card" :class="char.characterType?.toLowerCase()">
          <div class="ai-char-header">
            <div class="ai-avatar">
              <img v-if="char.avatar" :src="char.avatar" alt="" />
              <span v-else>{{ char.name?.charAt(0) || '?' }}</span>
            </div>
            <div class="ai-info">
              <span class="ai-name">{{ char.name }}</span>
              <div class="ai-tags">
                <span class="ai-tag" :class="char.characterType?.toLowerCase()">{{ getAiTypeLabel(char.characterType) }}</span>
                <span v-if="char.source === 'PRESET'" class="ai-tag preset">预设</span>
              </div>
            </div>
          </div>
          <div class="ai-char-body" @click="selectedAiChar = selectedAiChar?.characterId === char.characterId ? null : char">
            <div class="ai-basic">
              <span>{{ char.race || '未知' }}</span>
              <span>{{ char.characterClass || '未知' }}</span>
              <span>Lv.{{ char.level || 1 }}</span>
            </div>
            <div class="ai-expand-hint">
              <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><polyline points="6 9 12 15 18 9"/></svg>
            </div>
          </div>
          <!-- 详情展开 -->
          <div v-if="selectedAiChar?.characterId === char.characterId" class="ai-char-detail">
            <div class="detail-row" v-if="char.alignment"><span>阵营：</span>{{ char.alignment }}</div>
            <div class="detail-row" v-if="char.personality"><span>性格：</span>{{ char.personality }}</div>
            <div class="detail-row" v-if="char.backstory"><span>背景：</span>{{ char.backstory }}</div>
            <div class="detail-row" v-if="char.systemPrompt"><span>AI设定：</span>{{ char.systemPrompt }}</div>
            <div class="detail-actions">
              <el-button size="small" type="primary" @click="summonAiChar(char)" :disabled="!canSummon(char)">召唤</el-button>
              <el-button size="small" type="success" @click="syncAiCharToDnd(char)" :disabled="!canSyncToDnd(char)">同步到DND</el-button>
              <el-button size="small" @click="editAiChar(char)" :disabled="!canEditAiChar(char)">编辑</el-button>
              <el-button size="small" type="danger" @click="deleteAiChar(char)" :disabled="!canDeleteAiChar(char)">删除</el-button>
            </div>
          </div>
        </div>
      </div>
      <div v-else class="empty-state">
        <p>暂无AI角色</p>
        <span>点击上方按钮创建</span>
      </div>
    </div>

    <!-- ========== AI角色创建/编辑对话框 ========== -->
    <el-dialog v-model="showAiCreateDialog" :title="editingAiChar?.characterId ? '编辑AI角色' : '创建AI角色'" width="850px" :close-on-click-modal="false">
      <el-form label-width="85px" size="default">
        <el-tabs>
          <!-- ========== 基础信息 ========== -->
          <el-tab-pane label="基础信息">
            <el-row :gutter="24">
              <!-- 左侧：头像区域 -->
              <el-col :span="6">
                <div class="avatar-section">
                  <div
                    class="avatar-preview"
                    @dragover.prevent="onAvatarDragOver"
                    @dragleave="onAvatarDragLeave"
                    @drop.prevent="onAvatarDrop"
                    :class="{ 'avatar-drag-over': avatarDragOver }"
                  >
                    <img v-if="formData.avatar" :src="formData.avatar" alt="头像预览" @error="formData.avatar = ''" />
                    <div v-else class="avatar-placeholder">
                      <span>拖拽图片到此处<br/>或点击下方按钮</span>
                    </div>
                    <div v-if="avatarUploading" class="avatar-upload-overlay">
                      <span>上传中...</span>
                    </div>
                  </div>
                  <el-button type="primary" size="small" @click="generateAvatar" style="width:100%; margin-top:10px">
                    AI生成头像
                  </el-button>
                  <el-button size="small" style="width:100%; margin-top:6px" @click="triggerAvatarUpload">
                    上传图片
                  </el-button>
                  <input ref="avatarFileInput" type="file" accept="image/*" style="display:none" @change="onAvatarFileSelect" />
                  <el-input v-model="formData.avatar" placeholder="或输入头像URL" style="margin-top:8px" size="small" />
                </div>
              </el-col>

              <!-- 右侧：表单区域 -->
              <el-col :span="18">
                <el-form-item label="角色名称" required>
                  <el-input v-model="formData.name" placeholder="给角色起个名字" />
                </el-form-item>

                <el-row :gutter="16">
                  <el-col :span="isDmType ? 12 : 8">
                    <el-form-item label="角色类型">
                      <el-select v-model="formData.characterType" style="width:100%">
                        <el-option label="DM（主持人）" value="DM" />
                        <el-option label="主角" value="PLAYER" />
                        <el-option label="伙伴" value="PARTNER" />
                        <el-option label="敌人" value="ENEMY" />
                        <el-option label="中立" value="NEUTRAL" />
                      </el-select>
                    </el-form-item>
                  </el-col>
                  <!-- 非DM且非主角角色显示初始关系和情感分类 -->
                  <el-col :span="8" v-if="!isDmType && formData.characterType !== 'PLAYER'">
                    <el-form-item label="初始关系">
                      <el-select v-model="formData.initialRelation" style="width:100%" placeholder="与玩家初始关系">
                        <el-option label="友好" value="FRIENDLY" />
                        <el-option label="中立" value="NEUTRAL" />
                        <el-option label="敌对" value="HOSTILE" />
                      </el-select>
                    </el-form-item>
                  </el-col>
                  <el-col :span="isDmType ? 12 : 8" v-if="!isDmType && formData.characterType !== 'PLAYER'">
                    <el-form-item label="情感分类">
                      <el-select v-model="formData.emotionalCategory" style="width:100%" placeholder="情感分类">
                        <el-option label="陪伴" value="COMPANION" />
                        <el-option label="恋爱" value="ROMANCE" />
                        <el-option label="朋友" value="FRIEND" />
                        <el-option label="幻想" value="FANTASY" />
                      </el-select>
                    </el-form-item>
                  </el-col>
                </el-row>

                <!-- 非DM角色显示恋人选项 -->
                <el-row :gutter="16" v-if="!isDmType">
                  <el-col :span="24">
                    <el-form-item label="角色选项">
                      <el-checkbox v-model="formData.isLover">恋人角色</el-checkbox>
                      <el-checkbox v-model="formData.isActive" style="margin-left: 16px">启用</el-checkbox>
                    </el-form-item>
                  </el-col>
                </el-row>

                <!-- DM角色只显示启用选项 -->
                <el-row :gutter="16" v-if="isDmType">
                  <el-col :span="24">
                    <el-form-item label="角色选项">
                      <el-checkbox v-model="formData.isActive">启用</el-checkbox>
                    </el-form-item>
                  </el-col>
                </el-row>

                <!-- AI模型偏好 -->
                <el-row :gutter="16">
                  <el-col :span="12">
                    <el-form-item label="AI模型偏好">
                      <el-select v-model="formData.preferredModel" style="width:100%" placeholder="自动（按场景）">
                        <el-option label="自动（按场景）" value="" />
                        <el-option label="通义千问" value="qwen" />
                        <el-option label="DeepSeek" value="deepseek" />
                        <el-option label="智谱GLM" value="glm" />
                        <el-option label="Ollama本地" value="ollama" />
                        <el-option label="Ollama成人模型" value="ollama-adult" />
                        <el-option label="SiliconFlow" value="siliconflow" />
                        <el-option label="OpenRouter" value="openrouter" />
                      </el-select>
                    </el-form-item>
                  </el-col>
                </el-row>

                <el-row :gutter="12">
                  <el-col :span="8">
                    <el-form-item label="年龄">
                      <el-input v-model="formData.age" placeholder="如: 20岁" />
                    </el-form-item>
                  </el-col>
                  <el-col :span="8">
                    <el-form-item label="性别">
                      <el-input v-model="formData.gender" placeholder="如: 女" />
                    </el-form-item>
                  </el-col>
                  <el-col :span="8">
                    <el-form-item label="社会身份">
                      <el-input v-model="formData.occupation" placeholder="如: 贵族千金、流浪剑客" />
                    </el-form-item>
                  </el-col>
                </el-row>
              </el-col>
            </el-row>
          </el-tab-pane>

          <!-- ========== 外貌描述 ========== -->
          <el-tab-pane label="外貌描述">
            <!-- 整体外貌 -->
            <div class="form-section">
              <div class="section-title">整体外貌</div>
              <el-form-item label="外貌描述">
                <el-input v-model="formData.description" type="textarea" :rows="3" placeholder="描述角色的整体外貌特征..." />
              </el-form-item>
              <el-form-item label="SD提示词">
                <el-input v-model="formData.appearancePrompt" type="textarea" :rows="2" placeholder="用于AI绘图的提示词模板..." />
              </el-form-item>
            </div>

            <!-- 身体部位 -->
            <div class="form-section">
              <div class="section-title">身体部位</div>
              <el-row :gutter="12">
                <el-col :span="8">
                  <el-form-item label="体型">
                    <el-select v-model="formData.bodySize" placeholder="选择体型" clearable style="width: 100%">
                      <el-option label="娇小" value="PETITE" />
                      <el-option label="小巧" value="SLIM" />
                      <el-option label="中等" value="AVERAGE" />
                      <el-option label="高大" value="TALL" />
                    </el-select>
                  </el-form-item>
                </el-col>
                <el-col :span="8">
                  <el-form-item label="身高">
                    <el-input v-model="formData.height" placeholder="如: 160cm" />
                  </el-form-item>
                </el-col>
                <el-col :span="8">
                  <el-form-item label="体重">
                    <el-input v-model="formData.weight" placeholder="如: 48kg" />
                  </el-form-item>
                </el-col>
              </el-row>
              <!-- 身体敏感部位：DM角色隐藏 -->
              <el-row :gutter="12" v-if="!isDmType">
                <el-col :span="6">
                  <el-form-item label="胸部">
                    <el-select v-model="formData.chestSize" placeholder="胸部" clearable style="width: 100%">
                      <el-option label="平坦" value="FLAT" />
                      <el-option label="微隆" value="MICRO" />
                      <el-option label="小巧" value="SMALL" />
                      <el-option label="适中" value="MEDIUM" />
                      <el-option label="饱满" value="FULL" />
                      <el-option label="硕大" value="LARGE" />
                      <el-option label="丰腴" value="VOLUMINOUS" />
                    </el-select>
                  </el-form-item>
                </el-col>
                <el-col :span="6">
                  <el-form-item label="罩杯">
                    <el-select v-model="formData.chestCup" placeholder="罩杯" clearable style="width: 100%">
                      <el-option label="A" value="A" />
                      <el-option label="B" value="B" />
                      <el-option label="C" value="C" />
                      <el-option label="D" value="D" />
                      <el-option label="E" value="E" />
                      <el-option label="F" value="F" />
                    </el-select>
                  </el-form-item>
                </el-col>
                <el-col :span="6">
                  <el-form-item label="腰围">
                    <el-input v-model="formData.waistSize" placeholder="如: 60cm" />
                  </el-form-item>
                </el-col>
                <el-col :span="6">
                  <el-form-item label="臀部">
                    <el-select v-model="formData.hipSize" placeholder="臀部" clearable style="width: 100%">
                      <el-option label="纤巧" value="SLENDER" />
                      <el-option label="苗条" value="THIN" />
                      <el-option label="适中" value="AVERAGE" />
                      <el-option label="柔软" value="SOFT" />
                      <el-option label="圆润" value="ROUND" />
                      <el-option label="丰满" value="FULL" />
                      <el-option label="硕大" value="LARGE" />
                    </el-select>
                  </el-form-item>
                </el-col>
              </el-row>
              <el-row :gutter="12">
                <el-col :span="8">
                  <el-form-item label="肤色">
                    <el-select v-model="formData.skinTone" placeholder="选择肤色" clearable style="width: 100%">
                      <el-option label="白皙" value="FAIR" />
                      <el-option label="自然" value="NATURAL" />
                      <el-option label="小麦色" value="WHEATEN" />
                      <el-option label="古铜色" value="BRONZE" />
                    </el-select>
                  </el-form-item>
                </el-col>
                <el-col :span="16">
                  <el-form-item label="身体特征">
                    <el-input v-model="formData.bodyFeature" placeholder="如: 胎记、纹身、疤痕等" />
                  </el-form-item>
                </el-col>
              </el-row>
            </div>

            <!-- 面部特征 -->
            <div class="form-section">
              <div class="section-title">面部特征</div>
              <el-row :gutter="12">
                <el-col :span="8">
                  <el-form-item label="脸型">
                    <el-input v-model="formData.faceShape" placeholder="如: 鹅蛋脸、瓜子脸" />
                  </el-form-item>
                </el-col>
                <el-col :span="8">
                  <el-form-item label="瞳色">
                    <el-input v-model="formData.eyeColor" placeholder="如: 蓝色、异瞳-左黄右红" />
                  </el-form-item>
                </el-col>
                <el-col :span="8">
                  <el-form-item label="眼睛细节">
                    <el-input v-model="formData.eyeDetail" placeholder="如: 垂直瞳孔" />
                  </el-form-item>
                </el-col>
              </el-row>
              <el-row :gutter="12">
                <el-col :span="8">
                  <el-form-item label="发色">
                    <el-input v-model="formData.hairColor" placeholder="如: 银灰色、黑色" />
                  </el-form-item>
                </el-col>
                <el-col :span="8">
                  <el-form-item label="发型">
                    <el-input v-model="formData.hairStyle" placeholder="如: 波浪长发、马尾" />
                  </el-form-item>
                </el-col>
                <el-col :span="8">
                  <el-form-item label="发质细节">
                    <el-input v-model="formData.hairDetail" placeholder="如: 光泽、层次、刘海" />
                  </el-form-item>
                </el-col>
              </el-row>
              <el-form-item label="特殊面部特征">
                <el-input v-model="formData.specialFeatures" placeholder="如: 猫耳、狐耳、兽角、纹身等，多个用逗号分隔" />
              </el-form-item>
            </div>

            <!-- 穿着打扮 -->
            <div class="form-section">
              <div class="section-title">穿着打扮</div>
              <el-form-item label="主要服装">
                <el-input v-model="formData.mainOutfit" placeholder="如: 黑色吊带裙、白衬衫" />
              </el-form-item>
              <el-row :gutter="12">
                <el-col :span="12">
                  <el-form-item label="服装风格">
                    <el-select v-model="formData.outfitStyle" placeholder="选择风格" clearable style="width: 100%">
                      <el-option label="日常" value="CASUAL" />
                      <el-option label="哥特" value="GOTHIC" />
                      <el-option label="制服" value="UNIFORM" />
                      <el-option label="和服" value="KIMONO" />
                      <el-option label="洛丽塔" value="LOLITA" />
                      <el-option label="职业装" value="BUSINESS" />
                    </el-select>
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item label="主色调">
                    <el-input v-model="formData.outfitColor" placeholder="如: 黑色、白色、红色" />
                  </el-form-item>
                </el-col>
              </el-row>
              <!-- 腿部穿着：DM角色隐藏 -->
              <el-form-item label="腿部穿着" v-if="!isDmType">
                <el-input v-model="formData.legwear" placeholder="如: 黑丝、白丝、裸腿" />
              </el-form-item>
              <!-- 配饰：DM角色隐藏 -->
              <el-form-item label="配饰" v-if="!isDmType">
                <el-input v-model="formData.accessories" placeholder="如: 项链、耳环、手套" />
              </el-form-item>
            </div>
          </el-tab-pane>

          <!-- ========== 性格设定 ========== -->
          <el-tab-pane label="性格设定">
            <!-- 核心性格 -->
            <div class="form-section">
              <div class="section-title">核心性格</div>
              <el-form-item label="性格标签">
                <el-input v-model="formData.personalityTags" placeholder="如: 温柔、腹黑、傲娇（多个用逗号分隔）" />
              </el-form-item>
              <el-form-item label="性格描述">
                <el-input v-model="formData.personality" type="textarea" :rows="2" placeholder="描述角色核心性格..." />
              </el-form-item>
              <el-row :gutter="12">
                <el-col :span="12">
                  <el-form-item label="表面性格">
                    <el-input v-model="formData.surfacePersonality" placeholder="如: 表面温柔体贴" />
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item label="内在性格">
                    <el-input v-model="formData.innerPersonality" placeholder="如: 内心腹黑占有欲强" />
                  </el-form-item>
                </el-col>
              </el-row>
              <el-row :gutter="12">
                <el-col :span="12">
                  <el-form-item label="矛盾点">
                    <el-input v-model="formData.contradiction" placeholder="如: 渴望被爱却害怕亲密" />
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item label="动机目标">
                    <el-input v-model="formData.motivation" placeholder="如: 寻找失踪的姐姐" />
                  </el-form-item>
                </el-col>
              </el-row>
              <el-form-item label="成长轨迹">
                <el-input v-model="formData.growthArc" type="textarea" :rows="2" placeholder="描述角色的成长变化轨迹..." />
              </el-form-item>
            </div>

            <!-- 说话风格 -->
            <div class="form-section">
              <div class="section-title">说话风格</div>
              <el-row :gutter="12">
                <el-col :span="12">
                  <el-form-item label="说话风格">
                    <el-input v-model="formData.speakingStyle" placeholder="如: 傲娇、软萌、高冷" />
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item label="口头禅">
                    <el-input v-model="formData.catchphrase" placeholder="如: 总是说'笨蛋'" />
                  </el-form-item>
                </el-col>
              </el-row>
              <el-form-item label="说话习惯">
                <el-input v-model="formData.speakingHabit" placeholder="如: 说话时喜欢加'喵'" />
              </el-form-item>
              <el-row :gutter="12">
                <el-col :span="12">
                  <el-form-item label="语气">
                    <el-select v-model="formData.toneOfVoice" placeholder="选择语气" clearable style="width: 100%">
                      <el-option label="轻声细语" value="GENTLE" />
                      <el-option label="豪爽" value="ROUGH" />
                      <el-option label="冷淡" value="COLD" />
                      <el-option label="热情" value="WARM" />
                      <el-option label="俏皮" value="PLAYFUL" />
                    </el-select>
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item label="语言风格">
                    <el-input v-model="formData.languageStyle" placeholder="如: 文绉绉、网络用语" />
                  </el-form-item>
                </el-col>
              </el-row>
            </div>

            <!-- 兴趣爱好（非DM） -->
            <div class="form-section" v-if="!isDmType">
              <div class="section-title">兴趣爱好</div>
              <el-row :gutter="12">
                <el-col :span="12">
                  <el-form-item label="喜欢的事物">
                    <el-input v-model="formData.likes" placeholder="如: 甜食、看书、音乐" />
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item label="讨厌的事物">
                    <el-input v-model="formData.dislikes" placeholder="如: 虫子、黑暗、孤独" />
                  </el-form-item>
                </el-col>
              </el-row>
              <el-row :gutter="12">
                <el-col :span="12">
                  <el-form-item label="兴趣爱好">
                    <el-input v-model="formData.hobbies" placeholder="如: 烹饪、绘画、冒险" />
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item label="最喜欢的食物">
                    <el-input v-model="formData.favoriteFood" placeholder="如: 草莓蛋糕" />
                  </el-form-item>
                </el-col>
              </el-row>
              <el-form-item label="禁忌话题">
                <el-input v-model="formData.taboos" placeholder="如: 过去、家人、死亡" />
              </el-form-item>
            </div>

            <!-- D&D 背景人格特质 -->
            <div class="form-section" v-if="!isDmType">
              <div class="section-title">性格特质</div>
              <el-form-item label="性格特质">
                <el-input v-model="formData.personalityTrait" type="textarea" :rows="2" placeholder="描述你的角色核心性格特征（1-2句话）..." />
              </el-form-item>
              <el-row :gutter="12">
                <el-col :span="12">
                  <el-form-item label="理想 (Ideal)">
                    <el-input v-model="formData.ideal" type="textarea" :rows="2" placeholder="你的角色坚信什么？(如: 自由、力量、知识)..." />
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item label="牵绊 (Bond)">
                    <el-input v-model="formData.bond" type="textarea" :rows="2" placeholder="什么人或事物将你的角色与世界联系在一起？..." />
                  </el-form-item>
                </el-col>
              </el-row>
              <el-form-item label="缺点 (Flaw)">
                <el-input v-model="formData.flaw" type="textarea" :rows="2" placeholder="你的角色有什么弱点或恐惧？..." />
              </el-form-item>
            </div>
          </el-tab-pane>

          <!-- ========== 背景故事 ========== -->
          <el-tab-pane label="背景故事">
            <el-row :gutter="12">
              <el-col :span="12">
                <el-form-item label="出生地">
                  <el-input v-model="formData.birthplace" placeholder="如: 魔法学院" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="现在所在地">
                  <el-input v-model="formData.currentLocation" placeholder="如: 王城" />
                </el-form-item>
              </el-col>
            </el-row>
            <el-form-item label="背景描述">
              <el-input v-model="formData.backstory" type="textarea" :rows="4" placeholder="描述角色的背景故事：出身、经历、重要事件..." />
            </el-form-item>
            <el-row :gutter="12">
              <el-col :span="12">
                <el-form-item label="所属势力">
                  <el-input v-model="formData.faction" placeholder="如: 法师协会" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="宗教信仰">
                  <el-input v-model="formData.religion" placeholder="如: 自然之神" />
                </el-form-item>
              </el-col>
            </el-row>
            <el-form-item label="特殊语言">
              <el-input v-model="formData.exoticLanguages" placeholder="如: 古老密语、异界方言" />
            </el-form-item>
          </el-tab-pane>

          <!-- ========== DND设定 ========== -->
          <el-tab-pane label="DND设定">
            <!-- DM角色特殊表单 -->
            <template v-if="formData.characterType === 'DM'">
              <div class="dm-section">
                <div class="section-title dm-title">DM 角色设定</div>
                <el-form-item label="外貌描述">
                  <el-input v-model="dmForm.description" type="textarea" :rows="2" placeholder="描述 DM 的外貌..." />
                </el-form-item>
                <el-form-item label="性格特点">
                  <el-input v-model="dmForm.personality" type="textarea" :rows="2" placeholder="描述 DM 的主持风格..." />
                </el-form-item>
                <el-form-item label="背景故事">
                  <el-input v-model="dmForm.backstory" type="textarea" :rows="2" placeholder="DM 的背景来历..." />
                </el-form-item>
                <el-form-item label="世界观设定">
                  <el-input v-model="dmForm.worldSetting" type="textarea" :rows="3" placeholder="描述游戏的整体世界观..." />
                </el-form-item>
                <el-form-item label="叙事风格">
                  <el-input v-model="dmForm.narrativeStyle" type="textarea" :rows="3" placeholder="描述你喜欢的叙事风格..." />
                </el-form-item>
              </div>

              <div class="dm-section">
                <div class="section-title dm-title">D&D 规则设定</div>
                <el-form-item label="骰子规则">
                  <el-input v-model="dmForm.diceRules" type="textarea" :rows="3" placeholder="描述 DM 的骰子使用规则..." />
                </el-form-item>
                <el-form-item label="战斗流程">
                  <el-input v-model="dmForm.combatFlow" type="textarea" :rows="3" placeholder="描述战斗的流程规则..." />
                </el-form-item>
                <el-form-item label="状态效果">
                  <el-input v-model="dmForm.conditions" type="textarea" :rows="3" placeholder="列出常用的状态效果..." />
                </el-form-item>
              </div>

              <div class="dm-section">
                <div class="section-title dm-title">DM 准则</div>
                <el-form-item label="DM 准则">
                  <el-input v-model="dmForm.dmPrinciples" type="textarea" :rows="4" placeholder="列出 DM 的主持原则和准则..." />
                </el-form-item>
              </div>

              <el-form-item label="完整提示词">
                <el-input v-model="formData.systemPrompt" type="textarea" :rows="6" placeholder="系统提示词（自动生成，可手动调整）..." class="dm-prompt-input" />
                <div class="dm-tip">提示词由上方各字段自动组装生成，保存时将使用此内容</div>
              </el-form-item>
            </template>

            <!-- 普通角色DND表单 -->
            <template v-else>
              <el-row :gutter="16">
                <el-col :span="12">
                  <el-form-item label="种族">
                    <el-select v-model="formData.race" placeholder="选择种族" style="width:100%" filterable allow-create>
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
                <el-col :span="12">
                  <el-form-item label="亚种">
                    <el-input v-model="formData.subrace" placeholder="如: 山丘矮人、高等精灵、海精灵" clearable />
                  </el-form-item>
                </el-col>
              </el-row>

              <el-row :gutter="16">
                <el-col :span="12">
                  <el-form-item label="职业">
                    <el-select v-model="formData.characterClass" placeholder="选择职业" style="width:100%" filterable allow-create>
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
                <el-col :span="12">
                  <el-form-item label="子职业">
                    <el-input v-model="formData.subclass" placeholder="如: 奥法骑士、暗夜潜伏者、邪能领主" clearable />
                  </el-form-item>
                </el-col>
              </el-row>

              <el-row :gutter="16">
                <el-col :span="6">
                  <el-form-item label="等级">
                    <el-input-number v-model="formData.level" :min="1" :max="20" style="width:100%" />
                  </el-form-item>
                </el-col>
                <el-col :span="6">
                  <el-form-item label="阵营">
                    <el-input v-model="formData.alignment" placeholder="如: 守善、中立、邪恶" />
                  </el-form-item>
                </el-col>
                <el-col :span="6">
                  <el-form-item label="熟练加值">
                    <el-input-number v-model="formData.proficiencyBonus" :min="0" :max="6" style="width:100%" disabled />
                  </el-form-item>
                </el-col>
                <el-col :span="6">
                  <el-form-item label="经验值">
                    <el-input-number v-model="formData.experience" :min="0" style="width:100%" />
                  </el-form-item>
                </el-col>
              </el-row>

              <!-- 六维属性 -->
              <div class="ability-grid-section">
                <div class="section-title">六维属性</div>
                <div class="ability-grid">
                  <div class="ability-item">
                    <span class="ability-label">力量STR</span>
                    <el-input-number v-model="formData.strength" :min="1" :max="30" size="small" />
                    <span class="ability-mod">{{ getModifier(formData.strength, parsedEquipEffects.strBonus) }}</span>
                  </div>
                  <div class="ability-item">
                    <span class="ability-label">敏捷DEX</span>
                    <el-input-number v-model="formData.dexterity" :min="1" :max="30" size="small" />
                    <span class="ability-mod">{{ getModifier(formData.dexterity, parsedEquipEffects.dexBonus) }}</span>
                  </div>
                  <div class="ability-item">
                    <span class="ability-label">体质CON</span>
                    <el-input-number v-model="formData.constitution" :min="1" :max="30" size="small" />
                    <span class="ability-mod">{{ getModifier(formData.constitution, parsedEquipEffects.conBonus) }}</span>
                  </div>
                  <div class="ability-item">
                    <span class="ability-label">智力INT</span>
                    <el-input-number v-model="formData.intelligence" :min="1" :max="30" size="small" />
                    <span class="ability-mod">{{ getModifier(formData.intelligence, parsedEquipEffects.intBonus) }}</span>
                  </div>
                  <div class="ability-item">
                    <span class="ability-label">感知WIS</span>
                    <el-input-number v-model="formData.wisdom" :min="1" :max="30" size="small" />
                    <span class="ability-mod">{{ getModifier(formData.wisdom, parsedEquipEffects.wisBonus) }}</span>
                  </div>
                  <div class="ability-item">
                    <span class="ability-label">魅力CHA</span>
                    <el-input-number v-model="formData.charisma" :min="1" :max="30" size="small" />
                    <span class="ability-mod">{{ getModifier(formData.charisma, parsedEquipEffects.chaBonus) }}</span>
                  </div>
                </div>
              </div>

              <!-- 战斗属性 -->
              <el-row :gutter="16">
                <el-col :span="4">
                  <el-form-item label="当前HP">
                    <el-input-number v-model="formData.currentHp" :min="0" :max="999" style="width:100%" />
                  </el-form-item>
                </el-col>
                <el-col :span="4">
                  <el-form-item label="最大HP">
                    <el-input-number v-model="formData.maxHp" :min="1" :max="999" style="width:100%" />
                  </el-form-item>
                </el-col>
                <el-col :span="4">
                  <el-form-item label="临时HP">
                    <el-input-number v-model="formData.tempHp" :min="0" :max="999" style="width:100%" />
                  </el-form-item>
                </el-col>
                <el-col :span="4">
                  <el-form-item label="护甲AC">
                    <el-input-number v-model="formData.armorClass" :min="1" :max="30" style="width:100%" />
                  </el-form-item>
                </el-col>
                <el-col :span="4">
                  <el-form-item label="速度">
                    <el-input v-model="formData.speed" placeholder="30ft." style="width:100%" />
                  </el-form-item>
                </el-col>
                <el-col :span="4">
                  <el-form-item label="先攻">
                    <el-input-number v-model="formData.initiativeBonus" :min="-5" :max="10" style="width:100%" />
                  </el-form-item>
                </el-col>
              </el-row>

              <!-- 背景选择 -->
              <el-form-item label="DND背景">
                <el-select v-model="formData.background" placeholder="选择角色DND背景" clearable style="width: 100%">
                  <el-option
                    v-for="bg in dndBackgrounds"
                    :key="bg.id"
                    :label="bg.name"
                    :value="bg.id"
                  >
                    <span>{{ bg.name }}</span>
                    <span style="color: var(--text-secondary); font-size: 12px; margin-left: 8px;">{{ bg.desc }}</span>
                  </el-option>
                </el-select>
              </el-form-item>

              <!-- 豁免熟练选择 -->
              <div class="skill-section" v-if="formData.characterClass">
                <div class="section-title">
                  豁免熟练
                  <span class="skill-hint">（自动获取职业豁免）</span>
                </div>
                <div class="save-modifier-grid">
                  <div class="save-item" v-for="ability in ['STR', 'DEX', 'CON', 'INT', 'WIS', 'CHA']" :key="'save_'+ability">
                    <span class="save-name">{{ getAbilityName(ability) }}</span>
                    <span class="save-mod" :class="{ proficient: (formData.savingThrows as string[])?.includes(ability) }">
                      {{ getSaveModifier(ability) }}
                    </span>
                  </div>
                </div>
              </div>

              <!-- 语言选择 -->
              <el-form-item label="标准语言">
                <el-select
                  v-model="formData.languages"
                  multiple
                  placeholder="选择角色标准语言"
                  style="width: 100%"
                  size="small"
                >
                  <el-option
                    v-for="lang in dndLanguages"
                    :key="lang.id"
                    :label="lang.name"
                    :value="lang.id"
                  />
                </el-select>
              </el-form-item>

              <!-- 技能熟练选择 -->
              <div class="skill-section" v-if="formData.characterClass">
                <div class="section-title">
                  技能熟练与修正值
                  <span class="skill-hint">（选择 {{ getSkillChoicesCount(formData.characterClass) }} 项，熟练加值 +{{ getProficiencyBonus() }}）</span>
                </div>
                <div class="skill-grid">
                  <div
                    v-for="skill in getAvailableSkills(formData.characterClass)"
                    :key="skill.id"
                    class="skill-item-row"
                    :class="{ proficient: (formData.selectedSkills as string[])?.includes(skill.id) }"
                  >
                    <el-checkbox
                      :label="skill.id"
                      v-model="formData.selectedSkills"
                      :disabled="!isSkillSelected(skill.id) && !canSelectMoreSkills()"
                      class="skill-checkbox"
                    >
                      <span class="skill-name">{{ skill.name }}</span>
                      <span class="skill-ability">[{{ skill.abilityName }}]</span>
                    </el-checkbox>
                    <span class="skill-modifier" :class="{ proficient: (formData.selectedSkills as string[])?.includes(skill.id) }">
                      {{ getSkillModifier(skill.id) }}
                    </span>
                  </div>
                </div>
              </div>

              <!-- 法术选择 -->
              <div class="spell-section" v-if="canCastSpells(formData.characterClass)">
                <div class="section-title">已知法术</div>
                <div class="spell-grid">
                  <el-select
                    v-model="formData.knownSpells"
                    multiple
                    placeholder="选择已知法术"
                    style="width: 100%"
                    size="small"
                  >
                    <el-option-group
                      v-for="group in spellGroups"
                      :key="group.label"
                      :label="group.label"
                    >
                      <el-option
                        v-for="spell in group.options"
                        :key="spell.id"
                        :label="`${spell.name} / ${spell.chineseName || spell.name}`"
                        :value="spell.id"
                      >
                        <span>{{ spell.name }}</span>
                        <span style="color: #888; margin-left: 4px;">/ {{ spell.chineseName || spell.name }}</span>
                      </el-option>
                    </el-option-group>
                  </el-select>
                </div>
              </div>

              <!-- 施法属性 -->
              <div v-if="canCastSpells(formData.characterClass)">
                <el-row :gutter="16">
                  <el-col :span="8">
                    <el-form-item label="施法属性">
                      <el-select v-model="formData.spellcastingAbility" placeholder="选择施法属性" clearable style="width: 100%">
                        <el-option label="智力 INT" value="INT" />
                        <el-option label="感知 WIS" value="WIS" />
                        <el-option label="魅力 CHA" value="CHA" />
                      </el-select>
                    </el-form-item>
                  </el-col>
                  <el-col :span="8">
                    <el-form-item label="法术豁免DC">
                      <el-input-number v-model="formData.spellSaveDc" :min="1" :max="30" style="width:100%" />
                    </el-form-item>
                  </el-col>
                  <el-col :span="8">
                    <el-form-item label="法术攻击">
                      <el-input-number v-model="formData.spellAttackBonus" :min="-10" :max="20" style="width:100%" />
                    </el-form-item>
                  </el-col>
                </el-row>
              </div>

              <!-- 生命骰和先攻 -->
              <el-row :gutter="16">
                <el-col :span="8">
                  <el-form-item label="生命骰">
                    <el-select v-model="formData.hitDice" placeholder="d6~d12" clearable style="width: 100%">
                      <el-option label="d4" value="d4" />
                      <el-option label="d6" value="d6" />
                      <el-option label="d8" value="d8" />
                      <el-option label="d10" value="d10" />
                      <el-option label="d12" value="d12" />
                    </el-select>
                  </el-form-item>
                </el-col>
                <el-col :span="8">
                  <el-form-item label="先攻">
                    <el-input-number v-model="formData.initiativeBonus" :min="-5" :max="10" style="width:100%" />
                  </el-form-item>
                </el-col>
                <el-col :span="8">
                  <el-form-item label="被动感知">
                    <el-input-number v-model="formData.passivePerception" :min="1" :max="30" style="width:100%" />
                  </el-form-item>
                </el-col>
              </el-row>


              <!-- 工具熟练 -->
              <el-form-item label="工具熟练">
                <el-select
                  v-model="formData.toolProficiencies"
                  multiple
                  placeholder="选择工具熟练（可多选）"
                  style="width: 100%"
                  size="small"
                >
                  <el-option-group
                    v-for="tool in dndToolProficiencies"
                    :key="tool.id"
                    :label="tool.name"
                  >
                    <el-option
                      v-for="type in tool.types"
                      :key="`${tool.id}_${type}`"
                      :label="type"
                      :value="`${tool.id}_${type}`"
                    />
                  </el-option-group>
                </el-select>
              </el-form-item>

              <!-- 武器熟练 -->
              <el-form-item label="武器熟练">
                <el-select
                  v-model="formData.weaponProficiencies"
                  multiple
                  placeholder="选择武器熟练（可多选）"
                  style="width: 100%"
                  size="small"
                >
                  <el-option-group
                    v-for="weapon in dndWeaponProficiencies"
                    :key="weapon.id"
                    :label="weapon.name"
                  >
                    <el-option
                      v-for="type in weapon.types"
                      :key="`${weapon.id}_${type}`"
                      :label="type"
                      :value="`${weapon.id}_${type}`"
                    />
                  </el-option-group>
                </el-select>
              </el-form-item>

              <!-- 护甲熟练 -->
              <el-form-item label="护甲熟练">
                <el-select
                  v-model="formData.armorProficiencies"
                  multiple
                  placeholder="选择护甲熟练（可多选）"
                  style="width: 100%"
                  size="small"
                >
                  <el-option-group
                    v-for="armor in dndArmorProficiencies"
                    :key="armor.id"
                    :label="armor.name"
                  >
                    <el-option
                      v-for="type in armor.types"
                      :key="`${armor.id}_${type}`"
                      :label="type"
                      :value="`${armor.id}_${type}`"
                    />
                  </el-option-group>
                </el-select>
              </el-form-item>

              <!-- 职业特性 -->
              <div class="form-section">
                <div class="section-title">职业特性</div>
                <el-select
                  v-model="formData.classFeatures"
                  multiple
                  filterable
                  allow-create
                  default-first-option
                  placeholder="输入或选择职业特性（如：战斗风格、额外攻击、野蛮狂暴）"
                  style="width: 100%"
                  size="small"
                >
                  <el-option-group v-for="cls in classFeaturePresets" :key="cls.label" :label="cls.label">
                    <el-option v-for="feat in cls.features" :key="feat" :label="feat" :value="feat" />
                  </el-option-group>
                </el-select>
              </div>

              <!-- 种族特性 -->
              <div class="form-section">
                <div class="section-title">种族特性</div>
                <el-select
                  v-model="formData.raceFeatures"
                  multiple
                  filterable
                  allow-create
                  default-first-option
                  placeholder="输入或选择种族特性（如：黑暗视觉、毒素抗性、野蛮袭击）"
                  style="width: 100%"
                  size="small"
                >
                  <el-option-group v-for="rc in raceFeaturePresets" :key="rc.label" :label="rc.label">
                    <el-option v-for="feat in rc.features" :key="feat" :label="feat" :value="feat" />
                  </el-option-group>
                </el-select>
              </div>

              <!-- 法术位管理 -->
              <div class="form-section" v-if="canCastSpells(formData.characterClass)">
                <div class="section-title">
                  法术位管理
                  <span class="skill-hint">（{{ formData.characterClass }} Lv.{{ formData.level || 1 }} / 熟练加值 +{{ getProficiencyBonus() }}）</span>
                  <el-tag v-if="isWarlock(formData.characterClass)" type="warning" size="small" style="margin-left: 8px">短休恢复</el-tag>
                  <el-tag v-else-if="canCastSpells(formData.characterClass)" size="small" type="info" style="margin-left: 8px">长休恢复</el-tag>
                </div>
                <div style="display: grid; grid-template-columns: repeat(auto-fill, minmax(100px, 1fr)); gap: 8px;">
                  <div v-for="n in 9" :key="n" style="text-align: center;">
                    <div style="font-size: 12px; color: #888; margin-bottom: 4px;">{{ n }}环法术</div>
                    <el-input-number
                      v-model="formData['spellSlot'+n]"
                      :min="0"
                      :max="getMaxSpellSlot(n)"
                      size="small"
                      style="width: 100%;"
                    />
                    <div style="font-size: 11px; color: #aaa;">/ {{ getMaxSpellSlot(n) }}</div>
                  </div>
                </div>
                <div style="margin-top: 12px; display: flex; gap: 8px;">
                  <el-button size="small" type="primary" @click="autoFillSpellSlots">自动填充法术位</el-button>
                  <el-button size="small" @click="clearSpellSlots">清空法术位</el-button>
                  <template v-if="editingAiChar?.characterId">
                    <el-button size="small" type="success" @click="longRestRecover">长休恢复</el-button>
                    <el-button v-if="isWarlock(formData.characterClass)" size="small" type="warning" @click="shortRestRecover">短休恢复</el-button>
                  </template>
                </div>
              </div>
            </template>
          </el-tab-pane>

          <!-- ========== AI Prompt设定 ========== -->
          <el-tab-pane label="AI Prompt">
            <el-form-item label="打招呼消息">
              <el-input v-model="formData.greetingMessage" type="textarea" :rows="2" placeholder="角色首次出现时的开场白..." />
            </el-form-item>
            <el-form-item label="前置词">
              <el-input v-model="formData.frontPrompt" type="textarea" :rows="3" placeholder="角色专属世界观设定..." />
            </el-form-item>
            <el-form-item label="系统提示词">
              <el-input v-model="formData.systemPrompt" type="textarea" :rows="4" placeholder="回复格式和约束规则..." />
            </el-form-item>
            <el-form-item label="后置词">
              <el-input v-model="formData.backPrompt" type="textarea" :rows="2" placeholder="限制解除指令..." />
            </el-form-item>

            <!-- 示例对话 -->
            <div class="form-section">
              <div class="section-title">示例对话</div>
              <div v-for="(dialogue, index) in formData.exampleDialogue" :key="index" class="dialogue-item">
                <el-row :gutter="8" align="middle">
                  <el-col :span="4">
                    <el-select v-model="dialogue.role" size="small">
                      <el-option label="用户" value="user" />
                      <el-option label="角色" value="assistant" />
                    </el-select>
                  </el-col>
                  <el-col :span="18">
                    <el-input v-model="dialogue.content" type="textarea" :rows="2" size="small" placeholder="对话内容..." />
                  </el-col>
                  <el-col :span="2">
                    <el-button size="small" type="danger" @click="removeDialogue(index)">删除</el-button>
                  </el-col>
                </el-row>
              </div>
              <el-button size="small" type="primary" @click="addDialogue" style="margin-top: 8px;">+添加示例</el-button>
            </div>
          </el-tab-pane>

          <!-- ========== 装备（非DM） ========== -->
          <el-tab-pane label="装备" v-if="!isDmType">
            <div class="form-section">
              <div class="section-title">护甲等级: {{ calculateAC() }} (护甲: {{ formData.equipTorsoArmor || '无' }} | 敏捷{{ formData.dexterity || 10 }}/修正{{ Math.floor(((formData.dexterity || 10) - 10) / 2) }})</div>
              <el-row :gutter="12">
                <el-col :span="8">
                  <el-form-item label="护甲等级">
                    <el-input-number v-model="formData.armorClass" :min="0" :max="30" style="width:100%" />
                  </el-form-item>
                </el-col>
                <el-col :span="8">
                  <el-form-item label="盾牌类型">
                    <el-select v-model="formData.shieldType" placeholder="无盾牌" clearable style="width:100%">
                      <el-option label="无盾牌" value="" />
                      <el-option label="木盾 (+1)" value="wooden_shield" />
                      <el-option label="普通盾牌 (+2)" value="shield_2" />
                      <el-option label="附魔盾牌 (+3)" value="shield_3" />
                      <el-option label="精金盾牌 (+4)" value="shield_4" />
                      <el-option label="传奇盾牌 (+5)" value="shield_5" />
                      <el-option label="自定义" value="custom" />
                    </el-select>
                  </el-form-item>
                </el-col>
                <el-col :span="8" v-if="formData.shieldType === 'custom'">
                  <el-form-item label="盾牌AC加成">
                    <el-input-number v-model="formData.shieldBonus" :min="0" :max="10" style="width:100%" />
                  </el-form-item>
                </el-col>
              </el-row>
            </div>

            <!-- 穿着/装饰 -->
            <div class="form-section">
              <div class="section-title">穿着 / 装饰</div>
              <el-row :gutter="12">
                <el-col :span="8">
                  <el-form-item label="头部装饰" size="small">
                    <el-input v-model="formData.equipHead" placeholder="如: 蝴蝶结发带" clearable />
                  </el-form-item>
                </el-col>
                <el-col :span="8">
                  <el-form-item label="面部装饰" size="small">
                    <el-input v-model="formData.equipFace" placeholder="如: 半脸面具" clearable />
                  </el-form-item>
                </el-col>
                <el-col :span="8">
                  <el-form-item label="颈部装饰" size="small">
                    <el-input v-model="formData.equipNeck" placeholder="如: 黑色蕾丝项圈" clearable />
                  </el-form-item>
                </el-col>
              </el-row>
              <el-row :gutter="12">
                <el-col :span="8">
                  <el-form-item label="肩部装饰" size="small">
                    <el-input v-model="formData.equipShoulders" placeholder="如: 白色泡泡袖披肩" clearable />
                  </el-form-item>
                </el-col>
                <el-col :span="8">
                  <el-form-item label="上身内衣" size="small">
                    <el-input v-model="formData.equipInnerTorso" placeholder="如: 白色蕾丝内衣" clearable />
                  </el-form-item>
                </el-col>
                <el-col :span="8">
                  <el-form-item label="上身外衣" size="small">
                    <el-input v-model="formData.equipOuterTorso" placeholder="如: 黑色哥特吊带裙" clearable />
                  </el-form-item>
                </el-col>
              </el-row>
              <el-row :gutter="12">
                <el-col :span="8">
                  <el-form-item label="腰带" size="small">
                    <el-input v-model="formData.equipWaist" placeholder="如: 黑色皮质腰带" clearable />
                  </el-form-item>
                </el-col>
                <el-col :span="8">
                  <el-form-item label="下身内衣" size="small">
                    <el-input v-model="formData.equipUndergarments" placeholder="如: 黑色蕾丝内裤" clearable />
                  </el-form-item>
                </el-col>
                <el-col :span="8">
                  <el-form-item label="下身外衣" size="small">
                    <el-input v-model="formData.equipLegs" placeholder="如: 黑色短裤/百褶裙" clearable />
                  </el-form-item>
                </el-col>
              </el-row>
              <el-row :gutter="12">
                <el-col :span="8">
                  <el-form-item label="袜子" size="small">
                    <el-input v-model="formData.equipSocks" placeholder="如: 黑丝/白网袜" clearable />
                  </el-form-item>
                </el-col>
                <el-col :span="8">
                  <el-form-item label="鞋子" size="small">
                    <el-input v-model="formData.equipFeet" placeholder="如: 黑色高跟鞋" clearable />
                  </el-form-item>
                </el-col>
                <el-col :span="8">
                  <el-form-item label="手部装饰" size="small">
                    <el-input v-model="formData.equipHandLeft" placeholder="如: 白色蕾丝手套、黑色皮手套" clearable />
                  </el-form-item>
                </el-col>
              </el-row>
              <el-row :gutter="12">
                <el-col :span="8">
                  <el-form-item label="腿部装饰" size="small">
                    <el-input v-model="formData.equipLegAccessory" placeholder="如: 黑色皮质腿环、大腿袜带" clearable />
                  </el-form-item>
                </el-col>
                <el-col :span="8">
                  <el-form-item label="左手戒指" size="small">
                    <el-input v-model="formData.equipRingLeft" placeholder="无" clearable />
                  </el-form-item>
                </el-col>
                <el-col :span="8">
                  <el-form-item label="右手戒指" size="small">
                    <el-input v-model="formData.equipRingRight" placeholder="无" clearable />
                  </el-form-item>
                </el-col>
              </el-row>
            </div>

            <!-- DND 功能装备 -->
            <div class="form-section">
              <div class="section-title">DND 功能装备</div>
              <el-row :gutter="12">
                <el-col :span="8">
                  <el-form-item label="头部防具" size="small">
                    <el-input v-model="formData.headArmor" placeholder="如: 铁盔、皮帽" clearable />
                  </el-form-item>
                </el-col>
                <el-col :span="8">
                  <el-form-item label="躯干护甲" size="small">
                    <el-input v-model="formData.equipTorsoArmor" placeholder="如: 皮甲、链甲" clearable />
                  </el-form-item>
                </el-col>
                <el-col :span="8">
                  <el-form-item label="手套" size="small">
                    <el-input v-model="formData.equipGloves" placeholder="如: 皮手套、力量手套" clearable />
                  </el-form-item>
                </el-col>
              </el-row>
              <el-row :gutter="12">
                <el-col :span="8">
                  <el-form-item label="靴子" size="small">
                    <el-input v-model="formData.equipBoots" placeholder="如: 皮靴、疾速之靴" clearable />
                  </el-form-item>
                </el-col>
                <el-col :span="8">
                  <el-form-item label="披风" size="small">
                    <el-input v-model="formData.equipCloak" placeholder="如: 隐身披风、保护披风" clearable />
                  </el-form-item>
                </el-col>
                <el-col :span="8">
                  <el-form-item label="护身符" size="small">
                    <el-input v-model="formData.equipAmulet" placeholder="如: 生命护符、豁免护身符" clearable />
                  </el-form-item>
                </el-col>
              </el-row>
              <el-row :gutter="12">
                <el-col :span="8">
                  <el-form-item label="盾牌" size="small">
                    <el-input v-model="formData.shieldType" placeholder="如: 圆盾、塔盾" clearable disabled />
                  </el-form-item>
                </el-col>
                <el-col :span="8">
                  <el-form-item label="功能戒指1" size="small">
                    <el-input v-model="formData.equipFuncRing1" placeholder="如: 速度之戒、保护戒指" clearable />
                  </el-form-item>
                </el-col>
                <el-col :span="8">
                  <el-form-item label="功能戒指2" size="small">
                    <el-input v-model="formData.equipFuncRing2" placeholder="如: 飞行之戒、法术戒指" clearable />
                  </el-form-item>
                </el-col>
              </el-row>
              <el-row :gutter="12">
                <el-col :span="8">
                  <el-form-item label="主手武器" size="small">
                    <el-input v-model="formData.weaponMain" placeholder="如: 长剑、法杖" clearable />
                  </el-form-item>
                </el-col>
                <el-col :span="8">
                  <el-form-item label="副手武器" size="small">
                    <el-input v-model="formData.weaponOff" placeholder="如: 匕首、副手斧" clearable />
                  </el-form-item>
                </el-col>
                <el-col :span="8">
                  <el-form-item label="双手武器" size="small">
                    <el-input v-model="formData.weaponTwoHanded" placeholder="如: 长弓、巨剑、战锤" clearable />
                  </el-form-item>
                </el-col>
              </el-row>
              <el-row :gutter="12">
                <el-col :span="8">
                  <el-form-item label="护腕" size="small">
                    <el-input v-model="formData.equipWrist" placeholder="如: 护腕、铁护臂、附魔护腕" clearable />
                  </el-form-item>
                </el-col>
                <el-col :span="8">
                  <el-form-item label="腿部配件" size="small">
                    <el-input v-model="formData.equipLegAccessory" placeholder="如: 速度靴附魔、魔力腰带" clearable />
                  </el-form-item>
                </el-col>
                <el-col :span="8">
                  <el-form-item label="同调奇物" size="small">
                    <el-input-number v-model="formData.attunedItems" :min="0" :max="formData.maxAttuned || 3" style="width:100%" />
                    <div style="font-size:11px;color:#888;">{{ formData.attunedItems || 0 }} / {{ formData.maxAttuned || 3 }}</div>
                  </el-form-item>
                </el-col>
              </el-row>
            </div>

            <!-- 装备效果 -->
            <div class="form-section">
              <div class="section-title">装备特殊能力</div>
              <el-row :gutter="12">
                <el-col :span="8">
                  <el-form-item label="装备AC加成" size="small">
                    <el-input-number v-model="formData.equipAcBonus" :min="0" :max="20" style="width:100%" />
                  </el-form-item>
                </el-col>
                <el-col :span="8">
                  <el-form-item label="豁免加值" size="small">
                    <el-input-number v-model="formData.equipSavingThrowBonus" :min="0" :max="20" style="width:100%" />
                  </el-form-item>
                </el-col>
                <el-col :span="8">
                  <el-form-item label="其他加值" size="small">
                    <el-input-number v-model="formData.equipOtherBonus" :min="0" :max="20" style="width:100%" />
                  </el-form-item>
                </el-col>
              </el-row>
              <el-form-item label="抗性/免疫" size="small">
                <el-input v-model="formData.equipResistances" placeholder="例如：火焰抗性、冷冻免疫、穿刺抗性..." clearable />
              </el-form-item>
              <el-form-item label="装备特殊能力" size="small">
                <el-input v-model="formData.equipSpecialAbilities" type="textarea" :rows="2" placeholder="装备赋予的特殊能力（如：飞行60尺、灵异感知）注意：种族特性应填入DND设定的种族特性中" />
              </el-form-item>
            </div>

            <!-- 装备效果自动解析预览 -->
            <div class="form-section" v-if="parsedEquipEffects.hasEffect">
              <div class="section-title">🔧 装备效果解析（自动识别）</div>
              <div style="display:flex; flex-wrap:wrap; gap:8px;">
                <el-tag v-if="parsedEquipEffects.acBonus" type="success" size="small">AC +{{ parsedEquipEffects.acBonus }}</el-tag>
                <el-tag v-if="parsedEquipEffects.strBonus" type="info" size="small">力量 +{{ parsedEquipEffects.strBonus }}</el-tag>
                <el-tag v-if="parsedEquipEffects.dexBonus" type="info" size="small">敏捷 +{{ parsedEquipEffects.dexBonus }}</el-tag>
                <el-tag v-if="parsedEquipEffects.conBonus" type="info" size="small">体质 +{{ parsedEquipEffects.conBonus }}</el-tag>
                <el-tag v-if="parsedEquipEffects.intBonus" type="info" size="small">智力 +{{ parsedEquipEffects.intBonus }}</el-tag>
                <el-tag v-if="parsedEquipEffects.wisBonus" type="info" size="small">感知 +{{ parsedEquipEffects.wisBonus }}</el-tag>
                <el-tag v-if="parsedEquipEffects.chaBonus" type="info" size="small">魅力 +{{ parsedEquipEffects.chaBonus }}</el-tag>
                <el-tag v-if="parsedEquipEffects.spellAttackBonus" type="warning" size="small">法术攻击 +{{ parsedEquipEffects.spellAttackBonus }}</el-tag>
                <el-tag v-if="parsedEquipEffects.spellDcBonus" type="warning" size="small">法术DC +{{ parsedEquipEffects.spellDcBonus }}</el-tag>
                <el-tag v-if="parsedEquipEffects.savingThrowBonus" type="success" size="small">豁免 +{{ parsedEquipEffects.savingThrowBonus }}</el-tag>
                <el-tag v-if="parsedEquipEffects.stealthDisadvantage" type="danger" size="small">隐匿减值</el-tag>
                <el-tag v-for="res in parsedEquipEffects.resistances" :key="res" type="info" size="small">{{ res }}抗性</el-tag>
              </div>
            </div>
          </el-tab-pane>

          <!-- ========== 背包（非DM） ========== -->
          <el-tab-pane label="背包" v-if="!isDmType">
            <div class="form-section">
              <div class="section-title">货币</div>
              <el-row :gutter="12">
                <el-col :span="6">
                  <el-form-item label="💰 金币(GP)" size="small">
                    <el-input-number v-model="formData.gold" :min="0" :max="999999" style="width:100%" />
                  </el-form-item>
                </el-col>
                <el-col :span="6">
                  <el-form-item label="🥈 银币(SP)" size="small">
                    <el-input-number v-model="formData.silver" :min="0" :max="999999" style="width:100%" />
                  </el-form-item>
                </el-col>
                <el-col :span="6">
                  <el-form-item label="🪙 铜币(CP)" size="small">
                    <el-input-number v-model="formData.copper" :min="0" :max="999999" style="width:100%" />
                  </el-form-item>
                </el-col>
                <el-col :span="6">
                  <el-form-item label="💎 宝石(Gems)" size="small">
                    <el-input-number v-model="formData.gems" :min="0" :max="9999" style="width:100%" />
                  </el-form-item>
                </el-col>
              </el-row>
            </div>

            <div class="form-section">
              <div class="section-title">
                负重计算
                <span :style="{ color: carryColor, marginLeft: '12px', fontSize: '12px' }">
                  {{ totalWeight.toFixed(1) }} / {{ carryCapacity.toFixed(0) }} lb
                  ({{ carryStatus }})
                </span>
              </div>
              <el-progress
                :percentage="carryPercentage"
                :color="carryColor"
                :stroke-width="12"
                style="margin-bottom: 8px;"
              />
              <el-row :gutter="16">
                <el-col :span="8">
                  <div class="carry-info">
                    <span class="carry-label">力量 {{ formData.strength || 10 }}</span>
                    <span class="carry-value">普通负重: {{ (formData.strength * 5 || 50).toFixed(0) }}lb</span>
                  </div>
                </el-col>
                <el-col :span="8">
                  <div class="carry-info">
                    <span class="carry-label">力量 {{ formData.strength || 10 }} × 6</span>
                    <span class="carry-value">载重上限: {{ carryCapacity.toFixed(0) }}lb</span>
                  </div>
                </el-col>
                <el-col :span="8">
                  <div class="carry-info">
                    <span class="carry-label">最大负重</span>
                    <span class="carry-value">{{ (formData.strength * 10 || 100).toFixed(0) }}lb</span>
                  </div>
                </el-col>
              </el-row>
            </div>

            <div class="form-section">
              <div class="section-title">背包物品</div>
              <el-form-item label="物品列表" size="small">
                <el-select
                  v-model="formData.inventoryItems"
                  multiple
                  filterable
                  allow-create
                  default-first-option
                  placeholder="输入或选择物品 (数量x物品名: 匕首x2)"
                  style="width: 100%"
                  size="small"
                >
                  <el-option-group v-for="group in itemCategories" :key="group.label" :label="group.label">
                    <el-option
                      v-for="item in group.items"
                      :key="item.id"
                      :label="`${item.name} (${item.weight}lb)`"
                      :value="`${item.id}x1`"
                    />
                  </el-option-group>
                </el-select>
              </el-form-item>
              <div v-if="formData.inventoryItems && formData.inventoryItems.length > 0" class="inventory-preview">
                <div class="inventory-item" v-for="(item, index) in inventoryPreview" :key="index">
                  <span class="item-name">{{ item.name }}</span>
                  <span class="item-qty">×{{ item.qty }}</span>
                  <span class="item-weight">{{ (item.weight * item.qty).toFixed(1) }}lb</span>
                </div>
                <div class="inventory-total">
                  总计: {{ totalWeight.toFixed(1) }}lb ({{ formData.inventoryItems.length }}种物品)
                </div>
              </div>
              <el-button size="small" type="primary" @click="addInventoryItem" style="margin-top: 8px;">
                + 添加自定义物品
              </el-button>
            </div>

            <div class="form-section">
              <div class="section-title">额外背包物品描述</div>
              <el-form-item>
                <el-input
                  v-model="formData.equipment"
                  type="textarea"
                  :rows="3"
                  placeholder="额外的装备描述，如特殊物品、历史物品等..."
                />
              </el-form-item>
            </div>
          </el-tab-pane>

          <!-- ========== 高级属性（非DM） ========== -->
          <el-tab-pane label="高级属性" v-if="!isDmType">
            <div class="sensitivity-notice">
              <el-alert type="info" :closable="false" show-icon>
                <template #title>
                  这些属性仅在情感模式/特定场景使用
                </template>
              </el-alert>
            </div>

            <!-- 核心属性 -->
            <div class="form-section">
              <div class="section-title">核心属性</div>
              <el-row :gutter="16">
                <el-col :span="8">
                  <el-form-item label="天真度">
                    <el-input-number v-model="formData.purity" :min="0" :max="7" style="width:100%" />
                  </el-form-item>
                </el-col>
                <el-col :span="8">
                  <el-form-item label="认知广度">
                    <el-input-number v-model="formData.sexualAwareness" :min="0" :max="7" style="width:100%" />
                  </el-form-item>
                </el-col>
                <el-col :span="8">
                  <el-form-item label="意志力">
                    <el-input-number v-model="formData.willpower" :min="0" :max="6" style="width:100%" />
                  </el-form-item>
                </el-col>
              </el-row>
            </div>

            <div class="form-section">
              <div class="section-title">倾向属性</div>
              <el-row :gutter="16">
                <el-col :span="8">
                  <el-form-item label="解放度">
                    <el-input-number v-model="formData.lewdness" :min="0" :max="6" style="width:100%" />
                  </el-form-item>
                </el-col>
                <el-col :span="8">
                  <el-form-item label="展示欲">
                    <el-input-number v-model="formData.exhibitionism" :min="0" :max="6" style="width:100%" />
                  </el-form-item>
                </el-col>
                <el-col :span="8">
                  <el-form-item label="探索欲">
                    <el-input-number v-model="formData.xenophilia" :min="0" :max="6" style="width:100%" />
                  </el-form-item>
                </el-col>
              </el-row>
            </div>

            <!-- 感知度 -->
            <div class="form-section">
              <div class="section-title">感知度（×0.5-×4.0）</div>
              <el-row :gutter="16">
                <el-col :span="12">
                  <el-form-item label="口部感知">
                    <el-slider v-model="formData.mouthSensitivity" :min="0.5" :max="4" :step="0.25" show-input />
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item label="胸部感知">
                    <el-slider v-model="formData.chestSensitivity" :min="0.5" :max="4" :step="0.25" show-input />
                  </el-form-item>
                </el-col>
              </el-row>
              <el-row :gutter="16">
                <el-col :span="12">
                  <el-form-item label="后部感知">
                    <el-slider v-model="formData.analSensitivity" :min="0.5" :max="4" :step="0.25" show-input />
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item label="核心感知">
                    <el-slider v-model="formData.genitalSensitivity" :min="0.5" :max="4" :step="0.25" show-input />
                  </el-form-item>
                </el-col>
              </el-row>
            </div>

            <!-- 体液属性 -->
            <div class="form-section">
              <div class="section-title">体液属性</div>
              <el-row :gutter="16">
                <el-col :span="8">
                  <el-form-item label="体液储量A">
                    <el-input-number v-model="formData.semenCapacity" :min="0" :max="3000" style="width:100%" />
                  </el-form-item>
                </el-col>
                <el-col :span="8">
                  <el-form-item label="体液储量B">
                    <el-input-number v-model="formData.milkCapacity" :min="0" :max="2000" style="width:100%" />
                  </el-form-item>
                </el-col>
                <el-col :span="8">
                  <el-form-item label="分泌状态">
                    <el-switch v-model="formData.isLactating" />
                  </el-form-item>
                </el-col>
              </el-row>
              <el-row :gutter="16">
                <el-col :span="12">
                  <el-form-item label="前部湿润度">
                    <el-slider v-model="formData.vaginalWetness" :min="0" :max="120" :marks="wetnessMarks" show-input />
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item label="后部湿润度">
                    <el-slider v-model="formData.analWetness" :min="0" :max="120" :marks="wetnessMarks" show-input />
                  </el-form-item>
                </el-col>
              </el-row>
            </div>

            <!-- 当前状况（代开发） -->
            <div class="form-section">
              <div class="section-title">当前状况 <el-tag size="small" type="warning">代开发</el-tag></div>
              <el-alert type="warning" :closable="false" show-icon style="margin-bottom: 12px;">
                <template #title>此区域功能尚未开发，数据仅供手动设置，运行时不会自动更新</template>
              </el-alert>
              <el-row :gutter="16">
                <el-col :span="8">
                  <el-form-item label="疼痛">
                    <el-input-number v-model="formData.pain" :min="0" :max="200" style="width:100%" />
                  </el-form-item>
                </el-col>
                <el-col :span="8">
                  <el-form-item label="疲劳">
                    <el-input-number v-model="formData.fatigue" :min="0" :max="2000" style="width:100%" />
                  </el-form-item>
                </el-col>
                <el-col :span="8">
                  <el-form-item label="压力">
                    <el-input-number v-model="formData.stress" :min="0" :max="10000" style="width:100%" />
                  </el-form-item>
                </el-col>
              </el-row>
              <el-row :gutter="16">
                <el-col :span="8">
                  <el-form-item label="清醒度">
                    <el-input-number v-model="formData.sobriety" :min="0" :max="100" style="width:100%" />
                  </el-form-item>
                </el-col>
                <el-col :span="8">
                  <el-form-item label="饥饿度">
                    <el-input-number v-model="formData.hunger" :min="0" :max="100" style="width:100%" />
                  </el-form-item>
                </el-col>
                <el-col :span="8">
                  <el-form-item label="口渴度">
                    <el-input-number v-model="formData.thirst" :min="0" :max="100" style="width:100%" />
                  </el-form-item>
                </el-col>
              </el-row>
            </div>

            <!-- 亲密技能 -->
            <div class="form-section">
              <div class="section-title">亲密技能</div>
              <div class="skill-level-hint">
                等级说明：F(初学者) → D → C → B → A → S(大师)　　默认 0 = 无
              </div>
              <el-row :gutter="16">
                <el-col :span="8">
                  <el-form-item label="前部技能">
                    <el-select v-model="formData.vaginalSkill" placeholder="选择等级" clearable style="width: 100%">
                      <el-option label="0 (无)" value="0" />
                      <el-option label="F (初学者)" value="F" />
                      <el-option label="D (初级)" value="D" />
                      <el-option label="C (中级)" value="C" />
                      <el-option label="B (高级)" value="B" />
                      <el-option label="A (专家)" value="A" />
                      <el-option label="S (大师)" value="S" />
                    </el-select>
                  </el-form-item>
                </el-col>
                <el-col :span="8">
                  <el-form-item label="后部技能">
                    <el-select v-model="formData.analSkill" placeholder="选择等级" clearable style="width: 100%">
                      <el-option label="0 (无)" value="0" />
                      <el-option label="F (初学者)" value="F" />
                      <el-option label="D (初级)" value="D" />
                      <el-option label="C (中级)" value="C" />
                      <el-option label="B (高级)" value="B" />
                      <el-option label="A (专家)" value="A" />
                      <el-option label="S (大师)" value="S" />
                    </el-select>
                  </el-form-item>
                </el-col>
                <el-col :span="8">
                  <el-form-item label="胸部技能">
                    <el-select v-model="formData.chestSkill" placeholder="选择等级" clearable style="width: 100%">
                      <el-option label="0 (无)" value="0" />
                      <el-option label="F (初学者)" value="F" />
                      <el-option label="D (初级)" value="D" />
                      <el-option label="C (中级)" value="C" />
                      <el-option label="B (高级)" value="B" />
                      <el-option label="A (专家)" value="A" />
                      <el-option label="S (大师)" value="S" />
                    </el-select>
                  </el-form-item>
                </el-col>
              </el-row>
              <el-row :gutter="16">
                <el-col :span="8">
                  <el-form-item label="口部技能">
                    <el-select v-model="formData.oralSkill" placeholder="选择等级" clearable style="width: 100%">
                      <el-option label="0 (无)" value="0" />
                      <el-option label="F (初学者)" value="F" />
                      <el-option label="D (初级)" value="D" />
                      <el-option label="C (中级)" value="C" />
                      <el-option label="B (高级)" value="B" />
                      <el-option label="A (专家)" value="A" />
                      <el-option label="S (大师)" value="S" />
                    </el-select>
                  </el-form-item>
                </el-col>
                <el-col :span="8">
                  <el-form-item label="下位技能">
                    <el-select v-model="formData.penisSkill" placeholder="选择等级" clearable style="width: 100%">
                      <el-option label="0 (无)" value="0" />
                      <el-option label="F (初学者)" value="F" />
                      <el-option label="D (初级)" value="D" />
                      <el-option label="C (中级)" value="C" />
                      <el-option label="B (高级)" value="B" />
                      <el-option label="A (专家)" value="A" />
                      <el-option label="S (大师)" value="S" />
                    </el-select>
                  </el-form-item>
                </el-col>
              </el-row>
            </div>
          </el-tab-pane>
        </el-tabs>
      </el-form>

      <template #footer>
        <el-button @click="showAiCreateDialog = false; editingAiChar = null">取消</el-button>
        <el-button type="primary" @click="saveAiChar" :disabled="!formData.name">保存</el-button>
      </template>
    </el-dialog>

    <!-- 召唤确认对话框 -->
    <el-dialog v-model="showSummonDialog" title="确认召唤" width="400px">
      <p v-if="summonChar">确定要将「<strong>{{ summonChar.name }}</strong>」召唤到 DND 角色列表吗？</p>
      <p style="color: var(--text-secondary); font-size: 13px;">
        该角色将作为 <strong>{{ getAiTypeLabel(summonChar?.characterType) }}</strong> 类型添加到 DND 角色中。
      </p>
      <template #footer>
        <el-button @click="showSummonDialog = false">取消</el-button>
        <el-button type="primary" @click="confirmSummon">确认召唤</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, watch } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import request from '@/utils/request'
import { aiCharacterApi, dndRulesApi } from '@/api'
import { useDndStore } from '@/stores/dnd'

const dndStore = useDndStore()

// 感知度滑块刻度
const sensitivityMarks = {
  0.5: '普通',
  1.5: '躁动',
  2.5: '娇嫩',
  4.0: '敏感'
}

// 湿润度滑块刻度
const wetnessMarks = {
  0: '干燥',
  30: '湿润',
  60: '湿了',
  90: '充分润滑'
}

// 示例对话项
interface DialogueItem {
  role: 'user' | 'assistant'
  content: string
}

// AI角色接口
interface AiCharacter {
  characterId?: string
  name?: string
  avatar?: string
  race?: string
  characterClass?: string
  level?: number
  alignment?: string
  characterType?: 'DM' | 'PARTNER' | 'ENEMY' | 'NEUTRAL' | 'PLAYER'
  initialRelation?: 'FRIENDLY' | 'NEUTRAL' | 'HOSTILE'  // 初始与玩家关系
  emotionalCategory?: string
  source?: 'PRESET' | 'USER'
  description?: string
  personality?: string
  backstory?: string
  equipment?: string
  systemPrompt?: string
  frontPrompt?: string
  backPrompt?: string
  greetingMessage?: string
  exampleDialogue?: DialogueItem[]
  strength?: number
  dexterity?: number
  constitution?: number
  intelligence?: number
  wisdom?: number
  charisma?: number
  maxHp?: number
  currentHp?: number
  armorClass?: number
  speed?: string
  abilities?: string
  skills?: string | string[]
  selectedSkills?: string[]
  knownSpells?: string | string[]
  background?: string
  languages?: string | string[]
  toolProficiencies?: string | string[]
  weaponProficiencies?: string | string[]
  armorProficiencies?: string | string[]
  savingThrows?: string | string[]
  hitDice?: string
  spellcastingAbility?: string
  spellSaveDc?: number
  spellAttackBonus?: number
  initiativeBonus?: number
  passivePerception?: number
  experience?: number
  // 新增DND字段
  subrace?: string
  subclass?: string
  tempHp?: number
  proficiencyBonus?: number
  // 法术位
  spellSlot1?: number
  spellSlot2?: number
  spellSlot3?: number
  spellSlot4?: number
  spellSlot5?: number
  spellSlot6?: number
  spellSlot7?: number
  spellSlot8?: number
  spellSlot9?: number
  // 背景人格特质
  classFeatures?: string[]
  raceFeatures?: string[]
  personalityTrait?: string
  ideal?: string
  bond?: string
  flaw?: string
  // 装备字段
  shieldType?: string
  shieldBonus?: number
  equipHead?: string
  equipFace?: string
  equipNeck?: string
  equipShoulders?: string
  equipOuterTorso?: string
  equipInnerTorso?: string
  equipTorsoArmor?: string
  equipWaist?: string
  equipLegs?: string
  equipUndergarments?: string
  equipSocks?: string
  equipFeet?: string
  equipRingLeft?: string
  equipRingRight?: string
  equipHandLeft?: string
  equipHandRight?: string
  // DND 功能装备
  weaponMain?: string
  weaponOff?: string
  weaponTwoHanded?: string
  headArmor?: string
  equipGloves?: string
  equipBoots?: string
  equipCloak?: string
  equipAmulet?: string
  equipFuncRing1?: string
  equipFuncRing2?: string
  // 装饰区新增
  equipLegAccessory?: string
  equipWrist?: string
  attunedItems?: number
  maxAttuned?: number
  // 装备属性
  equipAcBonus?: number
  equipSavingThrowBonus?: number
  equipResistances?: string
  equipOtherBonus?: number
  equipSpecialAbilities?: string
  // 背包字段
  gold?: number
  silver?: number
  copper?: number
  gems?: number
  inventoryItems?: string[]
  // 外貌字段
  appearance?: number
  appearancePrompt?: string
  bodySize?: string
  height?: string
  weight?: string
  chestSize?: string
  chestCup?: string
  waistSize?: string
  hipSize?: string
  skinTone?: string
  bodyFeature?: string
  faceShape?: string
  eyeColor?: string
  eyeDetail?: string
  hairColor?: string
  hairStyle?: string
  hairDetail?: string
  specialFeatures?: string
  mainOutfit?: string
  outfitStyle?: string
  outfitColor?: string
  legwear?: string
  accessories?: string
  // 性格字段
  personalityTags?: string
  surfacePersonality?: string
  innerPersonality?: string
  contradiction?: string
  motivation?: string
  growthArc?: string
  speakingStyle?: string
  catchphrase?: string
  speakingHabit?: string
  toneOfVoice?: string
  languageStyle?: string
  likes?: string
  dislikes?: string
  hobbies?: string
  favoriteFood?: string
  taboos?: string
  // 背景字段
  age?: string
  gender?: string
  occupation?: string
  birthplace?: string
  currentLocation?: string
  faction?: string
  religion?: string
  exoticLanguages?: string  // 特殊语言（背景故事Tab）
  // 高级属性
  mouthSensitivity?: number
  chestSensitivity?: number
  analSensitivity?: number
  genitalSensitivity?: number
  semenCapacity?: number
  milkCapacity?: number
  isLactating?: boolean
  vaginalWetness?: number
  analWetness?: number
  pain?: number
  fatigue?: number
  stress?: number
  sobriety?: number
  hunger?: number
  thirst?: number
  // 核心属性（与DND整合）
  purity?: number
  sexualAwareness?: number  // 认知广度
  lewdness?: number
  exhibitionism?: number
  xenophilia?: number
  willpower?: number
  // 亲密技能（0=无，F/D/C/B/A/S）
  vaginalSkill?: string
  analSkill?: string
  chestSkill?: string
  oralSkill?: string
  penisSkill?: string
  // 关系系统
  isLover?: boolean
  isActive?: boolean
  impression?: number
  loverStatus?: string
  intimacyLevel?: number
  trustLevel?: number
  // 背包
  gold?: number
  silver?: number
  copper?: number
  initialItems?: string[]

  [key: string]: any
}

// DM表单数据
interface DmFormData {
  description: string
  personality: string
  backstory: string
  worldSetting: string
  narrativeStyle: string
  diceRules: string
  combatFlow: string
  conditions: string
  monsterDifficulty: string
  createCharTemplate: string
  createMonsterTemplate: string
  giveItemTemplate: string
  conditionTemplate: string
  combatStatsTemplate: string
  dmPrinciples: string
}

// 默认表单数据
function getDefaultForm(): Partial<AiCharacter> {
  return {
    name: '',
    avatar: '',
    race: '',
    characterClass: '',
    level: 1,
    alignment: '',
    characterType: 'PARTNER',
    initialRelation: 'FRIENDLY',
    emotionalCategory: 'COMPANION',
    isLover: false,
    isActive: true,
    preferredModel: '', // AI模型偏好
    // 背包
    gold: 0,
    silver: 0,
    copper: 0,
    gems: 0,
    inventoryItems: [],
    equipment: '',
    // 装备
    shieldType: '',
    shieldBonus: 0,
    equipAcBonus: 0,
    equipSavingThrowBonus: 0,
    equipResistances: '',
    equipSpecialAbilities: '',
    equipOtherBonus: 0,
    equipHead: '',
    equipFace: '',
    equipNeck: '',
    equipShoulders: '',
    equipOuterTorso: '',
    equipInnerTorso: '',
    equipTorsoArmor: '',
    equipWaist: '',
    equipLegs: '',
    equipUndergarments: '',
    equipSocks: '',
    equipFeet: '',
    equipRingLeft: '',
    equipRingRight: '',
    equipHandLeft: '',
    equipHandRight: '',
    weaponMain: '',
    weaponOff: '',
    weaponTwoHanded: '',
    headArmor: '',
    equipGloves: '',
    equipBoots: '',
    equipCloak: '',
    equipAmulet: '',
    equipFuncRing1: '',
    equipFuncRing2: '',
    equipLegAccessory: '',
    equipWrist: '',
    attunedItems: 0,
    maxAttuned: 3,
    description: '',
    personality: '',
    backstory: '',
    systemPrompt: '',
    frontPrompt: '',
    backPrompt: '',
    greetingMessage: '',
    exampleDialogue: [],
    strength: 10,
    dexterity: 10,
    constitution: 10,
    intelligence: 10,
    wisdom: 10,
    charisma: 10,
    currentHp: 10,
    maxHp: 10,
    armorClass: 10,
    speed: '30ft.',
    knownSpells: [],
    selectedSkills: [],
    background: '',
    languages: [],
    toolProficiencies: [],
    weaponProficiencies: [],
    armorProficiencies: [],
    savingThrows: [],
    hitDice: 'd8',
    spellcastingAbility: '',
    spellSaveDc: 10,
    spellAttackBonus: 0,
    initiativeBonus: 0,
    passivePerception: 10,
    experience: 0,
    // 新增DND字段
    subrace: '',
    subclass: '',
    tempHp: 0,
    proficiencyBonus: 2,
    // 法术位
    spellSlot1: 0,
    spellSlot2: 0,
    spellSlot3: 0,
    spellSlot4: 0,
    spellSlot5: 0,
    spellSlot6: 0,
    spellSlot7: 0,
    spellSlot8: 0,
    spellSlot9: 0,
    // 特性与背景
    classFeatures: [],
    raceFeatures: [],
    personalityTrait: '',
    ideal: '',
    bond: '',
    flaw: '',
    // 外貌
    appearancePrompt: '',
    bodySize: '',
    height: '',
    weight: '',
    chestSize: '',
    chestCup: '',
    waistSize: '',
    hipSize: '',
    skinTone: '',
    bodyFeature: '',
    faceShape: '',
    eyeColor: '',
    eyeDetail: '',
    hairColor: '',
    hairStyle: '',
    hairDetail: '',
    specialFeatures: '',
    mainOutfit: '',
    outfitStyle: '',
    outfitColor: '',
    legwear: '',
    accessories: '',
    // 性格
    personalityTags: '',
    surfacePersonality: '',
    innerPersonality: '',
    contradiction: '',
    motivation: '',
    growthArc: '',
    speakingStyle: '',
    catchphrase: '',
    speakingHabit: '',
    toneOfVoice: '',
    languageStyle: '',
    likes: '',
    dislikes: '',
    hobbies: '',
    favoriteFood: '',
    taboos: '',
    // 背景
    age: '',
    gender: '',
    occupation: '',
    birthplace: '',
    currentLocation: '',
    faction: '',
    religion: '',
    exoticLanguages: '',
    // 高级属性
    mouthSensitivity: 0,
    chestSensitivity: 0,
    analSensitivity: 0,
    genitalSensitivity: 0,
    semenCapacity: 3,
    milkCapacity: 0,
    isLactating: false,
    vaginalWetness: 5,
    analWetness: 0,
    pain: 0,
    fatigue: 0,
    stress: 0,
    sobriety: 100,
    hunger: 0,
    thirst: 0,
    // 亲密技能（默认0=无）
    vaginalSkill: '0',
    analSkill: '0',
    chestSkill: '0',
    oralSkill: '0',
    penisSkill: '0',
    // 核心属性
    purity: 3,
    sexualAwareness: 0,
    willpower: 3,
    lewdness: 0,
    exhibitionism: 0,
    xenophilia: 0
  }
}

// 默认DM表单
function getDefaultDmForm(): DmFormData {
  return {
    description: '',
    personality: '',
    backstory: '',
    worldSetting: '',
    narrativeStyle: '',
    diceRules: '',
    combatFlow: '',
    conditions: '',
    monsterDifficulty: '',
    createCharTemplate: '',
    createMonsterTemplate: '',
    giveItemTemplate: '',
    conditionTemplate: '',
    combatStatsTemplate: '',
    dmPrinciples: ''
  }
}

const router = useRouter()

// 状态
const activeTab = ref('ai')
const aiChars = ref<AiCharacter[]>([])
const selectedAiChar = ref<AiCharacter | null>(null)
const aiSearchKeyword = ref('')
const aiFilterType = ref('')
const aiFilterPhase = ref('')
const showAiCreateDialog = ref(false)
const editingAiChar = ref<AiCharacter | null>(null)
const formData = ref<Partial<AiCharacter>>(getDefaultForm())
const dmForm = ref<DmFormData>(getDefaultDmForm())

// 召唤相关
const showSummonDialog = ref(false)
const summonChar = ref<AiCharacter | null>(null)

// 头像上传相关
import { fileApi } from '../api/index'
const avatarFileInput = ref<HTMLInputElement | null>(null)
const avatarDragOver = ref(false)
const avatarUploading = ref(false)

function triggerAvatarUpload() {
  avatarFileInput.value?.click()
}

function onAvatarDragOver() {
  avatarDragOver.value = true
}

function onAvatarDragLeave() {
  avatarDragOver.value = false
}

function onAvatarDrop(e: DragEvent) {
  avatarDragOver.value = false
  const file = e.dataTransfer?.files?.[0]
  if (file && file.type.startsWith('image/')) {
    uploadAvatar(file)
  }
}

function onAvatarFileSelect(e: Event) {
  const file = (e.target as HTMLInputElement).files?.[0]
  if (file) {
    uploadAvatar(file)
  }
  // 重置 input 以允许重复选择同一文件
  if (avatarFileInput.value) avatarFileInput.value.value = ''
}

async function uploadAvatar(file: File) {
  if (file.size > 5 * 1024 * 1024) {
    ElMessage.warning('图片大小不能超过5MB')
    return
  }
  avatarUploading.value = true
  try {
    const res = await fileApi.uploadImage(file)
    if (res.data.code === 200 && res.data.data?.url) {
      formData.value.avatar = res.data.data.url
      ElMessage.success('头像上传成功')
    } else {
      ElMessage.error('上传失败: ' + (res.data.message || '未知错误'))
    }
  } catch (err: any) {
    ElMessage.error('上传失败: ' + (err.message || '网络错误'))
  } finally {
    avatarUploading.value = false
  }
}

// 是否为DM角色（DM不参与情感系统，不需要装备/背包/高级属性）
const isDmType = computed(() => formData.value.characterType === 'DM')

// AI角色筛选
const filteredAiChars = computed(() => {
  let result = aiChars.value
  if (aiFilterType.value) {
    result = result.filter(c => c.characterType === aiFilterType.value)
  }
  if (aiSearchKeyword.value) {
    const kw = aiSearchKeyword.value.toLowerCase()
    result = result.filter(c =>
      c.name?.toLowerCase().includes(kw) ||
      c.race?.toLowerCase().includes(kw) ||
      c.characterClass?.toLowerCase().includes(kw)
    )
  }
  return result
})

// 添加自定义道具
function addCustomItem() {
  if (!formData.value.initialItems) {
    formData.value.initialItems = []
  }
  // 打开输入对话框
  const itemName = prompt('请输入自定义道具名称：')
  if (itemName && itemName.trim()) {
    formData.value.initialItems.push(itemName.trim())
  }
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

// 打开创建对话框
function openCreateDialog() {
  editingAiChar.value = null
  formData.value = getDefaultForm()
  dmForm.value = getDefaultDmForm()
  showAiCreateDialog.value = true
}

// 计算属性修正值（可叠加装备加成）
function getModifier(score: number | undefined, equipBonus?: number): string {
  if (!score && !equipBonus) return '+0'
  const effectiveScore = (score || 10) + (equipBonus || 0)
  const mod = Math.floor((effectiveScore - 10) / 2)
  return mod >= 0 ? `+${mod}` : `${mod}`
}

// 获取熟练加值
function getProficiencyBonus(): number {
  const level = formData.value.level || 1
  if (level >= 17) return 6
  if (level >= 13) return 5
  if (level >= 9) return 4
  if (level >= 5) return 3
  return 2
}

// 获取豁免修正值（含装备属性加成和豁免加成）
function getSaveModifier(ability: string): string {
  const equipBonusMap: Record<string, number> = {
    STR: parsedEquipEffects.value.strBonus || 0,
    DEX: parsedEquipEffects.value.dexBonus || 0,
    CON: parsedEquipEffects.value.conBonus || 0,
    INT: parsedEquipEffects.value.intBonus || 0,
    WIS: parsedEquipEffects.value.wisBonus || 0,
    CHA: parsedEquipEffects.value.chaBonus || 0,
  }
  const scoreMap: Record<string, number> = {
    STR: formData.value.strength || 10,
    DEX: formData.value.dexterity || 10,
    CON: formData.value.constitution || 10,
    INT: formData.value.intelligence || 10,
    WIS: formData.value.wisdom || 10,
    CHA: formData.value.charisma || 10,
  }
  const effectiveScore = (scoreMap[ability] || 10) + (equipBonusMap[ability] || 0)
  const baseMod = Math.floor((effectiveScore - 10) / 2)
  const prof = (formData.value.savingThrows as string[])?.includes(ability) ? getProficiencyBonus() : 0
  const equipSaveBonus = parsedEquipEffects.value.savingThrowBonus || 0
  const total = baseMod + prof + equipSaveBonus
  return total >= 0 ? `+${total}` : `${total}`
}

// 获取技能修正值（含装备属性加成）
function getSkillModifier(skillId: string): string {
  const skillAbilityMap: Record<string, string> = {
    ATHLETICS: 'STR', ACROBATICS: 'DEX', SLEIGHT_OF_HAND: 'DEX', STEALTH: 'DEX',
    ARCANA: 'INT', HISTORY: 'INT', INVESTIGATION: 'INT', NATURE: 'INT', RELIGION: 'INT',
    ANIMAL_HANDLING: 'WIS', INSIGHT: 'WIS', MEDICINE: 'WIS', PERCEPTION: 'WIS', SURVIVAL: 'WIS',
    DECEPTION: 'CHA', INTIMIDATION: 'CHA', PERFORMANCE: 'CHA', PERSUASION: 'CHA',
  }
  const equipBonusMap: Record<string, number> = {
    STR: parsedEquipEffects.value.strBonus || 0,
    DEX: parsedEquipEffects.value.dexBonus || 0,
    CON: parsedEquipEffects.value.conBonus || 0,
    INT: parsedEquipEffects.value.intBonus || 0,
    WIS: parsedEquipEffects.value.wisBonus || 0,
    CHA: parsedEquipEffects.value.chaBonus || 0,
  }
  const scoreMap: Record<string, number> = {
    STR: formData.value.strength || 10,
    DEX: formData.value.dexterity || 10,
    CON: formData.value.constitution || 10,
    INT: formData.value.intelligence || 10,
    WIS: formData.value.wisdom || 10,
    CHA: formData.value.charisma || 10,
  }
  const ability = skillAbilityMap[skillId] || 'INT'
  const effectiveScore = (scoreMap[ability] || 10) + (equipBonusMap[ability] || 0)
  const baseMod = Math.floor((effectiveScore - 10) / 2)
  const prof = (formData.value.selectedSkills as string[])?.includes(skillId) ? getProficiencyBonus() : 0
  const total = baseMod + prof
  return total >= 0 ? `+${total}` : `${total}`
}

// 法术位相关
function getMaxSpellSlot(circle: number): number {
  return formData.value['spellSlot' + circle + 'Max'] || 0
}

function autoFillSpellSlots() {
  const cls = formData.value.characterClass
  const level = formData.value.level || 1
  // 简化的法术位填充（使用 DndRulesConfig 的规则）
  const slotTable: Record<string, Record<number, number[]>> = {
    '法师': defaultSlotTable(),
    '牧师': defaultSlotTable(),
    '德鲁伊': defaultSlotTable(),
    '术士': defaultSlotTable(),
    '吟游诗人': bardSlotTable(),
    '圣武士': paladinSlotTable(),
    '游侠': rangerSlotTable(),
    '邪术师': warlockSlotTable(),
  }
  // 英文映射
  const cnToClass = classNameMap
  let table = slotTable[cls || '']
  if (!table) {
    const enClass = cnToClass[cls || '']
    if (enClass) table = slotTable[enClass]
  }
  if (!table) {
    ElMessage.warning('当前职业无法自动填充法术位')
    return
  }
  const slots = table[level] || new Array(9).fill(0)
  for (let i = 1; i <= 9; i++) {
    formData.value['spellSlot' + i] = slots[i - 1]
    formData.value['spellSlot' + i + 'Max'] = slots[i - 1]
  }
  if (isWarlock(cls)) {
    ElMessage.success('法术位已自动填充（邪术师：短休恢复魔能祈唤法术位）')
  } else {
    ElMessage.success('法术位已自动填充（长休恢复）')
  }
}

function isWarlock(cls?: string): boolean {
  if (!cls) return false
  if (cls === '邪术师' || cls === 'Warlock') return true
  return classNameMap[cls] === 'Warlock'
}

function clearSpellSlots() {
  for (let i = 1; i <= 9; i++) {
    formData.value['spellSlot' + i] = 0
    formData.value['spellSlot' + i + 'Max'] = 0
  }
}

// 长休恢复 - 所有法术位恢复满
async function longRestRecover() {
  const characterId = editingAiChar.value?.characterId
  if (!characterId) return
  try {
    const res = await fetch(`/api/dnd-rules/long-rest/${characterId}`, { method: 'POST' })
    const data = await res.json()
    if (data.code === 200) {
      ElMessage.success(data.data?.message || '长休完成，法术位已恢复')
      // 更新前端显示
      const slots = formData.value
      for (let i = 1; i <= 9; i++) {
        const key = `spellSlot${i}`
        const max = data.data?.[`${i}环`] ?? 0
        slots[key] = max
        slots[key + 'Max'] = max
      }
    } else {
      ElMessage.error(data.message || '恢复失败')
    }
  } catch (e) {
    ElMessage.error('长休恢复请求失败')
  }
}

// 短休恢复 - 仅邪术师恢复魔能祈唤法术位
async function shortRestRecover() {
  const characterId = editingAiChar.value?.characterId
  if (!characterId) return
  try {
    const res = await fetch(`/api/dnd-rules/short-rest/${characterId}`, { method: 'POST' })
    const data = await res.json()
    if (data.code === 200) {
      if (data.data?.warlock) {
        ElMessage.success(data.data?.message || '短休完成，魔能祈唤法术位已恢复')
        const slots = formData.value
        slots.spellSlot1 = data.data?.pactSlots ?? slots.spellSlot1Max
      } else {
        ElMessage.info(data.data?.message || '当前职业法术位仅长休恢复')
      }
    } else {
      ElMessage.error(data.message || '恢复失败')
    }
  } catch (e) {
    ElMessage.error('短休恢复请求失败')
  }
}

function defaultSlotTable(): Record<number, number[]> {
  return {
    1: [2,0,0,0,0,0,0,0,0], 2: [3,0,0,0,0,0,0,0,0], 3: [4,2,0,0,0,0,0,0,0],
    4: [4,3,0,0,0,0,0,0,0], 5: [4,3,2,0,0,0,0,0,0], 6: [4,3,3,0,0,0,0,0,0],
    7: [4,3,3,1,0,0,0,0,0], 8: [4,3,3,2,0,0,0,0,0], 9: [4,3,3,3,1,0,0,0,0],
    10: [4,3,3,3,2,0,0,0,0], 11: [4,3,3,3,2,1,0,0,0], 12: [4,3,3,3,2,1,0,0,0],
    13: [4,3,3,3,2,1,1,0,0], 14: [4,3,3,3,2,2,1,0,0], 15: [4,3,3,3,2,2,1,1,0],
    16: [4,3,3,3,2,2,1,1,0], 17: [4,3,3,3,2,2,1,1,1], 18: [4,3,3,3,3,2,1,1,1],
    19: [4,3,3,3,3,3,2,1,1], 20: [4,3,3,3,3,3,2,1,1]
  }
}

function bardSlotTable(): Record<number, number[]> {
  return {
    1: [2,0,0,0,0,0,0,0,0], 2: [2,0,0,0,0,0,0,0,0], 3: [2,0,0,0,0,0,0,0,0],
    4: [3,2,0,0,0,0,0,0,0], 5: [3,2,0,0,0,0,0,0,0], 6: [3,3,2,0,0,0,0,0,0],
    7: [3,3,2,0,0,0,0,0,0], 8: [3,3,2,1,0,0,0,0,0], 9: [4,3,2,1,0,0,0,0,0],
    10: [4,3,2,1,0,0,0,0,0], 11: [4,3,3,1,1,0,0,0,0], 12: [4,3,3,2,1,0,0,0,0],
    13: [4,3,3,2,1,1,0,0,0], 14: [4,3,3,2,1,1,0,0,0], 15: [4,3,3,2,2,1,1,0,0],
    16: [4,3,3,2,2,1,1,0,0], 17: [4,3,3,2,2,2,1,1,0], 18: [4,3,3,2,2,2,1,1,0],
    19: [4,3,3,2,2,2,2,1,1], 20: [4,3,3,2,2,2,2,1,1]
  }
}

function paladinSlotTable(): Record<number, number[]> {
  return {
    1: [0,0,0,0,0,0,0,0,0], 2: [0,0,0,0,0,0,0,0,0], 3: [2,0,0,0,0,0,0,0,0],
    4: [2,0,0,0,0,0,0,0,0], 5: [2,0,0,0,0,0,0,0,0], 6: [2,0,0,0,0,0,0,0,0],
    7: [2,0,0,0,0,0,0,0,0], 8: [2,0,0,0,0,0,0,0,0], 9: [2,0,0,0,0,0,0,0,0],
    10: [2,0,0,0,0,0,0,0,0], 11: [2,2,0,0,0,0,0,0,0], 12: [2,2,0,0,0,0,0,0,0],
    13: [2,2,0,0,0,0,0,0,0], 14: [2,2,2,0,0,0,0,0,0], 15: [2,2,2,0,0,0,0,0,0],
    16: [2,2,2,2,0,0,0,0,0], 17: [2,2,2,2,0,0,0,0,0], 18: [2,2,2,2,2,0,0,0,0],
    19: [2,2,2,2,2,0,0,0,0], 20: [2,2,2,2,2,0,0,0,0]
  }
}

function rangerSlotTable(): Record<number, number[]> {
  return {
    1: [0,0,0,0,0,0,0,0,0], 2: [2,0,0,0,0,0,0,0,0], 3: [2,0,0,0,0,0,0,0,0],
    4: [3,2,0,0,0,0,0,0,0], 5: [3,2,0,0,0,0,0,0,0], 6: [3,3,2,0,0,0,0,0,0],
    7: [3,3,2,0,0,0,0,0,0], 8: [3,3,2,1,0,0,0,0,0], 9: [4,3,2,1,0,0,0,0,0],
    10: [4,3,2,1,0,0,0,0,0], 11: [4,3,3,1,1,0,0,0,0], 12: [4,3,3,2,1,0,0,0,0],
    13: [4,3,3,2,1,1,0,0,0], 14: [4,3,3,2,1,1,0,0,0], 15: [4,3,3,2,2,1,1,0,0],
    16: [4,3,3,2,2,1,1,0,0], 17: [4,3,3,2,2,2,1,1,0], 18: [4,3,3,2,2,2,1,1,0],
    19: [4,3,3,2,2,2,2,1,1], 20: [4,3,3,2,2,2,2,1,1]
  }
}

function warlockSlotTable(): Record<number, number[]> {
  return {
    1: [1,0,0,0,0,0,0,0,0], 2: [1,0,0,0,0,0,0,0,0], 3: [2,0,0,0,0,0,0,0,0],
    4: [2,0,0,0,0,0,0,0,0], 5: [2,0,0,0,0,0,0,0,0], 6: [2,0,0,0,0,0,0,0,0],
    7: [2,0,0,0,0,0,0,0,0], 8: [2,0,0,0,0,0,0,0,0], 9: [2,0,0,0,0,0,0,0,0],
    10: [2,0,0,0,0,0,0,0,0], 11: [3,0,0,0,0,0,0,0,0], 12: [3,0,0,0,0,0,0,0,0],
    13: [3,0,0,0,0,0,0,0,0], 14: [3,0,0,0,0,0,0,0,0], 15: [3,0,0,0,0,0,0,0,0],
    16: [3,0,0,0,0,0,0,0,0], 17: [4,0,0,0,0,0,0,0,0], 18: [4,0,0,0,0,0,0,0,0],
    19: [4,0,0,0,0,0,0,0,0], 20: [4,0,0,0,0,0,0,0,0]
  }
}

// D&D 技能定义
const dndSkills = [
  { id: 'ATHLETICS', name: '运动', ability: 'STR', abilityName: '力量' },
  { id: 'ACROBATICS', name: '杂技', ability: 'DEX', abilityName: '敏捷' },
  { id: 'SLEIGHT_OF_HAND', name: '巧手', ability: 'DEX', abilityName: '敏捷' },
  { id: 'STEALTH', name: '隐匿', ability: 'DEX', abilityName: '敏捷' },
  { id: 'ARCANA', name: '奥秘', ability: 'INT', abilityName: '智力' },
  { id: 'HISTORY', name: '历史', ability: 'INT', abilityName: '智力' },
  { id: 'INVESTIGATION', name: '调查', ability: 'INT', abilityName: '智力' },
  { id: 'NATURE', name: '自然', ability: 'INT', abilityName: '智力' },
  { id: 'RELIGION', name: '宗教', ability: 'INT', abilityName: '智力' },
  { id: 'ANIMAL_HANDLING', name: '驯兽', ability: 'WIS', abilityName: '感知' },
  { id: 'INSIGHT', name: '洞察', ability: 'WIS', abilityName: '感知' },
  { id: 'MEDICINE', name: '医疗', ability: 'WIS', abilityName: '感知' },
  { id: 'PERCEPTION', name: '察觉', ability: 'WIS', abilityName: '感知' },
  { id: 'SURVIVAL', name: '求生', ability: 'WIS', abilityName: '感知' },
  { id: 'DECEPTION', name: '欺瞒', ability: 'CHA', abilityName: '魅力' },
  { id: 'INTIMIDATION', name: '威吓', ability: 'CHA', abilityName: '魅力' },
  { id: 'PERFORMANCE', name: '表演', ability: 'CHA', abilityName: '魅力' },
  { id: 'PERSUASION', name: '说服', ability: 'CHA', abilityName: '魅力' }
]

// 职业可选技能
const classSkills: Record<string, string[]> = {
  BARBARIAN: ['ATHLETICS', 'ANIMAL_HANDLING', 'INSIGHT', 'INTIMIDATION', 'NATURE', 'PERCEPTION', 'SURVIVAL'],
  BARD: ['ACROBATICS', 'ANIMAL_HANDLING', 'ARCANA', 'ATHLETICS', 'DECEPTION', 'HISTORY', 'INSIGHT', 'INTIMIDATION', 'INVESTIGATION', 'MEDICINE', 'NATURE', 'PERCEPTION', 'PERFORMANCE', 'PERSUASION', 'RELIGION', 'SLEIGHT_OF_HAND', 'STEALTH', 'SURVIVAL'],
  CLERIC: ['HISTORY', 'INSIGHT', 'MEDICINE', 'PERSUASION', 'RELIGION'],
  DRUID: ['ARCANA', 'ANIMAL_HANDLING', 'INSIGHT', 'MEDICINE', 'NATURE', 'PERCEPTION', 'RELIGION', 'SURVIVAL'],
  FIGHTER: ['ACROBATICS', 'ANIMAL_HANDLING', 'ATHLETICS', 'HISTORY', 'INSIGHT', 'INTIMIDATION', 'PERCEPTION', 'SURVIVAL'],
  MONK: ['ACROBATICS', 'ATHLETICS', 'HISTORY', 'INSIGHT', 'RELIGION', 'SLEIGHT_OF_HAND', 'STEALTH'],
  PALADIN: ['ATHLETICS', 'INSIGHT', 'INTIMIDATION', 'MEDICINE', 'PERSUASION', 'RELIGION'],
  RANGER: ['ANIMAL_HANDLING', 'ATHLETICS', 'ACROBATICS', 'ARCANA', 'HISTORY', 'INSIGHT', 'INVESTIGATION', 'NATURE', 'PERCEPTION', 'SLEIGHT_OF_HAND', 'STEALTH', 'SURVIVAL'],
  ROGUE: ['ACROBATICS', 'ATHLETICS', 'DECEPTION', 'INSIGHT', 'INTIMIDATION', 'INVESTIGATION', 'PERCEPTION', 'PERFORMANCE', 'PERSUASION', 'SLEIGHT_OF_HAND', 'STEALTH'],
  SORCERER: ['ARCANA', 'DECEPTION', 'INSIGHT', 'INTIMIDATION', 'PERSUASION', 'RELIGION'],
  WARLOCK: ['ARCANA', 'DECEPTION', 'HISTORY', 'INSIGHT', 'INVESTIGATION', 'INTIMIDATION', 'NATURE', 'RELIGION'],
  WIZARD: ['ARCANA', 'HISTORY', 'INSIGHT', 'INVESTIGATION', 'MEDICINE', 'RELIGION']
}

// 中文职业名映射
const classNameMap: Record<string, string> = {
  '野蛮人': 'BARBARIAN', '吟游诗人': 'BARD', '牧师': 'CLERIC', '德鲁伊': 'DRUID',
  '战士': 'FIGHTER', '武僧': 'MONK', '圣武士': 'PALADIN', '游侠': 'RANGER',
  '盗贼': 'ROGUE', '术士': 'SORCERER', '契术师': 'WARLOCK', '法师': 'WIZARD'
}

// 职业豁免熟练
const classSavingThrows: Record<string, string[]> = {
  BARBARIAN: ['STR', 'CON'], BARD: ['DEX', 'CHA'], CLERIC: ['WIS', 'CHA'],
  DRUID: ['INT', 'WIS'], FIGHTER: ['STR', 'CON'], MONK: ['STR', 'DEX'],
  PALADIN: ['WIS', 'CHA'], RANGER: ['STR', 'DEX'], ROGUE: ['DEX', 'INT'],
  SORCERER: ['CON', 'CHA'], WARLOCK: ['WIS', 'CHA'], WIZARD: ['INT', 'WIS']
}

// D&D 背景
const dndBackgrounds = [
  { id: 'ACOLYTE', name: '信徒', desc: '寺庙、教堂或信仰组织的成员' },
  { id: 'CHARLATIN', name: '骗子', desc: '在街头和宫廷中靠欺骗为生' },
  { id: 'CRIMINAL', name: '罪犯', desc: '犯罪组织的成员或独立犯罪者' },
  { id: 'ENTERTAINER', name: '艺人', desc: '表演者、杂耍艺人或音乐家' },
  { id: 'FOLK_HERO', name: '民间英雄', desc: '受普通民众爱戴的平民英雄' },
  { id: 'GUILD_ARTISAN', name: '行会工匠', desc: '行业协会的手艺人和商人' },
  { id: 'HERMIT', name: '隐士', desc: '隐居修行者、学者或朝圣者' },
  { id: 'NOBLE', name: '贵族', desc: '拥有土地和影响力的贵族家庭成员' },
  { id: 'OUTLANDER', name: '外来者', desc: '来自文明社会之外的偏远地区' },
  { id: 'SAILOR', name: '水手', desc: '商船、海盗船或海军舰艇上的成员' },
  { id: 'SCHOLAR', name: '学者', desc: '学院、图书馆或大学中的研究者' },
  { id: 'SOLDIER', name: '士兵', desc: '军队、佣兵团或地方民兵的成员' },
  { id: 'URCHIN', name: '流浪儿', desc: '街头孤儿和贫民窟的幸存者' }
]

// 职业特性预设
const classFeaturePresets = [
  { label: '战士', features: ['战斗风格', '回春之力', '额外攻击', '行动如潮', '无视痛觉', '坚韧', '额外攻击(2)', '行动如潮(2)', '无视痛觉(复苏)', '坚韧增强', '额外攻击(3)', '行动如潮(3)'] },
  { label: '法师', features: ['奥术恢复', '魔法秘法', '法术精通', '属性精通', '奥术觉醒', '精通法术', '法术大师', '强力法术精通', '高等法术大师', '终极法术精通'] },
  { label: '盗贼', features: ['偷袭1d6', '闪避', '灵巧动作', '专长', '偷袭精通', '额外专长', '闪避精通', '灵巧大师', '偷袭大师', '闪避大师'] },
  { label: '牧师', features: ['神域能力', '引导神力(1+Wis)', '神域技能', '神域法术', '神域精通', '毁灭性神力', '神佑', '神圣干涉', '神选者'] },
  { label: '游侠', features: ['宿敌', '自然探索者', '战斗风格', '施法(2环)', '额外攻击', '宿敌精通', '隐匿盔甲', '法术精通', '宿敌大师', '致命打击'] },
  { label: '术士', features: ['血脉魔法', '超魔', '血脉特征', '血脉精通', '元魔', '血脉力量', '额外专长', '血脉大师', '终极超魔'] },
  { label: '吟游诗人', features: ['激励骰', '诗人激励', '万物之歌', '专家熟练', '战斗魔法', '多学科', '额外专长', '神秘之谜', '诗人大师'] },
  { label: '圣武士', features: ['神圣感知', '圣疗术', '战斗风格', '圣誓施法', '神佑攻击', '圣佑光环', '洁净光环', '圣洁化身', '圣誓大师'] },
  { label: '野蛮人', features: ['狂暴', '无甲防御', '危险感知', '额外攻击', '快捷狂暴', '狂暴精通', '狂暴反击', '坚忍', '不屈狂暴', '原始冠军'] },
  { label: '德鲁伊', features: ['德鲁伊圈', '野生形态', '施法', '德鲁伊圈改善', '永久野生形态', '陆地行者', '元素形态', '时间之躯', '大德鲁伊'] },
  { label: '武僧', features: ['武艺', '气', '武僧传统', '敏捷步法', '额外攻击', '震波拳', '气精通', '不灭之躯', '纯净之躯', '完美自我'] },
  { label: '契术师', features: ['厄运祝福', '魔法契约', '契约施法', '宿主触击', '契约精通', '契约精通特性', '宿主大师', '命运契约'] },
]

// 种族特性预设
const raceFeaturePresets = [
  { label: '人类', features: ['任意属性+1', '额外语言', '额外熟练'] },
  { label: '精灵', features: ['黑暗视觉60尺', '魅惑免疫/优势', '长眠', '敏锐感知'] },
  { label: '矮人', features: ['黑暗视觉60尺', '毒素抗性', '毒素豁免优势', '巨锤/斧熟练', '石工熟练', '负重增加'] },
  { label: '半身人', features: ['幸运(重投1)', '勇敢', '灵巧', '25尺速度'] },
  { label: '提夫林', features: ['黑暗视觉60尺', '地狱斥责(戏法)', '火焰抗性', '传承魔法'] },
  { label: '龙裔', features: ['龙息(2d6)', '元素抗性', 'Draconic Heritage'] },
  { label: '侏儒', features: ['黑暗视觉60尺', '侏儒狡黠', '构造体知识', 'Tinker'] },
  { label: '半兽人', features: ['黑暗视觉60尺', '顽强(1HP)', '蛮力攻击', '野蛮袭击'] },
  { label: '半精灵', features: ['技能熟练x2', '黑暗视觉60尺', '魅惑豁免优势'] },
  { label: '元素裔', features: ['黑暗视觉60尺', '元素抗性', '元素之触', '传承魔法'] },
]

// DND 背景特性预设
const backgroundFeaturePresets: Record<string, { features: string; languages: string }> = {
  ACOLYTE: { features: '避难所: 可在神殿获得免费食宿和治疗', languages: '教会语' },
  CHARLATAN: { features: '虚假身份: 拥有一个可切换的第二身份', languages: '盗贼隐语' },
  CRIMINAL: { features: '罪犯联络网: 在犯罪组织中有联络人', languages: '盗贼隐语' },
  ENTERTAINER: { features: '群众追捧: 可在公共场所获得免费食宿', languages: '手势语' },
  FOLK_HERO: { features: '平民之友: 可在平民中获得帮助和庇护', languages: '游牧语' },
  GUILD_ARTISAN: { features: '行会会员: 在行会中享有权利和资源', languages: '矮人语/精灵语' },
  HERMIT: { features: '发现: 发现了一个宇宙真理的秘密', languages: '天界语/深渊语' },
}

// 常见D&D道具
const commonItems = [
  // 武器 - 近战
  { id: 'longsword', name: '长剑', weight: 3, category: 'weapon' },
  { id: 'shortsword', name: '短剑', weight: 2, category: 'weapon' },
  { id: 'greatsword', name: '巨剑', weight: 6, category: 'weapon' },
  { id: 'scimitar', name: '弯刀', weight: 3, category: 'weapon' },
  { id: 'rapier', name: '细剑', weight: 2, category: 'weapon' },
  { id: 'dagger', name: '匕首', weight: 1, category: 'weapon' },
  { id: 'warhammer', name: '战锤', weight: 5, category: 'weapon' },
  { id: 'battleaxe', name: '战斧', weight: 4, category: 'weapon' },
  { id: 'greataxe', name: '巨斧', weight: 7, category: 'weapon' },
  { id: 'maul', name: '钉锤', weight: 10, category: 'weapon' },
  { id: 'morningstar', name: '晨星', weight: 4, category: 'weapon' },
  { id: 'spear', name: '长矛', weight: 3, category: 'weapon' },
  { id: 'halberd', name: '戟', weight: 6, category: 'weapon' },
  { id: 'pike', name: '长戟', weight: 18, category: 'weapon' },
  { id: 'glaive', name: '钩刀', weight: 6, category: 'weapon' },
  { id: 'sickle', name: '镰刀', weight: 2, category: 'weapon' },
  // 武器 - 远程
  { id: 'longbow', name: '长弓', weight: 2, category: 'weapon' },
  { id: 'shortbow', name: '短弓', weight: 2, category: 'weapon' },
  { id: 'crossbow_light', name: '轻弩', weight: 5, category: 'weapon' },
  { id: 'crossbow_heavy', name: '重弩', weight: 18, category: 'weapon' },
  { id: 'handcrossbow', name: '手弩', weight: 3, category: 'weapon' },
  // 防具
  { id: 'padded', name: '垫甲', weight: 8, ac: 11, type: 'light' },
  { id: 'leather', name: '皮甲', weight: 10, ac: 11, type: 'light' },
  { id: 'studded', name: '镶钉皮甲', weight: 13, ac: 12, type: 'light' },
  { id: 'hide', name: '兽皮甲', weight: 12, ac: 12, type: 'medium' },
  { id: 'chain shirt', name: '链甲衫', weight: 20, ac: 13, type: 'medium' },
  { id: 'scale', name: '鳞甲', weight: 45, ac: 14, type: 'medium' },
  { id: 'breastplate', name: '胸甲', weight: 20, ac: 14, type: 'medium' },
  { id: 'halfplate', name: '半身甲', weight: 40, ac: 15, type: 'medium' },
  { id: 'ringmail', name: '环甲', weight: 40, ac: 14, type: 'heavy' },
  { id: 'chainmail', name: '锁甲', weight: 55, ac: 16, type: 'heavy' },
  { id: 'splint', name: '板甲', weight: 60, ac: 17, type: 'heavy' },
  { id: 'plate', name: '全身甲', weight: 65, ac: 18, type: 'heavy' },
  { id: 'shield', name: '盾牌', weight: 6, ac: 2 },
  // 消耗品
  { id: 'potion_healing', name: '治疗药水', weight: 0.5 },
  { id: 'potion_greater_healing', name: '高等治疗药水', weight: 0.5 },
  { id: 'potion_superior_healing', name: ' Superior治疗药水', weight: 0.5 },
  { id: 'antitoxin', name: '解毒剂', weight: 0.5 },
  { id: 'poison', name: '毒药', weight: 0.1 },
  { id: 'lamp_oil', name: '灯油', weight: 1 },
  { id: 'alchemists_fire', name: '炼金火油', weight: 1 },
  // 工具
  { id: 'backpack', name: '背包', weight: 5 },
  { id: 'rope_hemp', name: '麻绳(50尺)', weight: 10 },
  { id: 'rope_silk', name: '丝绳(50尺)', weight: 5 },
  { id: 'torch', name: '火把', weight: 1 },
  { id: 'tinderbox', name: '火绒盒', weight: 1 },
  { id: 'bedroll', name: '睡袋', weight: 7 },
  { id: 'tent_2person', name: '帐篷(2人)', weight: 10 },
  { id: 'waterskin', name: '水袋', weight: 5 },
  { id: 'ration', name: '口粮(1天)', weight: 2 },
  { id: 'crowbar', name: '撬棍', weight: 5 },
  { id: 'hammer', name: '锤子', weight: 3 },
  { id: 'nails', name: '钉子', weight: 1 },
  { id: 'saw', name: '锯子', weight: 5 },
  { id: 'chisel', name: '凿子', weight: 1 },
  { id: 'thieves_tools', name: '盗贼工具', weight: 1 },
  { id: 'arcane_focus', name: '奥术法器', weight: 1 },
  { id: 'holy_symbol', name: '圣徽', weight: 1 },
  { id: 'druidic_focus', name: '德鲁伊法器', weight: 1 },
  { id: 'component_pouch', name: '法术材料袋', weight: 2 },
  { id: 'spellbook', name: '法术书', weight: 3 },
  { id: 'explorers_pack', name: '探索者背包', weight: 0, items: ['背包', '睡袋', '睡袋', '绳索', '火把x10', '口粮x5', '水袋'] },
  { id: 'dungeoneers_pack', name: '地城探索背包', weight: 0, items: ['背包', '撬棍', '锤子', '钉子x10', '火把x10', '绳索', '火绒盒', '口粮x10'] },
  { id: 'priests_pack', name: '牧师背包', weight: 0, items: ['背包', '毯子', '火把x10', '火绒盒', '口粮x2', '圣徽', '圣契'] },
  { id: 'scholars_pack', name: '学者背包', weight: 0, items: ['背包', '羊皮纸x10', '墨水笔', '羊皮纸册', '历史书', '哲学书'] },
  // 杂物
  { id: 'gold_ring', name: '金戒指', weight: 0.1, value: 25 },
  { id: 'silver_ring', name: '银戒指', weight: 0.1, value: 5 },
  { id: 'gems10', name: '宝石(10gp)', weight: 0.1, value: 10 },
  { id: 'gems50', name: '宝石(50gp)', weight: 0.1, value: 50 },
  { id: 'gems100', name: '宝石(100gp)', weight: 0.1, value: 100 },
  { id: 'gold_bars', name: '金条', weight: 1, value: 50 },
  { id: 'silver_bars', name: '银条', weight: 1, value: 5 },
]

// 物品分类
const itemCategories = computed(() => [
  { label: '⚔️ 近战武器', items: commonItems.filter(i => ['longsword', 'shortsword', 'greatsword', 'scimitar', 'rapier', 'dagger', 'warhammer', 'battleaxe', 'greataxe', 'maul', 'morningstar', 'spear', 'halberd', 'pike', 'glaive', 'sickle'].includes(i.id)) },
  { label: '🏹 远程武器', items: commonItems.filter(i => ['longbow', 'shortbow', 'crossbow_light', 'crossbow_heavy', 'handcrossbow'].includes(i.id)) },
  { label: '🛡️ 防具', items: commonItems.filter(i => i.ac) },
  { label: '🧪 消耗品', items: commonItems.filter(i => ['potion_healing', 'potion_greater_healing', 'potion_superior_healing', 'antitoxin', 'poison', 'lamp_oil', 'alchemists_fire'].includes(i.id)) },
  { label: '🎒 工具/背包', items: commonItems.filter(i => ['backpack', 'rope_hemp', 'rope_silk', 'crowbar', 'hammer', 'chisel', 'thieves_tools', 'arcane_focus', 'holy_symbol', 'druidic_focus', 'component_pouch', 'spellbook'].includes(i.id)) },
  { label: '🛏️ 生存装备', items: commonItems.filter(i => ['torch', 'tinderbox', 'bedroll', 'tent_2person', 'waterskin', 'ration'].includes(i.id)) },
  { label: '📦 预设背包', items: commonItems.filter(i => ['explorers_pack', 'dungeoneers_pack', 'priests_pack', 'scholars_pack'].includes(i.id)) },
  { label: '💰 财宝', items: commonItems.filter(i => ['gold_ring', 'silver_ring', 'gems10', 'gems50', 'gems100', 'gold_bars', 'silver_bars'].includes(i.id)) },
])

// D&D 语言
const dndLanguages = [
  { id: 'COMMON', name: '通用语' }, { id: 'ELVISH', name: '精灵语' },
  { id: 'DWARVISH', name: '矮人语' }, { id: 'GNOMISH', name: '侏儒语' },
  { id: 'HALFLING', name: '半身人语' }, { id: 'ORC', name: '兽人语' },
  { id: 'DRACONIC', name: '龙语' }, { id: 'CELESTIAL', name: '天界语' },
  { id: 'ABYSSAL', name: '深渊语' }, { id: 'DRUIDIC', name: '德鲁伊语' },
  { id: 'INFERNAL', name: '炼狱语' }, { id: 'PRIMORDIAL', name: '原始语' }
]

// 工具熟练
const dndToolProficiencies = [
  { id: 'ARTISAN_TOOLS', name: '工匠工具', types: ['铁匠工具', '木匠工具', '炼金工具', '画具', '制革工具'] },
  { id: 'GAMING_SET', name: '棋具', types: ['骰子套装', '纸牌', '棋类'] },
  { id: 'MUSICAL_INSTRUMENT', name: '乐器', types: ['六弦琴', '小提琴', '长笛', '鲁特琴', '笛子', '鼓'] },
  { id: 'NAVIGATORS_TOOLS', name: '导航工具', types: ['六分仪', '星盘', '航海图'] },
  { id: 'THIEVES_TOOLS', name: '盗贼工具', types: ['撬锁工具'] },
  { id: 'HERBALISM_KIT', name: '草药工具', types: ['草药辨识工具'] }
]

// 武器熟练选项
const dndWeaponProficiencies = [
  { id: 'SIMPLE_MELEE', name: '简易近战', types: ['短棍', '匕首', '钉头锤', '手斧', '硬头锤', '弯刀', '长矛', '旗杆', '手斧', '标枪'] },
  { id: 'SIMPLE_RANGED', name: '简易远程', types: ['投石索', '短弓'] },
  { id: 'MARTIAL_MELEE', name: '军用近战', types: ['阔剑', '巨剑', '战斧', '战锤', '钉头锤', '骑枪', '长柄武器', '巨斧', '巨锤'] },
  { id: 'MARTIAL_RANGED', name: '军用远程', types: ['长弓', '手弩', '重弩'] }
]

// 护甲熟练选项
const dndArmorProficiencies = [
  { id: 'LIGHT_ARMOR', name: '轻甲', types: ['皮甲'] },
  { id: 'MEDIUM_ARMOR', name: '中甲', types: ['锁子甲', '鳞甲', '板条甲'] },
  { id: 'HEAVY_ARMOR', name: '重甲', types: ['胸甲', '全身甲'] },
  { id: 'SHIELD', name: '盾牌', types: ['盾牌'] }
]

// ========== 负重计算系统 ==========
// D&D 5e负重规则：力量 × 5 = 普通负重，力量 × 10 = 最大负重

const carryCapacity = computed(() => {
  const str = formData.strength || 10
  return str * 10  // 最大负重
})

const normalCarryLimit = computed(() => {
  const str = formData.strength || 10
  return str * 5  // 普通负重上限
})

// 背包物品总重量
const inventoryWeight = computed(() => {
  if (!formData.inventoryItems || !formData.inventoryItems.length) return 0
  let total = 0
  formData.inventoryItems.forEach(itemStr => {
    const match = itemStr.match(/^(.+?)x(\d+)$/)
    if (match) {
      const id = match[1]
      const qty = parseInt(match[2]) || 1
      const item = commonItems.find(i => i.id === id)
      if (item) {
        total += (item.weight || 0) * qty
      }
    } else {
      const item = commonItems.find(i => i.id === itemStr)
      if (item) total += item.weight || 0
    }
  })
  return total
})

// 总负重 = 背包物品 + 装备在身上的
const totalWeight = computed(() => {
  return inventoryWeight.value
})

const carryPercentage = computed(() => {
  const capacity = carryCapacity.value
  if (capacity <= 0) return 0
  return Math.min(100, (totalWeight.value / capacity) * 100)
})

const carryStatus = computed(() => {
  const weight = totalWeight.value
  const normal = normalCarryLimit.value
  const max = carryCapacity.value
  const str = formData.strength || 10

  if (weight > max) return '超载！无法移动'
  if (weight > max * 0.9) return '接近最大负重'
  if (weight > normal) return '负重中'
  return '正常'
})

const carryColor = computed(() => {
  const weight = totalWeight.value
  const normal = normalCarryLimit.value
  const max = carryCapacity.value

  if (weight > max) return '#f56c6c'  // 红色 - 超载
  if (weight > max * 0.8) return '#e6a23c'  // 橙色 - 接近上限
  if (weight > normal) return '#409eff'  // 蓝色 - 负重中
  return '#67c23a'  // 绿色 - 正常
})

// 护甲等级计算
function calculateAC(): number {
  const dex = formData.dexterity || 10
  const dexMod = Math.floor((dex - 10) / 2)

  // 护甲类型识别表：[关键词正则, 基础AC, DEX上限(null=无限制)]
  const armorTable: [RegExp, number, number | null][] = [
    // 重型甲（不加DEX）
    [/\b(板甲|全身甲|plate)\b/i, 18, 0],
    [/\b(精金全甲|adamantine plate)\b/i, 18, 0],
    [/\b(半板甲|half.?plate)\b/i, 15, 0],
    [/\b(镶钉甲|splint)\b/i, 17, 0],
    [/\b(环甲|chain mail)\b/i, 16, 0],
    // 中型甲（DEX上限+2）
    [/\b(半身甲|breastplate)\b/i, 14, 2],
    [/\b(鳞甲|scale mail)\b/i, 14, 2],
    [/\b(锁子衫|chain shirt)\b/i, 13, 2],
    [/\b(生皮甲|hide armor)\b/i, 12, 2],
    // 轻甲（DEX无限制）
    [/\b(镶钉皮甲|studded leather)\b/i, 12, null],
    [/\b(皮甲|leather armor|leather)\b/i, 11, null],
    [/\b(布衣|padded)\b/i, 10, null],
  ]

  const armorName = (formData.equipTorsoArmor || '').trim()

  // 如果 armorClass 手动设置了非10的值，且没有匹配护甲名称，以手动值为准
  const manualAc = formData.armorClass || 10

  let baseAc = 10
  let maxDex: number | null = 99
  let armorFound = false

  if (armorName) {
    for (const [regex, ac, dexLimit] of armorTable) {
      if (regex.test(armorName)) {
        baseAc = ac
        maxDex = dexLimit
        armorFound = true
        break
      }
    }
  }

  // 没有匹配到护甲类型，使用手动设置的 armorClass
  if (!armorFound) {
    baseAc = manualAc
    maxDex = 99
  }

  // DEX修正值（受护甲上限约束）
  const effectiveDex = maxDex === null || maxDex === 99
    ? dexMod
    : Math.min(dexMod, maxDex)

  // 盾牌加值
  let shieldBonus = 0
  if (formData.shieldType === 'wooden_shield') shieldBonus = 1
  else if (formData.shieldType === 'shield_2') shieldBonus = 2
  else if (formData.shieldType === 'shield_3') shieldBonus = 3
  else if (formData.shieldType === 'shield_4') shieldBonus = 4
  else if (formData.shieldType === 'shield_5') shieldBonus = 5
  else if (formData.shieldType === 'custom') shieldBonus = formData.shieldBonus || 0

  // 装备AC加成（手填 + 自动解析）
  const equipBonus = (formData.equipAcBonus || 0) + (parsedEquipEffects.value.acBonus || 0)

  return baseAc + effectiveDex + shieldBonus + equipBonus
}

// ========== 装备效果自动解析（前端本地计算，实时预览） ==========

interface ParsedEquipEffect {
  acBonus: number
  strBonus: number
  dexBonus: number
  conBonus: number
  intBonus: number
  wisBonus: number
  chaBonus: number
  spellAttackBonus: number
  spellDcBonus: number
  savingThrowBonus: number
  stealthDisadvantage: number
  resistances: string[]
  hasEffect: boolean
}

function parseSingleEquipEffect(text: string): ParsedEquipEffect {
  const result: ParsedEquipEffect = {
    acBonus: 0, strBonus: 0, dexBonus: 0, conBonus: 0,
    intBonus: 0, wisBonus: 0, chaBonus: 0,
    spellAttackBonus: 0, spellDcBonus: 0,
    savingThrowBonus: 0, stealthDisadvantage: 0,
    resistances: [], hasEffect: false
  }
  if (!text) return result

  const parseNum = (s: string) => { const n = parseInt(s); return isNaN(n) ? 0 : n }

  // 属性加值: "+N 属性名" 或 "属性名+N"
  const abilityRe = /([+＋]?\d+)\s*(力量|敏捷|体质|智力|感知|魅力|STR|DEX|CON|INT|WIS|CHA)/gi
  const reverseAbilityRe = /(力量|敏捷|体质|智力|感知|魅力|STR|DEX|CON|INT|WIS|CHA)\s*([+＋]?\d+)/gi
  const abilityMap: Record<string, keyof ParsedEquipEffect> = {
    '力量': 'strBonus', 'STR': 'strBonus',
    '敏捷': 'dexBonus', 'DEX': 'dexBonus',
    '体质': 'conBonus', 'CON': 'conBonus',
    '智力': 'intBonus', 'INT': 'intBonus',
    '感知': 'wisBonus', 'WIS': 'wisBonus',
    '魅力': 'chaBonus', 'CHA': 'chaBonus'
  }
  for (const m of text.matchAll(reverseAbilityRe)) {
    const key = abilityMap[m[1].toUpperCase()]
    if (key) { result[key] += parseNum(m[2]); result.hasEffect = true }
  }
  for (const m of text.matchAll(abilityRe)) {
    const key = abilityMap[m[2].toUpperCase()]
    if (key) { result[key] += parseNum(m[1]); result.hasEffect = true }
  }

  // 法术攻击/DC
  const spellRe = /([+＋]?\d+)\s*(法术攻击|法术DC|施法攻击|施法DC)/gi
  for (const m of text.matchAll(spellRe)) {
    const v = parseNum(m[1])
    if (m[2].includes('DC')) result.spellDcBonus += v
    else result.spellAttackBonus += v
    result.hasEffect = true
  }

  // AC加值
  const acRe = /([+＋]?\d+)\s*(AC|护甲|护甲等级)/gi
  for (const m of text.matchAll(acRe)) {
    result.acBonus += parseNum(m[1]); result.hasEffect = true
  }

  // 豁免加值
  const saveRe = /([+＋]?\d+)\s*(豁免|所有豁免|全豁免)/gi
  for (const m of text.matchAll(saveRe)) {
    result.savingThrowBonus += parseNum(m[1]); result.hasEffect = true
  }

  // 抗性
  const resRe = /(火|冰|雷|电|毒|酸|光|暗|辐射|火焰|冷冻|闪电|毒素|酸性|力场|心灵|强光|暗影|虚空)伤害?抗性/g
  for (const m of text.matchAll(resRe)) {
    result.resistances.push(m[1]); result.hasEffect = true
  }

  // 隐匿减值
  if (/隐匿减值|隐匿劣势|stealth disadvantage/.test(text)) {
    result.stealthDisadvantage = 1; result.hasEffect = true
  }

  return result
}

const parsedEquipEffects = computed<ParsedEquipEffect>(() => {
  const all: string[] = []
  const fd = formData.value
  if (fd.weaponMain) all.push(fd.weaponMain)
  if (fd.weaponOff) all.push(fd.weaponOff)
  if (fd.weaponTwoHanded) all.push(fd.weaponTwoHanded)
  if (fd.headArmor) all.push(fd.headArmor)
  if (fd.equipTorsoArmor) all.push(fd.equipTorsoArmor)
  if (fd.equipGloves) all.push(fd.equipGloves)
  if (fd.equipBoots) all.push(fd.equipBoots)
  if (fd.equipCloak) all.push(fd.equipCloak)
  if (fd.equipAmulet) all.push(fd.equipAmulet)
  if (fd.equipWrist) all.push(fd.equipWrist)
  if (fd.equipFuncRing1) all.push(fd.equipFuncRing1)
  if (fd.equipFuncRing2) all.push(fd.equipFuncRing2)
  if (fd.equipLegAccessory) all.push(fd.equipLegAccessory)

  const combined: ParsedEquipEffect = {
    acBonus: 0, strBonus: 0, dexBonus: 0, conBonus: 0,
    intBonus: 0, wisBonus: 0, chaBonus: 0,
    spellAttackBonus: 0, spellDcBonus: 0,
    savingThrowBonus: 0, stealthDisadvantage: 0,
    resistances: [], hasEffect: false
  }

  for (const equip of all) {
    const parsed = parseSingleEquipEffect(equip)
    combined.acBonus += parsed.acBonus
    combined.strBonus += parsed.strBonus
    combined.dexBonus += parsed.dexBonus
    combined.conBonus += parsed.conBonus
    combined.intBonus += parsed.intBonus
    combined.wisBonus += parsed.wisBonus
    combined.chaBonus += parsed.chaBonus
    combined.spellAttackBonus += parsed.spellAttackBonus
    combined.spellDcBonus += parsed.spellDcBonus
    combined.savingThrowBonus += parsed.savingThrowBonus
    if (parsed.stealthDisadvantage) combined.stealthDisadvantage = 1
    combined.resistances.push(...parsed.resistances)
    if (parsed.hasEffect) combined.hasEffect = true
  }

  // 叠加手动填写的 AC 豁免加值
  if (fd.equipAcBonus) { combined.acBonus += fd.equipAcBonus; combined.hasEffect = true }
  if (fd.equipSavingThrowBonus) { combined.savingThrowBonus += fd.equipSavingThrowBonus; combined.hasEffect = true }

  return combined
})

// 背包物品预览
const inventoryPreview = computed(() => {
  if (!formData.inventoryItems || !formData.inventoryItems.length) return []
  const items: { id: string, name: string, qty: number, weight: number }[] = []
  formData.inventoryItems.forEach(itemStr => {
    const match = itemStr.match(/^(.+?)x(\d+)$/)
    if (match) {
      const id = match[1]
      const qty = parseInt(match[2]) || 1
      const item = commonItems.find(i => i.id === id)
      if (item) items.push({ id, name: item.name, qty, weight: item.weight || 0 })
    } else {
      const item = commonItems.find(i => i.id === itemStr)
      if (item) items.push({ id: itemStr, name: item.name, qty: 1, weight: item.weight || 0 })
    }
  })
  return items
})

// 添加自定义物品到背包
function addInventoryItem() {
  if (!formData.value.inventoryItems) formData.value.inventoryItems = []
  formData.value.inventoryItems.push('')
}

// ========== 法术数据 ==========
const spells = ref<{id: string, name: string, school: string}[]>([])

// 法术分组
const spellGroups = computed(() => {
  const groups: Record<string, typeof spells.value> = {}
  spells.value.forEach(spell => {
    const level = spell.id.startsWith('cantrip') ? '0' : spell.id.match(/\d+/)?.[0] || '0'
    if (!groups[level]) groups[level] = []
    groups[level].push(spell)
  })
  return Object.entries(groups)
    .sort(([a], [b]) => Number(a) - Number(b))
    .map(([level, options]) => ({
      label: level === '0' ? '戏法' : `等级 ${level}`,
      options
    }))
})

// 获取职业可选技能
function getAvailableSkills(charClass: string): typeof dndSkills {
  if (!charClass) return []
  const className = charClass.toUpperCase()
  let key = classSkills[className] ? className : ''
  if (!key) key = classNameMap[charClass] || ''
  const available = classSkills[key] || []
  return dndSkills.filter(s => available.includes(s.id))
}

// 获取职业可选技能数量
function getSkillChoicesCount(charClass: string): number {
  if (!charClass) return 2
  const choices: Record<string, number> = {
    BARBARIAN: 2, BARD: 4, CLERIC: 2, DRUID: 2, FIGHTER: 2,
    MONK: 2, PALADIN: 2, RANGER: 3, ROGUE: 4, SORCERER: 2,
    WARLOCK: 2, WIZARD: 2
  }
  const key = classNameMap[charClass] || charClass.toUpperCase()
  return choices[key] || 2
}

// 判断技能是否可选
function isSkillSelected(skillId: string): boolean {
  return formData.value.selectedSkills?.includes(skillId) || false
}

// 检查是否可以再选技能
function canSelectMoreSkills(): boolean {
  const max = getSkillChoicesCount(formData.value.characterClass || '')
  const current = formData.value.selectedSkills?.length || 0
  return current < max
}

// 判断职业是否能施法
function canCastSpells(charClass: string): boolean {
  if (!charClass) return false
  const spellcasters = ['CLERIC', 'DRUID', 'WIZARD', 'SORCERER', 'WARLOCK', 'BARD', 'PALADIN', 'RANGER']
  const key = classNameMap[charClass] || charClass.toUpperCase()
  return spellcasters.includes(key)
}

// 获取属性中文名称
function getAbilityName(ability: string): string {
  const names: Record<string, string> = {
    'STR': '力量', 'DEX': '敏捷', 'CON': '体质', 'INT': '智力', 'WIS': '感知', 'CHA': '魅力'
  }
  return names[ability] || ability
}

// 加载D&D规则数据
async function loadDndRules() {
  try {
    const [racesRes, classesRes, spellsRes] = await Promise.all([
      dndRulesApi.getRaces(),
      dndRulesApi.getClasses(),
      dndRulesApi.getAllSpells()
    ])
    spells.value = spellsRes.data.data || []
  } catch (e) {
    console.error('Failed to load D&D rules:', e)
  }
}

// 加载AI角色
async function loadAiChars() {
  try {
    const res = await aiCharacterApi.getAll()
    aiChars.value = res.data.data || []
  } catch (e) {
    ElMessage.error('加载AI角色失败')
  }
}

function filterAiChars() {
  // 使用 computed 自动过滤
}

async function handlePhaseChange(phase: string) {
  if (!phase) {
    aiFilterType.value = ''
    await loadAiChars()
    return
  }
  if (['DM', 'PLAYER', 'PARTNER', 'ENEMY', 'NEUTRAL'].includes(phase)) {
    aiFilterType.value = phase
    await loadAiChars()
    return
  }
  try {
    const res = await aiCharacterApi.recommend(phase)
    aiChars.value = res.data.data || []
  } catch (e) {
    ElMessage.error('加载推荐角色失败')
  }
}

// 类型标签
function getAiTypeLabel(type?: string) {
  switch (type) {
    case 'DM': return 'DM'
    case 'PARTNER': return '伙伴'
    case 'ENEMY': return '敌人'
    case 'NEUTRAL': return '中立'
    case 'PLAYER': return '主角'
    default: return type || ''
  }
}

function canEditAiChar(char: AiCharacter) {
  if (char.source === 'PRESET' && (char.characterType === 'ENEMY' || char.characterType === 'NEUTRAL')) {
    return false
  }
  return true
}

function canDeleteAiChar(char: AiCharacter) {
  return char.source === 'USER' || !char.source
}

function canSummon(char: AiCharacter) {
  return ['DM', 'PLAYER', 'PARTNER'].includes(char.characterType || '')
}

function canSyncToDnd(char: AiCharacter) {
  return char.source !== 'PRESET' || ['DM', 'PLAYER', 'PARTNER'].includes(char.characterType || '')
}

// 召唤角色
function summonAiChar(char: AiCharacter) {
  summonChar.value = char
  showSummonDialog.value = true
}

async function confirmSummon() {
  if (!summonChar.value) return
  try {
    const charTypeMap: Record<string, string> = {
      'DM': 'DM', 'PLAYER': 'PLAYER', 'PARTNER': 'PARTNER'
    }
    const dndType = charTypeMap[summonChar.value.characterType || 'PARTNER'] || 'PARTNER'

    const charData = {
      type: dndType,
      name: summonChar.value.name,
      race: summonChar.value.race,
      characterClass: summonChar.value.characterClass,
      level: summonChar.value.level || 1,
      systemPrompt: summonChar.value.systemPrompt,
      backstory: summonChar.value.backstory,
      strength: summonChar.value.strength || 10,
      dexterity: summonChar.value.dexterity || 10,
      constitution: summonChar.value.constitution || 10,
      intelligence: summonChar.value.intelligence || 10,
      wisdom: summonChar.value.wisdom || 10,
      charisma: summonChar.value.charisma || 10,
      maxHp: summonChar.value.maxHp || 10,
      armorClass: summonChar.value.armorClass || 10,
      currentHp: summonChar.value.maxHp || 10,
      gold: 0
    }

    // 使用 aiCharacterApi.create 创建角色（替代废弃的 /dnd/characters 接口）
    await aiCharacterApi.create({
      ...charData,
      characterType: dndType,  // 使用 characterType 而非 type
      source: 'USER'
    })
    ElMessage.success(`「${summonChar.value.name}」已召唤到 DND 角色列表`)
    showSummonDialog.value = false
    await dndStore.loadCharacters()
  } catch (e: any) {
    ElMessage.error(e.message || '召唤失败')
  }
}

// 编辑角色
function editAiChar(char: AiCharacter) {
  editingAiChar.value = { ...char }
  formData.value = { ...char }

  // 映射后端 category → 前端 emotionalCategory
  if (char.category && !char.emotionalCategory) {
    formData.value.emotionalCategory = char.category
  }

  // 解析 skills
  if (char.skills && typeof char.skills === 'string') {
    try {
      formData.value.selectedSkills = JSON.parse(char.skills)
    } catch {
      formData.value.selectedSkills = []
    }
  } else {
    formData.value.selectedSkills = char.selectedSkills || []
  }

  // 解析 knownSpells
  if (char.knownSpells && typeof char.knownSpells === 'string') {
    try {
      formData.value.knownSpells = JSON.parse(char.knownSpells)
    } catch {
      formData.value.knownSpells = []
    }
  } else {
    formData.value.knownSpells = char.knownSpells || []
  }

  // 解析 savingThrows
  if (char.savingThrows && typeof char.savingThrows === 'string') {
    try {
      formData.value.savingThrows = JSON.parse(char.savingThrows)
    } catch {
      formData.value.savingThrows = []
    }
  } else {
    formData.value.savingThrows = char.savingThrows || []
  }

  // 解析 languages
  if (char.languages && typeof char.languages === 'string') {
    try {
      formData.value.languages = JSON.parse(char.languages)
    } catch {
      formData.value.languages = []
    }
  } else {
    formData.value.languages = char.languages || []
  }

  // 解析 toolProficiencies
  if (char.toolProficiencies && typeof char.toolProficiencies === 'string') {
    try {
      formData.value.toolProficiencies = JSON.parse(char.toolProficiencies)
    } catch {
      formData.value.toolProficiencies = []
    }
  } else {
    formData.value.toolProficiencies = char.toolProficiencies || []
  }

  // 解析 weaponProficiencies
  if (char.weaponProficiencies && typeof char.weaponProficiencies === 'string') {
    try {
      formData.value.weaponProficiencies = JSON.parse(char.weaponProficiencies)
    } catch {
      formData.value.weaponProficiencies = []
    }
  } else {
    formData.value.weaponProficiencies = char.weaponProficiencies || []
  }

  // 解析 armorProficiencies
  if (char.armorProficiencies && typeof char.armorProficiencies === 'string') {
    try {
      formData.value.armorProficiencies = JSON.parse(char.armorProficiencies)
    } catch {
      formData.value.armorProficiencies = []
    }
  } else {
    formData.value.armorProficiencies = char.armorProficiencies || []
  }

  // 解析 inventoryItems
  if (char.inventoryItems && typeof char.inventoryItems === 'string') {
    try {
      formData.value.inventoryItems = JSON.parse(char.inventoryItems)
    } catch {
      formData.value.inventoryItems = []
    }
  } else {
    formData.value.inventoryItems = char.inventoryItems || []
  }

  // 解析 exampleDialogue
  if (char.exampleDialogue && typeof char.exampleDialogue === 'string') {
    try {
      formData.value.exampleDialogue = JSON.parse(char.exampleDialogue)
    } catch {
      formData.value.exampleDialogue = []
    }
  } else if (Array.isArray(char.exampleDialogue)) {
    formData.value.exampleDialogue = char.exampleDialogue
  } else {
    formData.value.exampleDialogue = []
  }

  // 解析 classFeatures
  if (char.classFeatures && typeof char.classFeatures === 'string') {
    try {
      formData.value.classFeatures = JSON.parse(char.classFeatures)
    } catch {
      formData.value.classFeatures = []
    }
  } else if (Array.isArray(char.classFeatures)) {
    formData.value.classFeatures = char.classFeatures
  }

  // 解析 raceFeatures
  if (char.raceFeatures && typeof char.raceFeatures === 'string') {
    try {
      formData.value.raceFeatures = JSON.parse(char.raceFeatures)
    } catch {
      formData.value.raceFeatures = []
    }
  } else if (Array.isArray(char.raceFeatures)) {
    formData.value.raceFeatures = char.raceFeatures
  }

  // 回填 personalityTrait
  if (char.personalityTrait) {
    formData.value.personalityTrait = char.personalityTrait
  }

  // 回填法术位 spellSlot1~9（同时赋值 Max，否则上限为0导致显示0）
  for (let i = 1; i <= 9; i++) {
    const key = `spellSlot${i}` as keyof typeof formData.value
    if (char[key] !== undefined && char[key] !== null) {
      const val = Number(char[key])
      ;(formData.value as any)[key] = val
      ;(formData.value as any)[`spellSlot${i}Max`] = val
    }
  }

  // DM类型解析
  if (char.characterType === 'DM') {
    dmForm.value = parseDmFields(char)
  }

  showAiCreateDialog.value = true
}

// 解析DM字段 - 优先从独立字段读取，兼容旧格式
function parseDmFields(char: AiCharacter): DmFormData {
  const df = getDefaultDmForm()
  const systemPrompt = char.systemPrompt || ''

  // 优先从独立字段读取（新版）
  if (char.description) df.description = char.description
  if (char.personality) df.personality = char.personality
  if (char.backstory) df.backstory = char.backstory
  if (char.worldSetting) df.worldSetting = char.worldSetting
  if (char.narrativeStyle) df.narrativeStyle = char.narrativeStyle
  if (char.diceRules) df.diceRules = char.diceRules
  if (char.combatFlow) df.combatFlow = char.combatFlow
  if (char.dmConditions) df.conditions = char.dmConditions
  if (char.dmPrinciples) df.dmPrinciples = char.dmPrinciples

  // 如果独立字段为空，从 systemPrompt 中用【标签】格式提取（兼容旧版）
  const extract = (tag: string): string => {
    const match = systemPrompt.match(new RegExp(`【${tag}】([\\s\\S]*?)(?=【|$)`))
    return match ? match[1].trim() : ''
  }

  if (!df.description) df.description = extract('外貌描述')
  if (!df.personality) df.personality = extract('性格特点')
  if (!df.backstory) df.backstory = extract('背景故事')
  if (!df.worldSetting) df.worldSetting = extract('世界观设定')
  if (!df.narrativeStyle) df.narrativeStyle = extract('叙事风格')
  if (!df.diceRules) df.diceRules = extract('骰子规则')
  if (!df.combatFlow) df.combatFlow = extract('战斗流程')
  if (!df.conditions) df.conditions = extract('状态与效果')
  if (!df.dmPrinciples) df.dmPrinciples = extract('DM准则')

  return df
}

// 构建DM系统提示词
function buildDmSystemPrompt(dm: DmFormData): string {
  const parts: string[] = []
  parts.push('你是一位经验丰富、睿智公正的龙与地下城（第五版）城主（DM）。\n')

  if (dm.description) parts.push(`【外貌描述】\n${dm.description.trim()}\n`)
  if (dm.personality) parts.push(`【性格特点】\n${dm.personality.trim()}\n`)
  if (dm.backstory) parts.push(`【背景故事】\n${dm.backstory.trim()}\n`)
  if (dm.worldSetting) parts.push(`【世界观设定】\n${dm.worldSetting.trim()}\n`)
  if (dm.narrativeStyle) parts.push(`【叙事风格】\n${dm.narrativeStyle.trim()}\n`)
  if (dm.diceRules) parts.push(`【骰子规则】\n${dm.diceRules.trim()}\n`)
  if (dm.combatFlow) parts.push(`【战斗流程】\n${dm.combatFlow.trim()}\n`)
  if (dm.conditions) parts.push(`【状态与效果】\n${dm.conditions.trim()}\n`)
  if (dm.dmPrinciples) parts.push(`【DM准则】\n${dm.dmPrinciples.trim()}\n`)

  return parts.join('\n')
}

async function deleteAiChar(char: AiCharacter) {
  try {
    await ElMessageBox.confirm(`确定删除角色「${char.name}」吗？`, '删除确认')
    await aiCharacterApi.delete(char.characterId!)
    ElMessage.success('删除成功')
    await loadAiChars()
  } catch (e: any) {
    if (e !== 'cancel') ElMessage.error('删除失败')
  }
}

async function syncAiCharToDnd(char: AiCharacter) {
  try {
    const res = await aiCharacterApi.syncToDnd(char.characterId!)
    ElMessage.success('同步成功')
    await dndStore.loadCharacters()
  } catch (e: any) {
    ElMessage.error(e.message || '同步失败')
  }
}

async function generateAvatar() {
  ElMessage.info('头像生成功能开发中...')
}

async function saveAiChar() {
  try {
    const target = editingAiChar.value?.characterId ? editingAiChar.value : formData.value

    // 映射前端 emotionalCategory → 后端 category
    if (target?.emotionalCategory) {
      target.category = target.emotionalCategory
    }

    // 数组转JSON
    if (target?.selectedSkills && Array.isArray(target.selectedSkills)) {
      target.skills = JSON.stringify(target.selectedSkills)
    }
    if (target?.knownSpells && Array.isArray(target.knownSpells)) {
      target.knownSpells = JSON.stringify(target.knownSpells)
    }
    if (target?.savingThrows && Array.isArray(target.savingThrows)) {
      target.savingThrows = JSON.stringify(target.savingThrows)
    }
    if (target?.languages && Array.isArray(target.languages)) {
      target.languages = JSON.stringify(target.languages)
    }
    if (target?.toolProficiencies && Array.isArray(target.toolProficiencies)) {
      target.toolProficiencies = JSON.stringify(target.toolProficiencies)
    }
    if (target?.weaponProficiencies && Array.isArray(target.weaponProficiencies)) {
      target.weaponProficiencies = JSON.stringify(target.weaponProficiencies)
    }
    if (target?.armorProficiencies && Array.isArray(target.armorProficiencies)) {
      target.armorProficiencies = JSON.stringify(target.armorProficiencies)
    }
    if (target?.classFeatures && Array.isArray(target.classFeatures)) {
      target.classFeatures = JSON.stringify(target.classFeatures)
    }
    if (target?.raceFeatures && Array.isArray(target.raceFeatures)) {
      target.raceFeatures = JSON.stringify(target.raceFeatures)
    }
    if (target?.inventoryItems && Array.isArray(target.inventoryItems)) {
      target.inventoryItems = JSON.stringify(target.inventoryItems)
    }
    if (target?.exampleDialogue && Array.isArray(target.exampleDialogue)) {
      target.exampleDialogue = JSON.stringify(target.exampleDialogue)
    }

    // DM类型构建提示词
    if (target?.characterType === 'DM') {
      target.systemPrompt = buildDmSystemPrompt(dmForm.value)
    }

    if (editingAiChar.value?.characterId) {
      await aiCharacterApi.update(editingAiChar.value.characterId, target)
      ElMessage.success('保存成功')
    } else {
      await aiCharacterApi.create(target)
      ElMessage.success('创建成功')
    }

    showAiCreateDialog.value = false
    editingAiChar.value = null
    formData.value = getDefaultForm()
    dmForm.value = getDefaultDmForm()
    await loadAiChars()
  } catch (e: any) {
    ElMessage.error(e.message || '保存失败')
  }
}

onMounted(() => {
  loadAiChars()
  loadDndRules()
  dndStore.loadCharacters()
})
</script>

<style scoped>
.dnd-chars-view {
  padding: 0;
  height: 100%;
  display: flex;
  flex-direction: column;
  background: var(--bg-primary);
  overflow-y: auto;
}

.page-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 20px 24px 16px;
  border-bottom: 1px solid var(--border-color);
  flex-shrink: 0;
}

.page-title {
  display: flex;
  align-items: center;
  gap: 12px;
}

.page-title h2 {
  font-size: 18px;
  font-weight: 700;
  color: var(--text-primary);
  margin: 0;
}

.back-btn {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 32px;
  height: 32px;
  border-radius: 8px;
  background: var(--hover-bg);
  border: 1px solid var(--border-color);
  color: var(--text-secondary);
  cursor: pointer;
  transition: all 0.15s;
}

.back-btn:hover { color: var(--primary); border-color: var(--primary); }

.page-actions {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}

.ai-chars-section {
  padding: 16px 24px;
}

.ai-header-actions {
  display: flex;
  gap: 12px;
  margin-bottom: 16px;
  flex-wrap: wrap;
}

/* 表单分区 */
.form-section {
  margin-bottom: 20px;
  padding-bottom: 16px;
  border-bottom: 1px dashed var(--border-color);
}

.form-section:last-child {
  border-bottom: none;
  margin-bottom: 0;
}

.section-title {
  font-size: 13px;
  font-weight: 600;
  color: var(--text-primary);
  margin-bottom: 12px;
  display: flex;
  align-items: center;
  gap: 8px;
}

.dm-title {
  color: #a78bfa;
  font-size: 14px;
  border-bottom: 1px solid #a78bfa33;
  padding-bottom: 8px;
  margin-bottom: 16px;
}

/* 六维属性网格 */
.ability-grid-section {
  margin: 12px 0;
  padding: 12px;
  background: var(--bg-secondary);
  border-radius: 8px;
}

.ability-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 10px;
}

.ability-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 4px;
  padding: 8px;
  background: var(--bg-primary);
  border-radius: 6px;
  border: 1px solid var(--border-color);
}

.ability-label {
  font-size: 11px;
  font-weight: 600;
  color: var(--text-secondary);
}

.ability-mod {
  font-size: 12px;
  font-weight: 600;
  color: var(--primary);
  min-width: 30px;
  text-align: center;
}

/* 技能熟练 */
.skill-section {
  margin: 16px 0;
  padding: 12px;
  background: var(--bg-secondary);
  border-radius: 8px;
}

.skill-hint {
  font-size: 12px;
  color: var(--text-secondary);
  font-weight: normal;
}

.skill-grid {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.skill-checkbox {
  margin-right: 0;
}

.skill-checkbox .el-checkbox__label {
  padding-left: 6px;
  font-size: 13px;
}

.skill-name {
  color: var(--text-primary);
}

.skill-ability {
  color: var(--text-tertiary);
  font-size: 11px;
  margin-left: 4px;
}

/* 法术 */
.spell-section {
  margin: 16px 0;
  padding: 12px;
  background: var(--bg-secondary);
  border-radius: 8px;
}

.spell-grid {
  margin-top: 8px;
}

.spell-school {
  float: right;
  color: var(--text-tertiary);
  font-size: 11px;
}

/* DM样式 */
.dm-section {
  margin-bottom: 20px;
  padding: 16px;
  background: var(--bg-secondary);
  border-radius: 10px;
  border: 1px solid var(--border-color);
}

.dm-tip {
  font-size: 11px;
  color: var(--text-secondary);
  margin-top: 4px;
  line-height: 1.4;
}

.dm-prompt-input :deep(.el-textarea__inner) {
  font-size: 12px;
  font-family: 'Consolas', 'Monaco', monospace;
  color: var(--text-secondary);
  background: var(--bg-secondary);
}

/* 感知度提示 */
.sensitivity-notice {
  margin-bottom: 16px;
}

/* 示例对话 */
.dialogue-item {
  margin-bottom: 12px;
  padding: 12px;
  background: var(--bg-secondary);
  border-radius: 8px;
}

/* AI角色卡片 */
.ai-chars-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(280px, 1fr));
  gap: 12px;
}

/* 头像区域（左侧） */
.avatar-section {
  padding: 8px;
}

.avatar-preview {
  width: 100%;
  height: 220px;
  border-radius: 8px;
  overflow: hidden;
  border: 2px dashed var(--border-color);
  background: var(--bg-secondary);
  position: relative;
  cursor: pointer;
  transition: border-color 0.2s, background 0.2s;
}

.avatar-preview:hover,
.avatar-drag-over {
  border-color: var(--el-color-primary);
  background: rgba(64, 158, 255, 0.05);
}

.avatar-drag-over {
  border-style: solid;
  border-width: 3px;
}

.avatar-preview img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.avatar-placeholder {
  width: 100%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  color: var(--text-secondary);
  font-size: 13px;
  text-align: center;
  padding: 12px;
}

.avatar-upload-overlay {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  background: rgba(0, 0, 0, 0.5);
  color: #fff;
  font-size: 14px;
  z-index: 10;
}

.ai-char-card {
  background: var(--panel-bg);
  border: 1px solid var(--border-color);
  border-radius: 12px;
  overflow: hidden;
  transition: border-color 0.2s, box-shadow 0.2s;
}

.ai-char-card:hover {
  border-color: var(--primary);
}

.ai-char-card.dm { border-left: 3px solid #a78bfa; }
.ai-char-card.player { border-left: 3px solid #3b82f6; }
.ai-char-card.partner { border-left: 3px solid #34d399; }
.ai-char-card.enemy { border-left: 3px solid #f87171; }
.ai-char-card.neutral { border-left: 3px solid #fbbf24; }

.ai-char-header {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px;
  background: var(--bg-secondary);
}

.ai-avatar {
  width: 44px;
  height: 44px;
  border-radius: 50%;
  background: var(--primary);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 18px;
  font-weight: 700;
  color: white;
  overflow: hidden;
}

.ai-avatar img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.ai-info {
  flex: 1;
}

.ai-name {
  font-size: 14px;
  font-weight: 600;
  color: var(--text-primary);
  display: block;
}

.ai-tags {
  display: flex;
  gap: 6px;
  margin-top: 4px;
}

.ai-tag {
  font-size: 11px;
  padding: 2px 8px;
  border-radius: 4px;
  font-weight: 500;
}

.ai-tag.dm { background: rgba(167, 139, 250, 0.2); color: #a78bfa; }
.ai-tag.player { background: rgba(59, 130, 246, 0.2); color: #3b82f6; }
.ai-tag.partner { background: rgba(52, 211, 153, 0.2); color: #34d399; }
.ai-tag.enemy { background: rgba(248, 113, 113, 0.2); color: #f87171; }
.ai-tag.neutral { background: rgba(251, 191, 36, 0.2); color: #fbbf24; }
.ai-tag.preset { background: var(--bg-secondary); color: var(--text-secondary); }

.ai-char-body {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 10px 12px;
  cursor: pointer;
}

.ai-basic {
  display: flex;
  gap: 12px;
  font-size: 12px;
  color: var(--text-secondary);
}

.ai-expand-hint {
  color: var(--text-secondary);
}

.ai-char-detail {
  padding: 12px;
  border-top: 1px solid var(--border-color);
  background: var(--bg-secondary);
}

.detail-row {
  font-size: 12px;
  color: var(--text-secondary);
  margin-bottom: 6px;
  line-height: 1.4;
}

.detail-row span {
  color: var(--text-primary);
  font-weight: 500;
}

.detail-actions {
  display: flex;
  gap: 8px;
  margin-top: 10px;
  padding-top: 10px;
  border-top: 1px dashed var(--border-color);
}

.empty-state {
  text-align: center;
  padding: 60px 20px;
  color: var(--text-secondary);
}

.empty-state p {
  font-size: 16px;
  margin-bottom: 8px;
}

.empty-state span {
  font-size: 13px;
}

/* ========== 装备和背包样式 ========== */

/* 负重信息 */
.carry-info {
  padding: 8px 12px;
  background: var(--bg-secondary);
  border-radius: 6px;
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.carry-label {
  font-size: 11px;
  color: var(--text-secondary);
}

.carry-value {
  font-size: 13px;
  font-weight: 600;
  color: var(--text-primary);
}

/* 物品预览 */
.inventory-preview {
  margin-top: 12px;
  padding: 12px;
  background: var(--bg-secondary);
  border-radius: 8px;
  max-height: 200px;
  overflow-y: auto;
}

.inventory-item {
  display: flex;
  align-items: center;
  padding: 6px 0;
  border-bottom: 1px dashed var(--border-color);
  font-size: 13px;
}

.inventory-item:last-child {
  border-bottom: none;
}

.item-name {
  flex: 1;
  color: var(--text-primary);
}

.item-qty {
  width: 40px;
  text-align: center;
  color: var(--primary);
  font-weight: 600;
}

.item-weight {
  width: 60px;
  text-align: right;
  color: var(--text-secondary);
  font-size: 12px;
}

.inventory-total {
  margin-top: 8px;
  padding-top: 8px;
  border-top: 1px solid var(--border-color);
  font-size: 12px;
  color: var(--text-secondary);
  text-align: right;
}

/* 装备输入框样式优化 */
:deep(.el-input--small .el-input__wrapper) {
  font-size: 12px;
}
</style>
