package edu.campus.recycle.util;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;

/**
 * 启动期临时目录兜底（迭代三成员3新增）。
 *
 * <p>sqlite-jdbc 第一次建立连接时要把原生库解压到 {@code java.io.tmpdir}；如果进程
 * 继承到的临时目录已被清理（常见于终端/沙箱会话结束后目录被删），连接会直接失败并
 * 只报一句 “Error opening connection”。本类在启动最早期检查该目录，必要时回退到
 * 工作目录下的 {@code data/tmp}，保证演示环境不因外部临时目录缺失而无法启动。</p>
 */
public final class TempDirSupport {

    /** 兜底目录：相对进程工作目录，随应用一起创建。 */
    static final Path FALLBACK = Path.of("data", "tmp");

    private TempDirSupport() {
    }

    /**
     * 检查当前 {@code java.io.tmpdir}，不可用时回退并改写系统属性。
     */
    public static void ensureUsable() {
        ensureUsable(System.getProperty("java.io.tmpdir"), FALLBACK);
    }

    /**
     * 测试入口：可注入当前值与兜底目录。
     *
     * @param currentValue 当前 {@code java.io.tmpdir} 配置
     * @param fallback     不可用时使用的兜底目录
     * @return 最终生效的临时目录字符串
     */
    static String ensureUsable(String currentValue, Path fallback) {
        Path current = toPath(currentValue);
        if (current != null && Files.isDirectory(current)) {
            return currentValue;
        }
        Path usable = createFallback(fallback);
        if (usable == null) {
            System.err.println("[startup] 临时目录不可用且兜底目录创建失败：" + currentValue);
            return currentValue;
        }
        String value = usable.toString();
        System.setProperty("java.io.tmpdir", value);
        System.err.println("[startup] 临时目录不可用，已回退到 " + value);
        return value;
    }

    private static Path createFallback(Path fallback) {
        try {
            Files.createDirectories(fallback);
            return fallback.toAbsolutePath().normalize();
        } catch (IOException | InvalidPathException ex) {
            System.err.println("[startup] 无法创建备用临时目录 " + fallback + "：" + ex);
            return null;
        }
    }

    private static Path toPath(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return Path.of(value);
        } catch (InvalidPathException ex) {
            return null;
        }
    }
}
