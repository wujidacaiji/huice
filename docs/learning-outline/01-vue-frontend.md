# 1. 前端基础（Vue 3 + TypeScript + Easy UI）

## 1.1 Vue 组件的基本结构

一个 `.vue` 文件由三部分组成（**单文件组件**）：

```vue
<template>
  <!-- HTML 模板：写界面结构 -->
  <div>{{ message }}</div>
</template>

<script setup lang="ts">
// 逻辑代码：定义数据、方法、生命周期
const message = '你好'
</script>

<style scoped>
/* 组件样式：只作用于当前组件，不污染全局 */
div { color: red; }
</style>
```

| 区块 | 作用 | 说明 |
|------|------|------|
| `<template>` | 写 HTML | 用 `{{ }}` 插入数据、用 `v-if` / `v-for` 控制渲染 |
| `<script setup>` | 写逻辑 | 定义变量、函数、生命周期（`onMounted` 等） |
| `<style scoped>` | 写样式 | `scoped` 让样式只在此组件生效，不冲突 |

> 这就是 Vue 单文件组件的标准三段结构：结构（template）+ 行为（script）+ 表现（style）。

---

## 1.2 Vue 3 Composition API

### 什么是响应式（Reactvity）

**一句话理解**：普通变量变了就变了，页面不会知道。响应式变量变了，页面会自动更新。

```ts
// ❌ 普通变量：改了，页面不知道
let count = 0
count++                // 数字变了，但 <template> 里用的地方不会刷新

// ✅ 响应式变量：改了，页面自动重新渲染
const count = ref(0)
count.value++          // <template> 里用 {{ count }} 的地方自动更新
```

**响应式的工作原理**：`ref()` 包装后的变量被 Vue "盯住"了。当它的值变化时，Vue 找到**模板中使用这个变量的那一部分 DOM**，只重新渲染那一小块，不是重新渲染整个页面。

```vue
<template>
  <div>
    <span>{{ userName }}</span>          <!-- ① userName 变了 → 只更新这个 <span> -->
    <span>{{ count }}</span>             <!-- ② 如果 count 没变，不动 -->
    <button @click="count++">+1</button> <!-- ③ 事件绑定不涉及数据，更不动 -->
  </div>
</template>
```

> **关键是**：Vue 的响应式是"精准更新"——哪块数据变了，只更新依赖那块数据的模板片段，不会动无关的部分。所以一个组件里有 100 个 `{{ }}`，只有变了的那几个会刷新。

### `<script setup>` 语法

组件逻辑写在 `<script setup>` 中，不再需要 `export default { ... }`：

```vue
<script setup lang="ts">
import { ref, onMounted } from 'vue'

const count = ref(0)          // 响应式数据
const increment = () => count.value++   // 方法

onMounted(() => {
  console.log('组件已挂载')
})
</script>

<template>
  <button @click="increment">点击 {{ count }} 次</button>
</template>
```

### `ref()` vs `reactive()`

| API | 适用于 | 访问方式 |
|-----|--------|----------|
| `ref()` | 基本类型（`string` / `number` / `boolean`）以及需要整体替换的对象 | 模板自动解包；JS 中需 `.value` |
| `reactive()` | 对象（深层响应式） | 直接访问，不需要 `.value` |

```ts
// ref — 基本类型，需要 .value
const name = ref('张三')
name.value = '李四'

// reactive — 对象，直接访问
const form = reactive({ name: '', age: 0 })
form.name = '张三'
```

> 项目中 `WarehouseForm.vue` 用 `reactive` 管理表单数据。

### `computed()` — 从已有数据自动推导

```ts
const firstName = ref('张')
const lastName = ref('三')
const fullName = computed(() => `${firstName.value} ${lastName.value}`)
// fullName.value = "张 三"，firstName/lastName 变化时自动更新
```

### `watch()` — 监听变化

```ts
const keyword = ref('')
watch(keyword, (newVal, oldVal) => {
  console.log(`搜索词从 "${oldVal}" 变成 "${newVal}"`)
})
```

### `defineProps` / `defineEmits` — 组件通信

```vue
<!-- 子组件 -->
<script setup lang="ts">
// 定义 Props（支持泛型类型约束）
const props = defineProps<{
  title: string
  count?: number           // ? = 可选
  mode: 'create' | 'edit'  // 联合类型
}>()

// 定义事件
const emit = defineEmits<{
  (e: 'save', id: number): void
}>()

const handleSave = () => emit('save', 1)
</script>
```

```vue
<!-- 父组件使用 -->
<ChildComponent
  title="编辑仓库"
  mode="edit"
  @save="handleSave"
/>
```

### 生命周期钩子

```ts
import { onMounted, onUnmounted } from 'vue'

onMounted(() => {
  // 组件挂载后：发请求、加事件监听
})

onUnmounted(() => {
  // 组件卸载前：清理定时器、移除监听
})
```

### 模板语法

```vue
<template>
  <!-- 插值 -->
  <span>{{ userName }}</span>

  <!-- 条件渲染 -->
  <div v-if="loading">加载中...</div>
  <div v-else>内容</div>

  <!-- 列表渲染 -->
  <li v-for="(item, index) in list" :key="item.id">
    {{ index }}: {{ item.name }}
  </li>

  <!-- 事件绑定 -->
  <button @click="handleSave">保存</button>
  <button @click.stop="handleSave">阻止冒泡</button>

  <!-- class/style 动态绑定 -->
  <div :class="{ active: isActive, disabled: !canEdit }">
  <div :style="{ color: textColor, fontSize: size + 'px' }">
</template>
```

### `v-model` 双向绑定

```vue
<input v-model="searchText" />
<!-- 等价于 -->
<input :value="searchText" @input="searchText = $event.target.value" />

<!-- 组件上使用 v-model -->
<EasyForm v-model:visible="dialogVisible" />
```

### 插槽（slot）

```vue
<!-- 子组件定义插槽 -->
<div class="card">
  <slot name="header" />     <!-- 具名插槽 -->
  <slot />                    <!-- 默认插槽 -->
  <slot name="footer" :data="info" />  <!-- 作用域插槽：传递数据给父组件 -->
</div>

<!-- 父组件填充 -->
<Card>
  <template #header>标题</template>
  <p>正文内容</p>
  <template #footer="{ data }">{{ data.time }}</template>
</Card>
```

> `DataTable.vue` 底部的 `<slot />` 用于扩展表格底部区域。

---

## 1.2 TypeScript 基础

### 类型标注

```ts
let name: string = '张三'
const age: number = 25
const isAdmin: boolean = true
const list: string[] = ['a', 'b']
const tuple: [string, number] = ['张三', 25]   // 元组

// 联合类型
function formatId(id: number | string): string {
  return String(id)
}
```

### `interface` vs `type`

```ts
// interface：描述对象结构，可扩展（extends）
interface User {
  id: number
  name: string
  email?: string       // 可选属性
}
interface AdminUser extends User {
  role: 'admin'
}

// type：更灵活，可组合
type Status = 'active' | 'inactive'
type WithId<T> = T & { id: number }
```

### 泛型（Generics）

函数或组件的类型在**使用时**才确定：

```ts
// 泛型函数
function firstItem<T>(arr: T[]): T | undefined {
  return arr[0]
}
const num = firstItem<number>([1, 2, 3])   // number
const str = firstItem(['a', 'b'])           // 自动推导为 string

// Vue 组件中配合 defineProps 使用
defineProps<{
  data: WarehouseVO
  mode: 'create' | 'edit'
}>()
```

### `async` / `await` + `Promise`

```ts
// 声明异步函数
async function fetchData(): Promise<ApiResult<WarehouseVO>> {
  const resp = await axios.get('/api/setting/warehouse/detail')
  return resp.data
}

// 使用
async function handleSave() {
  try {
    const result = await fetchData()
    console.log('成功:', result)
  } catch (err) {
    console.error('失败:', err)
  }
}
```

> 项目中 `popup.resultDef(async () => { ... })` 弹窗确定逻辑就是这种模式。

---

## 1.3 Easy UI 组件库

### 弹窗系统

基于 Promise 的弹窗，支持 `await` 等待关闭：

```ts
// 打开弹窗，await 等待关闭
const result = await easy.showDialog(WarehouseForm, {
  title: '新建仓库',
  props: { mode: 'create' }
})
// 用户点了确定 → result = true；点了取消 → 抛异常（被 catch）
```

```ts
// 表单组件中绑定弹窗上下文
const props = defineProps<{ popupCtx?: easy.PopupCtx<boolean> }>()
const popup = easy.usePopup(props)   // 通过 usePopup 获取弹窗控制对象

// 确定按钮逻辑
popup.resultDef(async () => {
  await formRef.value.validate()
  await api.save(formData)
  popup.done(true)      // 关闭弹窗并传递结果
})
```

### 搜索表格（SearchPanel + SearchTable）

```vue
<SearchPanel>
  <SearchCondition name="keyword" />
  <SearchCondition name="status" />

  <!-- 命令栏：新增、删除按钮 -->
  <template #cmd>
    <CmdBar>
      <CmdMenuItem text="新增" @click="handleCreate" />
    </CmdBar>
  </template>
</SearchPanel>

<!-- url 指向后端 API，自动发请求 + 分页 -->
<SearchTable url="/api/setting/warehouse/page" />
```

### 列定义（`@ColInfo` 装饰器）

```ts
// 声明一个"列定义类"：字段 + 装饰器 = 表格列
class WarehouseClass {
  @ColInfo({ title: '仓库编码', width: 150 })
  warehouseCode = ''

  @ColInfo({ title: '仓库名称', width: 200 })
  warehouseName = ''

  @ColInfo({ title: '状态', width: 80 })
  status = 0
}
```

### 列渲染器

用 JSX 自定义操作列：

```ts
easy.columnRenderer(WarehouseClass, 'vOperate').jsx(
  ({ data }) => (
    <>
      <el-button type="primary" link onClick={() => handleEdit(data)}>
        编辑
      </el-button>
      <el-button type="danger" link onClick={() => handleDelete(data)}>
        删除
      </el-button>
    </>
  )
)
```

### Transform 转换器

将 ID / 编码转为可读的文字：

```ts
easy.transform.register('warehouseType', {
  // 从 API 获取转换映射
  api: { url: '/api/setting/warehouse-type/list', labelKey: 'name', valueKey: 'code' }
})
// 表格中 status 列自动显示 "生效" / "失效" 而非数字
```

### 表单组件

```vue
<EasyForm ref="formRef" :model="formData" :rules="rules">
  <FiInput name="warehouseCode" label="仓库编码" required />
  <FiSelect name="type" label="类型" :options="typeOptions" required />
</EasyForm>
```

---

## 1.4 Vue Router

```ts
import { createRouter, createWebHashHistory } from 'vue-router'

const router = createRouter({
  history: createWebHashHistory(),     // Hash 模式，URL 带 #/
  routes: [
    {
      path: '/setting/warehouse',
      component: () => import('@/pages/setting/warehouse/index.vue'),  // 懒加载
      meta: { title: '仓库管理', icon: 'shop' }
    },
    { path: '/:pathMatch(.*)*', component: () => import('@/pages/error/404.vue') }
  ]
})

// 路由守卫：每次导航前执行
router.beforeEach((to, from, next) => {
  // 检查登录、权限
  next()
})
```

> 路由的 `meta.title` / `meta.icon` 自动生成侧边栏菜单。

---

## 1.5 Axios HTTP 请求

```ts
// 创建独立实例
const api = axios.create()

// 请求拦截器：自动加租户 ID
api.interceptors.request.use((config) => {
  config.headers['X-Tenant-Id'] = tenantId
  return config
})

// 响应拦截器：统一校验业务状态码
api.interceptors.response.use((response) => {
  if (response.data.code !== 0) {
    throw new Error(response.data.msg)
  }
  return response
})

// 使用
async function getWarehouse(id: number) {
  const resp = await api.get('/api/setting/warehouse/detail', { params: { id } })
  return resp.data.data
}
```
