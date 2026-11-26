<template>
  <div class="shell">
    <aside class="sidebar">
      <div class="brand"><div class="brand-mark">✚</div><div><b>康邻药房</b><small>PHARMACY CLOUD</small></div></div>
      <div class="menu-cap">工作台</div>
      <el-menu router :default-active="$route.path" class="nav-menu">
        <el-menu-item index="/dashboard"><span class="nav-ico">◫</span>经营总览</el-menu-item>
        <div class="menu-cap">库存管理</div>
        <el-menu-item index="/medicines"><span class="nav-ico">▤</span>药品档案</el-menu-item>
        <el-menu-item index="/suppliers"><span class="nav-ico">⌂</span>供应商</el-menu-item>
        <el-menu-item index="/inbounds"><span class="nav-ico">↙</span>采购入库</el-menu-item>
        <div class="menu-cap">系统</div>
        <el-menu-item index="/files"><span class="nav-ico">▧</span>文件中心</el-menu-item>
        <el-menu-item index="/logs"><span class="nav-ico">◷</span>操作日志</el-menu-item>
        <el-menu-item v-if="isAdmin" index="/users"><span class="nav-ico">♙</span>用户管理</el-menu-item>
      </el-menu>
      <div class="sidebar-bottom">
        <div class="help-card"><span>✦</span><b>{{isAdmin?'管理员工作台':'操作员工作台'}}</b><p>{{isAdmin?'可维护账号、药品和供应商资料':'药品与供应商资料为只读，入库操作会同步库存'}}</p></div>
        <div class="user-mini"><el-avatar :size="38" style="background:#dbe7ff;color:#356df3">{{initial}}</el-avatar><div class="user-info"><b>{{user.real_name||user.realName||user.username}}</b><small><el-tag :type="isAdmin?'':'success'" size="small" effect="light">{{isAdmin?'系统管理员':'库存操作员'}}</el-tag></small></div><el-dropdown><span class="more">···</span><template #dropdown><el-dropdown-menu><el-dropdown-item @click="$router.push('/profile')">个人资料</el-dropdown-item><el-dropdown-item divided @click="logout">退出登录</el-dropdown-item></el-dropdown-menu></template></el-dropdown></div>
      </div>
    </aside>
    <main class="main-area">
      <header class="topbar"><div><span class="crumb">康邻药房</span><span class="sep">/</span><b>{{pageName}}</b></div><div class="top-actions"><el-tag :type="isAdmin?'':'success'" effect="plain" round>{{isAdmin?'管理员':'操作员'}}</el-tag><span class="today">⌁　{{today}}</span><el-avatar :size="34" style="background:#eaf0ff;color:#356df3">{{initial}}</el-avatar></div></header>
      <router-view />
    </main>
  </div>
</template>
<script setup>
import { computed, ref, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import api from '../api'
const route = useRoute(), router = useRouter()
const user = ref(JSON.parse(localStorage.getItem('campus_user') || '{}'))
const isAdmin = computed(() => user.value.role === 'ADMIN')
const pageName = computed(() => ({ '/dashboard':'经营总览','/medicines':'药品档案','/suppliers':'供应商管理','/inbounds':'采购入库','/files':'文件中心','/logs':'操作日志','/profile':'个人资料','/users':'用户管理' }[route.path] || '工作台'))
const today = new Intl.DateTimeFormat('zh-CN', { dateStyle: 'full' }).format(new Date())
const initial = computed(() => String(user.value.real_name || user.value.realName || user.value.username || '康').slice(0, 1))
onMounted(async () => {
  try { const me = await api.get('/auth/me'); user.value = me; localStorage.setItem('campus_user', JSON.stringify(me)) }
  catch (e) { if (e.response?.status === 401) { localStorage.removeItem('campus_user'); localStorage.removeItem('campus_token'); router.replace('/login') } }
})
function logout() { localStorage.removeItem('campus_token'); localStorage.removeItem('campus_user'); router.push('/login'); ElMessage.success('已安全退出') }
</script>
<style scoped>
.shell{min-height:100vh;display:flex}.sidebar{width:250px;background:#fff;min-height:100vh;padding:24px 15px;display:flex;flex-direction:column;box-shadow:3px 0 20px rgba(45,66,108,.035);z-index:2}.brand{display:flex;align-items:center;gap:12px;padding:0 12px 32px}.brand-mark{height:40px;width:40px;background:linear-gradient(135deg,#2d72fa,#54a1ff);color:white;border-radius:13px;display:grid;place-items:center;font-size:25px;box-shadow:0 7px 14px #b8ceff}.brand b{display:block;font-size:17px}.brand small{display:block;color:#9aa6b9;font-size:9px;letter-spacing:1.2px;margin-top:3px}.menu-cap{color:#a4afc0;font-size:11px;letter-spacing:1px;padding:10px 14px 7px}.nav-menu{border:0}.nav-menu :deep(.el-menu-item){height:46px;margin:3px 0;border-radius:9px;color:#66738b;font-weight:500}.nav-menu :deep(.el-menu-item.is-active){background:#edf3ff;color:#356df3}.nav-ico{width:28px;font-size:18px}.sidebar-bottom{margin-top:auto}.help-card{margin:14px 5px;padding:16px;border-radius:13px;background:linear-gradient(135deg,#f0f5ff,#f8f9ff);color:#4c73c9}.help-card span{font-size:18px;margin-right:8px}.help-card b{font-size:13px}.help-card p{font-size:11px;color:#8290aa;line-height:1.5;margin:7px 0 0}.user-mini{padding:15px 8px 4px;border-top:1px solid #f0f2f6;display:flex;align-items:center;gap:10px}.user-info{flex:1;min-width:0}.user-info b,.user-info small{display:block;white-space:nowrap;overflow:hidden;text-overflow:ellipsis}.user-info b{font-size:12px}.user-info small{font-size:10px;margin-top:4px}.more{font-size:20px;color:#8390a4;cursor:pointer}.main-area{flex:1;min-width:0}.topbar{height:70px;background:#fff;border-bottom:1px solid #edf0f5;display:flex;align-items:center;justify-content:space-between;padding:0 30px;color:#8995a9;font-size:13px}.topbar b{color:#263652}.sep{margin:0 11px;color:#c6cfdd}.top-actions{display:flex;align-items:center;gap:20px}.today{color:#8491a6}@media(max-width:800px){.sidebar{width:205px;padding:18px 10px}.topbar{padding:0 16px}.today{display:none}}
</style>
