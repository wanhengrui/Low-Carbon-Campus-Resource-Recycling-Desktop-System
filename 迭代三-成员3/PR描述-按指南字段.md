# 三个 PR 的描述（按指南第 6 节字段填写，可直接粘贴到 GitHub）

> 指南要求：一个闭环一个 PR，base 统一指向 `integration/iteration3`；每个 PR 描述写清
> 「实现页面/FR编号、调用接口、数据与权限影响、人工操作步骤、截图、测试命令与结果、仍未完成的任务」。
> 由于三个闭环已按顺序提交，这里拆出三个 head 分支，逐个开 PR、合并后再开下一个。

| PR | head 分支 | base | 包含提交 |
|---|---|---|---|
| #1 | `feature/iter3-ui-loop1` | `integration/iteration3` | `768a431` |
| #2 | `feature/iter3-ui-loop2` | `integration/iteration3`（#1 合并后） | `c21cc3c` |
| #3 | `feature/iter3-ui-loop3` | `integration/iteration3`（#2 合并后） | `74430a1` 至 `61e7c8f` |

---

## PR #1：浏览、详情与收藏（M1）

**标题**：`迭代三 成员3 PR-A：物品浏览、详情与收藏`

**实现页面 / FR 编号**

- 检索与浏览：FR-07 分类检索与关键词模糊搜索、FR-08 价格区间与成色筛选
- 物品详情：FR-07（详情展示在售物品）
- 收藏：FR-09 物品收藏

**调用接口**

- `AppController.searchItems(ItemQuery)`、`itemDetail(int)`、`toggleFavorite(int)`、`listFavorites()`
- 新增只读 `CategoryService.listEnabled()`（分类下拉）
- 新增 `AppController.categories()`、`sessionToken()/isSessionCurrent(long)`（会话代次，用于丢弃旧回调）

**数据与权限影响**

- 只读查询 + `favorite` 表增删；**无 schema 变更**
- 公开检索由 Service 固定 `ON_SALE`；详情对无权用户按「不存在」返回；收藏仅本人会话
- 会话身份一律取自 `AppController`，界面不传 userId

**人工操作步骤**

1. `zhangsan / Student@123` 登录；
2. 「检索物品」输入关键词、选分类/价格/成色 → 查询；
3. 双击任意行进详情 → 点「收藏 / 取消收藏」；
4. 左侧「收藏夹」能看到该物品并取消收藏；
5. 退出登录回登录页。

**截图**：`迭代三-成员3/截图/01-首页.png` ~ `04-收藏夹.png`

**测试命令与结果**

```powershell
mvn -Pcoverage clean verify
```

本 PR 合入时：`Tests run: 148, Failures: 0, Errors: 0`，覆盖率门禁通过。

**仍未完成的任务**

- 详情页图片预览；发布/我的物品/流转/评价/统计/管理后台仍为占位（后续 PR）
- `CategoryService` 是否并入 `ItemService` 待成员2 确认

---

## PR #2：发布、我的物品与图片落盘（M2）

**标题**：`迭代三 成员3 PR-B：发布、我的物品与图片落盘`

**实现页面 / FR 编号**

- 发布：FR-05 闲置物品发布
- 修改 / 下架：FR-06 物品修改与下架
- 我的物品：FR-05/FR-06 的本人管理视图

**调用接口**

- `AppController.publishItem(Item, List<String>)`、`updateItem(Item)`、`offShelf(int)`、`searchManagedItems(ItemQuery)`
- 新增 `ui/ImageStore`：复制进 `app.image.dir`、UUID 重命名、jpg/jpeg/png、≤2 MiB、≤5 张、失败回滚
- 新增 `ui/PublishForm`：表单前置校验，与服务层 `ItemImagePaths` 同口径

**数据与权限影响**

- 写入 `item`、`item_image` 两张表；图片文件落在 `data/images/`
- 发布后为 `PENDING`，需管理员审核；修改仅本人且拒绝 SOLD/LOCKED；下架本人或管理员，进行中流转由服务层自动取消
- 本地图片目录与数据库写入失败均回滚临时文件

**人工操作步骤**

1. `zhangsan` 登录 →「发布物品」→ 填标题/分类/价格/成色/描述 → 添加一张 png（<2 MiB）→ 提交；
2. 提示「已提交，等待管理员审核」，自动落到「我的物品」，状态为**待审核**；
3. 选中 →「编辑」改标题 → 保存；再「下架」在售物品；
4. 用 `admin` 登录审核通过后，物品出现在公开检索。

**截图**：`迭代三-成员3/截图/05-我的物品.png`、`06-发布窗口.png`

**测试命令与结果**

```powershell
mvn -Pcoverage clean verify
```

本 PR 合入时：`Tests run: 166, Failures: 0, Errors: 0`，覆盖率门禁通过。

**仍未完成的任务**

- 修改模式不支持增删图片（`ItemService.updateItem` 不处理 `item_image`，需成员2 补 `replaceImages`）
- 图片只显示文件名，无缩略图/预览
- 管理员在「我的物品」会看到全量物品，独立管理页在 PR #3

---

## PR #3：管理后台 + 交付修补

**标题**：`迭代三 成员3 PR-C：管理后台与交付修补`

**实现页面 / FR 编号**

- 物品审核、用户冻结：FR-16 管理员用户管理与物品审核
- 分类维护、操作日志：FR-17 分类维护与关键操作日志
- 权限入口：FR-04 角色与权限控制（菜单隐藏 + 服务层 `requireAdmin` 双层）

**调用接口**

- `AppController.auditItem(int, boolean, String)`、`queryUsers(String, String, int, int)`、`freezeUser(int)`、`unfreezeUser(int)`、`addCategory(String, Integer)`、`toggleCategory(int, boolean)`、`allCategories()`、`recentLogs(int)`
- 新增 `CategoryService.listAll()`

**数据与权限影响**

- 写 `item.status`、`user.status`、`category`、`operation_log`；冻结会连带取消在途流转（服务层事务）
- 仅 ACTIVE ADMIN 可执行；界面不传 operatorId，全部取自会话
- 本 PR 另含 4 个基础设施修补提交：测试/启动临时目录兜底（`30502c1`、`211030a`）、启动器（`5b29a01`）、异常证据与 UML/契约（`61e7c8f`）

**人工操作步骤**

1. `admin / Admin@123` 登录 →「管理后台」；
2. 物品审核页选中待审核物品 →「审核通过」→ 公开检索可见；或「驳回」填理由；
3. 用户管理选中 `lisi` →「冻结」→ `lisi` 登录被拒 →「解冻」恢复；
4. 分类维护新增「实验器材」→ 发布页下拉可见；
5. 操作日志看到上述记录；
6. 侧栏「全部物品」查看所有发布者的全部状态物品，表格含「发布者」列。

**截图**：`迭代三-成员3/截图/07-管理-物品审核.png` ~ `10-管理-操作日志.png`；
异常证据：`迭代三-成员3/证据/01` ~ `05`（标题过短、价格非法、已成交不可修改、权限拒绝、冻结登录）

**测试命令与结果**

```powershell
mvn -Pcoverage clean verify
```

当前：`Tests run: 176, Failures: 0, Errors: 0`，覆盖率门禁通过；空目录 `java -jar` 控制台 9/9 通过。

**仍未完成的任务**

- 流转（FR-11）、评价/信用（FR-12/13）、统计与 CSV（FR-14/15）、消息（FR-10）均未开始，依赖成员2 的接口包装与 `MessageService`
- 用户列表无总数接口，只展示前 100 条
- 图片预览、窗口关闭取消 worker、全局未捕获异常处理仍待做

---

## PR #4：GUI 打磨（图片预览 / 生命周期 / 异常兜底）

**标题**：`迭代三 成员3 PR-4：详情页图片预览与窗口生命周期修补`

**实现页面 / FR 编号**：FR-07 物品详情（补充图片展示）；无新增 FR。

**调用接口**：`AppController.images(int)`；新增只读 `ItemImageService.listByItem(int)`。

**数据与权限影响**：只读 `item_image`；先复用 `itemDetail` 的会话可见性校验，未授权物品不返回图片路径；无写操作、无 schema 变更。

**人工操作步骤**

1. `zhangsan` 登录 →「检索物品」→ 双击「带图片的示例物品」→ 详情页显示缩略图；
2. 打开种子物品（其图片文件不存在）→ 显示「无图片，或图片文件缺失」；
3. 快速切页后立即注销 → 旧查询不再刷新界面；
4. 关闭详情框/发布框 → 后台任务被取消。

**截图**：`迭代三-成员3/截图/03-物品详情.png`

**测试命令与结果**

```powershell
mvn -Pcoverage clean verify
```

`Tests run: 180, Failures: 0, Errors: 0`，覆盖率门禁通过。

**仍未完成的任务**

- 缩略图不支持点击放大/翻页；
- `ItemService.updateItem` 仍不支持更换图片（需成员2 补 `replaceImages`）；
- 全局异常只打日志与提示，未写 `operation_log`。