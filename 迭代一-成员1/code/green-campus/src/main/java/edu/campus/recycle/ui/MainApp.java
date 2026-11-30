package edu.campus.recycle.ui;

import edu.campus.recycle.config.DatabaseInitializer;
import edu.campus.recycle.config.DbConfig;
import edu.campus.recycle.controller.AppController;
import edu.campus.recycle.util.TempDirSupport;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import java.awt.GraphicsEnvironment;
import java.util.Arrays;

/** Swing 入口：每次启动检查配置库，正常启动保留数据；重置需显式确认。 */
public final class MainApp {
    private MainApp() { }

    public static void main(String[] args) {
        // sqlite-jdbc 首次连接需要往 java.io.tmpdir 解压原生库，先确保该目录可用。
        TempDirSupport.ensureUsable();
        if (GraphicsEnvironment.isHeadless()) {
            System.err.println("当前环境为 headless，无法显示 Swing 界面。请在有桌面的环境运行 run-ui.bat。");
            return;
        }
        boolean reset = Arrays.stream(args).anyMatch("--reset-db"::equalsIgnoreCase);
        if (reset) {
            try {
                final boolean[] confirmed = {false};
                SwingUtilities.invokeAndWait(() -> confirmed[0] = JOptionPane.showConfirmDialog(null,
                        "重置会删除当前配置数据库的全部数据并导入演示数据。是否继续？",
                        "确认重置数据库", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE) == JOptionPane.YES_OPTION);
                if (!confirmed[0]) return;
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                return;
            } catch (java.lang.reflect.InvocationTargetException ex) {
                System.err.println("无法确认数据库重置：" + ex.getCause());
                return;
            }
        }
        try {
            initializeDatabase(reset);
        } catch (RuntimeException ex) {
            String message = ex.getMessage() == null ? ex.toString() : ex.getMessage();
            SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(null,
                    "数据库初始化失败：\n" + message, "启动失败", JOptionPane.ERROR_MESSAGE));
            return;
        }
        SwingUtilities.invokeLater(() -> {
            UiTheme.install();
            new LoginFrame(new AppController()).setVisible(true);
        });
    }

    // 与窗口分离，便于用独立临时数据库验证配置和重置行为。
    static void initializeDatabase(boolean reset) {
        DbConfig.getInstance().applyToDbUtil();
        if (reset) DatabaseInitializer.reset(true);
        else DatabaseInitializer.initialize();
    }
}
