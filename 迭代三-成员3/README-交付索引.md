# 迭代三 · 成员3 交付索引（PR-A / PR-B / PR-C）

> 分支：`feature/iter3-ui`　基线：`integration/iteration3 @ 3ddb32f`
> 更新：2026-11-30

## 1. 已交付内容

| 增量 | 提交 | 范围 | 验证 | 说明 |
|---|---|---|---|---|
| PR-A | `768a431` | 检索、详情、收藏夹 | 148 项测试 | [PR-A-浏览详情收藏.md](PR-A-浏览详情收藏.md) |
| PR-B | `c21cc3c` | 发布、图片落盘、我的物品、修改/下架 | 166 项测试 | [PR-B-发布与我的物品.md](PR-B-发布与我的物品.md) |
| PR-C | `74430a1` | 管理后台：审核/用户/分类/日志 | **172 项测试** | [PR-C-管理后台.md](PR-C-管理后台.md) |

全量验证命令（在 `迭代一-成员1/code/green-campus` 下）：

```powershell
mvn -Pcoverage clean verify
```

最近一次结果：`Tests run: 172, Failures: 0, Errors: 0, Skipped: 0`，`All coverage checks have been met`，`BUILD SUCCESS`。

## 2. 界面截图

| 文件 | 页面 |
|---|---|
| [01-首页.png](截图/01-首页.png) | 工作台首页（迭代三进度） |
| [02-检索列表.png](截图/02-检索列表.png) | 公开检索：关键词/分类/价格/成色/排序/分页 |
| [03-物品详情.png](截图/03-物品详情.png) | 详情对话框与收藏按钮 |
| [04-收藏夹.png](截图/04-收藏夹.png) | 收藏列表（含已成交/已下架） |
| [05-我的物品.png](截图/05-我的物品.png) | 本人多状态物品列表 |
| [06-发布窗口.png](截图/06-发布窗口.png) | 发布/修改对话框 |
| [07-管理-物品审核.png](截图/07-管理-物品审核.png) | 待审核列表与通过/驳回 |
| [08-管理-用户管理.png](截图/08-管理-用户管理.png) | 用户检索与冻结/解冻 |
| [09-管理-分类维护.png](截图/09-管理-分类维护.png) | 全部分类与新增/启停 |
| [10-管理-操作日志.png](截图/10-管理-操作日志.png) | 最近 200 条操作记录 |

截图可重复生成（在 `code/green-campus` 下）：

```powershell
mvn -DskipTests package
java -cp "target/green-campus-1.0.0.jar;target/test-classes" edu.campus.recycle.ui.UiScreenshotTool
```

## 3. 本轮新增/修改的关键文件

**新增（`src/main/java/edu/campus/recycle/`）**

`ui/ItemSearchPanel`、`ui/ItemDetailDialog`、`ui/FavoritePanel`、`ui/ItemTableModel`、`ui/SearchCriteria`、`ui/UiTasks`、`ui/DisplayFormats`、`ui/PublishItemDialog`、`ui/PublishForm`、`ui/ImageStore`、`ui/MyItemPanel`、`ui/CategoryOption`、`ui/AdminPanel`、`ui/UserTableModel`、`ui/CategoryTableModel`、`ui/LogTableModel`、`service/CategoryService`、`service/impl/CategoryServiceImpl`

**修改**

`controller/AppController`（会话包装 + 会话代次）、`util/ServiceFactory`、`ui/MainFrame`（导航与卡片接线）、`ui/LoginFrame`（版本标识）、`ui/UiTheme`（BasicButtonUI 修复主按钮配色）、`service/CategoryService`（listAll）

**测试（新增 30 项）**

`SearchCriteriaTest`、`ItemTableModelTest`、`DisplayFormatsTest`、`PublishFormTest`、`ImageStoreTest`、`UserTableModelTest`；工具类 `UiScreenshotTool`（非 JUnit）

## 4. 与组员的接口约定

- 所有新增 Controller 方法都是**会话身份薄包装**，没有改动任何已有方法签名。
- 新增只读 `CategoryService`（`listEnabled` / `listAll`）；若成员2 希望并入 `ItemService`，可平移。
- 仍缺、需成员2 补齐后才能做 PR-D/E/F：
  - 流转：`agree(flowId)`、`cancel(flowId, reason)`、`history(status, pageNo, pageSize)`、`historyDetail(...)`
  - 评价与信用：`review(flowId, score, content)`、`credit()`
  - 统计：带日期区间的 `statistics(from,to)`、`carbonReduction(...)`、`exportCsv(...)`
  - 消息（FR-10）：`MessageService` 发送/已读/未读列表，目前完全未实现
  - 结果契约：`RegisterDialog` 仍用 `startsWith("注册成功")` 判断，建议统一为结构化结果

## 5. 下一步（不在本轮范围）

- **PR-D**：流转申请/同意/取消/成交/历史（依赖上面的流转接口）
- **PR-E**：评价、信用展示、统计报表与 CSV 导出（依赖评价/统计接口）
- **PR-F**：站内消息与未读提示（依赖 MessageService）
- 迭代四：真实 JDK17 运行复验、空目录 Jar 部署、PPT 与演示视频、UML 与 README 同步

## 6. 本地环境说明（本机）

- JDK 17 与 Maven 3.9.9 已解压到工作区 `_tools/`（不属于仓库内容），构建时用：
  `JAVA_HOME=_tools/jdk17/jdk-17.0.13+11`，`mvn -s _tools/maven-settings.xml`。
- 推送远端需要 GitHub 凭据；本轮提交均在本地 `feature/iter3-ui` 分支，由组员亲自 push。
