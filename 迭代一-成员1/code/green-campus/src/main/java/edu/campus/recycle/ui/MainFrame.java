package edu.campus.recycle.ui;

import edu.campus.recycle.controller.AppController;
import edu.campus.recycle.dto.LoginResult;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSeparator;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

/**
 * 主窗体骨架：菜单栏 + 左侧导航 + 右侧 CardLayout。
 *
 * <p>检索与收藏已在迭代三接入真实 Controller；发布、我的物品、流转、评价、统计、
 * 管理后台按后续 PR 继续接入。管理员菜单按角色动态显示。</p>
 */
public class MainFrame extends JFrame {

    private final AppController appController;
    private final LoginResult loginResult;
    private final CardLayout cardLayout = new CardLayout();
    private final JPanel contentPanel = new JPanel(cardLayout);
    private final JLabel titleLabel = new JLabel("首页");
    private ItemSearchPanel searchPanel;
    private FavoritePanel favoritePanel;
    private MyItemPanel myItemPanel;
    private AdminPanel adminPanel;

    public MainFrame(AppController appController, LoginResult loginResult) {
        super("绿色校园 · 工作台");
        this.appController = appController;
        this.loginResult = loginResult;
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                exitApplication();
            }
        });
        setMinimumSize(new Dimension(1080, 700));
        setJMenuBar(buildMenuBar());
        setContentPane(buildContent());
        pack();
        setLocationRelativeTo(null);
        showCard("home", "首页");
    }

    private JMenuBar buildMenuBar() {
        JMenuBar bar = new JMenuBar();
        JMenu system = new JMenu("系统");
        JMenuItem logout = new JMenuItem("退出登录");
        logout.addActionListener(e -> logout());
        JMenuItem exit = new JMenuItem("退出");
        exit.addActionListener(e -> System.exit(0));
        system.add(logout);
        system.addSeparator();
        system.add(exit);

        JMenu help = new JMenu("帮助");
        JMenuItem about = new JMenuItem("关于");
        about.addActionListener(e -> JOptionPane.showMessageDialog(this,
                "绿色校园 · 闲置物品循环流转平台\n迭代三 · 图形界面（浏览/详情/收藏已接入）\n成员3：GUI / 部署 / 演示",
                "关于", JOptionPane.INFORMATION_MESSAGE));
        help.add(about);
        bar.add(system);
        bar.add(help);
        return bar;
    }

    private JPanel buildContent() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(UiTheme.BACKGROUND);
        root.add(buildHeader(), BorderLayout.NORTH);

        JPanel sidebar = buildSidebar();
        JPanel main = new JPanel(new BorderLayout());
        main.setBackground(UiTheme.BACKGROUND);
        main.setBorder(BorderFactory.createEmptyBorder(14, 18, 18, 18));

        JPanel titleBar = new JPanel(new BorderLayout());
        titleBar.setOpaque(false);
        titleLabel.setFont(new Font("Microsoft YaHei", Font.BOLD, 20));
        titleLabel.setForeground(UiTheme.NAVY);
        titleBar.add(titleLabel, BorderLayout.WEST);
        main.add(titleBar, BorderLayout.NORTH);
        main.add(contentPanel, BorderLayout.CENTER);

        contentPanel.setOpaque(false);
        contentPanel.add(buildHome(), "home");
        searchPanel = new ItemSearchPanel(appController);
        contentPanel.add(searchPanel, "search");
        favoritePanel = new FavoritePanel(appController);
        contentPanel.add(favoritePanel, "favorites");
        myItemPanel = new MyItemPanel(appController);
        contentPanel.add(myItemPanel, "my-items");
        contentPanel.add(placeholder("流转记录", "我收到/我发起的申请、同意、成交、取消与历史；"
                + "迭代三 PR-D 接入 TradeController。"), "trade");
        contentPanel.add(placeholder("评价与信用", "完成后互评、信用分与信用等级；"
                + "迭代二接入 ReviewController + UserController.getCredit。"), "review");
        contentPanel.add(placeholder("统计报表", "按分类统计流转数量/金额、碳减排估算与 CSV 导出；"
                + "迭代三接入 StatisticController。"), "statistics");

        if ("ADMIN".equalsIgnoreCase(loginResult.getRole())) {
            adminPanel = new AdminPanel(appController);
            contentPanel.add(adminPanel, "admin");
        }

        root.add(sidebar, BorderLayout.WEST);
        root.add(main, BorderLayout.CENTER);
        return root;
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(UiTheme.NAVY);
        header.setBorder(BorderFactory.createEmptyBorder(12, 18, 12, 18));

        JLabel brand = new JLabel("绿色校园  ·  资源循环");
        brand.setForeground(Color.WHITE);
        brand.setFont(new Font("Microsoft YaHei", Font.BOLD, 20));
        header.add(brand, BorderLayout.WEST);

        JPanel user = new JPanel(new GridLayout(1, 4, 12, 0));
        user.setOpaque(false);
        user.add(headerLabel(loginResult.getRealName() == null ? loginResult.getUsername() : loginResult.getRealName()));
        user.add(headerLabel(roleLabel(loginResult.getRole())));
        user.add(headerLabel("信用分 " + loginResult.getCreditScore()));
        JButton logout = UiTheme.secondaryButton("退出登录");
        logout.addActionListener(e -> logout());
        user.add(logout);
        header.add(user, BorderLayout.EAST);
        return header;
    }

    private JLabel headerLabel(String text) {
        JLabel label = new JLabel(text, SwingConstants.CENTER);
        label.setForeground(new Color(226, 232, 240));
        label.setFont(new Font("Microsoft YaHei", Font.PLAIN, 12));
        return label;
    }

    private JPanel buildSidebar() {
        JPanel sidebar = new JPanel();
        sidebar.setBackground(new Color(244, 239, 229));
        sidebar.setBorder(BorderFactory.createEmptyBorder(18, 12, 18, 12));
        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        sidebar.setPreferredSize(new Dimension(184, 0));

        addNav(sidebar, "首页", "home");
        addNav(sidebar, "检索物品", "search");
        addNav(sidebar, "收藏夹", "favorites");
        addNav(sidebar, "发布物品", "publish");
        addNav(sidebar, isAdmin() ? "全部物品" : "我的物品", "my-items");
        addNav(sidebar, "流转记录", "trade");
        addNav(sidebar, "评价与信用", "review");
        addNav(sidebar, "统计报表", "statistics");
        if (isAdmin()) {
            sidebar.add(new JSeparator());
            addNav(sidebar, "管理后台", "admin");
        }
        sidebar.add(Box.createVerticalGlue());
        JLabel version = new JLabel("迭代三 · 成员3");
        version.setForeground(UiTheme.MUTED);
        version.setFont(new Font("Microsoft YaHei", Font.PLAIN, 11));
        version.setAlignmentX(LEFT_ALIGNMENT);
        sidebar.add(version);
        return sidebar;
    }

    private void addNav(JPanel sidebar, String text, String card) {
        JButton button = new JButton(text);
        button.setHorizontalAlignment(SwingConstants.LEFT);
        button.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        button.setBackground(Color.WHITE);
        button.setForeground(UiTheme.INK);
        button.setFocusPainted(false);
        button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiTheme.BORDER),
                BorderFactory.createEmptyBorder(8, 12, 8, 12)));
        button.addActionListener(e -> showCard(card, text));
        sidebar.add(button);
        sidebar.add(Box.createVerticalStrut(6));
    }

    private JPanel buildHome() {
        JPanel panel = new JPanel();
        panel.setOpaque(false);
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        JLabel welcome = new JLabel("你好，" + (loginResult.getRealName() == null
                ? loginResult.getUsername() : loginResult.getRealName()));
        welcome.setFont(new Font("Microsoft YaHei", Font.BOLD, 26));
        welcome.setForeground(UiTheme.NAVY);
        JLabel sub = new JLabel("欢迎使用绿色校园资源循环流转平台。");
        sub.setForeground(UiTheme.MUTED);
        sub.setFont(new Font("Microsoft YaHei", Font.PLAIN, 14));
        panel.add(welcome);
        panel.add(Box.createVerticalStrut(6));
        panel.add(sub);
        panel.add(Box.createVerticalStrut(24));

        JPanel card = new JPanel();
        UiTheme.cardBorder(card);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        JLabel cardTitle = new JLabel("迭代三进度：浏览 / 详情 / 收藏已接通真实数据");
        cardTitle.setFont(new Font("Microsoft YaHei", Font.BOLD, 16));
        cardTitle.setForeground(UiTheme.GREEN);
        card.add(cardTitle);
        card.add(Box.createVerticalStrut(10));
        card.add(line("√ 登录、注册、导航沿用迭代一成果，全部经 Controller 与 SQLite。"));
        card.add(line("√ 检索：关键词、分类、价格区间、成色、交易方式、排序与分页。"));
        card.add(line("√ 详情：双击列表查看完整信息，可直接收藏/取消收藏。"));
        card.add(line("√ 发布：图片落盘、提交审核；我的物品支持多状态筛选、修改与下架。"));
        card.add(line("√ 管理后台：物品审核、用户冻结、分类维护、操作日志（仅管理员可见）。"));
        card.add(line("○ 流转、评价、统计按迭代三计划继续接入。"));
        card.add(Box.createVerticalStrut(12));
        JLabel hint = new JLabel("演示账号：admin / Admin@123　或　zhangsan / Student@123");
        hint.setForeground(UiTheme.MUTED);
        hint.setFont(new Font("Microsoft YaHei", Font.PLAIN, 12));
        card.add(hint);
        panel.add(card);
        panel.add(Box.createVerticalGlue());
        return panel;
    }

    private JLabel line(String text) {
        JLabel label = new JLabel(text);
        label.setForeground(UiTheme.INK);
        label.setFont(new Font("Microsoft YaHei", Font.PLAIN, 13));
        label.setBorder(BorderFactory.createEmptyBorder(3, 0, 3, 0));
        return label;
    }

    private JPanel placeholder(String name, String description) {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setOpaque(false);
        JPanel card = new JPanel();
        UiTheme.cardBorder(card);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        JLabel title = new JLabel(name + "（迭代二/三接入）");
        title.setFont(new Font("Microsoft YaHei", Font.BOLD, 18));
        title.setForeground(UiTheme.NAVY);
        JLabel desc = new JLabel("<html><body style='width:640px'>" + description + "</body></html>");
        desc.setForeground(UiTheme.MUTED);
        desc.setFont(new Font("Microsoft YaHei", Font.PLAIN, 13));
        card.add(title);
        card.add(Box.createVerticalStrut(12));
        card.add(desc);
        card.add(Box.createVerticalStrut(18));
        JLabel notice = new JLabel("占位页：本页将在迭代三后续 PR 接入真实业务。");
        notice.setForeground(UiTheme.GREEN);
        notice.setFont(new Font("Microsoft YaHei", Font.PLAIN, 12));
        card.add(notice);
        panel.add(card, BorderLayout.NORTH);
        return panel;
    }

    /** 当前登录用户是否为管理员（决定「我的物品」还是「全部物品」等文案）。 */
    private boolean isAdmin() {
        return "ADMIN".equalsIgnoreCase(loginResult.getRole());
    }

    private void showCard(String card, String title) {        if ("publish".equals(card)) {
            // 发布是对话框动作：先切到物品列表，再弹出发布窗口，保存后直接看到结果。
            showCard("my-items", isAdmin() ? "全部物品" : "我的物品");
            if (myItemPanel != null) {
                myItemPanel.openPublishDialog();
            }
            return;
        }
        if ("search".equals(card) && searchPanel != null) {
            searchPanel.ensureLoaded();
        }
        if ("favorites".equals(card) && favoritePanel != null) {
            favoritePanel.ensureLoaded();
        }
        if ("my-items".equals(card) && myItemPanel != null) {
            myItemPanel.ensureLoaded();
        }
        if ("admin".equals(card) && adminPanel != null) {
            adminPanel.ensureLoaded();
        }
        cardLayout.show(contentPanel, card);
        titleLabel.setText(title);
    }

    private void exitApplication() {
        int choice = JOptionPane.showConfirmDialog(this, "确认退出系统？", "退出",
                JOptionPane.YES_NO_OPTION);
        if (choice != JOptionPane.YES_OPTION) {
            return;
        }
        cancelAllWorkers();
        appController.logout();
        dispose();
        System.exit(0);
    }

    private void logout() {
        int choice = JOptionPane.showConfirmDialog(this, "确认退出当前账号？", "退出登录",
                JOptionPane.YES_NO_OPTION);
        if (choice != JOptionPane.YES_OPTION) {
            return;
        }
        cancelAllWorkers();
        appController.logout();
        dispose();
        new LoginFrame(appController).setVisible(true);
    }

    /** 关窗或注销前取消各面板仍在跑的后台任务，避免它们继续占用连接。 */
    private void cancelAllWorkers() {
        if (searchPanel != null) {
            searchPanel.cancelWorkers();
        }
        if (favoritePanel != null) {
            favoritePanel.cancelWorkers();
        }
        if (myItemPanel != null) {
            myItemPanel.cancelWorkers();
        }
    }

    private String roleLabel(String role) {
        if ("ADMIN".equalsIgnoreCase(role)) {
            return "管理员";
        }
        if ("TEACHER".equalsIgnoreCase(role)) {
            return "教师";
        }
        return "学生";
    }
}
