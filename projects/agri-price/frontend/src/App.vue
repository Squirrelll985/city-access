<script setup>
import { computed, onMounted, ref } from "vue";

import { clearToken, fetchMe, getToken } from "./api";
import AppSidebar from "./components/AppSidebar.vue";
import AppTopbar from "./components/AppTopbar.vue";
import AuthView from "./views/AuthView.vue";
import IndexView from "./views/IndexView.vue";
import OverviewView from "./views/OverviewView.vue";
import RankingView from "./views/RankingView.vue";
import TrendView from "./views/TrendView.vue";
import UsersView from "./views/UsersView.vue";

const PAGES = {
  overview: { title: "数据概览", subtitle: "农产品价格总体水平与走势", component: OverviewView },
  trend: { title: "价格趋势", subtitle: "多品种日度价格序列与明细", component: TrendView },
  ranking: { title: "市场排行", subtitle: "品类内涨跌幅 TOP10", component: RankingView },
  index: { title: "价格指数", subtitle: "成交量加权的月度价格指数", component: IndexView },
  users: { title: "用户管理", subtitle: "账号启停、角色与密码维护", component: UsersView },
};

const user = ref(null);
const checking = ref(true);
const active = ref("overview");
const page = computed(() => PAGES[active.value]);

onMounted(async () => {
  if (getToken()) {
    try {
      user.value = await fetchMe();
    } catch {
      clearToken();
      user.value = null;
    }
  }
  checking.value = false;
});

function handleLogout() {
  clearToken();
  user.value = null;
  active.value = "overview";
}
</script>

<template>
  <p v-if="checking" class="boot">正在校验登录状态…</p>
  <AuthView v-else-if="!user" @success="user = $event" />
  <div v-else class="layout">
    <AppSidebar :active="active" :role="user.role" @change="active = $event" />
    <div class="main">
      <AppTopbar
        :title="page.title"
        :subtitle="page.subtitle"
        :username="user.username"
        :role="user.role"
        @logout="handleLogout"
      />
      <main class="page">
        <component :is="page.component" />
      </main>
    </div>
  </div>
</template>
