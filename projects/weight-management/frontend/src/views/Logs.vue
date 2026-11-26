<template>
  <div>
    <div class="page-head"><div><span class="eyebrow">AUDIT WITH CLARITY</span><h1>操作日志</h1><p>记录登录、数据维护和系统管理操作，便于追踪。</p></div><el-button text @click="load"><el-icon><Refresh /></el-icon>刷新</el-button></div>
    <section class="card panel table-card"><div class="panel-title"><div><h3>最近操作</h3><p>管理员可以查看所有用户的系统操作</p></div><el-tag effect="plain" round>{{ total }} 条记录</el-tag></div><el-table :data="logs" v-loading="loading" style="width:100%"><el-table-column prop="createdAt" label="时间" width="180"/><el-table-column label="操作者" width="150"><template #default="scope"><b>{{ scope.row.username }}</b><span class="muted log-role">{{ scope.row.role==='ADMIN'?'管理员':'普通用户' }}</span></template></el-table-column><el-table-column label="动作" width="115"><template #default="scope"><el-tag size="small" effect="plain" :type="tagType(scope.row.action)">{{ actionText(scope.row.action) }}</el-tag></template></el-table-column><el-table-column prop="module" label="模块" width="120"/><el-table-column prop="detail" label="操作详情" min-width="240"><template #default="scope">{{ scope.row.detail || '—' }}</template></el-table-column><el-table-column prop="target" label="目标" width="130"><template #default="scope"><span class="muted">{{ scope.row.target || '—' }}</span></template></el-table-column></el-table><div v-if="!loading&&!logs.length" class="empty-state">暂无操作日志</div><div class="pager" v-if="total>pageSize"><el-pagination background layout="prev, pager, next" :page-size="pageSize" :total="total" v-model:current-page="page" @current-change="load"/></div></section>
  </div>
</template>
<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import api,{messageOf,rowsOf} from '../api'
const logs=ref([]),total=ref(0),page=ref(1),pageSize=12,loading=ref(false)
const actionText=x=>({LOGIN:'登录',REGISTER:'注册',CREATE:'新增',UPDATE:'更新',DELETE:'删除',UPLOAD:'上传',DOWNLOAD:'下载'}[x]||x||'操作'),tagType=x=>x==='DELETE'?'danger':x==='LOGIN'||x==='REGISTER'?'success':x==='UPDATE'?'warning':''
async function load(){loading.value=true;try{const data=await api.get('/logs',{params:{page:page.value,size:pageSize}});logs.value=rowsOf(data);total.value=Number(data?.total||logs.value.length)}catch(e){ElMessage.error(messageOf(e,'日志加载失败'))}finally{loading.value=false}}
onMounted(load)
</script>
<style scoped>
.log-role{display:block;font-size:9px;margin-top:3px}.pager{display:flex;justify-content:flex-end;padding-top:17px}
</style>
