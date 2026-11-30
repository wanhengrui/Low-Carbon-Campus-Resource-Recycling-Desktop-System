package edu.campus.recycle.ui;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * 图片缩略图工具（迭代三成员3新增，PR #4）。
 *
 * <p>详情页预览用：只读文件、按最长边等比缩放，不解码超大图之外的额外处理。
 * 文件缺失、格式损坏时返回 {@code null}，由界面显示占位文案，不抛异常打断详情加载。</p>
 */
public final class ImageThumbnails {

    private ImageThumbnails() {
    }

    /**
     * 读取并缩放图片。
     *
     * @param file    图片路径，可为 {@code null}
     * @param maxSize 最长边像素上限
     * @return 缩放后的图像；文件不存在或无法解码时返回 {@code null}
     */
    public static BufferedImage loadAndScale(Path file, int maxSize) {
        if (file == null || !Files.isRegularFile(file)) {
            return null;
        }
        try (InputStream in = Files.newInputStream(file)) {
            BufferedImage source = ImageIO.read(in);
            return source == null ? null : scale(source, maxSize);
        } catch (IOException | RuntimeException ex) {
            return null;
        }
    }

    /**
     * 等比缩放到最长边不超过 {@code maxSize}；小图原样返回，不放大。
     *
     * @param source  原图，可为 {@code null}
     * @param maxSize 最长边上限
     * @return 缩放结果
     */
    public static BufferedImage scale(BufferedImage source, int maxSize) {
        if (source == null || maxSize <= 0) {
            return null;
        }
        int width = source.getWidth();
        int height = source.getHeight();
        if (width <= maxSize && height <= maxSize) {
            return source;
        }
        double ratio = Math.min((double) maxSize / width, (double) maxSize / height);
        int targetWidth = Math.max(1, (int) Math.round(width * ratio));
        int targetHeight = Math.max(1, (int) Math.round(height * ratio));
        BufferedImage target = new BufferedImage(targetWidth, targetHeight, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = target.createGraphics();
        try {
            graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            graphics.drawImage(source, 0, 0, targetWidth, targetHeight, null);
        } finally {
            graphics.dispose();
        }
        return target;
    }
}
