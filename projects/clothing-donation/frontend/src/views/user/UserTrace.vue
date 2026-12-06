<template>
  <el-card v-loading="loading">
    <template #header>
      <span>捐赠去向追踪</span>
      <el-button link type="primary" @click="$router.back()" style="float: right">返回</el-button>
    </template>
    <div v-if="don">
      <el-descriptions :column="2" border>
        <el-descriptions-item label="类型">{{ don.clothingType }}</el-descriptions-item>
        <el-descriptions-item label="数量">{{ don.quantity }}</el-descriptions-item>
        <el-descriptions-item label="新旧">{{ don.itemCondition }}</el-descriptions-item>
        <el-descriptions-item label="审核">
          <el-tag v-if="don.auditStatus === 'PENDING'" type="warning">待审</el-tag>
          <el-tag v-else-if="don.auditStatus === 'APPROVED'" type="success">通过</el-tag>
          <el-tag v-else type="danger">驳回</el-tag>
        </el-descriptions-item>
        <el-descriptions-item v-if="don.auditRemark" label="审核说明" :span="2">{{
          don.auditRemark
        }}</el-descriptions-item>
      </el-descriptions>
      <div v-if="photos.length" class="photos">
        <div class="sub">登记照片</div>
        <el-image
          v-for="(u, i) in photos"
          :key="i"
          :src="u"
          :preview-src-list="photos"
          fit="cover"
          class="thumb"
        />
      </div>
      <h3>匹配情况</h3>
      <el-empty v-if="!match" description="暂未匹配受赠需求" />
      <el-descriptions v-else :column="2" border>
        <el-descriptions-item label="匹配状态">{{ match.matchStatus }}</el-descriptions-item>
        <el-descriptions-item label="匹配时间">{{ fmt(match.matchTime) }}</el-descriptions-item>
      </el-descriptions>
      <h3>流转记录</h3>
      <el-timeline v-if="destinations.length">
        <el-timeline-item
          v-for="d in destinations"
          :key="d.id"
          :timestamp="fmt(d.recordTime)"
        >
          <b>{{ d.stage }}</b> — {{ d.locationInfo || '' }}
          <div class="muted">{{ d.description }}</div>
        </el-timeline-item>
      </el-timeline>
      <el-empty v-else description="暂无流转节点" />
      <template v-if="feedback">
        <h3>受赠方反馈</h3>
        <el-alert
          :title="'实收 ' + feedback.actualQuantity + ' 件'"
          type="info"
          :description="feedback.conditionFeedback || '—'"
          :closable="false"
        />
      </template>
    </div>
  </el-card>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue';
import { useRoute } from 'vue-router';
import http from '../../api/http';

const route = useRoute();
const loading = ref(true);
const payload = ref(null);

const don = computed(() => payload.value?.donation);
const match = computed(() => payload.value?.match);
const destinations = computed(() => payload.value?.destinations || []);
const feedback = computed(() => payload.value?.feedback);

const photos = computed(() => {
  const raw = don.value?.photoUrls;
  if (!raw) return [];
  try {
    return JSON.parse(raw);
  } catch {
    return [];
  }
});

function fmt(t) {
  return t ? String(t).replace('T', ' ').slice(0, 19) : '';
}

onMounted(async () => {
  try {
    const { data } = await http.get('/api/donations/' + route.params.id + '/trace');
    payload.value = data;
  } finally {
    loading.value = false;
  }
});
</script>

<style scoped>
.photos {
  margin: 16px 0;
}
.sub {
  margin-bottom: 8px;
  font-weight: 600;
}
.thumb {
  width: 96px;
  height: 96px;
  margin-right: 8px;
  border-radius: 8px;
}
.muted {
  color: #909399;
  font-size: 13px;
}
h3 {
  margin: 20px 0 12px;
}
</style>
