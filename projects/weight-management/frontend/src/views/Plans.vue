<template>
  <div>
    <div class="page-head"><div><span class="eyebrow">SMALL STEPS, STEADY CHANGE</span><h1>减脂计划</h1><p>为目标设定温和、可持续的节奏，计划可以随时调整。</p></div><el-button type="primary" class="primary-button" @click="open()"><el-icon><Plus /></el-icon>新建计划</el-button></div>
    <section class="banner"><span class="banner-flower">✿</span><h2>给自己一个清晰的小目标</h2><p>适合自己的计划比快速的变化更重要。记录目标体重与每日热量预算，让好习惯逐渐发生。</p></section>
    <div v-if="plans.length" class="plan-grid">
      <article v-for="plan in plans" :key="plan.id" class="card plan-card">
        <div class="plan-top"><span class="plan-mark"><el-icon><Flag /></el-icon></span><el-tag :type="plan.status==='进行中'?'success':plan.status==='已完成'?'info':'warning'" effect="plain" round>{{ plan.status }}</el-tag></div>
        <h3>{{ plan.name }}</h3><p class="plan-note">{{ plan.note || '稳住节奏，循序渐进。' }}</p>
        <div class="plan-target"><span>目标体重</span><b>{{ plan.targetWeight ?? '--' }} <small>kg</small></b></div>
        <div class="plan-meta"><span><el-icon><Calendar /></el-icon>{{ plan.startDate || '—' }} 至 {{ plan.endDate || '未设结束日' }}</span><span><el-icon><Bowl /></el-icon>{{ plan.dailyCalorieTarget || '--' }} kcal / 天</span></div>
        <div class="plan-actions"><el-button text @click="open(plan)"><el-icon><Edit /></el-icon>编辑</el-button><el-button text type="danger" @click="remove(plan)"><el-icon><Delete /></el-icon>删除</el-button></div>
      </article>
    </div>
    <section v-else class="card empty-state"><div class="empty-flower">✿</div><h3>还没有制定计划</h3><p>从一个容易坚持的小目标开始吧。</p><el-button type="primary" class="primary-button" @click="open()">创建我的第一个计划</el-button></section>
    <el-dialog v-model="dialog" :title="form.id?'编辑计划':'新建减脂计划'" width="540px" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-position="top"><div class="form-grid"><el-form-item label="计划名称" prop="name"><el-input v-model="form.name" placeholder="例如：秋日轻盈计划" /></el-form-item><el-form-item label="计划状态"><el-select v-model="form.status" style="width:100%"><el-option label="进行中" value="进行中"/><el-option label="已完成" value="已完成"/><el-option label="已暂停" value="已暂停"/></el-select></el-form-item><el-form-item label="目标体重（kg）" prop="targetWeight"><el-input-number v-model="form.targetWeight" :min="25" :max="300" :precision="1" :step="0.5" style="width:100%" /></el-form-item><el-form-item label="每日热量目标（kcal）"><el-input-number v-model="form.dailyCalorieTarget" :min="800" :max="6000" :step="50" style="width:100%" /></el-form-item><el-form-item label="开始日期"><el-date-picker v-model="form.startDate" type="date" value-format="YYYY-MM-DD" style="width:100%" /></el-form-item><el-form-item label="结束日期"><el-date-picker v-model="form.endDate" type="date" value-format="YYYY-MM-DD" style="width:100%" /></el-form-item></div><el-form-item label="给自己的备注"><el-input v-model="form.note" type="textarea" :rows="3" maxlength="300" show-word-limit placeholder="写下你希望坚持的习惯或鼓励的话" /></el-form-item></el-form>
      <template #footer><el-button @click="dialog=false">取消</el-button><el-button type="primary" class="primary-button" :loading="saving" @click="save">保存计划</el-button></template>
    </el-dialog>
  </div>
</template>
<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import api, { messageOf, rowsOf, today } from '../api'
const plans=ref([]), dialog=ref(false),saving=ref(false),formRef=ref()
const blank=()=>({id:null,name:'',dailyCalorieTarget:null,targetWeight:null,startDate:today(),endDate:null,status:'进行中',note:''})
const form=reactive(blank())
const rules={name:[{required:true,message:'请填写计划名称',trigger:'blur'}],targetWeight:[{required:true,message:'请设置目标体重',trigger:'change'}]}
async function load(){try{plans.value=rowsOf(await api.get('/plans'))}catch(e){ElMessage.error(messageOf(e))}}
function open(item){Object.assign(form,blank(),item||{});dialog.value=true}
async function save(){await formRef.value.validate();saving.value=true;try{const payload={...form};if(!payload.endDate)payload.endDate=null;const result=form.id?await api.put(`/plans/${form.id}`,payload):await api.post('/plans',payload);if(result?.id&&form.id==null)plans.value.unshift(result);else await load();dialog.value=false;ElMessage.success('计划已保存')}catch(e){ElMessage.error(messageOf(e))}finally{saving.value=false}}
async function remove(plan){try{await ElMessageBox.confirm(`确定删除「${plan.name}」吗？`,'删除计划',{type:'warning',confirmButtonText:'删除',cancelButtonText:'再想想'});await api.delete(`/plans/${plan.id}`);plans.value=plans.value.filter(x=>x.id!==plan.id);ElMessage.success('计划已删除')}catch(e){if(e!=='cancel')ElMessage.error(messageOf(e))}}
onMounted(load)
</script>
<style scoped>
.plan-grid{display:grid;grid-template-columns:repeat(3,minmax(0,1fr));gap:15px}.plan-card{padding:20px;min-height:248px}.plan-top{display:flex;align-items:center;justify-content:space-between}.plan-mark{width:36px;height:36px;background:#eef4eb;color:#779475;border-radius:11px;display:grid;place-items:center}.plan-card h3{font-size:15px;color:#46594a;margin:15px 0 5px}.plan-note{font-size:10px;color:#9aa49a;min-height:27px;margin:0}.plan-target{display:flex;align-items:flex-end;justify-content:space-between;padding:12px 0;border-bottom:1px solid #eff2ed}.plan-target span{font-size:10px;color:#9ca69c}.plan-target b{font-size:20px;color:#5e7d61}.plan-target small{font-size:10px;font-weight:400;color:#9ca69c}.plan-meta{display:grid;gap:8px;padding:12px 0;color:#879489;font-size:9px}.plan-meta span{display:flex;align-items:center;gap:6px}.plan-actions{border-top:1px solid #eff2ed;padding-top:8px;display:flex;justify-content:flex-end}.empty-state{padding:60px 20px}.empty-flower{font-size:43px;color:#aec4a7}.empty-state h3{color:#526754}.empty-state p{font-size:11px;color:#9da79c;margin-bottom:19px}
@media(max-width:950px){.plan-grid{grid-template-columns:repeat(2,minmax(0,1fr))}}@media(max-width:600px){.plan-grid{grid-template-columns:1fr}}
</style>
