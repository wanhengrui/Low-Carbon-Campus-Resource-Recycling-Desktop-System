# PR-A：物品浏览、详情与收藏（迭代三 · 成员3）

> 分支：`feature/iter3-ui`　基线：`integration/iteration3 @ 3ddb32f`
> 状态：代码、构建、测试、界面截图均已完成，等待组内评审后合入统一分支。

## 1. 本次范围（对应里程碑 M1）

| 能力 | 说明 |
|---|---|
| 公开检索 | 关键词、分类、价格区间、成色下限、交易方式、排序（最新/价格升降/信用优先）、分页（10/20/50，深页自动回退） |
| 物品详情 | 双击列表或「查看详情」打开；分类名、成色、状态、发布者、时间、浏览/收藏数、审核说明 |
| 收藏 | 详情页收藏/取消收藏；独立「收藏夹」页支持查看、取消、跳详情（含已成交/已下架） |
| 框架 | 检索页与收藏页替换原占位卡片；窗口关闭二次确认；注销后丢弃旧会话回调 |
| 口径 | 公开检索只用 `AppController.searchItems`（服务层固定 ON_SALE），界面不传 status、不传用户 ID |

**不在本次范围**：发布、我的物品、流转、评价、统计、管理后台、消息（PR-B ~ PR-F）。

## 2. 界面截图（演示库，7 件在售 + 2 件收藏）

![首页](截图/01-首页.png)

![检索列表](截图/02-检索列表.png)

![物品详情](截图/03-物品详情.png)

![收藏夹](截图/04-收藏夹.png)

## 3. 代码变更

### 3.1 新增（`src/main/java/edu/campus/recycle/`）

| 文件 | 作用 |
|---|---|
| `ui/ItemSearchPanel.java` | 检索面板：筛选表单、结果表格、分页、双击进详情 |
| `ui/ItemDetailDialog.java` | 详情对话框：加载详情、收藏切换、错误提示后关闭 |
| `ui/FavoritePanel.java` | 收藏夹：列表、取消收藏、进详情 |
| `ui/ItemTableModel.java` | 表格模型，可选「状态」列，分类名外部注入 |
| `ui/SearchCriteria.java` | 表单 → `ItemQuery`，集中校验价格/成色/页码/每页条数 |
| `ui/UiTasks.java` | SwingWorker 统一封装：EDT 回调、错误文案、取消处理 |
| `ui/DisplayFormats.java` | 交易方式/状态/成色/金额/时间的展示格式 |
| `service/CategoryService.java`、`service/impl/CategoryServiceImpl.java` | 只读分类服务，供筛选与发布下拉使用 |

### 3.2 修改

| 文件 | 变更 |
|---|---|
| `controller/AppController.java` | 新增 `listFavorites()`、`categories()`、`sessionToken()`、`isSessionCurrent(long)`；`login/logout` 递增会话代次 |
| `util/ServiceFactory.java` | 装配 `CategoryService` |
| `ui/MainFrame.java` | 检索/收藏页替换占位；导航新增「收藏夹」；关闭窗口二次确认；首页与关于文案更新 |
| `ui/UiTheme.java` | 主/次按钮改用 `BasicButtonUI`：Windows 系统外观会忽略自定义底色，原来主按钮白字落在白底上看不见 |
| `ui/LoginFrame.java` | 版本标识更新为迭代三 |

### 3.3 测试（`src/test/java/edu/campus/recycle/ui/`）

- `SearchCriteriaTest`：11 项（空串转 null、价格格式/负数/区间倒置、成色越界、页码与每页上限、排序默认值）
- `ItemTableModelTest`：7 项（列定义、字段映射、分类兜底、空值、越界、列类型）
- `DisplayFormatsTest`：7 项（交易方式/状态/成色/金额四舍五入/免费赠送/时间）
- `UiScreenshotTool`：界面取证工具（非 JUnit），用于生成本文截图

## 4. 需要组员确认的接口（未改动任何已有签名）

1. **新增只读服务**：`CategoryService.listEnabled()` → `CategoryDao.findEnabled()`。检索与发布都需要分类下拉，但原 `AdminService` 只有增改，没有读取入口；如成员2 希望并入 `ItemService`，可平移。
2. **AppController 新增 4 个方法**（都是薄包装，身份取自会话）：
   - `List<Item> listFavorites()` → `favoriteService.listByUser`
   - `List<Category> categories()` → `categoryService.listEnabled`
   - `long sessionToken()` / `boolean isSessionCurrent(long)`：注销后丢弃旧 worker 回调，避免旧账号数据写回新会话
3. **后续 PR 仍缺的包装**（PR-B 起要用，建议成员2 统一补）：`audit`、`freeze/unfreeze`、`agree/cancel/history`、`review`、`credit`、带日期区间的 `statistics/carbonReduction/exportCsv`、`MessageService`。
4. **结果契约**：`RegisterDialog` 仍用 `startsWith("注册成功")` 判断，建议随成员2 的结构化结果一起改。

## 5. 验证

```powershell
# 构建 + 全量测试 + 覆盖率门禁
mvn -Pcoverage clean verify
```

| 项 | 结果 |
|---|---|
| 测试 | **148 项**（原 123 + 新增 25），失败 0、错误 0、跳过 0 |
| 覆盖率 | `All coverage checks have been met`（Service 实现行覆盖仍在 80% 以上） |
| 手工验收 | `admin/Admin@123`、`zhangsan/Student@123` 登录；检索/筛选/分页/双击详情/收藏/收藏夹/注销均正常 |
| 会话隔离 | 注销后旧任务回调被丢弃（会话代次校验） |
| 数据 | 演示库 `target/ui-shots/ui-shots.db` 可重复生成；不进入版本库 |

手工验收步骤：

1. 启动 `java -cp target\green-campus-1.0.0.jar edu.campus.recycle.ui.MainApp`；
2. `zhangsan` 登录 → 左侧「检索物品」→ 关键词「键盘」、价格 100–200、成色 8 → 查询；
3. 双击任意一行 → 详情 → 点「收藏 / 取消收藏」→ 关闭；
4. 左侧「收藏夹」→ 看到刚收藏的物品 → 「取消收藏」；
5. 系统菜单「退出登录」→ 回登录页 → 用 `admin` 登录，确认管理员菜单仍在（管理后台仍是占位，PR-C 接入）。

截图一键再生成（在 `code/green-campus` 下）：

```powershell
mvn -DskipTests package
java -cp "target/green-campus-1.0.0.jar;target/test-classes" edu.campus.recycle.ui.UiScreenshotTool
```

## 6. 已知限制（不隐瞒，写入交付说明）

- 收藏状态查询：`FavoriteService` 没有 `isFavorite`，详情页按钮做成「收藏/取消收藏」切换并在结果提示「已加入/已取消」，不做预置勾选。
- 详情页发布者只显示 `#id`：缺按用户查昵称的 Controller 入口，等成员2 补 `AppController.userBrief(id)`。
- 分类名由面板传入详情框；若将来有独立入口需要自己加载分类。
- 深页只回退到最后一页，未做页码输入框跳转。
- 发布、我的物品、流转、评价、统计、管理后台仍是占位卡片，进度如实标注在首页。

## 7. 提交信息

```
feat(ui): 接入物品浏览、详情与收藏（迭代三 PR-A）

- 新增 ItemSearchPanel/ItemDetailDialog/FavoritePanel/ItemTableModel
- 新增 SearchCriteria/UiTasks/DisplayFormats 与 25 项单元测试
- AppController 增加 listFavorites/categories 与会话代次校验
- 新增只读 CategoryService，主框架接入检索与收藏页
- 修正 Windows LAF 下主按钮白字不可见的问题
```
