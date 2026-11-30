# 迭代三 · 成员3 交付索引（PR-A / PR-B / PR-C）

> 分支：`feature/iter3-ui`　基线：`integration/iteration3 @ 3ddb32f`
> 更新：2026-11-30

## 1. 已交付内容

| 增量 | 提交 | 范围 | 验证 | 说明 |
|---|---|---|---|---|
| PR-A | `768a431` | 检索、详情、收藏夹 | 148 项测试 | [PR-A-浏览详情收藏.md](PR-A-浏览详情收藏.md) |
| PR-B | `c21cc3c` | 发布、图片落盘、我的物品、修改/下架 | 166 项测试 | [PR-B-发布与我的物品.md](PR-B-发布与我的物品.md) |
| PR-C | `74430a1` + `692ffd5` | 管理后台 + 管理员全量视图修复 | 176 项测试 | [PR-C-管理后台.md](PR-C-管理后台.md) |
| PR-4 | 分支最新提交 | 图片预览、关窗取消任务、全局异常兜底 | **180 项测试** | [PR-4-GUI打磨.md](PR-4-GUI打磨.md) |

全量验证命令（在 `迭代一-成员1/code/green-campus` 下）：

```powershell
mvn -Pcoverage clean verify
```

最近一次结果：`Tests run: 180, Failures: 0, Errors: 0, Skipped: 0`，`All coverage checks have been met`，`BUILD SUCCESS`。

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
| [11-管理员-全部物品.png](截图/11-管理员-全部物品.png) | 管理员「全部物品」：跨发布者、含发布者列 |

截图可重复生成（在 `code/green-campus` 下）：

```powershell
mvn -DskipTests package
java -cp "target/green-campus-1.0.0.jar;target/test-classes" edu.campus.recycle.ui.UiScreenshotTool
```

### 登录/注册冒烟（对应指南第 2 步）

```powershell
java -cp "target\green-campus-1.0.0.jar;target\test-classes" edu.campus.recycle.ui.UiLoginSmoke
```

驱动真实 `LoginFrame` 填入种子账号、点击登录、等待主窗口出现；再用 `UserController.register`
注册新账号并回登验证。通过时输出 `LOGIN OK / REGISTER OK / RELOGIN OK / SMOKE PASSED`。

### 双击启动（推荐用于答辩/演示）

直接双击 `迭代三-成员3\run-ui-demo.bat`：

- 自动按「工作区 `_tools` 的 JDK 17 → `JAVA_HOME` → `PATH`」顺序选 Java；
- 首次运行且 `data/ui-demo.db` 不存在时自动导入演示数据，之后不再重复导入；
- 带参数 `--reset` 运行会清库重建（会弹确认框）；
- 批处理内容是**纯 ASCII**，工程目录与 JDK 用通配符查找，不写死中文路径，避免中文控制台
  在 `chcp` 切换时把脚本行读错；
- 启动失败时会 `pause` 并打印 Java 退出码，窗口不会一闪而过。
- 命令行等价写法注意：**Windows PowerShell 5.1 会把未加引号的 `-D...` 当成命名参数**，
  `-Ddb.url=...` 必须整体加引号，否则 java 会把 `.url=...` 当成主类名：

```powershell
& "$env:JAVA_HOME\bin\java.exe" "-Ddb.url=jdbc:sqlite:data/ui-demo.db" "-Dapp.seed.on.start=true" `
  -cp "target\green-campus-1.0.0.jar" edu.campus.recycle.ui.MainApp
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

## 7. 排错

### 7.1 所有 `@TempDir` 用例报 `Failed to create default temp directory`

现象：172 项里约 117 项报同一个错（都是带 `@TempDir` 的用例），其余用例通过。

原因：测试 JVM 的临时目录来自进程环境变量 `TEMP`/`TMP`；终端从更早的会话继承了
`...\Temp\dsh-XXXXXX` 这类临时目录，目录被清理后就不存在了，`Files.createTempDirectory`
直接失败，JUnit 只会抛出上面那句笼统的异常。

已修复：`pom.xml` 的 surefire `argLine` 增加 `-Djava.io.tmpdir=target`，测试 JVM 的临时目录固定落在工程 `target/` 下，不再依赖外部 `TEMP`。另外 `MainAppStartupTest` 会再起一个子 JVM，子进程现在也显式传入 `-Djava.io.tmpdir=<用例临时目录>`，避免继承到已失效的 `TEMP`。

注意 `java.io.tmpdir` 必须作为**启动参数**传入；只写 `<systemPropertyVariables>` 不生效，因为 JUnit 在启动阶段就缓存了由环境变量推导出的临时目录。也不要把 `TEMP` 环境变量整体改到 `target`：测试子 JVM 会在其中生成 `hsperfdata_*` 且带低完整性标签，`mvn clean` 会删不掉。

验证方式：把 `TEMP`/`TMP` 指向一个不存在的目录后再跑 `mvn -Pcoverage clean verify`，仍是 `Tests run: 176, Failures: 0, Errors: 0`。

临时绕过（不拉这次改动时）：

```powershell
$env:TEMP = "$env:USERPROFILE\AppData\Local\Temp"
$env:TMP  = $env:TEMP
```

### 7.2 启动弹窗「数据库初始化失败 … Error opening connection」

现象：双击启动后弹 `启动失败 / 数据库初始化失败：事务执行失败，已整体回滚：Error opening connection`。

原因：sqlite-jdbc 第一次建连接时要把原生库解压到 `java.io.tmpdir`；如果进程继承到的
临时目录已被清理（终端/沙箱会话结束后目录被删），解压失败，SQLite 只回报这一句。

已修复：`TempDirSupport` 在 `MainApp` / `Main` 启动最早期检查 `java.io.tmpdir`，不可用时
自动回退到工作目录下的 `data/tmp`；`run-ui-demo.bat` 也显式传 `-Djava.io.tmpdir=%CD%\data\tmp`。
`data/tmp` 与 `data/ui-demo.db` 已加入 `.gitignore`。

### 7.3 其他常见问题

| 现象 | 原因 / 解法 |
|---|---|
| `UnsupportedClassVersionError` / `release 17 不受支持` | 用了系统 JDK 11；设 `JAVA_HOME` 或显式用 `$env:JAVA_HOME\bin\java.exe` |
| `DB-001 建库脚本不存在` | 没在 `code/green-campus` 目录启动 |
| Maven 卡在 Downloading | 少了 `-s _tools/maven-settings.xml`，或本地代理 7897 未启动 |
| 启动界面报登录失败 | 用了旧的持久库且未导种子；加 `-Dapp.seed.on.start=true` 重建演示库 |

