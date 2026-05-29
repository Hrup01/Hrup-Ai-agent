<template>
  <main class="chat-page app-surface">
    <section class="chat-shell">
      <header class="chat-header">
        <button class="ghost-button back-button" type="button" @click="goHome">返回</button>
        <div class="chat-title">
          <span class="brand-mark small">H</span>
          <div>
            <h1>AI 智能健身助手</h1>
            <p>会话 ID：{{ chatId }}</p>
          </div>
        </div>
        <button class="ghost-button" type="button" @click="resetChat" :disabled="isStreaming">
          新会话
        </button>
      </header>

      <section ref="messageListRef" class="message-list">
        <article
          v-for="message in messages"
          :key="message.id"
          class="message-row"
          :class="message.role"
        >
          <div class="avatar" :class="message.role">
            <img v-if="message.role === 'assistant'" :src="aiAvatar" alt="AI 助手头像" />
            <span v-else>我</span>
          </div>
          <div class="bubble">
            <p>{{ message.content }}</p>
            <span v-if="message.streaming" class="typing-dot">正在生成</span>
          </div>
        </article>
      </section>

      <form class="composer" @submit.prevent="sendMessage">
        <textarea
          v-model.trim="input"
          rows="1"
          placeholder="输入你的健身问题，例如：帮我制定一周练背计划"
          :disabled="isStreaming"
          @keydown.enter.exact.prevent="sendMessage"
        />
        <button class="send-button" type="submit" :disabled="!input || isStreaming">
          {{ isStreaming ? '生成中' : '发送' }}
        </button>
      </form>
    </section>
  </main>
</template>

<script setup>
import { nextTick, onBeforeUnmount, ref } from 'vue'
import { useRouter } from 'vue-router'
import { buildUnifiedChatSseUrl } from '../api/client'
import aiAvatar from '../assets/ai-avatar.svg'

const router = useRouter()
const input = ref('')
const isStreaming = ref(false)
const messageListRef = ref(null)
const chatId = ref(createChatId())
const messages = ref([
  {
    id: crypto.randomUUID(),
    role: 'assistant',
    content: '你好，我是你的 AI 智能健身助手。可以问我训练动作、饮食恢复，也可以让我生成计划或文件。',
    streaming: false,
  },
])

let eventSource = null

function createChatId() {
  return crypto.randomUUID()
}

function goHome() {
  router.push('/')
}

function resetChat() {
  closeEventSource()
  chatId.value = createChatId()
  input.value = ''
  isStreaming.value = false
  messages.value = [
    {
      id: crypto.randomUUID(),
      role: 'assistant',
      content: '新会话已创建。告诉我你的训练目标或当前问题。',
      streaming: false,
    },
  ]
}

async function sendMessage() {
  if (!input.value || isStreaming.value) return

  const userText = input.value
  input.value = ''
  isStreaming.value = true

  messages.value.push({
    id: crypto.randomUUID(),
    role: 'user',
    content: userText,
    streaming: false,
  })

  const assistantMessage = {
    id: crypto.randomUUID(),
    role: 'assistant',
    content: '',
    streaming: true,
  }
  messages.value.push(assistantMessage)
  await scrollToBottom()

  closeEventSource()
  eventSource = new EventSource(buildUnifiedChatSseUrl(userText, chatId.value))

  eventSource.onmessage = async (event) => {
    assistantMessage.content += `${event.data}\n\n`
    await scrollToBottom()
  }

  eventSource.onerror = async () => {
    closeEventSource()
    assistantMessage.streaming = false
    if (!assistantMessage.content) {
      assistantMessage.content = '连接已结束，未收到有效回复。请确认后端服务是否启动。'
    }
    isStreaming.value = false
    await scrollToBottom()
  }
}

function closeEventSource() {
  if (eventSource) {
    eventSource.close()
    eventSource = null
  }
}

async function scrollToBottom() {
  await nextTick()
  if (messageListRef.value) {
    messageListRef.value.scrollTop = messageListRef.value.scrollHeight
  }
}

onBeforeUnmount(() => {
  closeEventSource()
})
</script>
