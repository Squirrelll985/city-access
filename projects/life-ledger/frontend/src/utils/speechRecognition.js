/**
 * 浏览器语音识别（Web Speech API），需 HTTPS 或 localhost，推荐 Chrome / Edge。
 */
export function isSpeechRecognitionSupported() {
  return typeof window !== 'undefined' && !!(window.SpeechRecognition || window.webkitSpeechRecognition)
}

/**
 * @param {object} opts
 * @param {(payload: { interim: string, finalAccum: string, display: string }) => void} [opts.onUpdate]
 * @param {(ev: Event) => void} [opts.onError]
 * @param {() => void} [opts.onEnd]
 * @param {boolean} [opts.continuous=true]
 */
export function createSpeechRecognizer(opts) {
  const Rec = window.SpeechRecognition || window.webkitSpeechRecognition
  if (!Rec) return null

  const recognition = new Rec()
  recognition.lang = 'zh-CN'
  recognition.continuous = opts.continuous !== false
  recognition.interimResults = true

  let finalAccum = ''
  let lastInterim = ''

  recognition.onresult = (event) => {
    lastInterim = ''
    for (let i = event.resultIndex; i < event.results.length; i++) {
      const piece = event.results[i][0].transcript
      if (event.results[i].isFinal) finalAccum += piece
      else lastInterim += piece
    }
    const display = (finalAccum + lastInterim).trim()
    if (opts.onUpdate) {
      opts.onUpdate({ interim: lastInterim, finalAccum: finalAccum.trim(), display })
    }
  }

  recognition.onerror = (ev) => {
    if (opts.onError) opts.onError(ev)
  }

  recognition.onend = () => {
    if (opts.onEnd) opts.onEnd()
  }

  return {
    start() {
      finalAccum = ''
      lastInterim = ''
      recognition.start()
    },
    stop() {
      recognition.stop()
    },
    abort() {
      recognition.abort()
    },
    getTranscript() {
      return (finalAccum + lastInterim).trim()
    }
  }
}
