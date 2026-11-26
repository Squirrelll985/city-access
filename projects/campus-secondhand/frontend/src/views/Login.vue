<template>
  <div class="login-screen">
    <div class="login-brand"><span class="brand-mark">拾</span><strong>校园拾光</strong><span class="brand-divider"></span><small>把喜欢的，继续传递</small></div>
    <div class="login-layout"><section class="login-story"><div class="story-kicker"><i></i> CAMPUS SECONDHAND MARKET</div><h1>让每一件闲置，<br/><em>遇见新的故事。</em></h1><p>从课本到灵感，从宿舍到远方。<br/>在熟悉的校园里，开启一场温柔又有趣的循环。</p><div class="story-pills"><span>✦ 发现好物</span><span>◌ 交换心意</span><span>↗ 让资源流动</span></div><div class="story-art"><div class="art-sun"></div><div class="art-card art-one"><span class="art-icon">◎</span><small>胶片相机</small><b>¥ 399</b></div><div class="art-card art-two"><span class="art-icon">▤</span><small>人文阅读</small><b>¥ 28</b></div><div class="art-card art-three"><span class="art-icon">♧</span><small>日常好物</small><b>¥ 56</b></div><div class="art-line"></div><div class="art-caption">SOMETHING OLD, SOMETHING NEW.</div><span class="spark spark-a">✳</span><span class="spark spark-b">✧</span></div></section>
      <section class="login-card"><div class="card-top"><div class="card-mark">早上好，<span>同学</span> <i>☀</i></div><div class="card-title">{{ register?'创建你的账户':'欢迎回来' }}</div><div class="card-subtitle">{{ register?'加入拾光，开启校园好物交换之旅。':'登录后，发现校园里的下一件心头好。' }}</div></div>
        <el-form ref="formRef" :model="form" :rules="rules" label-position="top" @keyup.enter="submit"><el-form-item v-if="register" label="怎么称呼你" prop="name"><el-input v-model="form.name" placeholder="输入你的姓名" size="large"><template #prefix><el-icon><User /></el-icon></template></el-input></el-form-item><el-form-item label="校园账号" prop="username"><el-input v-model="form.username" placeholder="请输入用户名" size="large" autocomplete="username"><template #prefix><el-icon><User /></el-icon></template></el-input></el-form-item><el-form-item label="登录密码" prop="password"><el-input v-model="form.password" type="password" show-password placeholder="请输入密码" size="large" autocomplete="current-password"><template #prefix><el-icon><Lock /></el-icon></template></el-input></el-form-item><div v-if="!register" class="form-options"><el-checkbox v-model="remember">记住我</el-checkbox><a href="#" @click.prevent="ElMessage.info('请联系校园管理员重置密码')">忘记密码？</a></div><el-button class="login-submit" type="primary" size="large" :loading="loading" @click="submit">{{ register?'创建账户':'登录集市' }} <el-icon><ArrowRight /></el-icon></el-button></el-form>
        <div class="register-line">{{ register?'已经有账号了？':'还没有账号？' }} <a @click="toggle">{{ register?'立即登录':'创建一个账户' }} <span>↗</span></a></div><div class="login-separator"><span></span><small>安全、友好的校园社区</small><span></span></div><div class="login-note"><el-icon><Lock /></el-icon> 你的校园身份与个人信息受到安全保护</div>
      </section></div><footer class="login-footer"><span>© 2026 校园拾光 · 每一次流转，都是新的开始</span><span><a>用户协议</a><a>隐私政策</a></span></footer>
  </div>
</template>
<script setup>
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { User, Lock, ArrowRight } from '@element-plus/icons-vue'
import api from '../api'
const router=useRouter(),formRef=ref(),loading=ref(false),register=ref(false),remember=ref(true)
const form=reactive({username:'',password:'',name:''})
const rules={username:[{required:true,message:'请输入校园账号',trigger:'blur'},{min:3,message:'用户名至少 3 位',trigger:'blur'}],password:[{required:true,message:'请输入密码',trigger:'blur'},{min:6,message:'密码至少 6 位',trigger:'blur'}],name:[{required:true,message:'请输入姓名',trigger:'blur'}]}
function toggle(){register.value=!register.value;form.password=''}
async function submit(){try{await formRef.value.validate();loading.value=true;if(register.value){await api.post('/auth/register',{username:form.username,password:form.password,name:form.name});ElMessage.success('账户创建成功，请登录');register.value=false;form.password=''}else{const data=await api.post('/auth/login',{username:form.username,password:form.password});localStorage.setItem('campus_token',data.token);localStorage.setItem('campus_user',JSON.stringify(data.user));router.push('/');ElMessage.success(`欢迎回来，${data.user.name}`)}}catch(e){}finally{loading.value=false}}
</script>
