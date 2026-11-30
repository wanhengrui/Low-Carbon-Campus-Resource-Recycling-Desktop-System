package edu.campus.recycle.config;

import edu.campus.recycle.exception.DataAccessException;
import edu.campus.recycle.support.DatabaseTestSupport;
import org.junit.jupiter.api.Test;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.Statement;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;
import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * 数据初始化契约测试（第 3 轮统一口径）。
 *
 * <p>覆盖：正常初始化保数据且不重导种子、旧库登记版本、不完整库/缺列拒绝且保留原数据、
 * 版本过高拒绝、schema.sql 非破坏式（无 DROP、全部 IF NOT EXISTS、手工重复执行保数据）、
 * 受控重置只删除 11 张业务表、脚本解析器的引号/注释/BOM 处理。</p>
 */
class DatabaseInitializerTest extends DatabaseTestSupport {

    private static final Pattern DROP_PATTERN = Pattern.compile("(?im)^\\s*DROP\\s+(TABLE|INDEX)\\b");

    @Test void repeatedStartupPreservesUserDataAndDoesNotReseed() throws Exception {
        int id = user("persistent_user").getId();
        dao.getSystemConfigDao().upsert("credit.init", "88", "用户自定义配置");
        DatabaseInitializer.initialize(true);
        DatabaseInitializer.initialize(false);
        assertEquals(id, dao.getUserDao().findByUsername("persistent_user").orElseThrow().getId());
        assertEquals(6, dao.getUserDao().findAll().size());
        assertEquals(88, dao.getSystemConfigDao().getInt("credit.init", 0));
        assertEquals(1, scalar("PRAGMA user_version"));
    }

    @Test void fileReopenedByNewConnectionKeepsData() throws Exception {
        user("reopen_user");
        String url = db.getJdbcUrl();
        db.init(url);
        DatabaseInitializer.initialize(true);
        assertTrue(dao.getUserDao().existsByUsername("reopen_user"));
        assertTrue(Files.size(temp.resolve("test.db")) > 0);
    }

    @Test void emptyFileIsInitializedWithoutSeed() throws Exception {
        Files.createFile(temp.resolve("empty.db"));
        db.init("jdbc:sqlite:" + temp.resolve("empty.db"));
        DatabaseInitializer.initialize(false);
        assertEquals(0, dao.getUserDao().findAll().size());
        assertEquals(11, scalar("SELECT COUNT(*) FROM sqlite_master WHERE type='table' AND name NOT LIKE 'sqlite_%'"));
        assertEquals(1, scalar("PRAGMA user_version"));
    }

    @Test void legacyDatabaseIsRegisteredWithoutDroppingData() throws Exception {
        user("legacy_user");
        sql("PRAGMA user_version=0");
        DatabaseInitializer.initialize(true);
        assertTrue(dao.getUserDao().existsByUsername("legacy_user"));
        assertEquals(1, scalar("PRAGMA user_version"));
    }

    @Test void incompleteDatabaseIsRejectedAndPreserved() throws Exception {
        db.init("jdbc:sqlite:" + temp.resolve("incomplete.db"));
        sql("CREATE TABLE notes (body TEXT)");
        sql("INSERT INTO notes VALUES ('保留')");
        assertThrows(DataAccessException.class, () -> DatabaseInitializer.initialize(true));
        assertEquals(1, scalar("SELECT COUNT(*) FROM notes"));
        assertEquals(0, scalar("PRAGMA user_version"));
    }

    @Test void partiallyInitializedDatabaseIsRejectedAndPreserved() throws Exception {
        db.init("jdbc:sqlite:" + temp.resolve("partial.db"));
        sql("CREATE TABLE \"user\" (id INTEGER PRIMARY KEY AUTOINCREMENT, username TEXT)");
        sql("INSERT INTO \"user\" (username) VALUES ('keep_me')");
        assertThrows(DataAccessException.class, () -> DatabaseInitializer.initialize(true));
        assertEquals(1, scalar("SELECT COUNT(*) FROM \"user\""));
        assertEquals(0, scalar("PRAGMA user_version"));
    }

    @Test void futureVersionIsRejectedWithoutChangingData() throws Exception {
        user("future_user");
        sql("PRAGMA user_version=99");
        assertThrows(IllegalStateException.class, () -> DatabaseInitializer.initialize(true));
        assertEquals(99, scalar("PRAGMA user_version"));
        assertTrue(dao.getUserDao().existsByUsername("future_user"));
    }

    @Test void missingColumnIsRejectedWithoutRegisteringVersion() throws Exception {
        sql("ALTER TABLE item RENAME COLUMN tags TO wrong_tags");
        sql("PRAGMA user_version=0");
        assertThrows(RuntimeException.class, () -> DatabaseInitializer.initialize(false));
        assertEquals(0, scalar("PRAGMA user_version"));
        assertEquals(12, scalar("SELECT COUNT(*) FROM item"));
    }

    @Test void schemaScriptIsNonDestructiveAndIdempotent() throws Exception {
        Path script = schemaScript();
        String content = Files.readString(script, StandardCharsets.UTF_8);
        assertFalse(DROP_PATTERN.matcher(content).find(), "schema.sql 不应包含 DROP 语句（重建由 reset 受控完成）");
        List<String> statements = DatabaseInitializer.splitStatements(content);
        assertFalse(statements.isEmpty());
        for (String statement : statements) {
            String upper = statement.stripLeading().toUpperCase(Locale.ROOT);
            if (upper.startsWith("CREATE TABLE")) {
                assertTrue(upper.matches("(?s)CREATE\\s+TABLE\\s+IF\\s+NOT\\s+EXISTS.*"), statement);
            } else if (upper.startsWith("CREATE INDEX") || upper.startsWith("CREATE UNIQUE INDEX")) {
                assertTrue(upper.matches("(?s)CREATE\\s+(UNIQUE\\s+)?INDEX\\s+IF\\s+NOT\\s+EXISTS.*"), statement);
            }
        }
    }

    @Test void manualSchemaExecutionKeepsExistingData() throws Exception {
        user("manual_user");
        dao.getSystemConfigDao().upsert("credit.init", "77", "手工执行脚本后必须保留");
        Path script = schemaScript();
        List<String> statements = DatabaseInitializer.splitStatements(Files.readString(script, StandardCharsets.UTF_8));
        try (Connection conn = db.getConnection(); Statement stmt = conn.createStatement()) {
            for (String statement : statements) {
                String upper = statement.stripLeading().toUpperCase(Locale.ROOT);
                if (upper.startsWith("PRAGMA ") || upper.startsWith("BEGIN")
                        || upper.equals("COMMIT") || upper.equals("ROLLBACK")) {
                    continue;
                }
                stmt.execute(statement);
            }
        }
        assertTrue(dao.getUserDao().existsByUsername("manual_user"));
        assertEquals(77, dao.getSystemConfigDao().getInt("credit.init", 0));
        assertEquals(1, scalar("PRAGMA user_version"));
    }

    @Test void explicitResetRecreatesOnlySelectedTemporaryDatabase() {
        user("reset_user");
        DatabaseInitializer.reset(false);
        assertTrue(dao.getUserDao().findAll().isEmpty());
        DatabaseInitializer.reset(true);
        assertEquals(5, dao.getUserDao().findAll().size());
    }

    @Test void resetDropsOnlyBusinessTablesAndKeepsUserTables() throws Exception {
        user("reset_keep");
        sql("CREATE TABLE note_keep (body TEXT)");
        sql("INSERT INTO note_keep VALUES ('保留')");
        DatabaseInitializer.reset(false);
        assertTrue(dao.getUserDao().findAll().isEmpty());
        assertEquals(1, scalar("SELECT COUNT(*) FROM note_keep"));
        assertEquals(1, scalar("PRAGMA user_version"));
        // 11 张业务表重建 + 1 张用户自建表（note_keep）原样保留。
        assertEquals(12, scalar("SELECT COUNT(*) FROM sqlite_master WHERE type='table' AND name NOT LIKE 'sqlite_%'"));
    }

    @Test void sharedMemoryDatabaseWorksWhileKeeperConnectionIsOpen() throws Exception {
        db.init("jdbc:sqlite:file:test" + System.nanoTime() + "?mode=memory&cache=shared");
        try (var keeper = db.getConnection()) {
            DatabaseInitializer.initialize(false);
            user("memory_user");
            assertTrue(dao.getUserDao().existsByUsername("memory_user"));
        }
    }

    @Test void parserPreservesQuotedSemicolonsAndEscapes() {
        assertEquals(List.of("INSERT INTO x VALUES ('a;--b''c')", "SELECT \"a;b\""),
                DatabaseInitializer.splitStatements("\uFEFF-- comment\nINSERT INTO x VALUES ('a;--b''c'); /* ; */ SELECT \"a;b\";"));
        assertThrows(IllegalArgumentException.class, () -> DatabaseInitializer.splitStatements("SELECT 'unclosed"));
        assertThrows(IllegalArgumentException.class, () -> DatabaseInitializer.splitStatements("/* unclosed"));
    }

    /** 定位 schema.sql：以配置路径为准，找不到时跳过（CI 工作目录不同）。 */
    private static Path schemaScript() {
        Path configured = Path.of(DbConfig.getInstance().getSchemaPath());
        assumeTrue(Files.isRegularFile(configured), "未找到 schema.sql：" + configured.toAbsolutePath());
        return configured;
    }
}
