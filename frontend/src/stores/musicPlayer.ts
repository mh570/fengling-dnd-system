import { defineStore } from 'pinia'
import { ref, computed } from 'vue'

export interface Track {
  trackId?: string
  name: string
  artist: string
  url: string
  source?: string
  onlineHash?: string
  duration?: number
}

export const useMusicPlayerStore = defineStore('musicPlayer', () => {
  // ==================== 状态 ====================
  const audio = ref<HTMLAudioElement | null>(null)
  const playlist = ref<Track[]>([])
  const currentIndex = ref(-1)
  const isPlaying = ref(false)
  const isMuted = ref(false)
  const volume = ref(0.7)
  const currentTime = ref(0)
  const duration = ref(0)
  const playMode = ref<'sequential' | 'loop' | 'single' | 'shuffle'>('sequential')

  // 是否已初始化
  const isReady = ref(false)

  // ==================== 计算属性 ====================
  const currentTrack = computed(() => {
    if (currentIndex.value < 0 || currentIndex.value >= playlist.value.length) {
      return { name: '等待播放', artist: '添加音乐', url: '' }
    }
    return playlist.value[currentIndex.value]
  })

  const progressPercent = computed(() => {
    if (duration.value === 0) return 0
    return (currentTime.value / duration.value) * 100
  })

  // ==================== 初始化音频元素 ====================
  function initAudio() {
    if (audio.value) return
    audio.value = new Audio()
    audio.value.volume = volume.value

    audio.value.addEventListener('timeupdate', () => {
      currentTime.value = audio.value!.currentTime
    })

    audio.value.addEventListener('loadedmetadata', () => {
      duration.value = audio.value!.duration
    })

    audio.value.addEventListener('play', () => {
      isPlaying.value = true
      dispatchPlayState()
    })

    audio.value.addEventListener('pause', () => {
      isPlaying.value = false
      dispatchPlayState()
    })

    audio.value.addEventListener('ended', () => {
      onTrackEnd()
    })

    audio.value.addEventListener('error', (e) => {
      console.error('[MusicPlayer] Audio error:', currentTrack.value.name, e)
    })

    isReady.value = true
  }

  // 派发状态到所有监听器
  function dispatchPlayState() {
    window.dispatchEvent(new CustomEvent('music-play-state-changed', {
      detail: {
        isPlaying: isPlaying.value,
        trackId: currentTrack.value.trackId,
        currentTrack: currentTrack.value
      }
    }))
  }

  // ==================== 播放控制 ====================
  function play() {
    if (!audio.value || !currentTrack.value.url) return
    audio.value.play().catch(e => {
      console.error('[MusicPlayer] Play failed:', e)
    })
  }

  function pause() {
    if (!audio.value) return
    audio.value.pause()
  }

  function togglePlay() {
    if (isPlaying.value) {
      pause()
    } else {
      play()
    }
  }

  function loadAndPlay(track: Track) {
    initAudio()
    if (!audio.value || !track.url) return

    // 处理URL：相对路径添加后端前缀
    let src = track.url
    if (src.startsWith('/resources/')) {
      src = 'http://localhost:8080' + src
    }

    audio.value.src = src
    audio.value.volume = isMuted.value ? 0 : volume.value

    // 找到或添加曲目到播放列表
    const idx = playlist.value.findIndex(t => t.trackId === track.trackId)
    if (idx !== -1) {
      currentIndex.value = idx
    } else if (track.trackId) {
      playlist.value.push(track)
      currentIndex.value = playlist.value.length - 1
    }

    audio.value.play().catch(e => {
      console.error('[MusicPlayer] Load and play failed:', e)
    })
  }

  function playByIndex(index: number) {
    if (index < 0 || index >= playlist.value.length) return
    currentIndex.value = index
    loadAndPlay(playlist.value[index])
  }

  function next() {
    if (playlist.value.length === 0) return
    let nextIdx: number

    if (playMode.value === 'shuffle') {
      nextIdx = Math.floor(Math.random() * playlist.value.length)
      if (playlist.value.length > 1 && nextIdx === currentIndex.value) {
        nextIdx = (nextIdx + 1) % playlist.value.length
      }
    } else {
      nextIdx = (currentIndex.value + 1) % playlist.value.length
    }

    currentIndex.value = nextIdx
    loadAndPlay(playlist.value[nextIdx])
  }

  function prev() {
    if (playlist.value.length === 0) return

    if (currentTime.value > 3 && audio.value) {
      audio.value.currentTime = 0
      return
    }

    const prevIdx = (currentIndex.value - 1 + playlist.value.length) % playlist.value.length
    currentIndex.value = prevIdx
    loadAndPlay(playlist.value[prevIdx])
  }

  function seek(percent: number) {
    if (!audio.value || duration.value === 0) return
    audio.value.currentTime = percent * duration.value
  }

  function setVolume(vol: number) {
    volume.value = vol
    if (audio.value) {
      audio.value.volume = isMuted.value ? 0 : vol
      if (vol > 0) audio.value.muted = false
    }
    isMuted.value = vol === 0
    dispatchVolumeChange()
  }

  // 派发音量变化
  function dispatchVolumeChange() {
    window.dispatchEvent(new CustomEvent('music-volume-changed', {
      detail: { volume: volume.value, isMuted: isMuted.value }
    }))
  }

  function toggleMute() {
    if (!audio.value) return
    isMuted.value = !isMuted.value
    audio.value.muted = isMuted.value
  }

  function cyclePlayMode() {
    const modes: Array<'sequential' | 'loop' | 'single' | 'shuffle'> = ['sequential', 'loop', 'single', 'shuffle']
    const idx = modes.indexOf(playMode.value)
    playMode.value = modes[(idx + 1) % modes.length]
    dispatchPlayMode()
  }

  function toggleShuffle() {
    if (playMode.value === 'shuffle') {
      playMode.value = 'sequential'
    } else {
      playMode.value = 'shuffle'
    }
    dispatchPlayMode()
  }

  // 派发播放模式变化
  function dispatchPlayMode() {
    window.dispatchEvent(new CustomEvent('music-play-mode-changed', {
      detail: { playMode: playMode.value }
    }))
  }

  // ==================== 播放列表管理 ====================
  function setPlaylist(tracks: Track[]) {
    playlist.value = tracks
    // 尝试保持当前播放曲目的索引
    if (currentTrack.value.trackId) {
      const idx = tracks.findIndex(t => t.trackId === currentTrack.value.trackId)
      if (idx !== -1) currentIndex.value = idx
    }
  }

  function addTrack(track: Track) {
    if (!playlist.value.find(t => t.trackId === track.trackId)) {
      playlist.value.push(track)
    }
  }

  function removeTrack(index: number) {
    if (index < 0 || index >= playlist.value.length) return
    const wasPlaying = index === currentIndex.value && isPlaying.value

    playlist.value.splice(index, 1)

    if (playlist.value.length === 0) {
      currentIndex.value = -1
      if (audio.value) audio.value.src = ''
      isPlaying.value = false
      return
    }

    if (index < currentIndex.value) {
      currentIndex.value--
    } else if (index === currentIndex.value) {
      if (currentIndex.value >= playlist.value.length) {
        currentIndex.value = playlist.value.length - 1
      }
      if (wasPlaying) {
        loadAndPlay(playlist.value[currentIndex.value])
      }
    }
  }

  // ==================== 内部方法 ====================
  function onTrackEnd() {
    if (playMode.value === 'single') {
      if (audio.value) {
        audio.value.currentTime = 0
        audio.value.play()
      }
      return
    }
    if (playMode.value === 'loop' || playMode.value === 'shuffle') {
      next()
      return
    }
    if (currentIndex.value < playlist.value.length - 1) {
      next()
    } else {
      isPlaying.value = false
    }
  }

  // 暴露给外部使用（音频元素生命周期管理）
  return {
    // 状态
    audio,
    playlist,
    currentIndex,
    isPlaying,
    isMuted,
    volume,
    currentTime,
    duration,
    playMode,
    isReady,

    // 计算属性
    currentTrack,
    progressPercent,

    // 音频初始化
    initAudio,

    // 播放控制
    play,
    pause,
    togglePlay,
    loadAndPlay,
    playByIndex,
    next,
    prev,
    seek,
    setVolume,
    toggleMute,
    cyclePlayMode,
    toggleShuffle,

    // 播放列表
    setPlaylist,
    addTrack,
    removeTrack,
  }
})
