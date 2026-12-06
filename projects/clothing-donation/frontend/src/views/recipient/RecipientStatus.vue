<template>
  <el-card v-loading="loading">
    <template #header>
      需求进度
      <el-button link type="primary" @click="$router.back()" style="float: right">返回</el-button>
    </template>
    <div v-if="demand">
      <el-descriptions :column="2" border>
        <el-descriptions-item label="类型">{{ demand.clothingType }}</el-descriptions-item>
        <el-descriptions-item label="数量">{{ demand.quantity }}</el-descriptions-item>
        <el-descriptions-item label="人群">{{ demand.targetGroup }}</el-descriptions-item>
        <el-descriptions-item label="审核">
          <el-tag v-if="demand.auditStatus === 'PENDING'" type="warning">待审</el-tag>
          <el-tag v-else-if="demand.auditStatus === 'APPROVED'" type="success">通过</el-tag>
          <el-tag v-else type="danger">驳回</el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="地址" :span="2">{{ demand.receiveAddress }}</el-descriptions-item>
      </el-descriptions>
      <h3>匹配到的捐赠</h3>
      <el-empty v-if="!matches.length" description="暂无匹配" />
      <div v-for="item in matches" :key="item.match.id" class="block">
        <el-tag type="success">捐赠单 #{{ item.match.donationId }}</el-tag>
        <el-tag class="m">{{ item.match.matchStatus }}</el-tag>
        <div v-if="item.feedback" class="done">已反馈收货</div>
        <el-form v-else class="fb" inline>
          <el-form-item label="实收数量">
            <el-input-number v-model="fbQty[item.match.id]" :min="0" />
          </el-form-item>
          <el-form-item label="成色反馈">
            <el-input v-model="fbText[item.match.id]" placeholder="简短描述" />
          </el-form-item>
          <el-form-item>
            <el-button type="primary" size="small" @click="submitFb(item.match.id)">确认收货</el-button>
          </el-form-item>
        </el-form>
      </div>
    </div>
  </el-card>
</template>

<script setup>
import { onMounted, reactive, ref, computed } from 'vue';
import { useRoute } from 'vue-router';
import { ElMessage } from 'element-plus';
import http from '../../api/http';

const route = useRoute();
const loading = ref(true);
const data = ref(null);

const demand = computed(() => data.value?.demand);
const matches = computed(() => data.value?.matches || []);

const fbQty = reactive({});
const fbText = reactive({});

onMounted(async () => {
  try {
    const { data: d } = await http.get('/api/demands/' + route.params.id + '/status');
    data.value = d;
    (d.matches || []).forEach((x) => {
      fbQty[x.match.id] = d.demand?.quantity || 0;
      fbText[x.match.id] = '';
    });
  } finally {
    loading.value = false;
  }
});

async function submitFb(matchId) {
  try {
    await http.post('/api/receipt-feedback', {
      matchId,
      actualQuantity: fbQty[matchId] ?? 0,
      conditionFeedback: fbText[matchId] || '',
    });
    ElMessage.success('感谢反馈');
    const { data: d } = await http.get('/api/demands/' + route.params.id + '/status');
    data.value = d;
  } catch (e) {
    ElMessage.error(e.message);
  }
}
</script>

<style scoped>
h3 {
  margin: 16px 0 8px;
}
.block {
  border: 1px solid #ebeef5;
  border-radius: 8px;
  padding: 12px;
  margin-bottom: 12px;
  background: #fafafa;
}
.m {
  margin-left: 8px;
}
.fb {
  margin-top: 8px;
}
.done {
  margin-top: 8px;
  color: #67c23a;
  font-size: 13px;
}
</style>
