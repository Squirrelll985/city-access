export async function streamAsk(sessionId, question, handlers = {}) {
  const token = localStorage.getItem('lab_h5_token')
  const response = await fetch(`/api/chat/session/${sessionId}/ask`, {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      Authorization: `Bearer ${token}`
    },
    body: JSON.stringify({ question })
  })
  if (!response.ok) {
    let message = '提问失败，请稍后重试'
    try {
      const body = await response.json()
      message = body.message || message
    } catch (error) {
      // ignore
    }
    throw new Error(message)
  }
  if (!response.body) throw new Error('当前浏览器不支持流式响应')

  const reader = response.body.getReader()
  const decoder = new TextDecoder('utf-8')
  let buffer = ''
  while (true) {
    const { done, value } = await reader.read()
    if (done) break
    buffer += decoder.decode(value, { stream: true })
    const blocks = buffer.split(/\r?\n\r?\n/)
    buffer = blocks.pop() || ''
    for (const block of blocks) {
      if (!block.trim()) continue
      let event = 'message'
      const dataLines = []
      for (const line of block.split(/\r?\n/)) {
        if (line.startsWith('event:')) event = line.slice(6).trim()
        else if (line.startsWith('data:')) dataLines.push(line.slice(5).trimStart())
      }
      if (!dataLines.length) continue
      let payload
      try {
        payload = JSON.parse(dataLines.join('\n'))
      } catch (error) {
        payload = { content: dataLines.join('\n') }
      }
      handlers[event]?.(payload)
      if (event === 'done' || event === 'error') {
        try {
          await reader.cancel()
        } catch (error) {
          // ignore
        }
        return
      }
    }
  }
}
