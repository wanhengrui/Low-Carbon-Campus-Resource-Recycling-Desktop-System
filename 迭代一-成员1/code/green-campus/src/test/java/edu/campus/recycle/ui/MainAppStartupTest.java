package edu.campus.recycle.ui;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.DriverManager;
import java.util.concurrent.TimeUnit;
import static org.junit.jupiter.api.Assertions.*;

/** 启动测试只使用临时库，子进程隔离 DbConfig 单例，不显示桌面或修改开发库。 */
class MainAppStartupTest {
    @TempDir Path temp;

    @Test void configuredEmptyFileInitializesReopenPreservesAndExplicitResetWorks() throws Exception {
        Path database = temp.resolve("configured.db");
        Files.createFile(database);
        assertEquals(0, initialize(database, false));
        try (var conn = DriverManager.getConnection("jdbc:sqlite:" + database); var s = conn.createStatement()) {
            try (var rs = s.executeQuery("SELECT COUNT(*) FROM user")) { assertTrue(rs.next()); assertEquals(0, rs.getInt(1)); }
            s.execute("INSERT INTO category(name,created_at) VALUES('保留标记','2026-11-30T00:00:00')");
        }
        assertEquals(0, initialize(database, false));
        assertEquals(1, count(database, "SELECT COUNT(*) FROM category WHERE name='保留标记'"));
        assertEquals(0, initialize(database, true));
        assertEquals(0, count(database, "SELECT COUNT(*) FROM category WHERE name='保留标记'"));
        assertTrue(count(database, "SELECT COUNT(*) FROM user") > 0);
    }

    @Test void incompleteConfiguredDatabaseFailsAndPreservesExistingTable() throws Exception {
        Path database = temp.resolve("incomplete.db");
        try (var conn = DriverManager.getConnection("jdbc:sqlite:" + database); var s = conn.createStatement()) {
            s.execute("CREATE TABLE marker(value TEXT)");
            s.execute("INSERT INTO marker VALUES('keep')");
        }
        assertNotEquals(0, initialize(database, false));
        assertEquals(1, count(database, "SELECT COUNT(*) FROM marker WHERE value='keep'"));
    }

    private int count(Path database, String sql) throws Exception {
        try (var conn = DriverManager.getConnection("jdbc:sqlite:" + database); var s = conn.createStatement();
             var rs = s.executeQuery(sql)) { assertTrue(rs.next()); return rs.getInt(1); }
    }

    private int initialize(Path database, boolean reset) throws Exception {
        Path log = temp.resolve("startup-" + System.nanoTime() + ".log");
        String java = Path.of(System.getProperty("java.home"), "bin", "java").toString();
        // 子进程显式指定临时目录：外层终端的 TEMP 可能指向已被清理的目录，
        // 继承过去会让子 JVM/SQLite 建临时文件失败，导致与业务断言无关的退出码 1。
        Process process = new ProcessBuilder(java,
                "-Djava.io.tmpdir=" + temp.toAbsolutePath(),
                "-Ddb.url=jdbc:sqlite:" + database,
                "-Dapp.seed.on.start=false", "-cp", System.getProperty("java.class.path"),
                Runner.class.getName(), Boolean.toString(reset))
                .redirectErrorStream(true).redirectOutput(log.toFile()).start();
        if (!process.waitFor(20, TimeUnit.SECONDS)) {
            process.destroyForcibly();
            fail("启动子进程超时：" + log);
        }
        return process.exitValue();
    }

    public static class Runner {
        public static void main(String[] args) { MainApp.initializeDatabase(Boolean.parseBoolean(args[0])); }
    }
}
