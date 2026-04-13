<template>
  <div class="music-view">
    <!-- 顶部标题栏 -->
    <div class="music-topbar">
      <div class="topbar-left">
        <div class="topbar-icon">
          <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
            <path d="M9 18V5l12-2v13"/><circle cx="6" cy="18" r="3"/><circle cx="18" cy="16" r="3"/>
          </svg>
        </div>
        <h2>音乐管理</h2>
      </div>
      <div class="topbar-right">
        <!-- 在线搜索 -->
        <div class="online-search">
          <div class="search-box online" :class="{ active: onlineKeyword.trim() || showOnlineResults }">
            <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
              <circle cx="11" cy="11" r="8"/><line x1="21" y1="21" x2="16.65" y2="16.65"/>
            </svg>
            <input
              v-model="onlineKeyword"
              placeholder="搜索在线歌曲..."
              @keydown.enter="searchOnline"
              @focus="showOnlineResults = true"
            />
            <button v-if="isSearchingOnline" class="search-spin" disabled>
              <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" class="spin">
                <path d="M21 12a9 9 0 1 1-6.219-8.56"/>
              </svg>
            </button>
            <button v-else-if="onlineKeyword.trim()" class="search-clear" @click="onlineKeyword = ''; onlineResults = []; showOnlineResults = false">
              <svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><line x1="18" y1="6" x2="6" y2="18"/><line x1="6" y1="6" x2="18" y2="18"/></svg>
            </button>
          </div>
          <!-- 在线搜索结果下拉 -->
          <div class="online-dropdown" v-if="showOnlineResults && onlineResults.length > 0">
            <div class="dropdown-header">
              <span>搜索到 {{ onlineResults.length }} 首歌曲</span>
              <button @click="showOnlineResults = false">
                <svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><line x1="18" y1="6" x2="6" y2="18"/><line x1="6" y1="6" x2="18" y2="18"/></svg>
              </button>
            </div>
            <div class="dropdown-list">
              <div
                v-for="(song, idx) in onlineResults"
                :key="song.hash"
                class="dropdown-item"
                :class="{ loading: song._loading }"
                @click="playOnline(song)"
              >
                <div class="di-index">{{ idx + 1 }}</div>
                <div class="di-info">
                  <div class="di-name">
                    {{ song.name }}
                    <span v-if="song.isVip" class="vip-badge">VIP</span>
                    <span v-else-if="song.quality === '320k'" class="quality-badge">320k</span>
                  </div>
                  <div class="di-artist">{{ song.artist }}{{ song.album ? ' - ' + song.album : '' }}</div>
                </div>
                <div class="di-duration">{{ formatTime(song.duration) }}</div>
                <!-- 添加到当前文件夹 -->
                <div class="di-add" @click.stop="addOnlineToFolder(song, currentFolderId)" title="添加到当前文件夹">
                  <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                    <line x1="12" y1="5" x2="12" y2="19"/><line x1="5" y1="12" x2="19" y2="12"/>
                  </svg>
                </div>
              </div>
            </div>
          </div>
          <div class="online-dropdown" v-if="showOnlineResults && onlineKeyword.trim() && !isSearchingOnline && onlineResults.length === 0 && hasSearched">
            <div class="dropdown-empty">没有找到相关歌曲</div>
          </div>
        </div>

        <div class="search-box local">
          <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
            <circle cx="11" cy="11" r="8"/><line x1="21" y1="21" x2="16.65" y2="16.65"/>
          </svg>
          <input v-model="searchQuery" placeholder="筛选列表..." />
        </div>
        <label class="add-btn">
          <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
            <line x1="12" y1="5" x2="12" y2="19"/><line x1="5" y1="12" x2="19" y2="12"/>
          </svg>
          添加本地音乐
          <input type="file" accept="audio/*" multiple hidden @change="addFiles" />
        </label>
        <button class="add-btn kugou-login-btn" @click="showKugouLoginDialog = true; checkKugouLogin()">
          <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
            <path d="M9 18V5l12-2v13"/><circle cx="6" cy="18" r="3"/><circle cx="18" cy="16" r="3"/>
          </svg>
          {{ kugouLoggedIn ? '已登录' : 'VIP登录' }}
        </button>
      </div>
    </div>

    <div class="music-content">
      <!-- 左侧：文件夹列表 -->
      <div class="music-sidebar">
        <div class="sidebar-header">
          <span>音乐文件夹</span>
          <button class="add-folder-btn" @click="showCreateFolderDialog = true" title="新建文件夹">
            <svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
              <line x1="12" y1="5" x2="12" y2="19"/><line x1="5" y1="12" x2="19" y2="12"/>
            </svg>
          </button>
        </div>

        <div class="folder-list">
          <div
            v-for="folder in folders"
            :key="folder.folderId"
            class="folder-item"
            :class="{ active: folder.folderId === currentFolderId }"
            @click="selectFolder(folder.folderId)"
            @dragover.prevent
            @drop="handleFolderDrop($event, folder.folderId)"
          >
            <div class="folder-icon">
              <svg v-if="folder.type === 'DEFAULT'" width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                <path d="M22 19a2 2 0 0 1-2 2H4a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h5l2 3h9a2 2 0 0 1 2 2z"/>
              </svg>
              <svg v-else-if="folder.type === 'LOCAL'" width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                <path d="M22 19a2 2 0 0 1-2 2H4a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h5l2 3h9a2 2 0 0 1 2 2z"/><line x1="12" y1="11" x2="12" y2="17"/><line x1="9" y1="14" x2="15" y2="14"/>
              </svg>
              <svg v-else-if="folder.type === 'DND'" width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                <path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z"/><polyline points="14 2 14 8 20 8"/><path d="M12 18v-6"/><path d="M9 15l3 3 3-3"/>
              </svg>
              <svg v-else width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                <path d="M22 19a2 2 0 0 1-2 2H4a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h5l2 3h9a2 2 0 0 1 2 2z"/>
              </svg>
            </div>
            <div class="folder-name">{{ folder.name }}</div>
            <div class="folder-count">{{ getTrackCount(folder.folderId) }}</div>
            <div class="folder-actions">
              <button @click.stop="showRenameDialog(folder)" title="重命名" v-if="!isDefaultFolder(folder)">
                <svg width="10" height="10" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                  <path d="M11 4H4a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h14a2 2 0 0 0 2-2v-7"/>
                  <path d="M18.5 2.5a2.121 2.121 0 0 1 3 3L12 15l-4 1 1-4 9.5-9.5z"/>
                </svg>
              </button>
              <button @click.stop="confirmDeleteFolder(folder)" title="删除" v-if="!isDefaultFolder(folder)">
                <svg width="10" height="10" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                  <polyline points="3 6 5 6 21 6"/><path d="M19 6v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V6m3 0V4a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2"/>
                </svg>
              </button>
            </div>
          </div>
        </div>
      </div>

      <!-- 中间：播放列表 -->
      <div class="music-playlist">
        <div class="playlist-header">
          <span>{{ currentFolderName }} ({{ currentTracks.length }} 首)</span>
          <button class="clear-btn" @click="clearCurrentFolder" v-if="currentTracks.length > 0" title="清空列表">
            <svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
              <polyline points="3 6 5 6 21 6"/><path d="M19 6v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V6m3 0V4a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2"/>
            </svg>
            清空
          </button>
        </div>

        <div class="playlist-list" v-if="filteredTracks.length > 0">
          <div
            v-for="(track, idx) in filteredTracks"
            :key="track.trackId"
            class="pl-item"
            :class="{ active: track.trackId === currentTrackId }"
            draggable="true"
            @dragstart="handleDragStart($event, track)"
            @dragend="handleDragEnd"
            @click="playTrack(track)"
            @dblclick="playTrack(track)"
          >
            <div class="pl-item-index">
              <span v-if="track.trackId === currentTrackId && isPlaying" class="eq-bars">
                <span class="bar"></span><span class="bar"></span><span class="bar"></span>
              </span>
              <span v-else class="pl-num">{{ getTrackIndex(track.trackId) + 1 }}</span>
            </div>
            <div class="pl-item-cover" :style="getCoverStyle(track.name)">
              <svg v-if="track.trackId === currentTrackId && isPlaying" width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="white" stroke-width="2" style="opacity:0.8">
                <polygon points="5 3 19 12 5 21 5 3"/>
              </svg>
            </div>
            <div class="pl-item-info">
              <div class="pl-item-name">{{ track.name }}</div>
              <div class="pl-item-artist">{{ track.artist }}</div>
            </div>
            <div class="pl-item-source">
              <span class="source-tag" :class="track.source.toLowerCase()">{{ track.source === 'ONLINE' ? '在线' : '本地' }}</span>
            </div>
            <button class="pl-item-remove" @click.stop="removeTrack(track.trackId)" title="移除">
              <svg width="10" height="10" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><line x1="18" y1="6" x2="6" y2="18"/><line x1="6" y1="6" x2="18" y2="18"/></svg>
            </button>
          </div>
        </div>

        <div v-else class="empty-state">
          <svg width="48" height="48" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1" style="opacity:0.15">
            <path d="M9 18V5l12-2v13"/><circle cx="6" cy="18" r="3"/><circle cx="18" cy="16" r="3"/>
          </svg>
          <p v-if="searchQuery">没有找到匹配的歌曲</p>
          <p v-else>暂无歌曲</p>
          <p class="empty-hint">搜索在线歌曲、添加本地音乐或拖拽曲目到此处</p>
        </div>
      </div>

      <!-- 右侧：当前播放详情 -->
      <div class="music-main">
        <div class="now-playing">
          <!-- 大封面 -->
          <div class="now-cover" :class="{ spinning: isPlaying }" :style="coverGradient">
            <div class="cover-inner">
              <svg v-if="!currentTrack.url" width="40" height="40" viewBox="0 0 24 24" fill="none" stroke="rgba(255,255,255,0.3)" stroke-width="1.5">
                <circle cx="12" cy="12" r="10"/><circle cx="12" cy="12" r="3"/>
              </svg>
              <svg v-else-if="isPlaying" width="40" height="40" viewBox="0 0 24 24" fill="rgba(255,255,255,0.8)">
                <polygon points="5 3 19 12 5 21 5 3"/>
              </svg>
              <svg v-else width="40" height="40" viewBox="0 0 24 24" fill="none" stroke="rgba(255,255,255,0.4)" stroke-width="1.5">
                <path d="M8 5v14l11-7z"/>
              </svg>
            </div>
            <div class="cover-hole"></div>
          </div>

          <div class="now-info">
            <div class="now-title">{{ currentTrack.name }}</div>
            <div class="now-artist">{{ currentTrack.artist }}</div>
            <div class="now-status" v-if="isPlaying">
              <span class="status-dot"></span> 正在播放
            </div>
            <div class="now-status paused" v-else-if="currentTrack.url">已暂停</div>
            <div class="now-status idle" v-else>等待播放</div>
          </div>
        </div>

        <!-- 进度条 -->
        <div class="progress-area">
          <div class="progress-bar-wrap" @click="seek" ref="progressRef">
            <div class="progress-bg">
              <div class="progress-fill" :style="{ width: progressPercent + '%' }"></div>
              <div class="progress-thumb" :style="{ left: progressPercent + '%' }"></div>
            </div>
          </div>
          <div class="progress-times">
            <span>{{ formatTime(currentTime) }}</span>
            <span>{{ formatTime(duration) }}</span>
          </div>
        </div>

        <!-- 控制按钮 -->
        <div class="controls">
          <button class="ctrl-btn" @click="toggleShuffle" :class="{ active: playMode === 'shuffle' }" title="随机播放">
            <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><polyline points="16 3 21 3 21 8"/><line x1="4" y1="20" x2="21" y2="3"/><polyline points="21 16 21 21 16 21"/><line x1="15" y1="15" x2="21" y2="21"/><line x1="4" y1="4" x2="9" y2="9"/></svg>
          </button>
          <button class="ctrl-btn" @click="prevTrack" title="上一首">
            <svg width="18" height="18" viewBox="0 0 24 24" fill="currentColor"><path d="M6 6h2v12H6zm3.5 6l8.5 6V6z"/></svg>
          </button>
          <button class="ctrl-btn play-main" @click="togglePlay" :title="isPlaying ? '暂停' : '播放'">
            <svg v-if="!isPlaying" width="28" height="28" viewBox="0 0 24 24" fill="currentColor"><path d="M8 5v14l11-7z"/></svg>
            <svg v-else width="28" height="28" viewBox="0 0 24 24" fill="currentColor"><path d="M6 19h4V5H6v14zm8-14v14h4V5h-4z"/></svg>
          </button>
          <button class="ctrl-btn" @click="nextTrack" title="下一首">
            <svg width="18" height="18" viewBox="0 0 24 24" fill="currentColor"><path d="M6 18l8.5-6L6 6v12zM16 6v12h2V6h-2z"/></svg>
          </button>
          <button class="ctrl-btn" @click="cyclePlayMode" :class="{ active: playMode !== 'sequential' }" :title="playModeLabel">
            <svg v-if="playMode === 'sequential'" width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><polyline points="17 1 21 5 17 9"/><path d="M3 11V9a4 4 0 0 1 4-4h14"/><polyline points="7 23 3 19 7 15"/><path d="M21 13v2a4 4 0 0 1-4 4H3"/></svg>
            <svg v-else-if="playMode === 'loop'" width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><polyline points="17 1 21 5 17 9"/><path d="M3 11V9a4 4 0 0 1 4-4h14"/><polyline points="7 23 3 19 7 15"/><path d="M21 13v2a4 4 0 0 1-4 4H3"/><circle cx="12" cy="12" r="2" fill="currentColor"/></svg>
            <svg v-else-if="playMode === 'single'" width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><polyline points="17 1 21 5 17 9"/><path d="M3 11V9a4 4 0 0 1 4-4h14"/><polyline points="7 23 3 19 7 15"/><path d="M21 13v2a4 4 0 0 1-4 4H3"/><text x="12" y="15" text-anchor="middle" font-size="8" fill="currentColor" stroke="none">1</text></svg>
            <svg v-else width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><polyline points="16 3 21 3 21 8"/><line x1="4" y1="20" x2="21" y2="3"/><polyline points="21 16 21 21 16 21"/><line x1="15" y1="15" x2="21" y2="21"/><line x1="4" y1="4" x2="9" y2="9"/></svg>
          </button>
        </div>

        <!-- 音量 -->
        <div class="volume-area">
          <button class="vol-btn" @click="toggleMute" :title="isMuted ? '取消静音' : '静音'">
            <svg v-if="!isMuted && volume > 0.5" width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><polygon points="11 5 6 9 2 9 2 15 6 15 11 19 11 5"/><path d="M19.07 4.93a10 10 0 0 1 0 14.14M15.54 8.46a5 5 0 0 1 0 7.07"/></svg>
            <svg v-else-if="!isMuted" width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><polygon points="11 5 6 9 2 9 2 15 6 15 11 19 11 5"/><path d="M15.54 8.46a5 5 0 0 1 0 7.07"/></svg>
            <svg v-else width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><polygon points="11 5 6 9 2 9 2 15 6 15 11 19 11 5"/><line x1="23" y1="9" x2="17" y2="15"/><line x1="17" y1="9" x2="23" y2="15"/></svg>
          </button>
          <input type="range" min="0" max="1" step="0.01" v-model.number="localVolume" class="vol-slider" @input="changeVolume" />
          <span class="vol-label">{{ Math.round((isMuted ? 0 : volume) * 100) }}%</span>
        </div>
      </div>
    </div>

    <!-- 新建文件夹对话框 -->
    <div class="dialog-overlay" v-if="showCreateFolderDialog" @click.self="showCreateFolderDialog = false">
      <div class="dialog">
        <div class="dialog-header">新建文件夹</div>
        <div class="dialog-body">
          <div class="form-item">
            <label>文件夹名称</label>
            <input v-model="newFolderName" placeholder="请输入文件夹名称" @keydown.enter="createFolder" />
          </div>
          <div class="form-item">
            <label>类型</label>
            <select v-model="newFolderType">
              <option value="DEFAULT">默认</option>
              <option value="LOCAL">本地</option>
              <option value="DND">DND音乐</option>
            </select>
          </div>
        </div>
        <div class="dialog-footer">
          <button class="btn-cancel" @click="showCreateFolderDialog = false">取消</button>
          <button class="btn-confirm" @click="createFolder">创建</button>
        </div>
      </div>
    </div>

    <!-- 重命名对话框 -->
    <div class="dialog-overlay" v-if="showRenameFolderDialog" @click.self="showRenameFolderDialog = false">
      <div class="dialog">
        <div class="dialog-header">重命名文件夹</div>
        <div class="dialog-body">
          <div class="form-item">
            <label>文件夹名称</label>
            <input v-model="renameFolderName" placeholder="请输入新的文件夹名称" @keydown.enter="renameFolder" />
          </div>
        </div>
        <div class="dialog-footer">
          <button class="btn-cancel" @click="showRenameFolderDialog = false">取消</button>
          <button class="btn-confirm" @click="renameFolder">确定</button>
        </div>
      </div>
    </div>

    <!-- 删除确认对话框 -->
    <div class="dialog-overlay" v-if="showDeleteFolderDialog" @click.self="showDeleteFolderDialog = false">
      <div class="dialog">
        <div class="dialog-header">删除文件夹</div>
        <div class="dialog-body">
          <p>确定要删除文件夹 "{{ folderToDelete?.name }}" 吗？</p>
          <p class="warning">该文件夹下的所有曲目将被同时删除。</p>
        </div>
        <div class="dialog-footer">
          <button class="btn-cancel" @click="showDeleteFolderDialog = false">取消</button>
          <button class="btn-danger" @click="deleteFolder">删除</button>
        </div>
      </div>
    </div>

    <!-- 酷狗手机号登录对话框 -->
    <div class="dialog-overlay" v-if="showKugouLoginDialog" @click.self="showKugouLoginDialog = false">
      <div class="dialog login-dialog">
        <div class="dialog-header">
          <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
            <path d="M9 18V5l12-2v13"/><circle cx="6" cy="18" r="3"/><circle cx="18" cy="16" r="3"/>
          </svg>
          <span>酷狗音乐登录（手机号验证码）</span>
        </div>
        <div class="dialog-body">
          <div class="login-tip">
            <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
              <circle cx="12" cy="12" r="10"/><line x1="12" y1="16" x2="12" y2="12"/><line x1="12" y1="8" x2="12" y2="8"/>
            </svg>
            <span>登录后可播放VIP歌曲，VIP有效期至 2026-04-28</span>
          </div>
          
          <!-- 登录状态 -->
          <div v-if="kugouLoggedIn" class="login-success">
            <svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="#4ade80" stroke-width="2">
              <path d="M22 11.08V12a10 10 0 1 1-5.93-9.14"/><polyline points="22 4 12 14.01 9 11.01"/>
            </svg>
            <div>
              <div class="success-title">已登录</div>
              <div class="success-info">账号: {{ kugouUserInfo.nickname }} (ID: {{ kugouUserInfo.userid }})</div>
            </div>
            <button class="btn-logout" @click="logoutKugou">退出登录</button>
          </div>
          
          <!-- 登录表单 -->
          <template v-else>
            <div class="form-item">
              <label>手机号</label>
              <input v-model="kugouMobile" placeholder="请输入手机号" />
            </div>
            <div class="form-item">
              <label>验证码</label>
              <div class="verify-code-row">
                <input v-model="kugouCode" placeholder="请输入验证码" @keydown.enter="loginKugou" />
                <button class="btn-send-code" @click="sendVerifyCode" :disabled="countdown > 0">
                  {{ countdown > 0 ? `${countdown}s` : '获取验证码' }}
                </button>
              </div>
            </div>
          </template>
        </div>
        <div class="dialog-footer">
          <button class="btn-cancel" @click="showKugouLoginDialog = false">关闭</button>
          <button v-if="!kugouLoggedIn" class="btn-confirm" @click="loginKugou" :disabled="!kugouMobile || !kugouCode || isLoggingIn">
            {{ isLoggingIn ? '登录中...' : '登录' }}
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onUnmounted, onMounted } from 'vue'
import { useLogStore } from '@/stores/log'
import { useMusicPlayerStore } from '@/stores/musicPlayer'
import { musicApi, MusicSearchResult, MusicFolder, MusicTrack } from '@/api'

const logStore = useLogStore()
const player = useMusicPlayerStore()

const progressRef = ref<HTMLElement>()

// 文件夹和曲目数据
const folders = ref<MusicFolder[]>([])
const tracks = ref<MusicTrack[]>([])
const currentFolderId = ref('default')

const searchQuery = ref('')

// 本地音量状态（用于 slider 绑定，因为 volume 是 computed 不能直接 v-model）
const localVolume = ref(player.volume)

// 监听 store 音量变化，同步本地状态
player.volume // 依赖追踪


// 在线搜索
const onlineKeyword = ref('')
const onlineResults = ref<(MusicSearchResult & { _loading?: boolean })[]>([])
const isSearchingOnline = ref(false)
const showOnlineResults = ref(false)
const hasSearched = ref(false)

// 对话框状态
const showCreateFolderDialog = ref(false)
const showRenameFolderDialog = ref(false)
const showDeleteFolderDialog = ref(false)

// 酷狗登录
const showKugouLoginDialog = ref(false)
const kugouMobile = ref('')
const kugouCode = ref('')
const kugouLoggedIn = ref(false)
const kugouUserInfo = ref<any>({})
const isLoggingIn = ref(false)
const countdown = ref(0)
const newFolderName = ref('')
const newFolderType = ref('DEFAULT')
const renameFolderName = ref('')
const folderToRename = ref<MusicFolder | null>(null)
const folderToDelete = ref<MusicFolder | null>(null)

// 拖拽状态
const draggedTrack = ref<MusicTrack | null>(null)

// 计算属性
const currentFolderName = computed(() => {
  const folder = folders.value.find(f => f.folderId === currentFolderId.value)
  return folder?.name || '未知'
})

const isPlaying = computed(() => player.isPlaying)
const isMuted = computed(() => player.isMuted)
const volume = computed(() => player.volume)
const currentTime = computed(() => player.currentTime)
const duration = computed(() => player.duration)
const playMode = computed(() => player.playMode)
const currentTrackId = computed(() => player.currentTrack?.trackId || '')

const currentTracks = computed(() => {
  return tracks.value.filter(t => t.folderId === currentFolderId.value)
})

const filteredTracks = computed(() => {
  if (!searchQuery.value.trim()) {
    return currentTracks.value
  }
  const q = searchQuery.value.toLowerCase()
  return currentTracks.value.filter(t => 
    t.name.toLowerCase().includes(q) || 
    (t.artist && t.artist.toLowerCase().includes(q))
  )
})

const currentTrack = computed(() => player.currentTrack)

const progressPercent = computed(() => player.progressPercent)

const playModeLabel = computed(() => {
  const map: Record<string, string> = { sequential: '顺序播放', loop: '列表循环', single: '单曲循环', shuffle: '随机播放' }
  return map[playMode.value]
})

const coverGradient = computed(() => {
  const name = currentTrack.value.name
  let hash = 0
  for (let i = 0; i < name.length; i++) hash = name.charCodeAt(i) + ((hash << 5) - hash)
  const h1 = Math.abs(hash % 360)
  const h2 = (h1 + 60) % 360
  return {
    background: `linear-gradient(135deg, hsl(${h1}, 70%, 40%), hsl(${h2}, 60%, 28%))`
  }
})

function getCoverStyle(name: string) {
  let hash = 0
  for (let i = 0; i < name.length; i++) hash = name.charCodeAt(i) + ((hash << 5) - hash)
  const h1 = Math.abs(hash % 360)
  const h2 = (h1 + 40) % 360
  return {
    background: `linear-gradient(135deg, hsl(${h1}, 65%, 45%), hsl(${h2}, 55%, 35%))`
  }
}

function formatTime(sec: number): string {
  if (!sec || isNaN(sec)) return '0:00'
  const m = Math.floor(sec / 60)
  const s = Math.floor(sec % 60)
  return m + ':' + s.toString().padStart(2, '0')
}

function getTrackCount(folderId: string): string {
  return tracks.value.filter(t => t.folderId === folderId).length.toString()
}

function getTrackIndex(trackId: string): number {
  return currentTracks.value.findIndex(t => t.trackId === trackId)
}

function isDefaultFolder(folder: MusicFolder): boolean {
  return ['default', 'local', 'dnd'].includes(folder.folderId)
}

// 加载数据
async function loadFolders() {
  try {
    const res = await musicApi.getFolders()
    if (res.data.code === 200 && res.data.data) {
      folders.value = res.data.data
    }
  } catch (e: any) {
    logStore.error('音乐管理', '加载文件夹失败: ' + e.message)
  }
}

async function loadTracks() {
  try {
    const res = await musicApi.getTracks()
    if (res.data.code === 200 && res.data.data) {
      tracks.value = res.data.data
      // 同步到播放器 store
      player.setPlaylist(tracks.value.map(t => ({ trackId: t.trackId, name: t.name, artist: t.artist || '未知', url: t.url })))
    }
  } catch (e: any) {
    logStore.error('音乐管理', '加载曲目失败: ' + e.message)
  }
}

function selectFolder(folderId: string) {
  currentFolderId.value = folderId
}

// 播放控制
function togglePlay() {
  if (!player.currentTrack.url) {
    logStore.warn('音乐播放器', '没有可播放的歌曲')
    return
  }
  player.togglePlay()
}

function onPlay() {
  player.isPlaying = true
}
function onPause() {
  player.isPlaying = false
}

function playTrack(track: MusicTrack) {
  logStore.info('音乐播放器', '加载: ' + track.name)
  player.loadAndPlay({ trackId: track.trackId, name: track.name, artist: track.artist || '未知', url: track.url, source: track.source })
}

function prevTrack() {
  player.prev()
}

function nextTrack() {
  player.next()
}

function onTimeUpdate() {
  // 由 store 管理
}

function onLoaded() {
  // 由 store 管理
}

function onTrackEnd() {
  // 由 store 管理
}

function onAudioError() {
  logStore.error('音乐播放器', '音频加载错误: ' + player.currentTrack.name)
}

function seek(e: MouseEvent) {
  const bar = progressRef.value
  if (!bar) return
  const rect = bar.getBoundingClientRect()
  const percent = Math.max(0, Math.min(1, (e.clientX - rect.left) / rect.width))
  player.seek(percent)
}

function changeVolume() {
  player.setVolume(localVolume.value)
}

function toggleMute() {
  player.toggleMute()
}

function cyclePlayMode() {
  player.cyclePlayMode()
  logStore.info('音乐播放器', '播放模式: ' + playModeLabel.value)
}

function toggleShuffle() {
  player.toggleShuffle()
  logStore.info('音乐播放器', '播放模式: ' + playModeLabel.value)
}

// 监听音量变化事件（来自其他组件的调整）
function onVolumeChanged(e: Event) {
  const detail = (e as CustomEvent).detail
  localVolume.value = detail.volume
}

// 曲目操作
async function removeTrack(trackId: string) {
  try {
    await musicApi.deleteTrack(trackId)
    const idx = tracks.value.findIndex(t => t.trackId === trackId)
    if (idx !== -1) tracks.value.splice(idx, 1)
    if (player.currentTrack.trackId === trackId) {
      // 同步 store 的播放列表
      const storeIdx = player.playlist.findIndex(t => t.trackId === trackId)
      if (storeIdx !== -1) player.removeTrack(storeIdx)
    }
    // 通知浮动播放器更新
    window.dispatchEvent(new CustomEvent('music-list-updated'))
    logStore.success('音乐管理', '已删除曲目')
  } catch (e: any) {
    logStore.error('音乐管理', '删除失败: ' + e.message)
  }
}

async function clearCurrentFolder() {
  const folderTracks = [...currentTracks.value]
  for (const track of folderTracks) {
    try {
      await musicApi.deleteTrack(track.trackId)
      const idx = tracks.value.findIndex(t => t.trackId === track.trackId)
      if (idx !== -1) tracks.value.splice(idx, 1)
      const storeIdx = player.playlist.findIndex(t => t.trackId === track.trackId)
      if (storeIdx !== -1) player.removeTrack(storeIdx)
    } catch (e) {
      // continue
    }
  }
  logStore.success('音乐管理', '已清空当前文件夹')
}

// 本地文件添加 - 先上传到服务器再保存
function addFiles(e: Event) {
  const input = e.target as HTMLInputElement
  const files = input.files
  if (!files) return

  const addPromises = Array.from(files).map(async (file) => {
    try {
      // 先上传文件到服务器
      const uploadRes = await musicApi.uploadMusicFile(file, currentFolderId.value)
      if (uploadRes.data.code !== 200 || !uploadRes.data.data?.url) {
        logStore.error('音乐管理', '文件上传失败: ' + (uploadRes.data.message || '未知错误'))
        return
      }

      // 获取音频时长
      const audio = new Audio()
      const url = uploadRes.data.data.url.startsWith('/api') ? uploadRes.data.data.url : `http://localhost:8080${uploadRes.data.data.url}`
      await new Promise<void>((resolve) => {
        audio.src = url
        audio.onloadedmetadata = () => resolve()
        audio.onerror = () => resolve()
        setTimeout(() => resolve(), 5000)
      })
      const dur = Math.round(audio.duration) || 0

      // 保存曲目到数据库
      const res = await musicApi.addTrack({
        name: uploadRes.data.data.name || file.name.replace(/\.[^.]+$/, ''),
        artist: '本地文件',
        url: uploadRes.data.data.url,
        folderId: currentFolderId.value,
        source: 'LOCAL',
        duration: dur
      })
      if (res.data.code === 200 && res.data.data) {
        tracks.value.push(res.data.data)
        // 同步到播放器 store
        player.addTrack({ trackId: res.data.data.trackId, name: res.data.data.name, artist: res.data.data.artist || '本地文件', url: res.data.data.url })
      }
    } catch (err) {
      console.error('添加失败:', err)
    }
  })

  Promise.all(addPromises).then(() => {
    logStore.success('音乐管理', `已添加 ${files.length} 首本地歌曲`)
    // 同步播放列表到 store
    player.setPlaylist(tracks.value.map(t => ({ trackId: t.trackId, name: t.name, artist: t.artist || '未知', url: t.url })))
    // 通知浮动播放器更新
    window.dispatchEvent(new CustomEvent('music-list-updated'))
  })

  input.value = ''
}

// 在线搜索
async function searchOnline() {
  const keyword = onlineKeyword.value.trim()
  if (!keyword) return

  isSearchingOnline.value = true
  hasSearched.value = true
  showOnlineResults.value = true

  try {
    const res = await musicApi.search(keyword)
    if (res.data.code === 200 && res.data.data) {
      onlineResults.value = res.data.data.map(s => ({ ...s, _loading: false }))
      logStore.info('音乐播放器', `在线搜索 "${keyword}" 找到 ${res.data.data.length} 首`)
    } else {
      onlineResults.value = []
    }
  } catch (e: any) {
    logStore.error('音乐播放器', '在线搜索失败: ' + e.message)
    onlineResults.value = []
  } finally {
    isSearchingOnline.value = false
  }
}

async function playOnline(song: MusicSearchResult & { _loading?: boolean }) {
  song._loading = true
  logStore.info('音乐播放器', '正在获取: ' + song.name + ' - ' + song.artist)

  try {
    // 传递 albumId 以支持 VIP 歌曲
    const res = await musicApi.getPlayUrl(song.hash, song.albumId)
    if (res.data.code === 200 && res.data.data?.url) {
      const url = res.data.data.url

      // 添加到数据库并播放
      const addRes = await musicApi.addOnlineTrack({
        name: song.name,
        artist: song.artist,
        url: url,
        folderId: currentFolderId.value,
        hash: song.hash,
        duration: song.duration
      })

      if (addRes.data.code === 200 && addRes.data.data) {
        const track = addRes.data.data
        tracks.value.push(track)
        // 同步到 store
        player.addTrack({ trackId: track.trackId, name: track.name, artist: track.artist || song.artist, url: track.url })
        playTrack(track)
        showOnlineResults.value = false
        logStore.success('音乐播放器', '开始播放: ' + song.name)
        // 通知浮动播放器更新播放列表
        window.dispatchEvent(new CustomEvent('music-list-updated'))
      }
    } else {
      logStore.error('音乐播放器', res.data.message || '无法获取播放地址')
    }
  } catch (e: any) {
    logStore.error('音乐播放器', '获取播放地址失败: ' + e.message)
  } finally {
    song._loading = false
  }
}

async function addOnlineToFolder(song: MusicSearchResult & { _loading?: boolean }, folderId: string) {
  song._loading = true
  logStore.info('音乐播放器', '添加到文件夹: ' + song.name)

  try {
    // 使用多音质API尝试获取播放地址（支持VIP）
    const res = await musicApi.getPlayUrlMulti(
      song.hash320 || undefined,
      song.hash128 || song.hash || undefined,
      song.sqhash || undefined,
      song.albumId || undefined
    )

    if (res.data.code === 200 && res.data.data?.url) {
      const addRes = await musicApi.addOnlineTrack({
        name: song.name,
        artist: song.artist,
        url: res.data.data.url,
        folderId: folderId,
        hash: song.hash,
        duration: song.duration
      })

      if (addRes.data.code === 200 && addRes.data.data) {
        const track = addRes.data.data
        tracks.value.push(track)
        // 同步到 store
        player.addTrack({ trackId: track.trackId, name: track.name, artist: track.artist || song.artist, url: track.url })
        logStore.success('音乐管理', '已添加到文件夹: ' + song.name)
        // 通知浮动播放器更新播放列表
        window.dispatchEvent(new CustomEvent('music-list-updated'))
      }
    } else {
      logStore.error('音乐管理', `无法获取播放地址，该歌曲可能需要VIP: ${song.name}`)
    }
  } catch (e: any) {
    logStore.error('音乐播放器', '添加失败: ' + e.message)
  } finally {
    song._loading = false
  }
}

// 文件夹操作
async function createFolder() {
  if (!newFolderName.value.trim()) {
    logStore.warn('音乐管理', '请输入文件夹名称')
    return
  }

  try {
    const res = await musicApi.createFolder({
      name: newFolderName.value.trim(),
      type: newFolderType.value
    })
    if (res.data.code === 200 && res.data.data) {
      folders.value.push(res.data.data)
      showCreateFolderDialog.value = false
      newFolderName.value = ''
      logStore.success('音乐管理', '已创建文件夹: ' + res.data.data.name)
    }
  } catch (e: any) {
    logStore.error('音乐管理', '创建失败: ' + e.message)
  }
}

// 酷狗登录
async function sendVerifyCode() {
  if (!kugouMobile.value || kugouMobile.value.length !== 11) {
    logStore.warn('酷狗登录', '请输入正确的手机号')
    return
  }
  
  try {
    const res = await musicApi.sendVerifyCode(kugouMobile.value)
    if (res.data.code === 200) {
      logStore.success('酷狗登录', '验证码已发送')
      countdown.value = 60
      const timer = setInterval(() => {
        countdown.value--
        if (countdown.value <= 0) clearInterval(timer)
      }, 1000)
    } else {
      logStore.error('酷狗登录', res.data.message || '发送失败')
    }
  } catch (e: any) {
    logStore.error('酷狗登录', '发送失败: ' + e.message)
  }
}

async function loginKugou() {
  if (!kugouMobile.value || !kugouCode.value) {
    logStore.warn('酷狗登录', '请输入手机号和验证码')
    return
  }
  
  isLoggingIn.value = true
  try {
    const res = await musicApi.loginWithCode(kugouMobile.value, kugouCode.value)
    if (res.data.code === 200 && res.data.data.loggedIn) {
      kugouLoggedIn.value = true
      kugouUserInfo.value = res.data.data
      logStore.success('酷狗登录', '登录成功: ' + res.data.data.nickname)
      showKugouLoginDialog.value = false
    } else {
      logStore.error('酷狗登录', res.data.message || '登录失败')
    }
  } catch (e: any) {
    logStore.error('酷狗登录', '登录失败: ' + e.message)
  } finally {
    isLoggingIn.value = false
  }
}

async function logoutKugou() {
  kugouLoggedIn.value = false
  kugouUserInfo.value = {}
  logStore.info('酷狗登录', '已退出登录')
}

async function checkKugouLogin() {
  try {
    const res = await musicApi.getLoginStatus()
    if (res.data.code === 200 && res.data.data.loggedIn) {
      kugouLoggedIn.value = true
      kugouUserInfo.value = res.data.data
    }
  } catch (e) {
    // ignore
  }
}

function showRenameDialog(folder: MusicFolder) {
  folderToRename.value = folder
  renameFolderName.value = folder.name
  showRenameFolderDialog.value = true
}

async function renameFolder() {
  if (!folderToRename.value || !renameFolderName.value.trim()) return

  try {
    const res = await musicApi.updateFolder(folderToRename.value.folderId, renameFolderName.value.trim())
    if (res.data.code === 200 && res.data.data) {
      const idx = folders.value.findIndex(f => f.folderId === folderToRename.value!.folderId)
      if (idx !== -1) {
        folders.value[idx] = res.data.data
      }
      showRenameFolderDialog.value = false
      logStore.success('音乐管理', '已重命名文件夹')
    }
  } catch (e: any) {
    logStore.error('音乐管理', '重命名失败: ' + e.message)
  }
}

function confirmDeleteFolder(folder: MusicFolder) {
  folderToDelete.value = folder
  showDeleteFolderDialog.value = true
}

async function deleteFolder() {
  if (!folderToDelete.value) return

  try {
    await musicApi.deleteFolder(folderToDelete.value.folderId)
    folders.value = folders.value.filter(f => f.folderId !== folderToDelete.value!.folderId)
    tracks.value = tracks.value.filter(t => t.folderId !== folderToDelete.value!.folderId)

    if (currentFolderId.value === folderToDelete.value.folderId) {
      currentFolderId.value = 'default'
    }

    showDeleteFolderDialog.value = false
    logStore.success('音乐管理', '已删除文件夹')
  } catch (e: any) {
    logStore.error('音乐管理', '删除失败: ' + e.message)
  }
}

// 拖拽功能
function handleDragStart(e: DragEvent, track: MusicTrack) {
  draggedTrack.value = track
  if (e.dataTransfer) {
    e.dataTransfer.effectAllowed = 'move'
  }
}

function handleDragEnd() {
  draggedTrack.value = null
}

async function handleFolderDrop(e: DragEvent, targetFolderId: string) {
  if (!draggedTrack.value) return

  const track = draggedTrack.value
  if (track.folderId === targetFolderId) return

  try {
    const res = await musicApi.moveTrack(track.trackId, targetFolderId)
    if (res.data.code === 200) {
      // 更新本地数据
      const trackIdx = tracks.value.findIndex(t => t.trackId === track.trackId)
      if (trackIdx !== -1) {
        tracks.value[trackIdx].folderId = targetFolderId
      }
      logStore.success('音乐管理', `已将 "${track.name}" 移动到目标文件夹`)
    }
  } catch (e: any) {
    logStore.error('音乐管理', '移动失败: ' + e.message)
  }

  draggedTrack.value = null
}

  // 键盘快捷键
function onKeyDown(e: KeyboardEvent) {
  if (e.target instanceof HTMLInputElement) return
  switch (e.code) {
    case 'Space':
      e.preventDefault()
      togglePlay()
      break
    case 'ArrowLeft':
      if (player.currentTrack.url && player.duration > 0) player.seek(Math.max(0, (player.currentTime - 5) / player.duration))
      break
    case 'ArrowRight':
      if (player.currentTrack.url && player.duration > 0) player.seek(Math.min(1, (player.currentTime + 5) / player.duration))
      break
    case 'ArrowUp':
      e.preventDefault()
      player.setVolume(Math.min(1, volume.value + 0.05))
      break
    case 'ArrowDown':
      e.preventDefault()
      player.setVolume(Math.max(0, volume.value - 0.05))
      break
  }
}

function onDocumentClick(e: MouseEvent) {
  const target = e.target as HTMLElement
  if (!target.closest('.online-search')) {
    showOnlineResults.value = false
  }
}

onMounted(async () => {
  await loadFolders()
  await loadTracks()
  await checkKugouLogin()
  // 初始化音频并同步播放列表
  player.initAudio()
  player.setPlaylist(tracks.value.map(t => ({ trackId: t.trackId, name: t.name, artist: t.artist || '未知', url: t.url })))
  window.addEventListener('keydown', onKeyDown)
  document.addEventListener('click', onDocumentClick)
  window.addEventListener('music-volume-changed', onVolumeChanged)
  logStore.info('音乐播放器', '音乐管理模块已加载')
})

onUnmounted(() => {
  window.removeEventListener('keydown', onKeyDown)
  document.removeEventListener('click', onDocumentClick)
  window.removeEventListener('music-volume-changed', onVolumeChanged)
})
</script>

<style scoped>
.music-view {
  height: 100%;
  display: flex;
  flex-direction: column;
  background: var(--bg-primary);
  overflow: hidden;
}

/* 顶部栏 */
.music-topbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 12px 20px;
  border-bottom: 1px solid var(--border-primary);
  background: var(--bg-card);
  flex-shrink: 0;
}

.topbar-left {
  display: flex;
  align-items: center;
  gap: 10px;
}

.topbar-icon {
  width: 32px;
  height: 32px;
  border-radius: 10px;
  background: linear-gradient(135deg, #f472b6, #a78bfa, #60a5fa);
  display: flex;
  align-items: center;
  justify-content: center;
  color: white;
}

.topbar-left h2 {
  font-size: 16px;
  font-weight: 700;
  background: linear-gradient(90deg, #f472b6, #a78bfa, #60a5fa);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
  background-clip: text;
  margin: 0;
}

.topbar-right {
  display: flex;
  align-items: center;
  gap: 12px;
}

/* 搜索框 */
.search-box {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 6px 12px;
  border: 1px solid var(--border-primary);
  border-radius: 8px;
  background: var(--bg-input);
  color: var(--text-muted);
  transition: border 0.2s;
}

.search-box:focus-within {
  border-color: var(--accent);
}

.search-box input {
  border: none;
  background: transparent;
  color: var(--text-primary);
  font-size: 13px;
  outline: none;
  width: 140px;
}

.search-box input::placeholder {
  color: var(--text-muted);
}

.search-box.online { width: 200px; }
.search-box.online.active {
  border-color: var(--accent);
  box-shadow: 0 0 0 2px rgba(167, 139, 250, 0.15);
}
.search-box.online input { width: 160px; }
.search-box.local { width: 120px; }
.search-box.local input { width: 90px; }

.add-btn {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 6px 14px;
  border: 1px dashed var(--border-primary);
  border-radius: 8px;
  color: var(--text-secondary);
  font-size: 13px;
  cursor: pointer;
  transition: all 0.2s;
}

.add-btn:hover {
  border-color: var(--accent);
  color: var(--accent);
  background: var(--accent-bg);
}

.kugou-login-btn {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 6px 14px;
  background: linear-gradient(135deg, #1a1a2e, #2d2d44);
  border: 1px solid #a78bfa;
  border-radius: 8px;
  color: #a78bfa;
  font-size: 13px;
  cursor: pointer;
  transition: all 0.2s;
}

.kugou-login-btn:hover {
  background: linear-gradient(135deg, #2d2d44, #3d3d5c);
  border-color: #c4b5fd;
  color: #c4b5fd;
}

.verify-code-row {
  display: flex;
  gap: 8px;
}

.verify-code-row input {
  flex: 1;
}

.btn-send-code {
  padding: 8px 12px;
  background: var(--accent);
  border: none;
  border-radius: 8px;
  color: white;
  font-size: 13px;
  cursor: pointer;
  white-space: nowrap;
}

.btn-send-code:disabled {
  background: var(--text-muted);
  cursor: not-allowed;
}

.login-success {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 16px;
  background: rgba(74, 222, 128, 0.1);
  border: 1px solid rgba(74, 222, 128, 0.3);
  border-radius: 10px;
  margin-bottom: 16px;
}

.login-success .success-title {
  font-size: 16px;
  font-weight: 600;
  color: #4ade80;
}

.login-success .success-info {
  font-size: 13px;
  color: var(--text-secondary);
}

.btn-logout {
  margin-left: auto;
  padding: 8px 16px;
  background: transparent;
  border: 1px solid var(--danger);
  border-radius: 8px;
  color: var(--danger);
  font-size: 13px;
  cursor: pointer;
}

.btn-logout:hover {
  background: var(--danger);
  color: white;
}

/* 内容区 */
.music-content {
  flex: 1;
  display: flex;
  overflow: hidden;
}

/* 左侧文件夹 */
.music-sidebar {
  width: 220px;
  border-right: 1px solid var(--border-primary);
  display: flex;
  flex-direction: column;
  flex-shrink: 0;
  background: var(--bg-secondary);
}

.sidebar-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 12px 16px;
  font-size: 13px;
  font-weight: 600;
  color: var(--text-secondary);
  border-bottom: 1px solid var(--border-primary);
}

.add-folder-btn {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 22px;
  height: 22px;
  border: none;
  border-radius: 6px;
  background: transparent;
  color: var(--text-muted);
  cursor: pointer;
  transition: all 0.15s;
}

.add-folder-btn:hover {
  background: var(--accent-bg);
  color: var(--accent);
}

.folder-list {
  flex: 1;
  overflow-y: auto;
  padding: 8px 0;
}

.folder-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 16px;
  cursor: pointer;
  transition: background 0.1s;
}

.folder-item:hover {
  background: var(--bg-card-hover);
}

.folder-item.active {
  background: var(--accent-bg);
}

.folder-icon {
  width: 28px;
  height: 28px;
  border-radius: 8px;
  background: linear-gradient(135deg, #f472b6, #a78bfa);
  display: flex;
  align-items: center;
  justify-content: center;
  color: white;
  flex-shrink: 0;
}

.folder-name {
  flex: 1;
  font-size: 13px;
  color: var(--text-primary);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.folder-item.active .folder-name {
  color: var(--accent);
  font-weight: 600;
}

.folder-count {
  font-size: 11px;
  color: var(--text-muted);
  background: var(--bg-card);
  padding: 2px 6px;
  border-radius: 10px;
}

.folder-actions {
  display: flex;
  gap: 4px;
  opacity: 0;
  transition: opacity 0.15s;
}

.folder-item:hover .folder-actions {
  opacity: 1;
}

.folder-actions button {
  width: 20px;
  height: 20px;
  border: none;
  border-radius: 4px;
  background: transparent;
  color: var(--text-muted);
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: all 0.15s;
}

.folder-actions button:hover {
  background: var(--bg-card-hover);
  color: var(--text-primary);
}

/* 中间播放列表 */
.music-playlist {
  width: 320px;
  border-right: 1px solid var(--border-primary);
  display: flex;
  flex-direction: column;
  flex-shrink: 0;
  background: var(--bg-secondary);
}

.playlist-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 12px 16px;
  font-size: 13px;
  font-weight: 600;
  color: var(--text-secondary);
  border-bottom: 1px solid var(--border-primary);
}

.clear-btn {
  display: flex;
  align-items: center;
  gap: 4px;
  padding: 4px 8px;
  border: none;
  border-radius: 6px;
  background: transparent;
  color: var(--text-muted);
  font-size: 11px;
  cursor: pointer;
  transition: all 0.15s;
}

.clear-btn:hover {
  background: rgba(247, 118, 142, 0.1);
  color: var(--danger);
}

.playlist-list {
  flex: 1;
  overflow-y: auto;
  padding: 4px 0;
}

.pl-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 8px 16px;
  cursor: pointer;
  transition: background 0.1s;
}

.pl-item:hover {
  background: var(--bg-card-hover);
}

.pl-item.active {
  background: var(--accent-bg);
}

.pl-item-index {
  width: 22px;
  text-align: center;
  flex-shrink: 0;
}

.pl-num {
  font-size: 12px;
  color: var(--text-muted);
  font-family: 'Courier New', monospace;
}

.pl-item.active .pl-num {
  color: var(--accent);
}

.eq-bars {
  display: inline-flex;
  align-items: flex-end;
  gap: 1.5px;
  height: 14px;
}

.eq-bars .bar {
  width: 2.5px;
  background: var(--accent);
  border-radius: 1px;
  animation: eqBar 0.8s ease-in-out infinite;
}

.eq-bars .bar:nth-child(1) { height: 6px; animation-delay: 0s; }
.eq-bars .bar:nth-child(2) { height: 10px; animation-delay: 0.2s; }
.eq-bars .bar:nth-child(3) { height: 4px; animation-delay: 0.4s; }

@keyframes eqBar {
  0%, 100% { transform: scaleY(0.4); }
  50% { transform: scaleY(1); }
}

.pl-item-cover {
  width: 36px;
  height: 36px;
  border-radius: 8px;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.pl-item-info {
  flex: 1;
  min-width: 0;
}

.pl-item-name {
  font-size: 13px;
  font-weight: 500;
  color: var(--text-primary);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.pl-item.active .pl-item-name {
  color: var(--accent);
}

.pl-item-artist {
  font-size: 11px;
  color: var(--text-muted);
  margin-top: 2px;
}

.pl-item-source {
  flex-shrink: 0;
}

.source-tag {
  font-size: 10px;
  padding: 2px 6px;
  border-radius: 4px;
  background: var(--bg-card);
  color: var(--text-muted);
}

.source-tag.online {
  background: rgba(96, 165, 250, 0.15);
  color: #60a5fa;
}

.source-tag.local {
  background: rgba(167, 139, 250, 0.15);
  color: #a78bfa;
}

.pl-item-remove {
  width: 22px;
  height: 22px;
  border: none;
  border-radius: 4px;
  background: transparent;
  color: var(--text-muted);
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  opacity: 0;
  transition: all 0.15s;
  flex-shrink: 0;
}

.pl-item:hover .pl-item-remove { opacity: 1; }
.pl-item-remove:hover { background: rgba(247, 118, 142, 0.1); color: var(--danger); }

/* 右侧主区域 */
.music-main {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 40px;
  gap: 28px;
}

.now-playing {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 20px;
}

.now-cover {
  width: 180px;
  height: 180px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: 0 8px 40px rgba(0, 0, 0, 0.3);
  transition: box-shadow 0.3s;
  position: relative;
}

.now-cover.spinning {
  animation: spin 8s linear infinite;
  box-shadow: 0 8px 48px rgba(167, 139, 250, 0.3);
}

@keyframes spin { to { transform: rotate(360deg); } }

.cover-inner {
  width: 140px;
  height: 140px;
  border-radius: 50%;
  background: rgba(0, 0, 0, 0.2);
  display: flex;
  align-items: center;
  justify-content: center;
}

.cover-hole {
  position: absolute;
  width: 20px;
  height: 20px;
  border-radius: 50%;
  background: var(--bg-primary);
  border: 3px solid rgba(255, 255, 255, 0.08);
}

.now-info {
  text-align: center;
}

.now-title {
  font-size: 20px;
  font-weight: 700;
  color: var(--text-primary);
  margin-bottom: 4px;
}

.now-artist {
  font-size: 13px;
  color: var(--text-muted);
  margin-bottom: 8px;
}

.now-status {
  font-size: 12px;
  color: var(--success);
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
}

.status-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: var(--success);
  animation: pulse 1.5s ease-in-out infinite;
}

@keyframes pulse {
  0%, 100% { opacity: 1; }
  50% { opacity: 0.4; }
}

.now-status.paused { color: var(--text-muted); }
.now-status.idle { color: var(--text-dim); }

/* 进度条 */
.progress-area {
  width: 100%;
  max-width: 420px;
}

.progress-bar-wrap {
  position: relative;
  padding: 8px 0;
  cursor: pointer;
}

.progress-bg {
  position: relative;
  height: 5px;
  background: var(--border-primary);
  border-radius: 3px;
  overflow: visible;
}

.progress-fill {
  height: 100%;
  background: linear-gradient(90deg, #f472b6, #a78bfa, #60a5fa);
  border-radius: 3px;
  transition: width 0.1s linear;
}

.progress-thumb {
  width: 14px;
  height: 14px;
  border-radius: 50%;
  background: white;
  position: absolute;
  top: 50%;
  transform: translate(-50%, -50%);
  box-shadow: 0 0 8px rgba(167, 139, 250, 0.5);
  opacity: 0;
  transition: opacity 0.2s;
}

.progress-bar-wrap:hover .progress-thumb { opacity: 1; }

.progress-times {
  display: flex;
  justify-content: space-between;
  font-size: 11px;
  color: var(--text-muted);
  font-family: 'Courier New', monospace;
  margin-top: 2px;
}

/* 控制按钮 */
.controls {
  display: flex;
  align-items: center;
  gap: 20px;
}

.ctrl-btn {
  width: 40px;
  height: 40px;
  border: none;
  border-radius: 50%;
  background: transparent;
  color: var(--text-muted);
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: all 0.2s;
}

.ctrl-btn:hover {
  background: var(--bg-card-hover);
  color: var(--text-primary);
}

.ctrl-btn.active {
  color: var(--accent);
}

.play-main {
  width: 56px;
  height: 56px;
  background: linear-gradient(135deg, #f472b6, #a78bfa);
  color: white !important;
  box-shadow: 0 4px 20px rgba(167, 139, 250, 0.35);
}

.play-main:hover {
  transform: scale(1.08);
  box-shadow: 0 6px 28px rgba(167, 139, 250, 0.45);
}

/* 音量 */
.volume-area {
  display: flex;
  align-items: center;
  gap: 10px;
}

.vol-btn {
  width: 32px;
  height: 32px;
  border: none;
  border-radius: 8px;
  background: transparent;
  color: var(--text-muted);
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: color 0.15s;
}

.vol-btn:hover { color: var(--text-primary); }

.vol-slider {
  width: 120px;
  height: 4px;
  appearance: none;
  background: var(--border-primary);
  border-radius: 2px;
  outline: none;
  cursor: pointer;
}

.vol-slider::-webkit-slider-thumb {
  appearance: none;
  width: 12px;
  height: 12px;
  border-radius: 50%;
  background: var(--accent);
  cursor: pointer;
}

.vol-label {
  font-size: 11px;
  color: var(--text-muted);
  font-family: 'Courier New', monospace;
  min-width: 32px;
  text-align: center;
}

/* 空状态 */
.empty-state {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 8px;
  padding: 40px;
}

.empty-state p {
  font-size: 14px;
  color: var(--text-muted);
  margin: 0;
}

.empty-hint {
  font-size: 12px !important;
  color: var(--text-dim) !important;
}

/* 滚动条 */
.playlist-list::-webkit-scrollbar, .folder-list::-webkit-scrollbar { width: 4px; }
.playlist-list::-webkit-scrollbar-track, .folder-list::-webkit-scrollbar-track { background: transparent; }
.playlist-list::-webkit-scrollbar-thumb, .folder-list::-webkit-scrollbar-thumb { background: var(--border-primary); border-radius: 2px; }

/* 在线搜索下拉 */
.online-search {
  position: relative;
}

.online-dropdown {
  position: absolute;
  top: 100%;
  left: 0;
  right: 0;
  margin-top: 6px;
  background: var(--bg-card);
  border: 1px solid var(--border-primary);
  border-radius: 12px;
  box-shadow: 0 12px 40px rgba(0, 0, 0, 0.4);
  z-index: 100;
  overflow: hidden;
  max-height: 400px;
  display: flex;
  flex-direction: column;
}

.dropdown-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 10px 14px;
  font-size: 11px;
  color: var(--text-muted);
  border-bottom: 1px solid var(--border-primary);
  flex-shrink: 0;
}

.dropdown-header button {
  display: flex;
  background: none;
  border: none;
  color: var(--text-muted);
  cursor: pointer;
  padding: 2px;
  border-radius: 4px;
  transition: all 0.15s;
}

.dropdown-header button:hover {
  background: var(--bg-card-hover);
  color: var(--text-primary);
}

.dropdown-list {
  flex: 1;
  overflow-y: auto;
}

.dropdown-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 8px 14px;
  cursor: pointer;
  transition: background 0.1s;
}

.dropdown-item:hover {
  background: var(--bg-card-hover);
}

.dropdown-item.loading {
  opacity: 0.5;
  pointer-events: none;
}

.di-index {
  width: 22px;
  text-align: center;
  font-size: 11px;
  color: var(--text-muted);
  font-family: 'Courier New', monospace;
  flex-shrink: 0;
}

.di-info {
  flex: 1;
  min-width: 0;
}

.di-name {
  font-size: 13px;
  font-weight: 500;
  color: var(--text-primary);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  display: flex;
  align-items: center;
  gap: 6px;
}

.vip-badge {
  display: inline-block;
  padding: 1px 6px;
  font-size: 10px;
  font-weight: 600;
  color: #fff;
  background: linear-gradient(135deg, #f59e0b 0%, #d97706 100%);
  border-radius: 3px;
  flex-shrink: 0;
}

.quality-badge {
  display: inline-block;
  padding: 1px 6px;
  font-size: 10px;
  font-weight: 600;
  color: #10b981;
  background: rgba(16, 185, 129, 0.15);
  border-radius: 3px;
  flex-shrink: 0;
}

.di-artist {
  font-size: 11px;
  color: var(--text-muted);
  margin-top: 2px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.di-duration {
  font-size: 11px;
  color: var(--text-muted);
  font-family: 'Courier New', monospace;
  flex-shrink: 0;
}

.di-add {
  width: 26px;
  height: 26px;
  border: none;
  border-radius: 6px;
  background: transparent;
  color: var(--text-muted);
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  opacity: 0;
  transition: all 0.15s;
  flex-shrink: 0;
}

.dropdown-item:hover .di-add {
  opacity: 1;
}

.di-add:hover {
  background: var(--accent-bg);
  color: var(--accent);
}

.dropdown-empty {
  padding: 30px;
  text-align: center;
  font-size: 13px;
  color: var(--text-muted);
}

.dropdown-list::-webkit-scrollbar { width: 4px; }
.dropdown-list::-webkit-scrollbar-track { background: transparent; }
.dropdown-list::-webkit-scrollbar-thumb { background: var(--border-primary); border-radius: 2px; }

.search-spin {
  display: flex;
  align-items: center;
  background: none;
  border: none;
  color: var(--accent);
  cursor: default;
  padding: 0;
}

.search-spin .spin {
  animation: spin 1s linear infinite;
}

.search-clear {
  display: flex;
  align-items: center;
  background: none;
  border: none;
  color: var(--text-muted);
  cursor: pointer;
  padding: 0;
  transition: color 0.15s;
}

.search-clear:hover {
  color: var(--text-primary);
}

/* 对话框样式 */
.dialog-overlay {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: rgba(0, 0, 0, 0.5);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 1000;
}

.dialog {
  background: var(--bg-card);
  border: 1px solid var(--border-primary);
  border-radius: 16px;
  width: 400px;
  max-width: 90%;
  box-shadow: 0 16px 48px rgba(0, 0, 0, 0.4);
}

.dialog-header {
  padding: 16px 20px;
  font-size: 15px;
  font-weight: 600;
  color: var(--text-primary);
  border-bottom: 1px solid var(--border-primary);
}

.dialog-body {
  padding: 20px;
}

.form-item {
  margin-bottom: 16px;
}

.form-item:last-child {
  margin-bottom: 0;
}

.form-item label {
  display: block;
  font-size: 12px;
  color: var(--text-muted);
  margin-bottom: 6px;
}

.form-item input,
.form-item select {
  width: 100%;
  padding: 8px 12px;
  border: 1px solid var(--border-primary);
  border-radius: 8px;
  background: var(--bg-input);
  color: var(--text-primary);
  font-size: 13px;
  outline: none;
}

.form-item input:focus,
.form-item select:focus {
  border-color: var(--accent);
}

.dialog-body p {
  font-size: 14px;
  color: var(--text-primary);
  margin: 0 0 8px 0;
}

.dialog-body .warning {
  font-size: 12px;
  color: var(--danger);
}

.dialog-footer {
  padding: 16px 20px;
  display: flex;
  justify-content: flex-end;
  gap: 10px;
  border-top: 1px solid var(--border-primary);
}

.btn-cancel,
.btn-confirm,
.btn-danger {
  padding: 8px 16px;
  border-radius: 8px;
  font-size: 13px;
  cursor: pointer;
  transition: all 0.15s;
}

.btn-cancel {
  background: transparent;
  border: 1px solid var(--border-primary);
  color: var(--text-muted);
}

.btn-cancel:hover {
  background: var(--bg-card-hover);
  color: var(--text-primary);
}

.btn-confirm {
  background: var(--accent);
  border: none;
  color: white;
}

.btn-confirm:hover {
  background: #9333ea;
}

.btn-danger {
  background: var(--danger);
  border: none;
  color: white;
}

.btn-danger:hover {
  background: #dc2626;
}

/* ==================== 登录弹窗 ==================== */
.login-dialog {
  width: 460px;
}

.login-dialog .dialog-header {
  display: flex;
  align-items: center;
  gap: 8px;
}

.login-tip {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 13px;
  color: var(--text-secondary);
  margin: 0 0 16px 0 !important;
  padding: 8px 12px;
  background: rgba(167, 139, 250, 0.08);
  border-radius: 8px;
  border-left: 3px solid var(--accent);
}

.login-tip svg {
  flex-shrink: 0;
  color: var(--accent);
}

.login-steps {
  background: rgba(255, 255, 255, 0.03);
  border: 1px solid var(--border-primary);
  border-radius: 10px;
  padding: 14px;
  margin-bottom: 16px;
}

.login-steps p {
  margin: 0 0 8px 0;
  font-size: 13px;
  color: var(--text-secondary);
}

.login-steps p:last-child {
  margin-bottom: 0;
}

.btn-open-scan {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  width: 100%;
  padding: 12px 16px;
  background: linear-gradient(135deg, #1a1a2e, #2d2d44);
  color: #a78bfa;
  border: 1px solid #a78bfa;
  border-radius: 10px;
  font-size: 14px;
  font-weight: 500;
  text-decoration: none;
  cursor: pointer;
  transition: all 0.2s;
  margin-bottom: 16px;
}

.btn-open-scan:hover {
  background: linear-gradient(135deg, #2d2d44, #3d3d5c);
  border-color: #c4b5fd;
  color: #c4b5fd;
}

.qr-divider {
  display: flex;
  align-items: center;
  gap: 12px;
  margin: 16px 0;
  color: var(--text-muted);
  font-size: 12px;
}

.qr-divider::before,
.qr-divider::after {
  content: '';
  flex: 1;
  height: 1px;
  background: var(--border-primary);
}

.steps-title {
  font-size: 12px;
  font-weight: 600;
  color: var(--text-muted);
  text-transform: uppercase;
  letter-spacing: 0.05em;
  margin-bottom: 12px;
}

.step-item {
  display: flex;
  align-items: flex-start;
  gap: 10px;
  margin-bottom: 10px;
  font-size: 13px;
  color: var(--text-secondary);
  line-height: 1.5;
}

.step-item:last-child {
  margin-bottom: 0;
}

.step-num {
  flex-shrink: 0;
  width: 20px;
  height: 20px;
  border-radius: 50%;
  background: var(--accent);
  color: white;
  font-size: 11px;
  font-weight: 700;
  display: flex;
  align-items: center;
  justify-content: center;
  margin-top: 1px;
}

.step-content {
  flex: 1;
}

.step-link {
  color: var(--accent);
  text-decoration: none;
}
.step-link:hover {
  text-decoration: underline;
}

.step-tag {
  display: inline-block;
  padding: 1px 6px;
  border-radius: 4px;
  background: rgba(167, 139, 250, 0.12);
  border: 1px solid rgba(167, 139, 250, 0.25);
  color: var(--accent);
  font-size: 11px;
  font-family: monospace;
  white-space: nowrap;
}

kbd {
  display: inline-block;
  padding: 1px 6px;
  border-radius: 4px;
  background: rgba(255, 255, 255, 0.08);
  border: 1px solid rgba(255, 255, 255, 0.15);
  color: var(--text-primary);
  font-size: 11px;
  font-family: monospace;
}

.token-input {
  width: 100%;
  padding: 8px 12px;
  border: 1px solid var(--border-primary);
  border-radius: 8px;
  background: var(--bg-input);
  color: var(--text-primary);
  font-size: 12px;
  font-family: monospace;
  outline: none;
  box-sizing: border-box;
}
.token-input:focus {
  border-color: var(--accent);
}

.btn-confirm:disabled {
  opacity: 0.4;
  cursor: not-allowed;
}

.btn-confirm {
  display: flex;
  align-items: center;
  gap: 6px;
}

/* ==================== 响应式 ==================== */
@media (max-width: 768px) {
  .music-topbar {
    padding: 10px 14px;
    flex-wrap: wrap;
    gap: 10px;
  }
  
  .topbar-left h2 {
    font-size: 14px;
  }
  
  .topbar-right {
    width: 100%;
    justify-content: flex-end;
  }
  
  .search-box input {
    width: 100px;
  }
  
  .music-content {
    flex-direction: column;
  }
  
  .sidebar-panel {
    width: 100%;
    max-height: 200px;
    border-right: none;
    border-bottom: 1px solid var(--border-primary);
  }
  
  .folder-list {
    display: flex;
    flex-wrap: wrap;
    gap: 6px;
    padding: 10px;
  }
  
  .folder-item {
    padding: 6px 12px;
    font-size: 12px;
  }
  
  .track-list {
    padding: 10px;
  }
  
  .track-item {
    padding: 10px 8px;
    gap: 10px;
  }
  
  .track-info {
    min-width: 0;
  }
  
  .track-name {
    font-size: 13px;
  }
  
  .track-artist {
    font-size: 11px;
  }
  
  .track-actions {
    gap: 4px;
  }
  
  .action-btn {
    width: 32px;
    height: 32px;
  }
  
  .online-search-results {
    max-height: 250px;
  }
  
  .online-track-item {
    padding: 10px;
    flex-direction: column;
    align-items: flex-start;
    gap: 8px;
  }
  
  .vip-login-card,
  .online-search-card {
    padding: 14px;
  }
  
  .token-input {
    font-size: 14px;
  }
}
</style>