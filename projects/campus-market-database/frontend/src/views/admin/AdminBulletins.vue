<script setup>
import { onMounted, ref } from 'vue'
import * as api from '../../api.js'

const rows = ref([])
const err = ref('')
const title = ref('平台提醒')
const content = ref('')

async function load() {
  try {
    rows.value = await api.adminBulletins()
  } catch (e) {
    err.value = api.formatErr(e)
  }
}

onMounted(load)

async function add() {
  err.value = ''
  try {
    await api.adminAddBulletin({ title: title.value, content: content.value })
    content.value = ''
    await load()
  } catch (e) {
    err.value = api.formatErr(e)
  }
}

async function del(id) {
  if (!confirm('删除该公告？')) return
  try {
    await api.adminDeleteBulletin(id)
    await load()
  } catch (e) {
    err.value = api.formatErr(e)
  }
}
</script>

<template>
  <div>
    <h2>公告管理</h2>
    <p v-if="err" class="err">{{ err }}</p>
    <div class="card panel">
      <h3>发布新公告</h3>
      <div class="field">
        <label>标题</label>
        <input v-model="title" class="input" />
      </div>
      <div class="field">
        <label>内容</label>
        <textarea v-model="content" class="textarea" rows="3" />
      </div>
      <button type="button" class="btn btn-primary" @click="add">发布</button>
    </div>
    <div class="table-wrap">
      <table>
        <thead>
          <tr>
            <th>标题</th>
            <th>内容摘要</th>
            <th>操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="b in rows" :key="b.id">
            <td>{{ b.title }}</td>
            <td>{{ b.content?.slice(0, 48) }}{{ (b.content?.length || 0) > 48 ? '…' : '' }}</td>
            <td>
              <button type="button" class="btn btn-danger btn-xs" @click="del(b.id)">删除</button>
            </td>
          </tr>
        </tbody>
      </table>
    </div>
  </div>
</template>

<style scoped>
h2 {
  margin: 0 0 1rem;
}
h3 {
  margin: 0 0 0.75rem;
  font-size: 0.95rem;
}
.panel {
  padding: 1rem;
  margin-bottom: 1rem;
}
.btn-xs {
  font-size: 0.75rem;
  padding: 0.25rem 0.5rem;
}
</style>
