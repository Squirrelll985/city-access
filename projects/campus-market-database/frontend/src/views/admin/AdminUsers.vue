<script setup>
import { onMounted, ref } from 'vue'
import * as api from '../../api.js'

const rows = ref([])
const err = ref('')

onMounted(async () => {
  try {
    rows.value = await api.getUsers()
  } catch (e) {
    err.value = api.formatErr(e)
  }
})
</script>

<template>
  <div>
    <h2>用户管理</h2>
    <p v-if="err" class="err">{{ err }}</p>
    <div class="table-wrap">
      <table>
        <thead>
          <tr>
            <th>ID</th>
            <th>姓名</th>
            <th>手机</th>
            <th>角色</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="u in rows" :key="u.userId">
            <td>{{ u.userId }}</td>
            <td>{{ u.userName }}</td>
            <td>{{ u.phone }}</td>
            <td><span class="badge badge-ok">{{ u.role }}</span></td>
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
</style>
