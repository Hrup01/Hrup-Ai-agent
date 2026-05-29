<template>
  <main class="home-shell">
    <section class="home-hero">
      <div class="hero-copy">
        <p class="eyebrow">HRUP AI FITNESS</p>
        <h1>AI 智能健身助手</h1>
        <p class="hero-text">
          进入聊天室，获取训练动作、增肌减脂、恢复营养、计划生成和工具执行支持。
        </p>
        <button class="primary-action" type="button" @click="enterChat">
          进入智能健身助手
        </button>
      </div>
      <div class="hero-panel" aria-hidden="true">
        <div class="metric-card">
          <span>训练</span>
          <strong>计划生成</strong>
        </div>
        <div class="metric-card">
          <span>知识库</span>
          <strong>RAG 检索</strong>
        </div>
        <div class="metric-card">
          <span>工具</span>
          <strong>自主调用</strong>
        </div>
      </div>
    </section>
  </main>
</template>

<script setup>
import { useRouter } from 'vue-router'

const router = useRouter()

function enterChat() {
  router.push('/chat')
}
</script>
