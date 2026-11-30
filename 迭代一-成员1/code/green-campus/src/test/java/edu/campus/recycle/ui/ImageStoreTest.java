package edu.campus.recycle.ui;

import edu.campus.recycle.exception.ValidationException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 图片落盘工具测试（迭代三成员3新增）。
 */
class ImageStoreTest {

    @TempDir
    Path workspace;

    @Test
    void stageCopiesFileIntoImageDirectoryWithGeneratedName() throws IOException {
        ImageStore store = new ImageStore(workspace.resolve("images"));
        Path source = Files.write(workspace.resolve("book.png"), new byte[]{1, 2, 3});

        List<String> staged = store.stage(List.of(source));

        assertEquals(1, staged.size());
        assertTrue(staged.get(0).endsWith(".png"));
        assertFalse(staged.get(0).contains("book"), "落盘文件名应随机化");
        // 返回路径必须位于配置的图片目录内（相对目录保持相对，绝对目录保持绝对）。
        assertEquals(store.imageDir().normalize().toString().replace('\\', '/'),
                Path.of(staged.get(0)).getParent().toString().replace('\\', '/'));
        assertTrue(Files.exists(Path.of(staged.get(0))));
    }

    @Test
    void stageRejectsUnsupportedExtension() throws IOException {
        ImageStore store = new ImageStore(workspace.resolve("images"));
        Path source = Files.write(workspace.resolve("anim.gif"), new byte[]{1});

        assertEquals("VAL-011", assertThrows(ValidationException.class,
                () -> store.stage(List.of(source))).getCode());
    }

    @Test
    void stageRejectsOversizeAndEmptyFiles() throws IOException {
        ImageStore store = new ImageStore(workspace.resolve("images"));
        Path oversize = Files.write(workspace.resolve("big.png"), new byte[2 * 1024 * 1024 + 1]);
        Path empty = Files.write(workspace.resolve("empty.png"), new byte[0]);

        assertThrows(ValidationException.class, () -> store.stage(List.of(oversize)));
        assertThrows(ValidationException.class, () -> store.stage(List.of(empty)));
    }

    @Test
    void stageRejectsMoreThanFiveImages() throws IOException {
        ImageStore store = new ImageStore(workspace.resolve("images"));
        List<Path> sources = new ArrayList<>();
        for (int i = 0; i < 6; i++) {
            sources.add(Files.write(workspace.resolve("p" + i + ".png"), new byte[]{1}));
        }

        assertThrows(ValidationException.class, () -> store.stage(sources));
    }

    @Test
    void failedBatchRollsBackCopiedFiles() throws IOException {
        Path imageDir = workspace.resolve("images");
        ImageStore store = new ImageStore(imageDir);
        Path good = Files.write(workspace.resolve("good.jpg"), new byte[]{1});
        Path bad = Files.write(workspace.resolve("bad.bmp"), new byte[]{1});

        assertThrows(ValidationException.class, () -> store.stage(List.of(good, bad)));
        assertTrue(countFiles(imageDir) == 0, "批次失败后不应残留已复制文件");
    }

    @Test
    void discardRemovesOnlyStagedFiles() throws IOException {
        ImageStore store = new ImageStore(workspace.resolve("images"));
        Path source = Files.write(workspace.resolve("photo.jpeg"), new byte[]{9});
        List<String> staged = store.stage(List.of(source));
        Path original = Path.of(source.toString());

        store.discard(staged);

        assertFalse(Files.exists(Path.of(staged.get(0))));
        assertTrue(Files.exists(original), "不应删除用户原始文件");
    }

    @Test
    void emptySelectionIsAllowed() {
        ImageStore store = new ImageStore(workspace.resolve("images"));

        assertTrue(store.stage(null).isEmpty());
        assertTrue(store.stage(List.of()).isEmpty());
    }

    @Test
    void relativeImageDirectoryKeepsRelativePaths() throws IOException {
        Path relativeDir = Path.of("target", "it-image-store-tmp");
        ImageStore store = new ImageStore(relativeDir);
        Path source = Files.write(workspace.resolve("rel.png"), new byte[]{1});
        List<String> staged = store.stage(List.of(source));
        try {
            assertFalse(Path.of(staged.get(0)).isAbsolute(), "相对图片目录应返回相对路径");
            assertTrue(staged.get(0).replace('\\', '/').startsWith("target/it-image-store-tmp/"));
        } finally {
            store.discard(staged);
        }
    }

    private long countFiles(Path dir) throws IOException {
        if (!Files.isDirectory(dir)) {
            return 0;
        }
        try (var stream = Files.list(dir)) {
            return stream.count();
        }
    }
}
