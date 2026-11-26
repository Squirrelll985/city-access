<template>
  <div>
    <div class="page-head">
      <div><span class="eyebrow">NOURISH WITH INTENTION</span><h1>饮食日记</h1><p>把每一餐好好记下来，让营养与目标之间更有方向。</p></div>
      <el-button type="primary" class="primary-button" @click="openCreate"><el-icon><Plus /></el-icon>记录一餐</el-button>
    </div>

    <section class="diet-banner">
      <div class="diet-banner-copy"><span>今日饮食概览</span><strong>{{ selectedDateLabel }}</strong><p>记录食物与分量，营养数据将根据食物库自动计算。</p></div>
      <div class="calorie-ring"><div><b>{{ Math.round(totals.calories) }}</b><small>千卡摄入</small></div></div>
      <div class="diet-banner-side"><div><b>{{ meals.length }}</b><span>餐次记录</span></div><el-progress :percentage="calorieProgress" :show-text="false" color="#95ad80"/><small>建议摄入约 {{ targetCalories }} 千卡 / 日</small></div>
    </section>

    <div class="diet-summary">
      <div class="nutrient nutrient-c"><span>蛋白质</span><b>{{ totals.protein.toFixed(1) }}<small> g</small></b><i>构建身体的基础</i></div>
      <div class="nutrient nutrient-b"><span>碳水化合物</span><b>{{ totals.carbs.toFixed(1) }}<small> g</small></b><i>温和补充日常能量</i></div>
      <div class="nutrient nutrient-f"><span>脂肪</span><b>{{ totals.fat.toFixed(1) }}<small> g</small></b><i>均衡摄取优质脂肪</i></div>
      <div class="nutrient nutrient-m"><span>平均每餐</span><b>{{ meals.length ? Math.round(totals.calories / meals.length) : 0 }}<small> 千卡</small></b><i>{{ meals.length ? '继续保持规律记录' : '添加今天的第一餐' }}</i></div>
    </div>

    <div class="card panel meal-panel">
      <div class="panel-title meal-title"><div><h3>每日餐单</h3><p>您的饮食记录仅对本人可见</p></div><div class="toolbar compact-toolbar"><el-date-picker v-model="selectedDate" type="date" value-format="YYYY-MM-DD" placeholder="选择日期" @change="loadMeals"/><el-select v-model="mealFilter" clearable placeholder="全部餐次"><el-option v-for="item in mealTypes" :key="item" :label="item" :value="item"/></el-select></div></div>
      <div v-if="loading" class="empty-state">正在整理您的饮食记录…</div>
      <el-table v-else-if="filteredMeals.length" :data="filteredMeals" style="width:100%" class="meal-table" row-class-name="meal-row">
        <el-table-column label="食物" min-width="220"><template #default="scope"><div class="meal-food"><div class="food-dot"><el-icon><Dish /></el-icon></div><div><b>{{ scope.row.foodName || '自定义食物' }}</b><small>{{ scope.row.recordDate || '—' }}</small></div></div></template></el-table-column>
        <el-table-column label="餐次" width="110"><template #default="scope"><span class="meal-pill" :class="mealClass(scope.row.mealType)">{{ scope.row.mealType || '加餐' }}</span></template></el-table-column>
        <el-table-column label="份量" width="100"><template #default="scope">{{ scope.row.grams || 0 }} <span class="muted">g</span></template></el-table-column>
        <el-table-column label="能量" width="120"><template #default="scope"><b class="number-strong">{{ Math.round(scope.row.calories || 0) }}</b> <span class="muted">千卡</span></template></el-table-column>
        <el-table-column label="营养构成" min-width="180"><template #default="scope"><span class="macro-chip">P {{ Number(scope.row.protein || 0).toFixed(1) }}</span><span class="macro-chip">C {{ Number(scope.row.carbs || 0).toFixed(1) }}</span><span class="macro-chip">F {{ Number(scope.row.fat || 0).toFixed(1) }}</span></template></el-table-column>
        <el-table-column label="操作" width="125" fixed="right"><template #default="scope"><el-button link type="primary" @click="openEdit(scope.row)">编辑</el-button><el-button link type="danger" @click="removeMeal(scope.row)">删除</el-button></template></el-table-column>
      </el-table>
      <div v-else class="empty-state"><el-icon><Bowl /></el-icon><p>这一天还没有饮食记录</p><el-button class="primary-button" type="primary" plain @click="openCreate">记下第一餐</el-button></div>
    </div>

    <el-dialog v-model="dialogVisible" :title="editing ? '编辑饮食记录' : '记录一餐'" width="530px" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-position="top" class="diet-form">
        <el-form-item label="食物" prop="foodId"><el-select v-model="form.foodId" filterable placeholder="搜索并选择食物" style="width:100%" @change="syncNutrition"><el-option v-for="food in foods" :key="food.id" :label="`${food.name} · ${Math.round(food.calories || 0)} 千卡/100g`" :value="food.id"/><template #empty><div class="select-empty">食物库暂时没有内容，请联系管理员维护。</div></template></el-select></el-form-item>
        <div class="form-grid"><el-form-item label="餐次" prop="mealType"><el-select v-model="form.mealType" style="width:100%"><el-option v-for="item in mealTypes" :key="item" :label="item" :value="item"/></el-select></el-form-item><el-form-item label="日期" prop="recordDate"><el-date-picker v-model="form.recordDate" type="date" value-format="YYYY-MM-DD" style="width:100%"/></el-form-item><el-form-item label="份量（克）" prop="grams"><el-input-number v-model="form.grams" :min="1" :max="3000" :step="10" controls-position="right" style="width:100%" @change="syncNutrition"/></el-form-item><el-form-item label="预计能量（千卡）"><el-input :model-value="Math.round(preview.calories)" disabled><template #append>kcal</template></el-input></el-form-item></div>
        <div class="nutrition-preview"><span>本餐营养估算</span><b>{{ preview.protein.toFixed(1) }}g 蛋白质</b><b>{{ preview.carbs.toFixed(1) }}g 碳水</b><b>{{ preview.fat.toFixed(1) }}g 脂肪</b></div>
      </el-form>
      <template #footer><el-button @click="dialogVisible=false">取消</el-button><el-button type="primary" class="primary-button" :loading="saving" @click="saveMeal">保存记录</el-button></template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import api, { messageOf, rowsOf, today } from '../api'

const mealTypes = ['早餐', '午餐', '晚餐', '加餐']
const loading = ref(false), saving = ref(false), meals = ref([]), foods = ref([]), selectedDate = ref(today()), mealFilter = ref(''), dialogVisible = ref(false), editing = ref(null), formRef = ref()
const targetCalories = ref(1800)
const form = reactive({ foodId: null, mealType: '早餐', grams: 100, recordDate: today() })
const rules = { foodId: [{ required: true, message: '请选择食物', trigger: 'change' }], mealType: [{ required: true, message: '请选择餐次', trigger: 'change' }], recordDate: [{ required: true, message: '请选择日期', trigger: 'change' }], grams: [{ required: true, message: '请填写份量', trigger: 'change' }] }
const selectedDateLabel = computed(() => selectedDate.value === today() ? '今天' : selectedDate.value || '全部日期')
const filteredMeals = computed(() => mealFilter.value ? meals.value.filter(item => item.mealType === mealFilter.value) : meals.value)
const totals = computed(() => meals.value.reduce((all, meal) => { all.calories += Number(meal.calories || 0); all.protein += Number(meal.protein || 0); all.carbs += Number(meal.carbs || 0); all.fat += Number(meal.fat || 0); return all }, { calories: 0, protein: 0, carbs: 0, fat: 0 }))
const calorieProgress = computed(() => Math.min(100, Math.round(totals.value.calories / Math.max(1, targetCalories.value) * 100)))
const selectedFood = computed(() => foods.value.find(food => String(food.id) === String(form.foodId)))
const preview = computed(() => { const ratio = Number(form.grams || 0) / 100, food = selectedFood.value || {}; return { calories: Number(food.calories || 0) * ratio, protein: Number(food.protein || 0) * ratio, carbs: Number(food.carbs || 0) * ratio, fat: Number(food.fat || 0) * ratio } })

async function loadFoods() { try { foods.value = rowsOf(await api.get('/foods')) } catch (error) { ElMessage.error(messageOf(error, '食物库加载失败')) } }
async function loadMeals() { loading.value = true; try { const params = { size: 100 }; if (selectedDate.value) params.date = selectedDate.value; meals.value = rowsOf(await api.get('/meals', { params })) } catch (error) { ElMessage.error(messageOf(error, '饮食记录加载失败')) } finally { loading.value = false } }
function resetForm() { Object.assign(form, { foodId: foods.value[0]?.id ?? null, mealType: '早餐', grams: 100, recordDate: selectedDate.value || today() }) }
function openCreate() { editing.value = null; resetForm(); dialogVisible.value = true }
function openEdit(row) { editing.value = row; Object.assign(form, { foodId: row.foodId ?? null, mealType: row.mealType || '加餐', grams: Number(row.grams || 100), recordDate: row.recordDate || today() }); dialogVisible.value = true }
function syncNutrition() { /* The preview is computed from the selected food and portion. */ }
function mealClass(type) { return ({ 早餐: 'breakfast', 午餐: 'lunch', 晚餐: 'dinner' }[type] || 'snack') }
async function saveMeal() { try { await formRef.value.validate(); saving.value = true; const body = { foodId: form.foodId, mealType: form.mealType, grams: form.grams, recordDate: form.recordDate }; if (editing.value) await api.put(`/meals/${editing.value.id}`, body); else await api.post('/meals', body); ElMessage.success(editing.value ? '饮食记录已更新' : '已添加饮食记录'); dialogVisible.value = false; await loadMeals() } catch (error) { if (error !== false) ElMessage.error(messageOf(error, '保存失败，请检查食物库后重试')) } finally { saving.value = false } }
async function removeMeal(row) { try { await ElMessageBox.confirm(`确定删除“${row.foodName || '这条饮食记录'}”吗？`, '删除记录', { type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消' }); await api.delete(`/meals/${row.id}`); ElMessage.success('记录已删除'); await loadMeals() } catch (error) { if (error !== 'cancel' && error !== 'close') ElMessage.error(messageOf(error, '删除失败')) } }
onMounted(async () => { await Promise.all([loadFoods(), loadMeals()]); try { const profile = await api.get('/auth/me'); targetCalories.value = Math.max(1200, Math.round(Number(profile?.bmr || 1500) * Number(profile?.activityFactor || 1.4) - 400)) } catch {} })
</script>

<style scoped>
.diet-banner{min-height:172px;border-radius:15px;background:linear-gradient(110deg,#e9f0e5,#f1f4e9 58%,#f7f3e7);margin-bottom:16px;padding:25px 30px;display:flex;align-items:center;gap:40px;position:relative;overflow:hidden}.diet-banner:after{content:'✿';position:absolute;right:27%;top:-44px;color:rgba(159,184,145,.14);font:190px/1 Georgia;transform:rotate(20deg)}.diet-banner-copy{position:relative;z-index:1;min-width:250px}.diet-banner-copy span,.diet-banner-copy strong{display:block}.diet-banner-copy span{font-size:10px;color:#80957f;letter-spacing:.1em}.diet-banner-copy strong{font-size:25px;color:#49604c;margin-top:8px}.diet-banner-copy p{font-size:10px;color:#8e9d8a;margin:8px 0 0}.calorie-ring{z-index:1;width:110px;height:110px;border-radius:50%;padding:8px;background:conic-gradient(#759678 0%,#a7bc92 68%,#dce7d6 68%);display:grid;place-items:center}.calorie-ring:before{content:'';grid-area:1/1;width:92px;height:92px;border-radius:50%;background:#eef3e8}.calorie-ring div{grid-area:1/1;position:relative;text-align:center}.calorie-ring b,.calorie-ring small{display:block}.calorie-ring b{font-size:21px;color:#4d6851}.calorie-ring small{font-size:8px;color:#99a697;margin-top:2px}.diet-banner-side{z-index:1;width:190px}.diet-banner-side>div{display:flex;align-items:baseline;gap:8px}.diet-banner-side b{font-size:24px;color:#4d6650}.diet-banner-side span,.diet-banner-side small{font-size:9px;color:#8d9c8a}.diet-banner-side .el-progress{margin:8px 0 6px}.diet-summary .nutrient{min-height:97px;position:relative}.nutrient b small{font-size:9px;font-weight:400;color:#879688}.nutrient i{font-style:normal;font-size:8px;color:#abb3a9;display:block;margin-top:4px}.nutrient-c{background:#f2f5ed}.nutrient-b{background:#f5f1e7}.nutrient-f{background:#f6efeb}.nutrient-m{background:#eef3f1}.meal-panel{padding:20px 18px}.meal-title{align-items:center;margin-bottom:11px}.meal-title .toolbar{margin:0}.compact-toolbar :deep(.el-date-editor){width:152px}.compact-toolbar :deep(.el-select){width:125px}.meal-food{display:flex;align-items:center;gap:10px}.meal-food b,.meal-food small{display:block}.meal-food b{font-size:11px;color:#4b5b4e}.meal-food small{font-size:9px;color:#a6afa5;margin-top:4px}.meal-pill{border-radius:20px;padding:5px 10px;font-size:9px;background:#f4f4eb;color:#89906d}.meal-pill.breakfast{background:#edf4e9;color:#6d916d}.meal-pill.lunch{background:#fbf0df;color:#c08f54}.meal-pill.dinner{background:#eef0f4;color:#77889e}.meal-pill.snack{background:#f7eceb;color:#b48177}.macro-chip{font-size:8px;border-radius:5px;padding:4px 5px;background:#f5f7f3;color:#829084;margin-right:4px}.nutrition-preview{display:flex;gap:15px;align-items:center;border-radius:9px;background:#f4f8f1;padding:12px;color:#7b8e79;font-size:9px}.nutrition-preview b{font-weight:500;color:#607c62}.select-empty{padding:10px;text-align:center;color:#a0aaa0;font-size:10px}.diet-form :deep(.el-form-item__label){font-size:10px;color:#78877a;padding-bottom:5px}.diet-form :deep(.el-input__wrapper),.diet-form :deep(.el-select__wrapper){box-shadow:0 0 0 1px #e5eae4 inset;border-radius:8px}@media(max-width:760px){.diet-banner{padding:21px 18px;gap:18px;flex-wrap:wrap}.diet-banner-copy{min-width:0;flex:1}.diet-banner-copy strong{font-size:21px}.diet-banner-side{width:100%}.calorie-ring{width:90px;height:90px}.calorie-ring:before{width:74px;height:74px}.meal-title{align-items:flex-start;display:block}.compact-toolbar{margin-top:13px!important}.compact-toolbar :deep(.el-date-editor),.compact-toolbar :deep(.el-select){width:calc(50% - 5px)}}
</style>
