<script setup lang="ts">
import { useRouter } from 'vue-router';

const router = useRouter();
</script>

<template>
  <div class="page home">
    <section class="hero card">
      <h1>人体肌肉运动可视化模拟系统</h1>
      <p class="lead">
        面向本科毕业设计的 Web 端三维展示与交互平台：程序骨架演示骨骼—肌肉联动、预设动作播放、参数调节与数据图表分析，并配套
        Node.js 后端完成用户、模型与动作数据、场景配置与日志管理。
      </p>
      <button type="button" class="btn btn-primary" @click="router.push('/simulation')">进入三维仿真</button>
    </section>
    <section class="grid">
      <div class="card">
        <h3>三维解剖与交互</h3>
        <p>旋转 / 缩放 / 平移、分层显示、肌肉拾取与标注、多视角切换。</p>
      </div>
      <div class="card">
        <h3>动作与参数</h3>
        <p>屈肘、伸肘、肩外展、下蹲、步行动作；关节角度、速度、透明度、张力颜色映射。</p>
      </div>
      <div class="card">
        <h3>数据与扩展</h3>
        <p>ECharts 曲线、CSV/JSON 导出、场景配置保存、Socket.IO 实时通道预留。</p>
      </div>
    </section>
  </div>
</template>

<style scoped>
.home {
  max-width: 960px;
}
.hero h1 {
  margin-top: 0;
  font-size: 26px;
}
.lead {
  color: var(--muted);
  line-height: 1.7;
  margin-bottom: 20px;
}
.grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(220px, 1fr));
  gap: 16px;
  margin-top: 20px;
}
h3 {
  margin-top: 0;
  color: var(--accent2);
  font-size: 16px;
}
</style>
