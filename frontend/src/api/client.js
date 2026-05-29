import axios from 'axios'

export const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api'

export const http = axios.create({
  baseURL: API_BASE_URL,
  timeout: 30000,
})

export function buildUnifiedChatSseUrl(message, chatId) {
  const params = new URLSearchParams({
    message,
    chatId,
  })
  return `${API_BASE_URL}/ai/exercise_app/chat/unified/sse/emitter?${params.toString()}`
}
