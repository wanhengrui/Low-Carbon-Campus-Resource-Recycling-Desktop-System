package edu.campus.recycle.ui;

import edu.campus.recycle.config.DatabaseInitializer;
import edu.campus.recycle.config.DbConfig;
import edu.campus.recycle.controller.AppController;
import edu.campus.recycle.dto.ItemQuery;
import edu.campus.recycle.entity.Item;
import edu.campus.recycle.entity.User;
import edu.campus.recycle.exception.AppException;

import javax.imageio.ImageIO;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import java.awt.Graphics2D;
import java.awt.Window;
import java.awt.image.BufferedImage;
import java.io.File;
import java.lang.reflect.Field;
import java.util.List;

/**
 * 异常场景取证工具（迭代三成员3新增，非 JUnit）。
 *
 * <p>驱动真实界面产生失败提示并截图，作为接入指南第 4 步“附异常场景”的证据：
 * 标题过短、价格非法、权限拒绝、冻结账号登录、已成交不可修改。</p>
 *
 * <p>运行：{@code java -cp "target/green-campus-1.0.0.jar;target/test-classes" edu.campus.recycle.ui.UiExceptionEvidence}</p>
 */
public final class UiExceptionEvidence {

    private static final String OUT_DIR = "target/ui-evidence";

    private UiExceptionEvidence() {
    }

    public static void main(String[] args) throws Exception {
        new File(OUT_DIR).mkdirs();
        System.setProperty("db.url", "jdbc:sqlite:" + OUT_DIR + "/evidence.db");
        System.setProperty("app.seed.on.start", "true");
        DbConfig.getInstance().applyToDbUtil();
        DatabaseInitializer.reset(true);

        SwingUtilities.invokeAndWait(UiTheme::install);
        AppController app = new AppController();
        app.login("zhangsan", "Student@123");

        shortTitle(app);
        invalidPrice(app);
        soldItemCannotBeEdited(app);
        studentCannotAudit(app);
        frozenAccountCannotLogin(app);

        app.logout();
        System.out.println("evidence written to " + new File(OUT_DIR).getAbsolutePath());
        System.exit(0);
    }

    /** 场景 1：标题长度不合法（表单前置校验）。 */
    private static void shortTitle(AppController app) throws Exception {
        PublishItemDialog[] holder = openPublishDialog(app);
        setText(holder[0], "titleField", "书");
        click(holder[0], "submitButton");
        captureDialog("01-非法输入-标题过短");
        dispose(holder[0]);
    }

    /** 场景 2：价格格式非法。 */
    private static void invalidPrice(AppController app) throws Exception {
        PublishItemDialog[] holder = openPublishDialog(app);
        setText(holder[0], "titleField", "测试台灯");
        setText(holder[0], "priceField", "一百块");
        click(holder[0], "submitButton");
        captureDialog("02-非法输入-价格格式");
        dispose(holder[0]);
    }

    /** 场景 3：已成交物品不可修改（服务层 BR-05）。 */
    private static void soldItemCannotBeEdited(AppController app) throws Exception {
        ItemQuery query = new ItemQuery();
        query.setStatus("SOLD");
        query.setPageNo(1);
        query.setPageSize(10);
        List<Item> sold = app.searchManagedItems(query).getRecords();
        if (sold.isEmpty()) {
            System.out.println("skip 03: 没有已成交物品");
            return;
        }
        PublishItemDialog[] holder = new PublishItemDialog[1];
        SwingUtilities.invokeAndWait(() -> {
            holder[0] = new PublishItemDialog(null, app, sold.get(0), null);
            holder[0].setModalityType(java.awt.Dialog.ModalityType.MODELESS);
            holder[0].setVisible(true);
        });
        Thread.sleep(900);
        click(holder[0], "submitButton");
        captureDialog("03-业务规则-已成交不可修改");
        dispose(holder[0]);
    }

    /** 场景 4：普通用户调用管理员审核入口（权限拒绝）。 */
    private static void studentCannotAudit(AppController app) throws Exception {
        JFrame host = new JFrame("权限校验演示");
        JButton button = new JButton("以学生身份审核物品");
        button.addActionListener(e -> {
            try {
                app.auditItem(13, true, "学生尝试审核");
            } catch (RuntimeException ex) {
                UiTasks.showError(host, ex);
            }
        });
        host.add(button);
        host.pack();
        host.setLocationRelativeTo(null);
        SwingUtilities.invokeAndWait(() -> host.setVisible(true));
        SwingUtilities.invokeLater(button::doClick);
        captureDialog("04-权限拒绝-学生不可审核");
        dispose(host);
    }

    /** 场景 5：冻结账号登录被拒（登录窗体状态栏提示）。 */
    private static void frozenAccountCannotLogin(AppController app) throws Exception {
        app.login("admin", "Admin@123");
        List<User> users = app.queryUsers("lisi", null, 1, 10);
        if (!users.isEmpty()) {
            app.freezeUser(users.get(0).getId());
        }
        app.logout();

        LoginFrame[] frame = new LoginFrame[1];
        SwingUtilities.invokeAndWait(() -> {
            frame[0] = new LoginFrame(app);
            frame[0].setVisible(true);
        });
        Thread.sleep(400);
        setText(frame[0], "usernameField", "lisi");
        setText(frame[0], "passwordField", "Student@123");
        click(frame[0], "loginButton");
        Thread.sleep(2500);
        capture(frame[0], "05-冻结账号-登录被拒");
        dispose(frame[0]);

        app.login("admin", "Admin@123");
        if (!users.isEmpty()) {
            app.unfreezeUser(users.get(0).getId());
        }
        app.logout();
    }

    private static PublishItemDialog[] openPublishDialog(AppController app) throws Exception {
        PublishItemDialog[] holder = new PublishItemDialog[1];
        SwingUtilities.invokeAndWait(() -> {
            holder[0] = new PublishItemDialog(null, app, null, null);
            holder[0].setModalityType(java.awt.Dialog.ModalityType.MODELESS);
            holder[0].setVisible(true);
        });
        Thread.sleep(900);
        return holder;
    }

    private static void click(Object dialog, String buttonField) throws Exception {
        JButton button = (JButton) readField(dialog, buttonField);
        SwingUtilities.invokeLater(button::doClick);
    }

    private static void captureDialog(String name) throws Exception {
        JDialog dialog = waitForDialog("操作失败", 8000);
        if (dialog == null) {
            System.out.println("MISS   " + name + "：未等到错误对话框");
            return;
        }
        capture(dialog, name);
        SwingUtilities.invokeLater(dialog::dispose);
        Thread.sleep(400);
    }

    private static JDialog waitForDialog(String title, long timeoutMillis) throws InterruptedException {
        long deadline = System.currentTimeMillis() + timeoutMillis;
        while (System.currentTimeMillis() < deadline) {
            for (Window window : Window.getWindows()) {
                if (window instanceof JDialog d && d.isVisible() && title.equals(d.getTitle())) {
                    return d;
                }
            }
            Thread.sleep(150);
        }
        return null;
    }

    private static void capture(Window window, String name) throws Exception {
        SwingUtilities.invokeAndWait(window::toFront);
        Thread.sleep(250);
        BufferedImage image = new BufferedImage(
                Math.max(window.getWidth(), 1), Math.max(window.getHeight(), 1), BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = image.createGraphics();
        SwingUtilities.invokeAndWait(() -> window.paintAll(graphics));
        graphics.dispose();
        File out = new File(OUT_DIR, name + ".png");
        ImageIO.write(image, "png", out);
        System.out.println("saved  " + out.getAbsolutePath());
    }

    private static void dispose(Window window) throws Exception {
        SwingUtilities.invokeAndWait(window::dispose);
        Thread.sleep(300);
    }

    private static Object readField(Object target, String name) {
        try {
            Field field = target.getClass().getDeclaredField(name);
            field.setAccessible(true);
            return field.get(target);
        } catch (ReflectiveOperationException ex) {
            throw new IllegalStateException("读取字段失败：" + name, ex);
        }
    }

    private static void setText(Object target, String name, String value) {
        Object field = readField(target, name);
        if (field instanceof JTextField textField) {
            SwingUtilities.invokeLater(() -> textField.setText(value));
        } else {
            throw new IllegalStateException("字段不是文本框：" + name);
        }
    }
}
