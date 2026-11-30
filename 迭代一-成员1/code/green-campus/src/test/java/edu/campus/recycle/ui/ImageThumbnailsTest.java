package edu.campus.recycle.ui;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

/**
 * 缩略图工具测试（迭代三成员3新增，PR #4）。
 */
class ImageThumbnailsTest {

    @TempDir
    Path workspace;

    @Test
    void scalesLargeImageKeepingAspectRatio() {
        BufferedImage source = new BufferedImage(200, 100, BufferedImage.TYPE_INT_RGB);

        BufferedImage scaled = ImageThumbnails.scale(source, 100);

        assertEquals(100, scaled.getWidth());
        assertEquals(50, scaled.getHeight());
    }

    @Test
    void smallImageIsReturnedAsIs() {
        BufferedImage source = new BufferedImage(80, 40, BufferedImage.TYPE_INT_RGB);

        assertSame(source, ImageThumbnails.scale(source, 100));
    }

    @Test
    void invalidArgumentsReturnNull() {
        assertNull(ImageThumbnails.scale(null, 100));
        assertNull(ImageThumbnails.scale(new BufferedImage(10, 10, BufferedImage.TYPE_INT_RGB), 0));
    }

    @Test
    void loadsExistingFileAndToleratesMissingOrBrokenFiles() throws IOException {
        Path image = workspace.resolve("thumb.png");
        ImageIO.write(new BufferedImage(200, 100, BufferedImage.TYPE_INT_RGB), "png", image.toFile());

        BufferedImage loaded = ImageThumbnails.loadAndScale(image, 50);
        assertNotNull(loaded);
        assertEquals(50, loaded.getWidth());

        assertNull(ImageThumbnails.loadAndScale(workspace.resolve("missing.png"), 50));

        Path broken = Files.write(workspace.resolve("broken.png"), new byte[]{1, 2, 3});
        assertNull(ImageThumbnails.loadAndScale(broken, 50), "损坏文件应返回 null 而不是抛异常");
    }
}
