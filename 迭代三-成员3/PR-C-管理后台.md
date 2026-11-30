# PR-C：管理后台（迭代三 · 成员3）

> 分支：`feature/iter3-ui`（PR-B `c21cc3c` 之上）　基线：`integration/iteration3 @ 3ddb32f`
> 状态：代码、构建、176 项测试、界面截图均完成，等待组内评审。

## 1. 本次范围

| 页签 | 能力 |
|---|---|
| 物品审核 | 列出全部「待审核」物品（管理员视角跨发布者），一键通过或填写理由驳回，双击看详情 |
| 用户管理 | 关键词（用户名/姓名/学号）与角色筛选；冻结/解冻；冻结时服务层自动取消其进行中的流转 |
| 分类维护 | 全部分类（含停用）、新增一级分类、启用/停用 |
| 操作日志 | 最近 200 条，含操作人、操作码、对象与详情 |

## 2. 界面截图

![物品审核](截图/07-管理-物品审核.png)

![用户管理](截图/08-管理-用户管理.png)

![分类维护](截图/09-管理-分类维护.png)

![操作日志](截图/10-管理-操作日志.png)

## 3. 代码变更

### 3.1 新增

| 文件 | 作用 |
|---|---|
| `ui/AdminPanel.java` | 四个页签的容器与交互：审核、用户、分类、日志 |
| `ui/UserTableModel.java` | 用户列表模型（角色/状态中文化） |
| `ui/CategoryTableModel.java` | 分类列表模型（父分类名解析、启用状态） |
| `ui/LogTableModel.java` | 操作日志模型 |

### 3.2 修改

| 文件 | 变更 |
|---|---|
| `controller/AppController.java` | 新增 `auditItem`、`queryUsers`、`freezeUser`、`unfreezeUser`、`addCategory`、`toggleCategory`、`allCategories`，全部会话身份 |
| `service/CategoryService.java` + `impl` | 新增 `listAll()`（含停用分类），供分类维护 |
| `ui/DisplayFormats.java` | 新增 `role()`、`userStatus()` 中文化 |
| `ui/MainFrame.java` | 「管理后台」替换占位卡片并按需加载；首页进度更新 |

### 3.3 测试（新增 6 项）

- `UserTableModelTest`（5 项）：列定义、字段映射、空值兜底、冻结状态展示、越界
- `DisplayFormatsTest` 增补 1 项：角色与用户状态中文化

## 4. 权限与一致性

- 界面只在 `ADMIN` 角色显示「管理后台」，但真正的鉴权在服务层：`ItemService.audit`、`UserService.freezeUser` 都会 `requireAdmin(operatorId)`，界面无法绕过。
- 管理员操作对象（物品 ID、用户 ID、分类 ID）全部来自表格选中行，不接受手工输入。
- 审核通过 → `ON_SALE` 并补 `publishedAt`；驳回 → `REJECTED` 并写入理由；两者都写 `operation_log`。
- 冻结用户会级联取消其进行中的流转（服务层事务），界面只负责刷新与提示。

## 5. 验证

| 项 | 结果 |
|---|---|
| 测试 | **176 项**（PR-B 后 166 + 管理后台 6 + 管理员视图 1 + 临时目录 3），失败 0、错误 0、跳过 0 |
| 覆盖率 | `All coverage checks have been met` |
| 手工验收 | `admin` 登录 → 管理后台四个页签均可加载；审核通过后物品出现在公开检索；驳回后状态为已驳回；冻结 `lisi` 后该账号无法登录；新增分类后出现在发布下拉 |
| 数据 | 截图工具每次重建演示库；审核页保留 1 件待审核物品用于演示 |

手工验收步骤：

1. `zhangsan` 登录发布一件物品（PR-B），得到待审核记录；
2. 切换 `admin` 登录 → 左侧「管理后台」→ 物品审核 → 选中该物品 →「审核通过」；
3. 回到「检索物品」，该物品已可被检索到；
4. 用户管理 → 选中 `lisi` →「冻结」→ 用 `lisi` 登录应被拒绝；再「解冻」恢复；
5. 分类维护 →「新增一级分类」→ 输入「实验器材」→ 发布页下拉可见；
6. 操作日志 → 能看到上述审核、冻结、新增分类的记录。

## 6. 已知限制

- 用户列表没有总数接口（`UserService.queryUsers` 只返回当前页），界面按前 100 条展示，未做翻页；需要成员2 补 `countUsers`。
- 分类只支持新增一级分类；二级分类与改名/删除留待迭代四。
- 日志中操作人显示为 `#id`（缺用户名联查）；如需昵称展示要成员2 提供 `UserBrief`。
- 物品审核只覆盖 `PENDING`；管理员对在售物品的下架在「我的物品」中完成（管理员可见全量）。

## 7. 提交信息

```
feat(ui): 接入管理后台（迭代三 PR-C）

- 新增 AdminPanel：物品审核、用户管理、分类维护、操作日志四个页签
- 新增 UserTableModel/CategoryTableModel/LogTableModel
- AppController 增加 auditItem/queryUsers/freezeUser/unfreezeUser/addCategory/toggleCategory/allCategories
- CategoryService 增加 listAll，DisplayFormats 增加角色与用户状态中文化
- 新增 6 项单元测试，全量 172 项通过
```

## 9. 修订（2026-11-30 晚）：管理员全量视图

- 管理员登录后侧栏与标题由「我的物品」改为「**全部物品**」，并加提示「管理员视图：显示全部用户的物品」；
- 列表新增「发布者」列：AppController.userNames(ids) 按当前页批量取姓名，取不到回退 #id；
- 管理员对他人物品点「编辑」会提示「不能修改他人发布的物品，可用下架处理」，避免误触发 PERM-011；
- 下架确认框带上发布者，降低误操作；
- 新增截图 截图/11-管理员-全部物品.png；全量测试 **176 项**通过。