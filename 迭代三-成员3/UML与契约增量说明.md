# UML 与接口契约增量（迭代三 · 成员3）

> 2026-11-30　对应验收门禁第 5 条「当前 UML/接口与实现同步」

## 1. 原则：原图不动，增量另立

| 文件 | 状态 |
|---|---|
| `迭代一-成员1/design/03-UML类图.drawio` | **未改动**，保留迭代一基线 |
| `迭代一-成员1/design/04-UML时序图.drawio` | **未改动** |
| `迭代一-成员1/design/05-ER图.drawio` | **未改动**（数据库无结构变更） |
| `迭代一-成员1/design/07-迭代三-UI层类图.drawio` | **新增**：UI 层 15 个类与依赖关系 |
| `迭代一-成员1/design/08-迭代三-检索收藏时序图.drawio` | **新增**：检索 → 详情 → 收藏 的 UI 时序 |

两张新图由脚本生成，可重复执行：

```powershell
python 迭代三-成员3\_tools\gen_ui_diagram.py
```

脚本只写 `07`、`08` 两个文件，不触碰 03/04/05；图中配色沿用原图风格（面板蓝、支撑紫、控制绿、服务黄）。

## 2. 07 类图覆盖的类

| 分组 | 类 |
|---|---|
| 面板 | `ItemSearchPanel`、`ItemDetailDialog`、`FavoritePanel`、`MyItemPanel`、`PublishItemDialog`、`AdminPanel` |
| UI 支撑 | `ItemTableModel`、`SearchCriteria`、`PublishForm`、`ImageStore`、`UiTasks`、`DisplayFormats`、`CategoryOption` |
| 控制/窗体 | `AppController`、`MainFrame`、`LoginFrame` / `RegisterDialog` |
| 服务 | `CategoryService`（新增）、`ItemService`、`UserService`、`FavoriteService`、`TradeService`、`ReviewService`、`StatisticService`、`AdminService` |

图中把「UI 未接」的三个服务（`TradeService`/`ReviewService`/`StatisticService`）标注在描述里，避免看图误以为已完成。

## 3. 08 时序图覆盖的场景

参与者：用户 → `ItemSearchPanel` → `ItemDetailDialog` → `AppController` → `ItemService` → `ItemDao/SQLite`。

覆盖 4 段：筛选查询、双击进详情、收藏切换、返回结果刷新；对应代码
`ItemSearchPanel.doSearch`、`ItemDetailDialog.loadDetail`、`toggleFavorite`。

## 4. 契约同步

`迭代一-成员1/_共享契约-实体与接口基线.md` 追加了 **第 16 节「迭代三成员3 GUI 接入」**（第 406 行起），记录：

1. 工程/分支与新增类范围；
2. `AppController` 新增的 10 个方法 + 会话代次；
3. 新增只读 `CategoryService` 及"如并入 ItemService 需同步"的约定；
4. 图片落盘口径（`ImageStore` 与 `ItemImagePaths` 一致）；
5. `TempDirSupport` 启动兜底；
6. surefire 临时目录配置；
7. **明确列出尚未实现**的流转/评价/统计/消息，避免被误判为完成；
8. 仍待成员2 补齐的接口清单。

## 5. 后续

PR-D（流转）、PR-E（评价/统计）完成后，在同一脚本里按相同风格补两张时序图；
届时 07 类图对 `TradeService`/`ReviewService`/`StatisticService` 的"未接"标注同步去掉。
