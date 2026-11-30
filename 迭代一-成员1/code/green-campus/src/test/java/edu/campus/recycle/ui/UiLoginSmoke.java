package edu.campus.recycle.ui;

import edu.campus.recycle.config.DatabaseInitializer;
import edu.campus.recycle.config.DbConfig;
import edu.campus.recycle.controller.AppController;
import edu.campus.recycle.controller.UserController;
import edu.campus.recycle.dto.LoginResult;

import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import java.awt.Window;
import java.lang.reflect.Field;

/**
 * 登录/注册界面冒烟工具（迭代三成员3新增，非 JUnit）。
 *
 * <p>真机驱动 {@link LoginFrame}：填入种子账号、点击登录按钮、等待 {@link MainFrame}
 * 出现；随后用 {@link UserController#register} 注册新账号并用 {@link AppController#login}
 * 验证可登录。用于指南第 2 步“验证构建和已有登录/注册”。</p>
 *
 * <p>运行：{@code java -cp "target/green-campus-1.0.0.jar;target/test-classes" edu.campus.recycle.ui.UiLoginSmoke}</p>
 */
public final class UiLoginSmoke {

    private static final String MAIN_TITLE = "绿色校园 · 工作台";

    private UiLoginSmoke() {
    }

    public static void main(String[] args) throws Exception {
        System.setProperty("db.url", "jdbc:sqlite:target/ui-smoke/login-smoke.db");
        System.setProperty("app.seed.on.start", "true");
        DbConfig.getInstance().applyToDbUtil();
        DatabaseInitializer.reset(true);

        SwingUtilities.invokeAndWait(UiTheme::install);

        AppController app = new AppController();
        LoginFrame[] loginFrame = new LoginFrame[1];
        SwingUtilities.invokeAndWait(() -> {
            loginFrame[0] = new LoginFrame(app);
            loginFrame[0].setVisible(true);
        });
        Thread.sleep(600);

        SwingUtilities.invokeAndWait(() -> {
            setText(loginFrame[0], "usernameField", "zhangsan");
            setText(loginFrame[0], "passwordField", "Student@123");
            ((JButton) readField(loginFrame[0], "loginButton")).doClick();
        });

        if (!waitForWindow(MAIN_TITLE, 15000)) {
            fail("登录失败：15 秒内没有出现主窗口");
        }
        System.out.println("LOGIN OK  : zhangsan 登录后主窗口已出现");
        closeMainFrames();
        app.logout();

        UserController userController = new UserController();
        String message = userController.register("smoke_user", "Smoke@12345", "冒烟测试", "20239999",
                null, "计算机学院", "13800000000");
        if (message == null || !message.contains("注册成功")) {
            fail("注册失败：" + message);
        }
        System.out.println("REGISTER OK: " + message);

        LoginResult result = app.login("smoke_user", "Smoke@12345");
        if (result == null || !result.isSuccess()) {
            fail("注册后的账号无法登录");
        }
        System.out.println("RELOGIN OK : smoke_user 用新密码登录成功");
        app.logout();
        System.out.println("SMOKE PASSED");
        System.exit(0);
    }

    private static void closeMainFrames() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            for (Window window : Window.getWindows()) {
                if (window instanceof MainFrame && window.isVisible()) {
                    window.dispose();
                }
            }
        });
    }

    private static boolean waitForWindow(String title, long timeoutMillis) throws InterruptedException {
        long deadline = System.currentTimeMillis() + timeoutMillis;
        while (System.currentTimeMillis() < deadline) {
            for (Window window : Window.getWindows()) {
                if (window instanceof JFrame frame && frame.isVisible() && title.equals(frame.getTitle())) {
                    return true;
                }
            }
            Thread.sleep(200);
        }
        return false;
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
            textField.setText(value);
        } else {
            throw new IllegalStateException("字段不是文本框：" + name);
        }
    }

    private static void fail(String message) {
        System.out.println("SMOKE FAILED: " + message);
        System.exit(1);
    }
}
