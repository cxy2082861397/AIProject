<script setup>
import { ref, computed, onMounted, onUnmounted, watch } from 'vue'
import { Upload, Trash2, Search, FileText, ChevronLeft, ChevronRight, LibraryBig, X, LoaderCircle } from 'lucide-vue-next'
import { api, errorMessage } from '../api'

const name = ref('')
const page = ref(1)
const items = ref([])
const total = ref(0)
const loading = ref(false)
const selected = ref(new Set())
const uploadOpen = ref(false)
const deleteOpen = ref(false)
const files = ref([])
const working = ref(false)
const notice = ref('')
const noticeType = ref('success')
const fileInput = ref(null)
const pages = computed(() => Math.max(1, Math.ceil(total.value / 20)))
const allSelected = computed(() => items.value.length > 0 && items.value.every(item => selected.value.has(item.id)))
let timer
let request = 0
function announce(message, type = 'success') {
  notice.value = message
  noticeType.value = type
}
async function load() {
  const serial = ++request
  loading.value = true
  try {
    const { data } = await api.get('/knowledge/files', { params: { name: name.value, page: page.value } })
    if (serial !== request) return
    items.value = data.items
    total.value = data.total
    if (page.value > pages.value) {
      page.value = pages.value
      await load()
    }
  } catch (e) {
    if (serial === request) announce(errorMessage(e), 'error')
  } finally {
    if (serial === request) loading.value = false
  }
}
watch(name, () => {
  clearTimeout(timer)
  timer = setTimeout(() => {
    page.value = 1
    selected.value = new Set()
    load()
  }, 300)
})
onMounted(load)
onUnmounted(() => clearTimeout(timer))
function toggle(id) {
  const next = new Set(selected.value)
  next.has(id) ? next.delete(id) : next.add(id)
  selected.value = next
}
function toggleAll() {
  const next = new Set(selected.value)
  items.value.forEach(item => allSelected.value ? next.delete(item.id) : next.add(item.id))
  selected.value = next
}
function changePage(next) {
  if (next < 1 || next > pages.value || next === page.value) return
  page.value = next
  load()
}
function choose(event) { files.value = Array.from(event.target.files || []) }
function openUpload() { files.value = []; uploadOpen.value = true }
async function upload() {
  if (!files.value.length || working.value) return
  working.value = true
  const failed = []
  let success = 0
  for (const file of files.value) {
    const body = new FormData()
    body.append('file', file)
    try {
      await api.post('/knowledge/files', body, { timeout: 0 })
      success++
    } catch (e) { failed.push(file.name + '：' + errorMessage(e)) }
  }
  working.value = false
  uploadOpen.value = false
  files.value = []
  announce((success ? '成功上传 ' + success + ' 个文件。' : '') + failed.join('；'), failed.length ? 'error' : 'success')
  page.value = 1
  await load()
}
async function remove() {
  if (!selected.value.size || working.value) return
  working.value = true
  const failed = []
  let success = 0
  for (const id of selected.value) {
    try { await api.delete('/knowledge/files/' + encodeURIComponent(id)); success++ }
    catch { failed.push(id) }
  }
  selected.value = new Set(failed)
  working.value = false
  deleteOpen.value = false
  announce('已删除 ' + success + ' 个文件。' + (failed.length ? '另有 ' + failed.length + ' 个删除失败，请重试。' : ''), failed.length ? 'error' : 'success')
  await load()
}
function formatDate(value) { return value ? value.replace('T', ' ').slice(0, 19) : '—' }
</script>

<template>
  <section class="page knowledge-page">
    <header class="page-header">
      <div><div class="eyebrow">工作空间 / 知识库管理</div><h1>知识库管理</h1></div>
    </header>
    <div class="knowledge-card">
      <div class="card-intro">
        <div class="intro-icon"><LibraryBig :size="22" /></div>
        <div><h2>知识库资料</h2><p>上传文档，为 AI 问答提供可检索的知识。</p></div>
      </div>
      <div class="toolbar">
        <div class="tool-buttons">
          <button class="button pill primary" @click="openUpload"><Upload :size="17" />上传文件</button>
          <button class="button pill danger" :disabled="!selected.size" @click="deleteOpen = true"><Trash2 :size="17" />删除文件</button>
        </div>
        <label class="search-box"><Search :size="17" /><span>文件名称</span><input v-model="name" placeholder="模糊查找文件" /></label>
      </div>
      <div v-if="notice" class="notice" :class="noticeType"><span>{{ notice }}</span><button aria-label="关闭提示" @click="notice = ''"><X :size="16" /></button></div>
      <div class="table-wrap">
        <table>
          <thead><tr>
            <th class="check-col"><input type="checkbox" aria-label="选择本页全部文件" :checked="allSelected" :disabled="!items.length" @change="toggleAll" /></th>
            <th>文件名称</th><th>上传时间</th><th>文件后缀名</th>
          </tr></thead>
          <tbody>
            <tr v-if="loading"><td colspan="4" class="empty-cell">正在加载…</td></tr>
            <tr v-else-if="!items.length"><td colspan="4" class="empty-cell">暂无文件，点击上传文件添加资料。</td></tr>
            <tr v-for="item in loading ? [] : items" :key="item.id" :class="{ selected: selected.has(item.id) }">
              <td class="check-col"><input type="checkbox" :aria-label="'选择 ' + item.fileName" :checked="selected.has(item.id)" @change="toggle(item.id)" /></td>
              <td><span class="file-name"><FileText :size="18" />{{ item.fileName }}</span></td>
              <td>{{ formatDate(item.uploadedAt) }}</td><td><span class="extension">{{ item.extension }}</span></td>
            </tr>
          </tbody>
        </table>
      </div>
      <div class="pagination">
        <span>共 {{ total }} 个文件 · 已选择 {{ selected.size }} 个</span>
        <div class="pager">
          <button aria-label="上一页" :disabled="page <= 1" @click="changePage(page - 1)"><ChevronLeft :size="17" /></button>
          <span>{{ page }} / {{ pages }}</span>
          <button aria-label="下一页" :disabled="page >= pages" @click="changePage(page + 1)"><ChevronRight :size="17" /></button>
        </div>
      </div>
    </div>
    <div v-if="uploadOpen" class="modal-backdrop" @click.self="!working && (uploadOpen = false)">
      <div class="modal" role="dialog" aria-modal="true" aria-labelledby="upload-title">
        <div class="modal-heading"><h2 id="upload-title">上传知识库文件</h2><button :disabled="working" aria-label="关闭" @click="uploadOpen = false"><X :size="20" /></button></div>
        <p>支持 TXT、Markdown、PDF 和 DOCX，每个文件最大 20 MB。</p>
        <input ref="fileInput" class="file-input" type="file" accept=".txt,.md,.pdf,.docx" multiple @change="choose" />
        <button class="file-picker" :disabled="working" @click="fileInput.click()"><Upload :size="21" />选择文件</button>
        <ul v-if="files.length" class="chosen-files"><li v-for="(file, i) in files" :key="i">{{ file.name }}</li></ul>
        <div class="modal-actions">
          <button class="button secondary" :disabled="working" @click="uploadOpen = false">取消</button>
          <button class="button primary" :disabled="!files.length || working" @click="upload"><LoaderCircle v-if="working" class="spin" :size="16" />{{ working ? '上传并索引中…' : '确认上传' }}</button>
        </div>
      </div>
    </div>
    <div v-if="deleteOpen" class="modal-backdrop" @click.self="!working && (deleteOpen = false)">
      <div class="modal" role="dialog" aria-modal="true" aria-labelledby="delete-title">
        <div class="modal-heading"><h2 id="delete-title">删除所选文件</h2><button :disabled="working" aria-label="关闭" @click="deleteOpen = false"><X :size="20" /></button></div>
        <p>确定删除选中的 {{ selected.size }} 个文件及其知识库索引？此操作无法撤销。</p>
        <div class="modal-actions">
          <button class="button secondary" :disabled="working" @click="deleteOpen = false">取消</button>
          <button class="button danger" :disabled="working" @click="remove">{{ working ? '删除中…' : '确认删除' }}</button>
        </div>
      </div>
    </div>
  </section>
</template>
