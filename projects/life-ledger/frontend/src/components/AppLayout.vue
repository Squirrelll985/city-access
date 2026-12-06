<template>
  <el-container class="layout">
    <el-aside width="220px" class="sidebar">
      <div class="brand">生活记账助手</div>
      <el-menu :default-active="$route.path" router background-color="#1f2d3d" text-color="#cfd8e3" active-text-color="#409eff">
        <el-menu-item index="/dashboard">首页总览</el-menu-item>
        <el-menu-item index="/transactions">记账核心</el-menu-item>
        <el-menu-item index="/categories">分类管理</el-menu-item>
        <el-menu-item index="/budgets">预算管理</el-menu-item>
        <el-menu-item index="/analysis">数据分析</el-menu-item>
        <el-menu-item index="/assistant">语音 / AI 记账</el-menu-item>
        <el-menu-item index="/profile">用户管理</el-menu-item>
      </el-menu>
    </el-aside>
    <el-container>
      <el-header class="topbar">
        <span class="topbar-title">{{ title }}</span>
        <div class="topbar-actions">
          <el-button
            type="warning"
            size="medium"
            class="voice-header-btn"
            @click="onVoiceHeaderClick"
          >
            {{ voiceHeaderListening ? '● 结束听写' : '🎤 语音记账' }}
          </el-button>
          <el-button size="mini" @click="logout">退出登录</el-button>
        </div>
      </el-header>
      <el-main>
        <slot />
      </el-main>
    </el-container>
  </el-container>
</template>

<script>
import { isSpeechRecognitionSupported, createSpeechRecognizer } from '../utils/speechRecognition'

export default {
  name: 'AppLayout',
  props: { title: String },
  data() {
    return {
      voiceHeaderListening: false,
      voiceHeaderDraft: '',
      voiceHeaderRec: null,
      voiceHeaderSkipEnd: false
    }
  },
  beforeDestroy() {
    this.teardownHeaderVoice(true)
  },
  methods: {
    logout() {
      localStorage.removeItem('token')
      this.$router.push('/login')
    },
    onVoiceHeaderClick() {
      if (this.voiceHeaderListening) {
        if (this.voiceHeaderRec) {
          try {
            this.voiceHeaderRec.stop()
          } catch (e) {
            /* noop */
          }
        }
        return
      }
      if (!isSpeechRecognitionSupported()) {
        this.$message.warning('当前浏览器不支持语音听写，已打开语音记账页，请用 Chrome 或 Edge 再试')
        this.$router.push('/assistant?voice=1')
        return
      }
      this.voiceHeaderSkipEnd = false
      this.voiceHeaderListening = true
      this.voiceHeaderDraft = ''
      this.voiceHeaderRec = createSpeechRecognizer({
        continuous: false,
        onUpdate: ({ display }) => {
          this.voiceHeaderDraft = display
        },
        onError: (ev) => {
          if (ev.error === 'aborted') return
          if (ev.error === 'not-allowed') this.voiceHeaderSkipEnd = true
          if (ev.error !== 'aborted') {
            this.$message.error(ev.error === 'not-allowed' ? '请允许使用麦克风权限' : `语音识别异常：${ev.error}`)
          }
        },
        onEnd: () => {
          this.voiceHeaderListening = false
          const rec = this.voiceHeaderRec
          this.voiceHeaderRec = null
          if (this.voiceHeaderSkipEnd) return
          const text = rec ? rec.getTranscript() : (this.voiceHeaderDraft || '').trim()
          if (text) {
            sessionStorage.setItem('voiceBookkeepingDraft', text)
            this.$router.push('/assistant?voice=1&autoparse=1')
          } else {
            this.$router.push('/assistant?voice=1')
            this.$message.info('未识别到内容，请在语音记账区重试或手动输入')
          }
        }
      })
      try {
        this.voiceHeaderRec.start()
      } catch (e) {
        this.voiceHeaderListening = false
        this.voiceHeaderRec = null
        this.$message.error('无法启动语音识别，请稍后再试')
      }
    },
    teardownHeaderVoice(abort) {
      if (!this.voiceHeaderRec) return
      try {
        if (abort) this.voiceHeaderRec.abort()
        else this.voiceHeaderRec.stop()
      } catch (e) {
        /* noop */
      }
      this.voiceHeaderRec = null
      this.voiceHeaderListening = false
    }
  }
}
</script>
<style scoped>
.topbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.topbar-title {
  font-weight: 600;
}
.topbar-actions {
  display: flex;
  align-items: center;
  gap: 12px;
}
.voice-header-btn {
  font-weight: bold;
  padding: 10px 18px;
  box-shadow: 0 2px 10px rgba(250, 140, 22, 0.4);
}
</style>
