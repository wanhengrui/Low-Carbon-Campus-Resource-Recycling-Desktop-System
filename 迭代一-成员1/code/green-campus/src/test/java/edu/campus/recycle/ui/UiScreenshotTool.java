package edu.campus.recycle.ui;

import edu.campus.recycle.config.DatabaseInitializer;
import edu.campus.recycle.config.DbConfig;
import edu.campus.recycle.controller.AppController;
import edu.campus.recycle.controller.ItemController;
import edu.campus.recycle.dto.ItemQuery;
import edu.campus.recycle.dto.LoginResult;
import edu.campus.recycle.dto.PageResult;
import edu.campus.recycle.entity.Item;

import javax.imageio.ImageIO;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dialog;
import java.awt.Graphics2D;
import java.awt.Window;
import java.awt.image.BufferedImage;
import java.io.File;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * 迭代三成员3的界面取证工具：建演示库 → 造演示物品 → 登录 → 截图。
 *
 * <p>不是 JUnit 用例，不会被 {@code mvn test} 执行；用于交付说明里的界面截图与人工走查。
 * 运行方式见 {@code 部署说明.md}：在工程根目录执行
 * {@code java -cp "target/green-campus-1.0.0.jar;target/test-classes" edu.campus.recycle.ui.UiScreenshotTool}。</p>
 */
public final class UiScreenshotTool {

    private static final String OUT_DIR = "target/ui-shots";

    private UiScreenshotTool() {
    }

    public static void main(String[] args) throws Exception {
        new File(OUT_DIR).mkdirs();
        System.setProperty("db.url", "jdbc:sqlite:" + OUT_DIR + "/ui-shots.db");
        System.setProperty("app.seed.on.start", "true");

        DbConfig.getInstance().applyToDbUtil();
        DatabaseInitializer.reset(true);

        AppController app = new AppController();
        LoginResult admin = app.login("admin", "Admin@123");
        LoginResult student = app.login("zhangsan", "Student@123");
        publishAndApprove(app, admin);
        int imageItemId = publishItemWithImage(app, admin);
        app.login("zhangsan", "Student@123");

        List<Integer> onSale = onSaleIds(app);
        if (!onSale.isEmpty()) {
            app.toggleFavorite(onSale.get(0));
        }
        java.util.Map<Integer, String> categoryNames = new java.util.HashMap<>();
        for (edu.campus.recycle.entity.Category category : app.categories()) {
            categoryNames.put(category.getId(), category.getName());
        }

        SwingUtilities.invokeAndWait(UiTheme::install);
        MainFrame[] frameHolder = new MainFrame[1];
        SwingUtilities.invokeAndWait(() -> {
            MainFrame frame = new MainFrame(app, student);
            frame.setSize(1180, 760);
            frame.setVisible(true);
            frameHolder[0] = frame;
        });
        Thread.sleep(900);
        capture(frameHolder[0], "01-main-home");

        clickNav(frameHolder[0], "检索物品");
        Thread.sleep(1800);
        capture(frameHolder[0], "02-main-search");

        if (!onSale.isEmpty()) {
            ItemDetailDialog[] dialogHolder = new ItemDetailDialog[1];
            SwingUtilities.invokeAndWait(() -> {
                ItemDetailDialog dialog = new ItemDetailDialog(frameHolder[0], app, imageItemId, categoryNames);
                dialog.setModalityType(Dialog.ModalityType.MODELESS);
                dialog.setVisible(true);
                dialogHolder[0] = dialog;
            });
            Thread.sleep(1200);
            capture(dialogHolder[0], "03-item-detail");
            SwingUtilities.invokeAndWait(dialogHolder[0]::dispose);
        }

        clickNav(frameHolder[0], "收藏夹");
        Thread.sleep(1500);
        capture(frameHolder[0], "04-favorites");

        clickNav(frameHolder[0], "我的物品");
        Thread.sleep(1600);
        capture(frameHolder[0], "05-my-items");

        PublishItemDialog[] publishHolder = new PublishItemDialog[1];
        SwingUtilities.invokeAndWait(() -> {
            PublishItemDialog dialog = new PublishItemDialog(frameHolder[0], app, null, null);
            dialog.setModalityType(Dialog.ModalityType.MODELESS);
            dialog.setVisible(true);
            publishHolder[0] = dialog;
        });
        Thread.sleep(1200);
        capture(publishHolder[0], "06-publish-dialog");
        SwingUtilities.invokeAndWait(publishHolder[0]::dispose);

        SwingUtilities.invokeAndWait(frameHolder[0]::dispose);

        LoginResult adminLogin = app.login("admin", "Admin@123");
        MainFrame[] adminFrame = new MainFrame[1];
        SwingUtilities.invokeAndWait(() -> {
            MainFrame frame = new MainFrame(app, adminLogin);
            frame.setSize(1180, 760);
            frame.setVisible(true);
            adminFrame[0] = frame;
        });
        Thread.sleep(700);
        clickNav(adminFrame[0], "管理后台");
        Thread.sleep(1800);
        capture(adminFrame[0], "07-admin-audit");
        AdminPanel adminPanel = findPanel(adminFrame[0], AdminPanel.class);
        if (adminPanel != null) {
            SwingUtilities.invokeAndWait(() -> adminPanel.selectTab(1));
            Thread.sleep(1200);
            capture(adminFrame[0], "08-admin-users");
            SwingUtilities.invokeAndWait(() -> adminPanel.selectTab(2));
            Thread.sleep(1000);
            capture(adminFrame[0], "09-admin-categories");
            SwingUtilities.invokeAndWait(() -> adminPanel.selectTab(3));
            Thread.sleep(1000);
            capture(adminFrame[0], "10-admin-logs");
        }
        clickNav(adminFrame[0], "全部物品");
        Thread.sleep(1600);
        capture(adminFrame[0], "11-admin-items");
        SwingUtilities.invokeAndWait(adminFrame[0]::dispose);
        app.logout();
        System.out.println("screenshots written to " + new File(OUT_DIR).getAbsolutePath());
        System.exit(0);
    }

    /** 发布一件带真实图片的物品，让详情页图片预览有内容可看。 */
    private static int publishItemWithImage(AppController app, LoginResult admin) throws Exception {
        Path png = Path.of(OUT_DIR, "sample-item.png");
        createSampleImage(png);
        List<String> staged = new ImageStore().stage(List.of(png));
        Item item = new Item();
        item.setTitle("带图片的示例物品");
        item.setDescription("用于验证详情页图片预览：这张图由工具生成并复制进 data/images。");
        item.setCategoryId(2);
        item.setTradeType("SELL");
        item.setPrice(new BigDecimal("66"));
        item.setOriginalPrice(new BigDecimal("199"));
        item.setConditionLevel(9);
        item.setTags("示例,图片");
        Item created = app.publishItem(item, staged);
        new ItemController().audit(admin.getUserId(), created.getId(), true, "演示数据自动审核通过");
        return created.getId();
    }

    private static void createSampleImage(Path target) throws Exception {
        BufferedImage image = new BufferedImage(420, 280, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = image.createGraphics();
        try {
            graphics.setColor(new java.awt.Color(31, 111, 92));
            graphics.fillRect(0, 0, 420, 280);
            graphics.setColor(new java.awt.Color(234, 244, 239));
            graphics.fillRoundRect(40, 40, 340, 200, 24, 24);
            graphics.setColor(new java.awt.Color(21, 34, 56));
            graphics.setFont(new java.awt.Font("Microsoft YaHei", java.awt.Font.BOLD, 26));
            graphics.drawString("示例图片", 138, 152);
        } finally {
            graphics.dispose();
        }
        ImageIO.write(image, "png", target.toFile());
    }

    private static void publishAndApprove(AppController app, LoginResult admin) {
        app.login("zhangsan", "Student@123");
        ItemController itemController = new ItemController();
        String[][] rows = {
                {"蓝牙机械键盘 87 键", "自用一年，轴体手感正常，含原包装。", "2", "SELL", "168", "8", "数码,键盘"},
                {"高等数学 第七版 上下册", "有少量笔记，无缺页。", "1", "SELL", "25", "6", "教材,数学"},
                {"宿舍折叠小书桌", "毕业清仓，桌面无划痕。", "4", "SELL", "45", "7", "宿舍,家具"},
                {"闲置台灯（暖光）", "免费送给需要的同学，自取。", "4", "FREE", "0", "9", "宿舍,台灯"},
                {"英语四级真题套装", "只做了前两套，其余全新。", "1", "EXCHANGE", "0", "9", "教材,英语"}
        };
        for (int i = 0; i < rows.length; i++) {
            String[] row = rows[i];
            Item item = new Item();
            item.setTitle(row[0]);
            item.setDescription(row[1]);
            item.setCategoryId(Integer.valueOf(row[2]));
            item.setTradeType(row[3]);
            item.setPrice(new BigDecimal(row[4]));
            item.setConditionLevel(Integer.valueOf(row[5]));
            item.setTags(row[6]);
            Item created = app.publishItem(item, List.of());
            // 留最后一件保持待审核，供管理后台审核页截图演示。
            if (created != null && created.getId() != null && i < rows.length - 1) {
                itemController.audit(admin.getUserId(), created.getId(), true, "演示数据自动审核通过");
            }
        }
    }

    private static List<Integer> onSaleIds(AppController app) {
        PageResult<Item> page = app.searchItems(new ItemQuery());
        List<Integer> ids = new ArrayList<>();
        for (Item item : page.getRecords()) {
            ids.add(item.getId());
        }
        return ids;
    }

    private static void clickNav(MainFrame frame, String text) throws Exception {
        JButton target = findButton(frame.getContentPane(), text);
        if (target == null) {
            System.err.println("未找到导航按钮：" + text);
            return;
        }
        SwingUtilities.invokeLater(target::doClick);
    }

    private static JButton findButton(Component component, String text) {
        if (component instanceof JButton && text.equals(((JButton) component).getText())) {
            return (JButton) component;
        }
        if (component instanceof Container) {
            for (Component child : ((Container) component).getComponents()) {
                JButton found = findButton(child, text);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    private static <T> T findPanel(Component component, Class<T> type) {
        if (type.isInstance(component)) {
            return type.cast(component);
        }
        if (component instanceof Container) {
            for (Component child : ((Container) component).getComponents()) {
                T found = findPanel(child, type);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    private static void capture(Window window, String name) throws Exception {
        SwingUtilities.invokeAndWait(window::toFront);
        Thread.sleep(400);
        BufferedImage image = new BufferedImage(
                Math.max(window.getWidth(), 1), Math.max(window.getHeight(), 1), BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = image.createGraphics();
        SwingUtilities.invokeAndWait(() -> window.paintAll(graphics));
        graphics.dispose();
        File out = new File(OUT_DIR, name + ".png");
        ImageIO.write(image, "png", out);
        System.out.println("saved " + out.getAbsolutePath());
    }
}
