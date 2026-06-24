<template>
  <el-skeleton :loading="loading" :rows="5" animated>
    <section class="layout-main">
      <header ref="headerRef" class="layout-header">
        <Header :menu-tab-context="menuTabContext" />
      </header>
      <section class="layout-content" :style="{ height: mainHeight, width: '100vw' }">
        <SideMenu :menu-tab-context="menuTabContext" />
        <div class="layout-content-main">
          <router-view v-slot="{ Component }">
            <transition>
              <keep-alive>
                <component :is="Component" />
              </keep-alive>
            </transition>
          </router-view>
        </div>
      </section>
    </section>
  </el-skeleton>
</template>
<script lang="ts" setup>
import { useElementSize } from '@vueuse/core';
import SideMenu from './components/side-menu/index.vue';
import Header from './components/header.vue';
import { useMenuTab } from './hooks/menu-tab';
import { RouterView } from 'vue-router';

const loading = ref(true);

const headerRef = ref<HTMLElement>();
const { height: topHeight } = useElementSize(headerRef);
const mainHeight = computed(() => {
  return `calc( 100vh - ${topHeight.value}px )`;
});

const userRights = ref<string[]>(['home', 'warehouse_basic']);
const menuTabContext = useMenuTab(userRights);

loading.value = false;
</script>

<style scoped lang="scss">
section {
  display: flex;
  flex-direction: column;
}

section * {
  box-sizing: border-box;
}

.layout-main {
  flex-direction: column;
  background: #fff;

  .layout-content {
    flex-direction: row;

    .layout-content-main {
      width: 100%;
      height: 100%;
      overflow-y: auto;
      border-radius: 5px;
    }
  }

  .layout-sider-menu {
    width: 44px;
  }
}

.fade-enter-active,
.fade-leave-active {
  transition: none;
}

.fade-enter-from,
.fade-leave-to {
  opacity: 0;
}
</style>