<template>
  <main class="home-shell app-surface">
    <nav class="topbar">
      <span class="brand-mark">H</span>
      <span class="brand-name">HRUP AI FITNESS</span>
    </nav>

    <section class="home-hero">
      <div class="hero-copy">
        <p class="eyebrow">智能训练 · 知识检索 · 工具执行</p>
        <h1>AI 智能健身助手</h1>
        <p class="hero-text">
          进入聊天室，完成训练动作问答、增肌减脂建议、恢复营养指导、计划生成和文件类任务。
        </p>
        <button class="primary-action" type="button" @click="enterChat">
          进入智能健身助手
        </button>
      </div>

      <div class="hero-panel" aria-hidden="true">
        <div class="metric-card accent-forest">
          <span>RAG</span>
          <strong>健身知识问答</strong>
        </div>
        <div class="metric-card accent-clay">
          <span>Agent</span>
          <strong>复杂任务规划</strong>
        </div>
        <div class="metric-card accent-leaf">
          <span>Tools</span>
          <strong>联网与文件生成</strong>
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
