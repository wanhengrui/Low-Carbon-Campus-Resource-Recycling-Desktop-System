package edu.campus.recycle.util;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 启动期临时目录兜底测试（迭代三成员3新增）。
 */
class TempDirSupportTest {

    @TempDir
    Path workspace;

    private String original;

    @BeforeEach
    void saveProperty() {
        original = System.getProperty("java.io.tmpdir");
    }

    @AfterEach
    void restoreProperty() {
        if (original == null) {
            System.clearProperty("java.io.tmpdir");
        } else {
            System.setProperty("java.io.tmpdir", original);
        }
    }

    @Test
    void keepsExistingDirectory() {
        String value = TempDirSupport.ensureUsable(workspace.toString(), workspace.resolve("fallback"));

        assertEquals(workspace.toString(), value);
        assertEquals(original, System.getProperty("java.io.tmpdir"));
    }

    @Test
    void fallsBackWhenDirectoryMissing() {
        String missing = workspace.resolve("missing-temp").toString();
        Path fallback = workspace.resolve("data-tmp");

        String value = TempDirSupport.ensureUsable(missing, fallback);

        assertEquals(fallback.toAbsolutePath().normalize().toString(), value);
        assertEquals(value, System.getProperty("java.io.tmpdir"));
        assertTrue(Files.isDirectory(fallback), "兜底目录应被创建");
    }

    @Test
    void fallsBackWhenValueBlank() {
        Path fallback = workspace.resolve("fallback2");

        String value = TempDirSupport.ensureUsable("  ", fallback);

        assertEquals(fallback.toAbsolutePath().normalize().toString(), value);
    }
}
