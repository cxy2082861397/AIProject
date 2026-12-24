<script setup>
import { ref, nextTick, onUnmounted } from 'vue'
import { Bot, UserRound, Send, RotateCcw, Sparkles, Square, MessageCircle } from 'lucide-vue-next'
import { apiBase } from '../api'

function newRoomId() {
  if (crypto.randomUUID) return crypto.randomUUID()
  const bytes = crypto.getRandomValues(new Uint8Array(16))
  return Array.from(bytes, b => b.toString(16).padStart(2, '0')).join('')
}
const roomId = ref(newRoomId())
const messages = ref([])
const draft = ref('')
const busy = ref(false)
const scrollArea = ref(null)
const error = ref('')
let controller
const suggestions = [
  '帮我分析简历中的项目经历怎么写',
  '面试时如何介绍自己的优势？',
  '如何根据岗位要求优化简历？'
]
async function scrollBottom() {
  await nextTick()
  if (scrollArea.value) scrollArea.value.scrollTop = scrollArea.value.scrollHeight
}
function reset() {
  if (busy.value) return
  roomId.value = newRoomId()
  messages.value = []
  error.value = ''
  draft.value = ''
}
function stop() { controller?.abort() }
onUnmounted(stop)

async function send(text = draft.value) {
  const message = text.trim()
  if (!message || busy.value) return
  draft.value = ''
  error.value = ''
  messages.value.push({ role: 'user', text: message })
  messages.value.push({ role: 'assistant', text: '' })
  const reply = messages.value[messages.value.length - 1]
  busy.value = true
  controller = new AbortController()
  await scrollBottom()
  try {
    const params = new URLSearchParams({ memoryId: roomId.value, message })
    const response = await fetch(apiBase + '/ai/chat?' + params, {
      headers: { Accept: 'text/event-stream' }, signal: controller.signal
    })
    if (!response.ok || !response.body) throw new Error('聊天请求失败（HTTP ' + response.status + '）')
    const reader = response.body.getReader()
    const decoder = new TextDecoder()
    let buffer = ''
    let data = []
    function line(value) {
      if (value === '') {
        if (data.length) {
          reply.text += data.join('\n')
          data = []
          scrollBottom()
        }
      } else if (value.startsWith('data:')) {
        data.push(value.slice(5).replace(/^ /, ''))
      }
    }
    while (true) {
      const { value, done } = await reader.read()
      buffer += decoder.decode(value, { stream: !done })
      let end
      while ((end = buffer.indexOf('\n')) !== -1) {
        line(buffer.slice(0, end).replace(/\r$/, ''))
        buffer = buffer.slice(end + 1)
      }
      if (done) {
        if (buffer) line(buffer.replace(/\r$/, ''))
        line('')
        break
      }
    }
    if (!reply.text) reply.text = '暂无回复。'
  } catch (e) {
    if (e.name === 'AbortError') {
      if (!reply.text) reply.text = '已停止生成。'
    } else {
      error.value = e.message || '连接失败，请稍后重试'
      if (!reply.text) reply.text = '回复生成失败，请重试。'
    }
  } finally {
    busy.value = false
    controller = null
    scrollBottom()
  }
}
function onKey(event) {
  if (event.key === 'Enter' && !event.shiftKey && !event.isComposing) {
    event.preventDefault()
    send()
  }
}
</script>

<template>
  <section class="page chat-page">
    <header class="page-header">
      <div><div class="eyebrow">工作空间 / 智能问答</div><h1>智能问答</h1></div>
      <button class="button secondary" :disabled="busy" @click="reset"><RotateCcw :size="16" />新建会话</button>
    </header>
    <div class="chat-panel">
      <div class="chat-top"><span class="status-dot"></span><strong>AI 问答小助手</strong><span class="top-divider"></span><span>会话工作区</span></div>
      <div ref="scrollArea" class="chat-scroll">
        <div class="message-row">
          <div class="avatar ai-avatar"><Bot :size="22" /></div>
          <div class="message-body">
            <div class="message-label">AI 助手</div>
            <div class="bubble">你好！我是 AI 问答小助手。你可以向我咨询求职简历、面试准备，或结合知识库中的文档获取建议。</div>
          </div>
        </div>
        <div v-if="!messages.length" class="suggestion-block">
          <div class="suggestion-title"><Sparkles :size="15" /> 试试这些问题</div>
          <button v-for="question in suggestions" :key="question" @click="send(question)">
            <MessageCircle :size="15" />{{ question }}
          </button>
        </div>
        <div v-for="(item, index) in messages" :key="index" class="message-row" :class="{ 'user-row': item.role === 'user' }">
          <div class="avatar" :class="item.role === 'user' ? 'user-avatar' : 'ai-avatar'">
            <UserRound v-if="item.role === 'user'" :size="21" /><Bot v-else :size="22" />
          </div>
          <div class="message-body">
            <div class="message-label">{{ item.role === 'user' ? '你' : 'AI 助手' }}</div>
            <div class="bubble">{{ item.text || '正在思考…' }}</div>
          </div>
        </div>
      </div>
      <div class="composer">
        <div v-if="error" class="inline-error">{{ error }}</div>
        <textarea v-model="draft" placeholder="输入你的问题…" rows="3" :disabled="busy" @keydown="onKey"></textarea>
        <div class="composer-actions">
          <span>Enter 发送 · Shift + Enter 换行</span>
          <button v-if="busy" class="button secondary" @click="stop"><Square :size="15" />停止</button>
          <button v-else class="button primary" :disabled="!draft.trim()" @click="send()"><Send :size="16" />发送</button>
        </div>
      </div>
    </div>
  </section>
</template>
