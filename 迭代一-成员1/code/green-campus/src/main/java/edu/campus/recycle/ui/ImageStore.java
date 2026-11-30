package edu.campus.recycle.ui;

import edu.campus.recycle.config.DbConfig;
import edu.campus.recycle.exception.AppException;
import edu.campus.recycle.exception.ValidationException;
import edu.campus.recycle.util.Validator;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * 图片落盘工具（迭代三成员3新增）。
 *
 * <p>用户从任意目录选图，界面负责把文件复制进 {@code app.image.dir}（默认
 * {@code data/images}）并改名，再把相对路径交给 Service。Service 只接受
 * 图片目录内、jpg/jpeg/png、大于 0 且不超过 2 MiB 的文件，因此这里先按同一口径
 * 校验；发布失败时用 {@link #discard(List)} 清理已复制的文件。</p>
 */
public final class ImageStore {

    private final Path imageDir;

    /** 使用配置中的图片目录（相对进程工作目录）。 */
    public ImageStore() {
        this(Path.of(DbConfig.getInstance().getImageDir()));
    }

    /**
     * @param imageDir 图片目录，可为相对或绝对路径
     */
    public ImageStore(Path imageDir) {
        if (imageDir == null) {
            throw new IllegalArgumentException("imageDir 不能为空");
        }
        this.imageDir = imageDir;
    }

    /**
     * 复制选中的图片到图片目录，返回相对路径（正斜杠）。
     *
     * @param sources 用户选择的文件
     * @return 已落盘的相对路径；未选择时返回空列表
     * @throws ValidationException 超过 5 张、格式不支持、文件不存在或超过 2 MiB
     */
    public List<String> stage(List<Path> sources) {
        if (sources == null || sources.isEmpty()) {
            return List.of();
        }
        if (sources.size() > Validator.MAX_IMAGE_COUNT) {
            throw invalid("物品最多上传 " + Validator.MAX_IMAGE_COUNT + " 张图片");
        }
        List<String> stored = new ArrayList<>(sources.size());
        try {
            Files.createDirectories(imageDir);
            for (Path source : sources) {
                stored.add(copyOne(source));
            }
            return stored;
        } catch (IOException | RuntimeException ex) {
            discard(stored);
            if (ex instanceof AppException) {
                throw (AppException) ex;
            }
            throw invalid("图片保存失败：" + ex.getMessage());
        }
    }

    private String copyOne(Path source) throws IOException {
        if (source == null) {
            throw invalid("图片文件不能为空");
        }
        Path file = source.toAbsolutePath().normalize();
        String fileName = file.getFileName() == null ? "" : file.getFileName().toString();
        if (!Validator.isValidImageFileName(fileName)) {
            throw invalid("仅支持 jpg、jpeg、png 图片：" + fileName);
        }
        if (!Files.isRegularFile(file)) {
            throw invalid("图片不存在或不可读取：" + fileName);
        }
        if (!Validator.isValidImageSize(Files.size(file))) {
            throw invalid("单张图片必须大于 0 且不超过 2 MiB：" + fileName);
        }
        String extension = fileName.substring(fileName.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
        String targetName = UUID.randomUUID().toString().replace("-", "") + "." + extension;
        Path target = imageDir.resolve(targetName);
        Files.copy(file, target, StandardCopyOption.REPLACE_EXISTING);
        return imageDir.resolve(targetName).toString().replace('\\', '/');
    }

    /**
     * 删除已复制的图片（发布/修改失败时回滚，或用户移除预览时清理）。
     *
     * <p>只删除图片目录内的文件，避免误删用户原始文件。</p>
     *
     * @param stored {@link #stage(List)} 返回的路径
     */
    public void discard(List<String> stored) {
        if (stored == null || stored.isEmpty()) {
            return;
        }
        for (String relative : stored) {
            try {
                Path file = Path.of(relative).normalize();
                if (file.startsWith(imageDir.normalize()) && Files.isRegularFile(file)) {
                    Files.deleteIfExists(file);
                }
            } catch (IOException | InvalidPathException ignored) {
                // 清理失败不覆盖原始异常，交给日志与人工处理。
            }
        }
    }

    /** @return 图片目录 */
    public Path imageDir() {
        return imageDir;
    }

    private static ValidationException invalid(String message) {
        return ValidationException.ofCode("VAL-011", message);
    }
}
