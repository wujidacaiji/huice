# Easy UI 组件库

## 弹窗系统

1. easy.showDialog 返回的是什么类型？表单组件如何在用户点击确定后关闭弹窗并返回结果？

   **答案：** 返回 Promise<T>，await 等待用户操作。表单中用 popup.resultDef(async () => { await 校验; popup.done(true); })，点击确定时校验通过后 done 关闭弹窗返回结果。

2. showDrawer 和 showPopover 分别用在什么场景？Drawer 的 direction 参数有哪些值？

   **答案：** ShowDrawer 用于侧边滑出详细内容，direction 可选 rtl（右到左）、ltr（左到右）、ttb（上到下）、btt（下到上）。showPopover 用于轻量级浮层，需传定位参考元素 virtualRef。

## SearchPanel + SearchTable

3. SearchPanel + SearchCondition + SearchTable 组合的工作模式是怎样的？

   **答案：** SearchPanel 是容器，SearchCondition 放搜索条件字段，SearchTable 展示结果。SearchTable 的 url 指向后端 API 地址，自动发起分页查询。

4. ISearchPanel 暴露了哪些方法？分别有什么用？

   **答案：** search() 执行搜索、setParams(params, autoSearch?) 设置参数并可选项自动搜索、reset() 重置参数并查询、param(name?) 获取指定参数值。

## @ColInfo 装饰器

5. @ColInfo 装饰器怎么定义表格列？至少说出 3 个列配置选项。

   **答案：** @ColInfo('列名', { 配置 }) 写在类字段上。选项：width（宽度）、pinned（固定列 left/right）、sortable（排序）、transform（值转换）、mode（编辑模式）。

6. ColInfo 的 mode 参数有什么用？textEdit 和 numberEdit 分别对应什么编辑组件？

   **答案：** mode 定义单元格编辑方式。textEdit → CTextEdit（文本输入框），numberEdit → CNumberEdit（数字输入框）。

## columnRenderer

7. 如何给表格添加"编辑"和"删除"操作按钮？

   **答案：** easy.columnRenderer(Class, 'vOperate').jsx(({ data }) => (<><el-button onClick>编辑</el-button>...</>))。

## EasyForm

8. EasyForm 的 :model 和 :rules 分别绑定什么？如何触发表单校验？

   **答案：** :model 绑定表单数据对象，:rules 绑定校验规则。formRef.value.validate() 触发表单校验。

## Transform

9. easy.transform.register 是做什么用的？

   **答案：** 注册 ID/编码到显示文字的映射规则。如 transform.register('orderStatus', { api: { url: '/api/statuses' } })，表格中 status 列自动显示"已支付"而非数字。

## CmdBar

10.CmdBar + CmdMenuItem 和 TableCmdBar 分别用在什么场景？

    **答案：** CmdBar + CmdMenuItem 用于页面顶部命令栏放置"新增""删除"等操作按钮。TableCmdBar 用于表格工具栏，通常放在 SearchPanel 和 SearchTable 之间。

## 错误类型

11.TipError、AlertError、IgnoreError 三种错误类型有什么区别？

    **答案：** TipError 弹消息框提示、AlertError 弹模态对话框、IgnoreError 静默吞掉异常。业务代码根据场景选择不同的错误显示方式。

## 租户存储

12.为什么前端本地存储要用 TenantLocalStorage？Key 是怎么设计的？

    **答案：** 多租户场景下浏览器本地存储需要按租户隔离，否则 A 租户的本地数据会被 B 租户看到。Key 格式：{tenantId}:{userId} 作为前缀。

## API 协议

13.后端返回的统一格式 {code, msg, data} 中，前端如何判断请求是否成功？

    **答案：** 响应拦截器中的 assertRestResponse() 检查 code !== 0 时抛出 TipError。前端代码正常走 data 分支即可，异常由拦截器统一处理。
