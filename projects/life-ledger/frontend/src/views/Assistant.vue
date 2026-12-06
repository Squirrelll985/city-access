<template>
  <AppLayout title="语音 / AI 记账">
    <div ref="voiceHero" class="voice-hero">
      <div class="voice-hero-head">
        <span class="voice-hero-badge">语音记账</span>
        <h2 class="voice-hero-title">说话就能记一笔</h2>
        <p class="voice-hero-desc">例如直接说「午饭花了35元」「昨天打车18块」。请使用 Chrome / Edge，并允许麦克风。</p>
      </div>
      <div class="voice-hero-actions">
        <el-button
          :type="voiceListening ? 'danger' : 'warning'"
          size="medium"
          class="voice-hero-mic"
          @click="toggleAssistantVoice"
        >
          {{ voiceListening ? '● 聆听中… 点我结束' : '🎤 点击开始语音听写' }}
        </el-button>
        <span v-if="voiceListening && voiceLiveText" class="voice-live">{{ voiceLiveText }}</span>
      </div>
      <el-input v-model="input" type="textarea" :rows="4" placeholder="识别结果会出现在这里，也可直接打字：例如今天午饭花了35元" class="voice-textarea" />
      <div class="voice-hero-parse">
        <el-button type="primary" size="medium" @click="parse">智能解析</el-button>
      </div>
      <el-form v-if="parsed" :model="parsed" label-width="80px" class="mt">
        <el-form-item label="类型"><el-select v-model="parsed.type"><el-option label="支出" value="EXPENSE" /><el-option label="收入" value="INCOME" /></el-select></el-form-item>
        <el-form-item label="金额"><el-input-number v-model="parsed.amount" :min="0" /></el-form-item>
        <el-form-item label="日期"><el-date-picker v-model="parsed.transactionDate" value-format="yyyy-MM-dd" /></el-form-item>
        <el-form-item label="分类"><el-select v-model="parsed.categoryId"><el-option v-for="item in categories" :key="item.id" :label="item.name" :value="item.id" /></el-select></el-form-item>
        <el-form-item label="商户"><el-input v-model="parsed.merchant" /></el-form-item>
        <el-form-item label="备注"><el-input v-model="parsed.note" /></el-form-item>
        <el-button type="success" @click="confirmTransaction">确认记账</el-button>
      </el-form>
    </div>
    <el-row :gutter="20" class="mt">
      <el-col :xs="24" :md="24">
        <el-card>
          <h3>智能问答</h3>
          <el-input v-model="question" placeholder="问问你的财务助手" />
          <div class="quick-actions">
            <el-button size="mini" @click="quickAsk('本月收支怎么样？')">本月收支</el-button>
            <el-button size="mini" @click="quickAsk('哪里花得最多？')">最高消费</el-button>
            <el-button size="mini" @click="quickAsk('哪些预算有风险？')">预算风险</el-button>
            <el-button size="mini" @click="quickAsk('给我省钱建议')">省钱建议</el-button>
          </div>
          <el-button type="success" class="mt" @click="ask">提问</el-button>
          <p>{{ answer }}</p>
        </el-card>
      </el-col>
    </el-row>
    <el-card class="mt">
      <h3>财务建议</h3>
      <el-empty v-if="!recommendations.length" description="暂无建议，请先添加账单或预算" />
      <el-card v-for="item in recommendations" :key="`${item.title}-${item.content}`" shadow="never" class="mb">
        <strong>{{ item.title }}</strong>
        <el-tag size="mini" class="status">{{ item.status }}</el-tag>
        <p>{{ item.content }}</p>
      </el-card>
    </el-card>
  </AppLayout>
</template>
<script>
import AppLayout from '../components/AppLayout.vue'
import { parseBill, getRecommendations, chat } from '../api/ai'
import { createTransaction } from '../api/transactions'
import { listCategories } from '../api/categories'
import { isSpeechRecognitionSupported, createSpeechRecognizer } from '../utils/speechRecognition'

export default {
  components: { AppLayout },
  data() {
    return {
      input: '',
      parsed: null,
      question: '',
      answer: '',
      recommendations: [],
      categories: [],
      voiceListening: false,
      voiceLiveText: '',
      assistantVoiceRec: null,
      assistantVoiceUnmounting: false
    }
  },
  async created() {
    this.categories = await listCategories()
    this.recommendations = await getRecommendations()
  },
  mounted() {
    this.applyVoiceQuery()
  },
  watch: {
    '$route.query': {
      handler() {
        this.applyVoiceQuery()
      },
      deep: true
    }
  },
  beforeDestroy() {
    this.assistantVoiceUnmounting = true
    this.stopAssistantVoice(true)
  },
  methods: {
    applyVoiceQuery() {
      if (this.$route.query.voice !== '1') return
      const draft = sessionStorage.getItem('voiceBookkeepingDraft')
      if (draft) {
        this.input = draft
        sessionStorage.removeItem('voiceBookkeepingDraft')
      }
      if (this.$route.query.autoparse === '1' && this.input) {
        this.$nextTick(() => this.parse())
      }
      this.$nextTick(() => {
        const el = this.$refs.voiceHero
        if (el && el.scrollIntoView) el.scrollIntoView({ behavior: 'smooth', block: 'start' })
      })
    },
    toggleAssistantVoice() {
      if (this.voiceListening) {
        this.stopAssistantVoice(false)
        return
      }
      this.startAssistantVoice()
    },
    startAssistantVoice() {
      if (!isSpeechRecognitionSupported()) {
        this.$message.warning('当前浏览器不支持语音听写，请使用 Chrome 或 Edge 桌面版')
        return
      }
      this.voiceListening = true
      this.voiceLiveText = ''
      let cancelled = false
      this.assistantVoiceRec = createSpeechRecognizer({
        continuous: true,
        onUpdate: ({ display }) => {
          this.voiceLiveText = display
          this.input = display
        },
        onError: (ev) => {
          if (ev.error === 'aborted') return
          if (ev.error === 'not-allowed') cancelled = true
          this.$message.error(ev.error === 'not-allowed' ? '请允许使用麦克风权限' : `语音识别异常：${ev.error}`)
        },
        onEnd: () => {
          const rec = this.assistantVoiceRec
          const text = rec ? rec.getTranscript() : ''
          this.voiceListening = false
          this.assistantVoiceRec = null
          if (this.assistantVoiceUnmounting) {
            this.voiceLiveText = ''
            return
          }
          if (!cancelled && text) this.input = text.trim()
          this.voiceLiveText = ''
        }
      })
      try {
        this.assistantVoiceRec.start()
      } catch (e) {
        this.voiceListening = false
        this.assistantVoiceRec = null
        this.$message.error('无法启动语音识别，请稍后再试')
      }
    },
    stopAssistantVoice(silentAbort) {
      if (!this.assistantVoiceRec) {
        this.voiceListening = false
        return
      }
      try {
        if (silentAbort) this.assistantVoiceRec.abort()
        else this.assistantVoiceRec.stop()
      } catch (e) {
        /* noop */
      }
    },
    async parse() {
      this.parsed = await parseBill({ inputType: 'TEXT', content: this.input })
    },
    async confirmTransaction() {
      await createTransaction({ ...this.parsed, source: 'AI', manualCategory: false })
      this.$message.success('记账成功')
      this.input = ''
      this.parsed = null
      this.recommendations = await getRecommendations()
    },
    async ask() {
      const result = await chat({ question: this.question })
      this.answer = result.answer
    },
    async quickAsk(question) {
      this.question = question
      await this.ask()
    }
  }
}
</script>
<style scoped>
.voice-hero {
  background: linear-gradient(135deg, #fff7e6 0%, #ffe7ba 40%, #ffd591 100%);
  border: 3px solid #fa8c16;
  border-radius: 12px;
  padding: 20px 24px 24px;
  box-shadow: 0 8px 24px rgba(250, 140, 22, 0.25);
}
.voice-hero-head {
  margin-bottom: 12px;
}
.voice-hero-badge {
  display: inline-block;
  background: #fa541c;
  color: #fff;
  font-size: 12px;
  font-weight: bold;
  padding: 4px 10px;
  border-radius: 4px;
  letter-spacing: 1px;
}
.voice-hero-title {
  margin: 10px 0 6px;
  font-size: 22px;
  color: #ad4e00;
}
.voice-hero-desc {
  margin: 0;
  font-size: 14px;
  color: #8c5a2b;
  line-height: 1.5;
}
.voice-hero-actions {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 12px;
  margin-bottom: 14px;
}
.voice-hero-mic {
  font-weight: bold;
  padding: 14px 28px;
  font-size: 16px;
  box-shadow: 0 4px 14px rgba(250, 140, 22, 0.45);
}
.voice-live {
  font-size: 15px;
  color: #d4380d;
  font-weight: 500;
}
.voice-textarea >>> .el-textarea__inner {
  font-size: 15px;
}
.voice-hero-parse {
  margin-top: 12px;
}
.status {
  margin-left: 8px;
}
.quick-actions {
  margin-top: 12px;
}
.mt {
  margin-top: 16px;
}
.mb {
  margin-bottom: 12px;
}
</style>
