package edu.campus.recycle.config;

import edu.campus.recycle.exception.DataAccessException;
import edu.campus.recycle.util.DbUtil;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.*;
import java.util.*;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.regex.*;

/**
 * 数据库初始化器（第 3 轮统一后的唯一入口）。
 *
 * <p>两条互斥职责：</p>
 * <ol>
 *   <li>{@link #initialize(boolean)}：正常启动。执行<b>非破坏式</b>的 schema.sql
 *       （全部 CREATE ... IF NOT EXISTS），补齐缺失的表/索引，<b>不删除、不覆盖任何已有数据</b>；
 *       仅当库中没有任何业务表（首次建库或空文件）时才按开关导入演示种子。
 *       对已存在的完整旧库只登记结构版本（{@code PRAGMA user_version}）。</li>
 *   <li>{@link #reset(boolean)}：显式重建。只有这条路径会 DROP 数据表，且为<b>受控 DROP</b>：
 *       仅删除本系统定义的 11 张业务表（按外键依赖反序），用户自建表原样保留；
 *       重建与种子导入在同一事务内，失败整体回滚。</li>
 * </ol>
 *
 * <p>结构版本：{@code PRAGMA user_version}（不是 system_config.schema.version）。
 * 版本高于程序支持版本时拒绝启动；只有初始化/重建成功后才登记当前版本。</p>
 */
public final class DatabaseInitializer {
    /** 当前结构版本：只有表结构发生不兼容变更时才递增。 */
    public static final int SCHEMA_VERSION = 1;

    private static final Logger LOG = Logger.getLogger(DatabaseInitializer.class.getName());

    /** 本系统定义的 11 张业务表（与 schema.sql 逐字对应）。 */
    private static final Set<String> TABLES = new LinkedHashSet<>(List.of(
            "user", "category", "item", "item_image", "favorite", "trade_message",
            "trade_flow", "review", "credit_log", "operation_log", "system_config"));

    /** 受控重建时 DROP 的顺序（与建表顺序严格相反，避免自引用/外键依赖问题）。 */
    private static final List<String> DROP_ORDER = List.of(
            "system_config", "operation_log", "credit_log", "review", "trade_flow",
            "trade_message", "favorite", "item_image", "item", "category", "user");

    private static final Pattern TABLE_PATTERN =
            Pattern.compile("(?is)^CREATE\\s+TABLE\\s+(?:IF\\s+NOT\\s+EXISTS\\s+)?\"?(\\w+)\"?\\s*\\(");
    private static final Pattern INDEX_PATTERN =
            Pattern.compile("(?is)^CREATE\\s+(?:UNIQUE\\s+)?INDEX\\s+(?:IF\\s+NOT\\s+EXISTS\\s+)?\"?(\\w+)\"?");
    private static final Pattern COLUMN_PATTERN =
            Pattern.compile("(?im)^\\s*(\\w+)\\s+(?:INTEGER|TEXT|REAL)\\b");

    private DatabaseInitializer() {
        // 工具类：禁止实例化
    }

    /** 正常启动入口：种子开关来自配置（DbConfig 默认关闭 seed）。 */
    public static void initialize() {
        initialize(DbConfig.getInstance().isSeedOnStart());
    }

    /**
     * 正常启动初始化（非破坏式）。
     *
     * <p>处理矩阵：</p>
     * <ul>
     *   <li>库不存在 / 空文件 / 没有任何业务表：执行 schema.sql 建表建索引，按开关导入种子，登记版本；</li>
     *   <li>11 张业务表齐全：再次执行 schema.sql（IF NOT EXISTS 无副作用）→ 校验必需列与外键，
     *       保留全部数据，登记版本；<b>不重新导入种子</b>；</li>
     *   <li>只有部分表或缺必需列：抛 {@link DataAccessException} 并保留原库，禁止自动删除补建；</li>
     *   <li>版本高于 {@link #SCHEMA_VERSION}：拒绝用旧程序打开，保留版本与数据。</li>
     * </ul>
     *
     * @param withSeed 首次建库时是否导入演示种子数据；已有库不会再次导入
     */
    public static synchronized void initialize(boolean withSeed) {
        ensureDatabaseDirectory();
        List<String> schema = schema();
        List<String> seed = seed(withSeed);
        boolean created = DbUtil.getInstance().executeInTransaction(conn -> {
            try (Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery("PRAGMA user_version")) {
                if (rs.next() && rs.getInt(1) > SCHEMA_VERSION) {
                    throw new IllegalStateException("数据库版本高于程序支持版本，请使用新版程序");
                }
            }
            Set<String> existing = readTables(conn);
            requireCompleteSchema(existing);
            boolean empty = existing.isEmpty();
            // 非破坏式：IF NOT EXISTS，可安全地在已有数据的库上反复执行，只补齐缺失对象。
            execute(conn, schema);
            if (empty) {
                execute(conn, seed);
            }
            validate(conn, schema);
            try (Statement stmt = conn.createStatement()) {
                stmt.execute("PRAGMA user_version = " + SCHEMA_VERSION);
            }
            return empty;
        });
        if (created) {
            enableWal();
        }
    }

    /**
     * 显式重置当前数据库（会清空本系统 11 张业务表的数据）。
     *
     * <p>仅供 --reset-db / 独立演示库调用：不得在业务事务中执行；只做<b>受控 DROP</b>
     * （仅本系统表，用户自建表保留）；重建、种子导入与版本登记在同一事务内，
     * 任一步失败整体回滚。</p>
     *
     * @param withSeed 重建后是否导入演示种子数据
     */
    public static synchronized void reset(boolean withSeed) {
        ensureDatabaseDirectory();
        if (DbUtil.getInstance().isInTransaction()) {
            throw new IllegalStateException("不能在业务事务中重置数据库");
        }
        List<String> schema = schema();
        List<String> seed = seed(withSeed);
        DbUtil.getInstance().executeInDdlTransaction(conn -> {
            try (Statement stmt = conn.createStatement()) {
                // 受控 DROP：只删除本系统定义的 11 张表，不触碰用户自建表。
                for (String table : DROP_ORDER) {
                    stmt.execute("DROP TABLE IF EXISTS \"" + table + "\"");
                }
            }
            execute(conn, schema);
            execute(conn, seed);
            validate(conn, schema);
            try (Statement stmt = conn.createStatement()) {
                stmt.execute("PRAGMA user_version = " + SCHEMA_VERSION);
            }
            return null;
        });
        enableWal();
    }

    private static List<String> schema() {
        return splitStatements(readScript(DbConfig.getInstance().getSchemaPath(), "schema.sql"));
    }

    private static List<String> seed(boolean enabled) {
        return enabled ? splitStatements(readScript(DbConfig.getInstance().getSeedPath(), "seed-data.sql"))
                : List.of();
    }

    /** 读取库中已有用户表（排除 sqlite 内部表）。 */
    private static Set<String> readTables(Connection conn) throws SQLException {
        Set<String> tables = new HashSet<>();
        try (Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery(
                "SELECT name FROM sqlite_master WHERE type='table' AND name NOT LIKE 'sqlite_%'")) {
            while (rs.next()) {
                tables.add(rs.getString(1));
            }
        }
        return tables;
    }

    /** 已有表必须包含全部 11 张业务表，否则视为不完整结构并拒绝改动。 */
    private static void requireCompleteSchema(Set<String> existing) {
        if (existing.isEmpty()) {
            return;
        }
        TreeSet<String> missing = new TreeSet<>(TABLES);
        missing.removeAll(existing);
        if (!missing.isEmpty()) {
            throw DataAccessException.of("数据库结构不完整，缺少表："
                    + String.join("、", missing) + "；已保留原数据，请先备份后检查数据库");
        }
    }

    /**
     * 校验建库结果：外键一致性、schema.sql 声明的必需列与索引是否真的存在。
     * 列校验使用 {@code SELECT ... LIMIT 0}，只读元数据、不读取用户数据。
     */
    private static void validate(Connection conn, List<String> schema) {
        try (Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery("PRAGMA foreign_key_check")) {
            if (rs.next()) {
                throw DataAccessException.of("数据库存在外键违规，已保留原数据：" + rs.getString(1));
            }
        } catch (SQLException e) {
            throw DataAccessException.of("校验外键一致性失败", e);
        }
        for (String sql : schema) {
            Matcher table = TABLE_PATTERN.matcher(sql);
            if (table.find()) {
                List<String> columns = new ArrayList<>();
                Matcher column = COLUMN_PATTERN.matcher(sql);
                while (column.find()) {
                    columns.add("[" + column.group(1) + "]");
                }
                // 表名/列名只取受信任的建库脚本；LIMIT 0 校验全部必需列而不读取用户数据。
                try (Statement stmt = conn.createStatement()) {
                    stmt.executeQuery("SELECT " + String.join(",", columns)
                            + " FROM \"" + table.group(1) + "\" LIMIT 0").close();
                } catch (SQLException e) {
                    throw DataAccessException.of("数据库结构与 schema.sql 不一致（表 "
                            + table.group(1) + " 缺少必需列），已保留原数据", e);
                }
                continue;
            }
            Matcher index = INDEX_PATTERN.matcher(sql);
            if (index.find()) {
                try (PreparedStatement stmt = conn.prepareStatement(
                        "SELECT 1 FROM sqlite_master WHERE type='index' AND name=?")) {
                    stmt.setString(1, index.group(1));
                    try (ResultSet rs = stmt.executeQuery()) {
                        if (!rs.next()) {
                            throw DataAccessException.of("数据库结构缺少索引 " + index.group(1) + "，请检查 schema.sql");
                        }
                    }
                } catch (SQLException e) {
                    throw DataAccessException.of("校验索引 " + index.group(1) + " 失败", e);
                }
            }
        }
    }

    /** 逐条执行脚本语句；连接级 PRAGMA 与显式事务语句由 DbUtil 的事务模板接管，跳过。 */
    private static void execute(Connection conn, List<String> statements) throws SQLException {
        try (Statement stmt = conn.createStatement()) {
            for (String sql : statements) {
                String upper = sql.stripLeading().toUpperCase(Locale.ROOT);
                if (upper.startsWith("PRAGMA ") || upper.startsWith("BEGIN")
                        || upper.equals("COMMIT") || upper.equals("ROLLBACK")) {
                    continue;
                }
                stmt.execute(sql);
            }
        }
    }

    private static void enableWal() {
        try (Connection conn = DbUtil.getInstance().getConnection(); Statement stmt = conn.createStatement()) {
            stmt.execute("PRAGMA journal_mode = WAL");
        } catch (SQLException e) {
            // WAL 只是并发优化，失败不影响正确性。
            LOG.log(Level.WARNING, "启用 WAL 失败，继续使用 SQLite 当前日志模式", e);
        }
    }

    private static String readScript(String configuredPath, String name) {
        Path path = Path.of(configuredPath);
        try {
            if (Files.isRegularFile(path)) {
                return Files.readString(path, StandardCharsets.UTF_8);
            }
            try (InputStream in = DatabaseInitializer.class.getResourceAsStream("/db/" + name)) {
                if (in != null) {
                    return new String(in.readAllBytes(), StandardCharsets.UTF_8);
                }
            }
            throw new IllegalStateException("SQL 脚本不存在：" + path.toAbsolutePath() + "，Jar 内也未包含 /db/" + name);
        } catch (IOException e) {
            throw DataAccessException.of("读取 SQL 脚本失败：" + name, e);
        }
    }

    private static void ensureDatabaseDirectory() {
        String url = DbUtil.getInstance().getJdbcUrl();
        String prefix = "jdbc:sqlite:";
        if (url == null || !url.startsWith(prefix)) {
            return;
        }
        String file = url.substring(prefix.length());
        if (file.isEmpty() || file.startsWith(":memory:") || file.contains("mode=memory")) {
            return;
        }
        try {
            Path database = file.startsWith("file:")
                    ? Path.of(java.net.URI.create(file.split("\\?", 2)[0])) : Path.of(file);
            Path parent = database.toAbsolutePath().getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
        } catch (IOException e) {
            throw DataAccessException.of("无法创建数据库目录", e);
        }
    }

    /** 支持字符串内分号、转义引号（''）、行注释与块注释；当前脚本不含触发器。 */
    static List<String> splitStatements(String content) {
        List<String> result = new ArrayList<>();
        StringBuilder buffer = new StringBuilder();
        char quote = 0;
        boolean line = false, block = false;
        for (int i = 0; i < content.length(); i++) {
            char ch = content.charAt(i);
            char next = i + 1 < content.length() ? content.charAt(i + 1) : 0;
            if (line) {
                if (ch == '\n') {
                    line = false;
                    buffer.append('\n');
                }
                continue;
            }
            if (block) {
                if (ch == '*' && next == '/') {
                    block = false;
                    i++;
                    buffer.append(' ');
                }
                continue;
            }
            if (quote != 0) {
                buffer.append(ch);
                if (ch == quote) {
                    if (next == quote) {
                        buffer.append(next);
                        i++;
                    } else {
                        quote = 0;
                    }
                }
                continue;
            }
            if (ch == '-' && next == '-') {
                line = true;
                i++;
                buffer.append(' ');
                continue;
            }
            if (ch == '/' && next == '*') {
                block = true;
                i++;
                buffer.append(' ');
                continue;
            }
            if (ch == '\'' || ch == '"') {
                quote = ch;
                buffer.append(ch);
                continue;
            }
            if (ch == ';') {
                if (!buffer.toString().isBlank()) {
                    result.add(buffer.toString().trim());
                }
                buffer.setLength(0);
            } else if (ch != '\uFEFF') {
                buffer.append(ch);
            }
        }
        if (quote != 0 || block) {
            throw new IllegalArgumentException("SQL 脚本存在未闭合的引号或注释");
        }
        if (!buffer.toString().isBlank()) {
            result.add(buffer.toString().trim());
        }
        return result;
    }
}
