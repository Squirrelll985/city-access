<template>
  <div>
    <div class="page-head"><div><span class="eyebrow">KEEP THE COMMUNITY HEALTHY</span><h1>用户管理</h1><p>查看用户资料并维护账号状态。</p></div><el-button text @click="load"><el-icon><Refresh /></el-icon>刷新</el-button></div>
    <section class="card panel table-card"><div class="panel-title"><div><h3>系统用户</h3><p>停用账号后，该用户将无法登录系统</p></div><el-tag type="success" effect="plain" round>{{ users.length }} 位用户</el-tag></div><el-table :data="users" v-loading="loading" style="width:100%"><el-table-column label="用户" min-width="190"><template #default="scope"><div class="table-user"><el-avatar :size="32">{{ String(scope.row.realName||scope.row.username).slice(0,1) }}</el-avatar><div><b>{{ scope.row.realName || '未设置昵称' }}</b><small class="muted">@{{ scope.row.username }}</small></div></div></template></el-table-column><el-table-column label="角色" width="125"><template #default="scope"><el-select v-model="scope.row.role" size="small" :disabled="scope.row.username===currentUsername" @change="changeRole(scope.row)"><el-option label="普通用户" value="USER"/><el-option label="管理员" value="ADMIN"/></el-select></template></el-table-column><el-table-column label="基础资料" min-width="190"><template #default="scope">{{ scope.row.sex || '—' }} · {{ scope.row.age || '—' }} 岁 · {{ scope.row.height || '—' }} cm</template></el-table-column><el-table-column prop="createdAt" label="注册时间" width="180"/><el-table-column label="状态" width="120"><template #default="scope"><el-switch v-model="scope.row.enabled" :active-value="1" :inactive-value="0" :disabled="scope.row.username===currentUsername" @change="toggle(scope.row)"/><span class="status-text" :class="scope.row.enabled?'ok':''">{{ scope.row.enabled?'正常':'已停用' }}</span></template></el-table-column></el-table><div v-if="!loading&&!users.length" class="empty-state">暂无用户数据</div></section>
  </div>
</template>
<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import api,{messageOf,rowsOf} from '../api'
const users=ref([]),loading=ref(false),currentUsername=JSON.parse(localStorage.getItem('campus_user')||'{}').username
async function load(){loading.value=true;try{users.value=rowsOf(await api.get('/users'))}catch(e){ElMessage.error(messageOf(e,'用户列表加载失败'))}finally{loading.value=false}}
async function update(row,body){try{await api.put(`/users/${row.id}`,body);ElMessage.success('用户信息已更新')}catch(e){ElMessage.error(messageOf(e));await load()}}
function toggle(row){update(row,{enabled:row.enabled})}function changeRole(row){update(row,{role:row.role})}
onMounted(load)
</script>
<style scoped>
.table-user small{display:block;margin-top:3px;font-size:9px}.status-text{font-size:9px;color:#c49475;margin-left:7px}.status-text.ok{color:#779679}.el-avatar{background:#e1ebdf;color:#638268;font-weight:700}
</style>
