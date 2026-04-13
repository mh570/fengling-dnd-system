<template>
  <Teleport to="body">
    <div
      v-show="isVisible"
      class="music-player"
      :class="{ 'is-mini': isMini, 'is-compact': isCompact }"
      :style="{ left: posX + 'px', top: posY + 'px' }"
    >
      <!-- 拖拽标题栏 -->
      <div class="player-header" @mousedown.prevent="startDrag" @dblclick="toggleCompact">
        <div class="header-left">
          <div class="app-icon">
            <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
              <path d="M9 18V5l12-2v13"/><circle cx="6" cy="18" r="3"/><circle cx="18" cy="16" r="3"/>
            </svg>
          </div>
          <span class="app-title">音乐播放</span>
        </div>
        <div class="header-actions">
          <button class="header-btn" @click.stop="isCompact = !isCompact" title="紧凑模式">
            <svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><rect x="4" y="4" width="16" height="16" rx="2"/><line x1="4" y1="12" x2="20" y2="12"/></svg>
          </button>
          <button class="header-btn minimize" @click.stop="isMini = true" title="最小化">
            <svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><line x1="5" y1="12" x2="19" y2="12"/></svg>
          </button>
          <button class="header-btn close" @click.stop="isVisible = false" title="关闭">
            <svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><line x1="18" y1="6" x2="6" y2="18"/><line x1="6" y1="6" x2="18" y2="18"/></svg>
          </button>
        </div>
      </div>

      <!-- 毛玻璃主体 -->
      <div class="player-body" v-if="!isMini">
        <!-- 歌曲信息 + 封面 -->
        <div class="song-section">
          <div class="cover-wrapper" :class="{ 'playing': isPlaying }">
            <div class="cover-disc">
              <div class="cover-art" :style="coverGradient">
                <svg v-if="!currentTrack.url" width="28" height="28" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5" style="opacity:0.4">
                  <circle cx="12" cy="12" r="10"/><circle cx="12" cy="12" r="3"/>
                </svg>
              </div>
              <div class="cover-hole"></div>
            </div>
          </div>
          <div class="song-meta">
            <div class="song-name">{{ currentTrack.name }}</div>
            <div class="song-artist">{{ currentTrack.artist }}</div>
            <div class="song-status">
              <span v-if="isPlaying" class="status-playing">
                <span class="bar"></span><span class="bar"></span><span class="bar"></span>
              </span>
              <span v-else class="status-paused">已暂停</span>
            </div>
          </div>
        </div>

        <!-- 进度条 -->
        <div class="progress-section" v-if="!isCompact">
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
        <div class="controls-section" v-if="!isCompact">
          <div class="controls-row">
            <button class="ctrl-btn" @click="toggleShuffle" :class="{ active: playMode === 'shuffle' }" title="随机播放">
              <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><polyline points="16 3 21 3 21 8"/><line x1="4" y1="20" x2="21" y2="3"/><polyline points="21 16 21 21 16 21"/><line x1="15" y1="15" x2="21" y2="21"/><line x1="4" y1="4" x2="9" y2="9"/></svg>
            </button>
            <button class="ctrl-btn" @click="prevTrack" title="上一首">
              <svg width="16" height="16" viewBox="0 0 24 24" fill="currentColor"><path d="M6 6h2v12H6zm3.5 6l8.5 6V6z"/></svg>
            </button>
            <button class="ctrl-btn play-btn" @click="togglePlay" :title="isPlaying ? '暂停' : '播放'">
              <svg v-if="!isPlaying" width="22" height="22" viewBox="0 0 24 24" fill="currentColor"><path d="M8 5v14l11-7z"/></svg>
              <svg v-else width="22" height="22" viewBox="0 0 24 24" fill="currentColor"><path d="M6 19h4V5H6v14zm8-14v14h4V5h-4z"/></svg>
            </button>
            <button class="ctrl-btn" @click="nextTrack" title="下一首">
              <svg width="16" height="16" viewBox="0 0 24 24" fill="currentColor"><path d="M6 18l8.5-6L6 6v12zM16 6v12h2V6h-2z"/></svg>
            </button>
            <button class="ctrl-btn" @click="cyclePlayMode" :class="{ active: playMode !== 'sequential' }" :title="playModeLabel" ref="modeBtnRef">
              <svg v-if="playMode === 'sequential'" width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><polyline points="17 1 21 5 17 9"/><path d="M3 11V9a4 4 0 0 1 4-4h14"/><polyline points="7 23 3 19 7 15"/><path d="M21 13v2a4 4 0 0 1-4 4H3"/></svg>
              <svg v-else-if="playMode === 'loop'" width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><polyline points="17 1 21 5 17 9"/><path d="M3 11V9a4 4 0 0 1 4-4h14"/><polyline points="7 23 3 19 7 15"/><path d="M21 13v2a4 4 0 0 1-4 4H3"/><circle cx="12" cy="12" r="2" fill="currentColor"/></svg>
              <svg v-else-if="playMode === 'single'" width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><polyline points="17 1 21 5 17 9"/><path d="M3 11V9a4 4 0 0 1 4-4h14"/><polyline points="7 23 3 19 7 15"/><path d="M21 13v2a4 4 0 0 1-4 4H3"/><text x="12" y="15" text-anchor="middle" font-size="8" fill="currentColor" stroke="none">1</text></svg>
              <svg v-else width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><polyline points="16 3 21 3 21 8"/><line x1="4" y1="20" x2="21" y2="3"/><polyline points="21 16 21 21 16 21"/><line x1="15" y1="15" x2="21" y2="21"/><line x1="4" y1="4" x2="9" y2="9"/></svg>
            </button>
          </div>

          <!-- 音量 -->
          <div class="volume-row">
            <button class="vol-btn" @click="toggleMute" :title="isMuted ? '取消静音' : '静音'">
              <svg v-if="!isMuted && volume > 0.5" width="13" height="13" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><polygon points="11 5 6 9 2 9 2 15 6 15 11 19 11 5"/><path d="M19.07 4.93a10 10 0 0 1 0 14.14M15.54 8.46a5 5 0 0 1 0 7.07"/></svg>
              <svg v-else-if="!isMuted" width="13" height="13" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><polygon points="11 5 6 9 2 9 2 15 6 15 11 19 11 5"/><path d="M15.54 8.46a5 5 0 0 1 0 7.07"/></svg>
              <svg v-else width="13" height="13" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><polygon points="11 5 6 9 2 9 2 15 6 15 11 19 11 5"/><line x1="23" y1="9" x2="17" y2="15"/><line x1="17" y1="9" x2="23" y2="15"/></svg>
            </button>
            <input type="range" min="0" max="1" step="0.01" v-model.number="localVolume" class="vol-slider" @input="changeVolume" />
          </div>
        </div>

        <!-- 紧凑模式下的简化控制 -->
        <div class="compact-controls" v-if="isCompact">
          <button class="mini-ctrl" @click="prevTrack" title="上一首">
            <svg width="14" height="14" viewBox="0 0 24 24" fill="currentColor"><path d="M6 6h2v12H6zm3.5 6l8.5 6V6z"/></svg>
          </button>
          <button class="mini-ctrl play" @click="togglePlay">
            <svg v-if="!isPlaying" width="18" height="18" viewBox="0 0 24 24" fill="currentColor"><path d="M8 5v14l11-7z"/></svg>
            <svg v-else width="18" height="18" viewBox="0 0 24 24" fill="currentColor"><path d="M6 19h4V5H6v14zm8-14v14h4V5h-4z"/></svg>
          </button>
          <button class="mini-ctrl" @click="nextTrack" title="下一首">
            <svg width="14" height="14" viewBox="0 0 24 24" fill="currentColor"><path d="M6 18l8.5-6L6 6v12zM16 6v12h2V6h-2z"/></svg>
          </button>
        </div>

        <!-- 播放列表 -->
        <div class="playlist-section" v-if="!isCompact">
          <div class="playlist-header" @click="showPlaylist = !showPlaylist">
            <span>播放列表 ({{ playlist.length }})</span>
            <svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" :style="{ transform: showPlaylist ? 'rotate(180deg)' : '' }"><polyline points="6 9 12 15 18 9"/></svg>
          </div>
          <transition name="playlist-slide">
            <div v-if="showPlaylist" class="playlist-body">
              <div
                v-for="(track, index) in playlist"
                :key="track.trackId || index"
                class="playlist-item"
                :class="{ active: index === currentTrackIndex }"
                @click="playTrack(index)"
              >
                <div class="pl-index">
                  <span v-if="index === currentTrackIndex && isPlaying" class="pl-playing">
                    <span class="bar"></span><span class="bar"></span><span class="bar"></span>
                  </span>
                  <span v-else>{{ index + 1 }}</span>
                </div>
                <div class="pl-info">
                  <span class="pl-name">{{ track.name }}</span>
                  <span class="pl-artist">{{ track.artist }}</span>
                </div>
                <button class="pl-remove" @click.stop="removeTrack(index)" title="移除">
                  <svg width="10" height="10" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><line x1="18" y1="6" x2="6" y2="18"/><line x1="6" y1="6" x2="18" y2="18"/></svg>
                </button>
              </div>
              <div v-if="playlist.length === 0" class="playlist-empty">
                暂无歌曲，请添加本地音乐文件
              </div>
            </div>
          </transition>
        </div>

        <!-- 添加文件 -->

      </div>

      <!-- 迷你模式 -->
      <div v-if="isMini" class="mini-body" @dblclick="isMini = false">
        <button class="mini-play" @click.stop="togglePlay">
          <svg v-if="!isPlaying" width="14" height="14" viewBox="0 0 24 24" fill="currentColor"><path d="M8 5v14l11-7z"/></svg>
          <svg v-else width="14" height="14" viewBox="0 0 24 24" fill="currentColor"><path d="M6 19h4V5H6v14zm8-14v14h4V5h-4z"/></svg>
        </button>
        <div class="mini-info">
          <span class="mini-name" v-if="isPlaying">
            <span class="mini-bar"></span><span class="mini-bar"></span><span class="mini-bar"></span>
            {{ currentTrack.name }}
          </span>
          <span class="mini-name paused" v-else>{{ currentTrack.name }}</span>
        </div>
        <button class="mini-close" @click.stop="isVisible = false" title="关闭">
          <svg width="10" height="10" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><line x1="18" y1="6" x2="6" y2="18"/><line x1="6" y1="6" x2="18" y2="18"/></svg>
        </button>
      </div>
    </div>

    <!-- 重新打开按钮（必须在 music-player 外部，这样 isVisible=false 时才可见） -->
    <button v-if="!isVisible" class="reopen-btn" @click="isVisible = true; isMini = false" title="打开音乐播放器">
      <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
        <path d="M9 18V5l12-2v13"/><circle cx="6" cy="18" r="3"/><circle cx="18" cy="16" r="3"/>
      </svg>
    </button>
  </Teleport>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, onUnmounted } from 'vue'
import { useLogStore } from '@/stores/log'
import { useMusicPlayerStore } from '@/stores/musicPlayer'

const logStore = useLogStore()
const player = useMusicPlayerStore()

const progressRef = ref<HTMLElement>()
const modeBtnRef = ref<HTMLElement>()

const isVisible = ref(false)
const isMini = ref(false)
const isCompact = ref(false)
const showPlaylist = ref(false)

const posX = ref(window.innerWidth - 360)
const posY = ref(window.innerHeight - 520)
const isDragging = ref(false)
const dragOffset = ref({ x: 0, y: 0 })

// 本地音量状态（用于 slider 绑定，因为 volume 是 computed 不能直接 v-model）
const localVolume = ref(player.volume)

// 共享状态
const playlist = computed(() => player.playlist)
const currentTrackIndex = computed(() => player.currentIndex)
const isPlaying = computed(() => player.isPlaying)
const isMuted = computed(() => player.isMuted)
const volume = computed(() => player.volume)
const currentTime = computed(() => player.currentTime)
const duration = computed(() => player.duration)
const currentTrack = computed(() => player.currentTrack)
const progressPercent = computed(() => player.progressPercent)
const playMode = computed(() => player.playMode)

const playModeLabel = computed(() => {
  const map: Record<string, string> = { sequential: '顺序播放', loop: '列表循环', single: '单曲循环', shuffle: '随机播放' }
  return map[playMode.value]
})

// 封面渐变色 - 根据歌曲名生成
const coverGradient = computed(() => {
  const name = currentTrack.value.name
  let hash = 0
  for (let i = 0; i < name.length; i++) hash = name.charCodeAt(i) + ((hash << 5) - hash)
  const h1 = Math.abs(hash % 360)
  const h2 = (h1 + 60) % 360
  return {
    background: `linear-gradient(135deg, hsl(${h1}, 70%, 45%), hsl(${h2}, 60%, 35%))`
  }
})

function formatTime(sec: number): string {
  if (!sec || isNaN(sec)) return '0:00'
  const m = Math.floor(sec / 60)
  const s = Math.floor(sec % 60)
  return m + ':' + s.toString().padStart(2, '0')
}

function togglePlay() {
  if (!currentTrack.value.url) {
    logStore.warn('音乐播放器', '没有可播放的歌曲')
    return
  }
  player.togglePlay()
}

function onPlay() {
  // 由 store 管理
}

function onPause() {
  // 由 store 管理
}

function prevTrack() {
  if (playlist.value.length === 0) return
  player.prev()
}

function nextTrack() {
  if (playlist.value.length === 0) return
  player.next()
}

function playTrack(index: number) {
  player.playByIndex(index)
}

function loadTrack() {
  // 由 store 管理
}

function seek(e: MouseEvent) {
  const bar = progressRef.value
  if (!bar) return
  const rect = bar.getBoundingClientRect()
  const percent = Math.max(0, Math.min(1, (e.clientX - rect.left) / rect.width))
  player.seek(percent)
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

async function removeTrack(index: number) {
  const track = playlist.value[index]
  const wasPlaying = index === currentTrackIndex.value && player.isPlaying

  // 如果曲目有 trackId，尝试从数据库删除
  if (track.trackId) {
    try {
      await musicApi.deleteTrack(track.trackId)
    } catch (e) {
      // continue even if delete fails
    }
  }

  player.removeTrack(index)
  logStore.info('音乐播放器', '已移除歌曲，剩余 ' + (playlist.value.length - 1) + ' 首')
}

function startDrag(e: MouseEvent) {
  isDragging.value = true
  dragOffset.value = { x: e.clientX - posX.value, y: e.clientY - posY.value }
  document.addEventListener('mousemove', onDrag)
  document.addEventListener('mouseup', stopDrag)
}

function onDrag(e: MouseEvent) {
  if (!isDragging.value) return
  posX.value = Math.max(0, Math.min(window.innerWidth - 100, e.clientX - dragOffset.value.x))
  posY.value = Math.max(0, Math.min(window.innerHeight - 40, e.clientY - dragOffset.value.y))
}

function stopDrag() {
  isDragging.value = false
  document.removeEventListener('mousemove', onDrag)
  document.removeEventListener('mouseup', stopDrag)
}

function toggleCompact() {
  isCompact.value = !isCompact.value
}

// 监听全局事件切换可见性
function onToggleEvent() {
  isVisible.value = !isVisible.value
  if (isVisible.value) { isMini.value = false; isCompact.value = false }
}

// 监听音乐列表更新事件
function onMusicListUpdated() {
  // 由 store 管理
}

// 监听主播放器播放状态变化
function onPlayStateChanged(e: Event) {
  // 由 store 管理，状态变化自动响应
}

// 监听音量变化事件（来自其他组件的调整）
function onVolumeChanged(e: Event) {
  const detail = (e as CustomEvent).detail
  localVolume.value = detail.volume
}

onMounted(async () => {
  window.addEventListener('toggle-music-player', onToggleEvent)
  window.addEventListener('music-list-updated', onMusicListUpdated)
  window.addEventListener('music-play-state-changed', onPlayStateChanged)
  window.addEventListener('music-volume-changed', onVolumeChanged)
  logStore.info('音乐播放器', '浮动音乐播放器已加载')
})

onUnmounted(() => {
  window.removeEventListener('toggle-music-player', onToggleEvent)
  window.removeEventListener('music-list-updated', onMusicListUpdated)
  window.removeEventListener('music-play-state-changed', onPlayStateChanged)
  window.removeEventListener('music-volume-changed', onVolumeChanged)
})
</script>

<style scoped>
/* ===== 浮动音乐播放器 ===== */
.music-player {
  position: fixed;
  z-index: 9999;
  width: 340px;
  background: rgba(30, 30, 50, 0.75);
  backdrop-filter: blur(24px) saturate(180%);
  -webkit-backdrop-filter: blur(24px) saturate(180%);
  border: 1px solid rgba(255, 255, 255, 0.08);
  border-radius: 18px;
  box-shadow: 0 12px 48px rgba(0, 0, 0, 0.4), 0 0 0 1px rgba(255, 255, 255, 0.04) inset;
  overflow: hidden;
  user-select: none;
  transition: width 0.3s, border-radius 0.3s;
}

.music-player.is-mini {
  width: auto;
  border-radius: 28px;
  background: rgba(30, 30, 50, 0.85);
  backdrop-filter: blur(20px);
}

/* 标题栏 */
.player-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 8px 14px;
  cursor: grab;
  border-bottom: 1px solid rgba(255, 255, 255, 0.06);
  background: rgba(255, 255, 255, 0.03);
}

.player-header:active { cursor: grabbing; }

.header-left {
  display: flex;
  align-items: center;
  gap: 8px;
}

.app-icon {
  width: 24px;
  height: 24px;
  border-radius: 8px;
  background: linear-gradient(135deg, #f472b6, #a78bfa, #60a5fa);
  display: flex;
  align-items: center;
  justify-content: center;
  color: white;
}

.app-title {
  font-size: 12px;
  font-weight: 700;
  background: linear-gradient(90deg, #f472b6, #a78bfa, #60a5fa);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
  background-clip: text;
}

.header-actions {
  display: flex;
  gap: 2px;
}

.header-btn {
  width: 24px;
  height: 24px;
  border: none;
  border-radius: 6px;
  background: transparent;
  color: rgba(255, 255, 255, 0.4);
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: all 0.15s;
}

.header-btn:hover { background: rgba(255, 255, 255, 0.08); color: rgba(255, 255, 255, 0.8); }
.header-btn.close:hover { background: rgba(244, 114, 182, 0.2); color: #f472b6; }

/* 主体 */
.player-body {
  padding: 16px;
}

/* 歌曲信息 */
.song-section {
  display: flex;
  align-items: center;
  gap: 16px;
  margin-bottom: 16px;
}

.cover-wrapper {
  flex-shrink: 0;
}

.cover-disc {
  width: 64px;
  height: 64px;
  border-radius: 50%;
  background: conic-gradient(from 0deg, rgba(255,255,255,0.05), rgba(255,255,255,0.15), rgba(255,255,255,0.05));
  display: flex;
  align-items: center;
  justify-content: center;
  animation: none;
  transition: box-shadow 0.3s;
}

.cover-disc.playing {
  animation: spin 6s linear infinite;
  box-shadow: 0 0 20px rgba(164, 139, 250, 0.3);
}

@keyframes spin { to { transform: rotate(360deg); } }

.cover-art {
  width: 48px;
  height: 48px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  color: white;
}

.cover-hole {
  position: absolute;
  width: 10px;
  height: 10px;
  border-radius: 50%;
  background: rgba(30, 30, 50, 0.9);
  border: 2px solid rgba(255, 255, 255, 0.1);
}

.song-meta {
  flex: 1;
  min-width: 0;
}

.song-name {
  font-size: 14px;
  font-weight: 700;
  color: #e2e8f0;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  margin-bottom: 4px;
}

.song-artist {
  font-size: 11px;
  color: rgba(255, 255, 255, 0.4);
  margin-bottom: 6px;
}

.song-status { font-size: 10px; }

.status-playing {
  display: inline-flex;
  align-items: flex-end;
  gap: 2px;
  height: 12px;
}

.status-playing .bar {
  width: 3px;
  background: linear-gradient(to top, #f472b6, #a78bfa);
  border-radius: 1.5px;
  animation: eqBar 0.8s ease-in-out infinite;
}

.status-playing .bar:nth-child(1) { height: 6px; animation-delay: 0s; }
.status-playing .bar:nth-child(2) { height: 10px; animation-delay: 0.2s; }
.status-playing .bar:nth-child(3) { height: 4px; animation-delay: 0.4s; }

@keyframes eqBar {
  0%, 100% { transform: scaleY(0.5); }
  50% { transform: scaleY(1); }
}

.status-paused { color: rgba(255, 255, 255, 0.25); font-size: 10px; }

/* 进度条 */
.progress-section { margin-bottom: 14px; }

.progress-bar-wrap {
  position: relative;
  padding: 6px 0;
  cursor: pointer;
}

.progress-bg {
  position: relative;
  height: 4px;
  background: rgba(255, 255, 255, 0.08);
  border-radius: 2px;
  overflow: visible;
}

.progress-fill {
  height: 100%;
  background: linear-gradient(90deg, #f472b6, #a78bfa, #60a5fa);
  border-radius: 2px;
  transition: width 0.1s linear;
}

.progress-thumb {
  width: 12px;
  height: 12px;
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
  font-size: 10px;
  color: rgba(255, 255, 255, 0.3);
  font-family: 'Courier New', monospace;
  margin-top: 2px;
}

/* 控制按钮 */
.controls-section { margin-bottom: 12px; }

.controls-row {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 16px;
  margin-bottom: 10px;
}

.ctrl-btn {
  width: 34px;
  height: 34px;
  border: none;
  border-radius: 50%;
  background: transparent;
  color: rgba(255, 255, 255, 0.5);
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: all 0.2s;
}

.ctrl-btn:hover { background: rgba(255, 255, 255, 0.08); color: rgba(255, 255, 255, 0.9); }
.ctrl-btn.active { color: #a78bfa; }

.play-btn {
  width: 44px;
  height: 44px;
  background: linear-gradient(135deg, #f472b6, #a78bfa);
  color: white !important;
  box-shadow: 0 4px 16px rgba(167, 139, 250, 0.35);
}

.play-btn:hover {
  transform: scale(1.08);
  box-shadow: 0 6px 24px rgba(167, 139, 250, 0.45);
}

/* 音量 */
.volume-row {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 0 20px;
}

.vol-btn {
  width: 28px;
  height: 28px;
  border: none;
  border-radius: 6px;
  background: transparent;
  color: rgba(255, 255, 255, 0.35);
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
}

.vol-btn:hover { color: rgba(255, 255, 255, 0.7); }

.vol-slider {
  flex: 1;
  height: 3px;
  appearance: none;
  background: rgba(255, 255, 255, 0.1);
  border-radius: 2px;
  outline: none;
  cursor: pointer;
}

.vol-slider::-webkit-slider-thumb {
  appearance: none;
  width: 10px;
  height: 10px;
  border-radius: 50%;
  background: white;
  cursor: pointer;
  box-shadow: 0 0 4px rgba(167, 139, 250, 0.4);
}

/* 紧凑模式控制 */
.compact-controls {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 20px;
}

.mini-ctrl {
  width: 32px;
  height: 32px;
  border: none;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.06);
  color: rgba(255, 255, 255, 0.6);
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: all 0.15s;
}

.mini-ctrl:hover { background: rgba(255, 255, 255, 0.12); color: white; }

.mini-ctrl.play {
  width: 40px;
  height: 40px;
  background: linear-gradient(135deg, #f472b6, #a78bfa);
  color: white !important;
}

/* 播放列表 */
.playlist-section { margin-bottom: 8px; }

.playlist-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 6px 0;
  font-size: 11px;
  color: rgba(255, 255, 255, 0.35);
  cursor: pointer;
  transition: color 0.15s;
}

.playlist-header:hover { color: rgba(255, 255, 255, 0.6); }

.playlist-body {
  max-height: 160px;
  overflow-y: auto;
  margin-top: 4px;
  border: 1px solid rgba(255, 255, 255, 0.06);
  border-radius: 10px;
  background: rgba(0, 0, 0, 0.15);
}

.playlist-slide-enter-active, .playlist-slide-leave-active {
  transition: all 0.25s ease;
  max-height: 160px;
  overflow: hidden;
}

.playlist-slide-enter-from, .playlist-slide-leave-to {
  max-height: 0;
  opacity: 0;
  margin-top: 0;
}

.playlist-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 7px 12px;
  cursor: pointer;
  transition: background 0.1s;
}

.playlist-item:hover { background: rgba(255, 255, 255, 0.05); }

.playlist-item.active {
  background: rgba(167, 139, 250, 0.1);
}

.pl-index {
  width: 18px;
  text-align: center;
  font-size: 11px;
  color: rgba(255, 255, 255, 0.25);
}

.pl-playing {
  display: inline-flex;
  align-items: flex-end;
  gap: 1px;
  height: 12px;
}

.pl-playing .bar {
  width: 2px;
  background: #a78bfa;
  border-radius: 1px;
  animation: eqBar 0.8s ease-in-out infinite;
}

.pl-playing .bar:nth-child(1) { height: 5px; animation-delay: 0s; }
.pl-playing .bar:nth-child(2) { height: 8px; animation-delay: 0.2s; }
.pl-playing .bar:nth-child(3) { height: 3px; animation-delay: 0.4s; }

.pl-info { flex: 1; min-width: 0; }

.pl-name {
  display: block;
  font-size: 12px;
  color: rgba(255, 255, 255, 0.7);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.playlist-item.active .pl-name { color: #a78bfa; }

.pl-artist {
  display: block;
  font-size: 10px;
  color: rgba(255, 255, 255, 0.25);
}

.pl-remove {
  width: 20px;
  height: 20px;
  border: none;
  border-radius: 4px;
  background: transparent;
  color: rgba(255, 255, 255, 0.2);
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  opacity: 0;
  transition: all 0.15s;
}

.playlist-item:hover .pl-remove { opacity: 1; }
.pl-remove:hover { background: rgba(244, 114, 182, 0.2); color: #f472b6; }

.playlist-empty {
  text-align: center;
  padding: 24px;
  color: rgba(255, 255, 255, 0.2);
  font-size: 12px;
}

/* 添加按钮 */
.add-section { margin-top: 4px; }

.add-btn {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
  width: 100%;
  padding: 8px 0;
  border: 1px dashed rgba(255, 255, 255, 0.08);
  border-radius: 10px;
  color: rgba(255, 255, 255, 0.25);
  font-size: 11px;
  cursor: pointer;
  transition: all 0.2s;
}

.add-btn:hover {
  border-color: rgba(167, 139, 250, 0.3);
  color: #a78bfa;
  background: rgba(167, 139, 250, 0.05);
}

/* 迷你模式 */
.mini-body {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 16px;
}

.mini-play {
  width: 34px;
  height: 34px;
  border-radius: 50%;
  border: none;
  background: linear-gradient(135deg, #f472b6, #a78bfa);
  color: white;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.mini-info { flex: 1; min-width: 0; }

.mini-name {
  display: flex;
  align-items: center;
  gap: 4px;
  font-size: 12px;
  color: rgba(255, 255, 255, 0.7);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.mini-name.paused { color: rgba(255, 255, 255, 0.4); }

.mini-bar {
  display: inline-block;
  width: 2px;
  background: #a78bfa;
  border-radius: 1px;
  animation: eqBar 0.8s ease-in-out infinite;
}

.mini-bar:nth-child(1) { height: 8px; animation-delay: 0s; }
.mini-bar:nth-child(2) { height: 12px; animation-delay: 0.2s; }
.mini-bar:nth-child(3) { height: 6px; animation-delay: 0.4s; }

.mini-close {
  width: 20px;
  height: 20px;
  border: none;
  border-radius: 50%;
  background: transparent;
  color: rgba(255, 255, 255, 0.3);
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
}

.mini-close:hover { background: rgba(244, 114, 182, 0.2); color: #f472b6; }

/* 重新打开按钮 */
.reopen-btn {
  position: fixed;
  bottom: 24px;
  right: 24px;
  z-index: 9999;
  width: 48px;
  height: 48px;
  border: none;
  border-radius: 50%;
  background: linear-gradient(135deg, #f472b6, #a78bfa);
  color: white;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: 0 6px 24px rgba(167, 139, 250, 0.4);
  transition: all 0.3s;
}

.reopen-btn:hover {
  transform: scale(1.1);
  box-shadow: 0 8px 32px rgba(167, 139, 250, 0.5);
}

/* 滚动条 */
.playlist-body::-webkit-scrollbar { width: 4px; }
.playlist-body::-webkit-scrollbar-track { background: transparent; }
.playlist-body::-webkit-scrollbar-thumb { background: rgba(255, 255, 255, 0.1); border-radius: 2px; }
</style>