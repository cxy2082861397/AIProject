<script setup>
import { ref, onMounted, onUnmounted } from 'vue'
import { Bot, MessagesSquare, LibraryBig, Sparkles } from 'lucide-vue-next'
import ChatPage from './components/ChatPage.vue'
import KnowledgePage from './components/KnowledgePage.vue'

const page = ref(location.hash === '#knowledge' ? 'knowledge' : 'chat')
function syncPage() {
  page.value = location.hash === '#knowledge' ? 'knowledge' : 'chat'
}
function navigate(target) {
  location.hash = target === 'knowledge' ? 'knowledge' : 'chat'
  page.value = target
}
onMounted(() => window.addEventListener('hashchange', syncPage))
onUnmounted(() => window.removeEventListener('hashchange', syncPage))
</script>

<template>
  <div class="app-shell">
    <aside class="sidebar">
      <div class="brand">
        <div class="brand-mark"><Bot :size="25" :stroke-width="2.2" /></div>
        <div class="brand-text"><strong>AI 问答小助手</strong><span>工作空间</span></div>
      </div>
      <div class="nav-caption">工作台</div>
      <nav class="navigation" aria-label="主导航">
        <button :class="{ active: page === 'chat' }" @click="navigate('chat')">
          <MessagesSquare :size="20" /><span>智能问答</span>
        </button>
        <button :class="{ active: page === 'knowledge' }" @click="navigate('knowledge')">
          <LibraryBig :size="20" /><span>知识库管理</span>
        </button>
      </nav>
      <div class="sidebar-foot"><Sparkles :size="16" /><span>AI 工作空间</span></div>
    </aside>
    <main class="main-area">
      <ChatPage v-show="page === 'chat'" />
      <KnowledgePage v-show="page === 'knowledge'" />
    </main>
  </div>
</template>
