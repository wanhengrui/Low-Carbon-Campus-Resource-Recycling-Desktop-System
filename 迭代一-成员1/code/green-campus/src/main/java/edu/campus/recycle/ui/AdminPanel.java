package edu.campus.recycle.ui;

import edu.campus.recycle.controller.AppController;
import edu.campus.recycle.dto.ItemQuery;
import edu.campus.recycle.entity.Category;
import edu.campus.recycle.entity.Item;
import edu.campus.recycle.entity.OperationLog;
import edu.campus.recycle.entity.User;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.HashMap;

import java.util.Map;

/**
 * 管理后台（迭代三成员3新增，PR-C）：物品审核、用户管理、分类维护、操作日志。
 *
 * <p>全部操作走 {@link AppController} 的会话入口，管理员身份由服务层
 * {@code requireAdmin} 校验，界面隐藏菜单只是第一道防线。四个页签在首次进入时
 * 各自加载数据，之后可单独刷新。</p>
 */
public class AdminPanel extends JPanel {

    private static final String[] ROLE_LABELS = {"全部角色", "学生", "教师", "管理员"};
    private static final String[] ROLE_CODES = {null, "STUDENT", "TEACHER", "ADMIN"};

    private final AppController app;
    private final JTabbedPane tabs = new JTabbedPane();

    private final ItemTableModel auditModel = new ItemTableModel(true);
    private final JTable auditTable = new JTable(auditModel);
    private final JButton auditRefresh = UiTheme.secondaryButton("刷新");
    private final JButton approveButton = UiTheme.primaryButton("审核通过");
    private final JButton rejectButton = UiTheme.secondaryButton("驳回");
    private final JButton auditDetailButton = UiTheme.secondaryButton("查看详情");
    private final JLabel auditStatus = new JLabel(" ");

    private final UserTableModel userModel = new UserTableModel();
    private final JTable userTable = new JTable(userModel);
    private final JTextField userKeyword = new JTextField(14);
    private final JComboBox<String> roleBox = new JComboBox<>(ROLE_LABELS);
    private final JButton userSearch = UiTheme.primaryButton("查 询");
    private final JButton freezeButton = UiTheme.secondaryButton("冻结");
    private final JButton unfreezeButton = UiTheme.secondaryButton("解冻");
    private final JLabel userStatus = new JLabel(" ");

    private final CategoryTableModel categoryModel = new CategoryTableModel();
    private final JTable categoryTable = new JTable(categoryModel);
    private final JButton categoryRefresh = UiTheme.secondaryButton("刷新");
    private final JButton addCategoryButton = UiTheme.secondaryButton("新增一级分类");
    private final JButton toggleCategoryButton = UiTheme.secondaryButton("启用/停用");
    private final JLabel categoryStatus = new JLabel(" ");

    private final LogTableModel logModel = new LogTableModel();
    private final JTable logTable = new JTable(logModel);
    private final JButton logRefresh = UiTheme.secondaryButton("刷新");
    private final JLabel logStatus = new JLabel(" ");

    private final Map<Integer, String> categoryNames = new HashMap<>();
    private boolean loaded;

    public AdminPanel(AppController app) {
        super(new BorderLayout());
        this.app = app;
        setOpaque(false);
        tabs.setFont(new Font("Microsoft YaHei", Font.PLAIN, 13));
        tabs.addTab("物品审核", withStatus(buildAuditTab(), auditStatus));
        tabs.addTab("用户管理", withStatus(buildUserTab(), userStatus));
        tabs.addTab("分类维护", withStatus(buildCategoryTab(), categoryStatus));
        tabs.addTab("操作日志", withStatus(buildLogTab(), logStatus));
        add(tabs, BorderLayout.CENTER);
        bindEvents();
    }

    private JPanel withStatus(JPanel content, JLabel status) {
        JPanel panel = new JPanel(new BorderLayout(0, 8));
        panel.setOpaque(false);
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        status.setFont(new Font("Microsoft YaHei", Font.PLAIN, 12));
        status.setForeground(UiTheme.MUTED);
        panel.add(content, BorderLayout.CENTER);
        panel.add(status, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel buildAuditTab() {
        JPanel panel = new JPanel(new BorderLayout(0, 8));
        panel.setOpaque(false);

        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        bar.setOpaque(false);
        bar.add(auditRefresh);
        bar.add(approveButton);
        bar.add(rejectButton);
        bar.add(auditDetailButton);
        bar.add(new JLabel("说明：仅列出「待审核」物品，通过后进入公开检索，驳回需填写理由。"));

        panel.add(bar, BorderLayout.NORTH);
        setWidths(auditTable, 240, 100, 80, 100, 70, 70, 135, 50, 50);
        panel.add(tableScroll(auditTable), BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildUserTab() {
        JPanel panel = new JPanel(new BorderLayout(0, 8));
        panel.setOpaque(false);

        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        bar.setOpaque(false);
        bar.add(new JLabel("关键词"));
        bar.add(userKeyword);
        bar.add(new JLabel("角色"));
        roleBox.setPreferredSize(new Dimension(110, 28));
        bar.add(roleBox);
        bar.add(userSearch);
        bar.add(freezeButton);
        bar.add(unfreezeButton);

        panel.add(bar, BorderLayout.NORTH);
        setWidths(userTable, 120, 90, 110, 80, 70, 70, 140);
        panel.add(tableScroll(userTable), BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildCategoryTab() {
        JPanel panel = new JPanel(new BorderLayout(0, 8));
        panel.setOpaque(false);

        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        bar.setOpaque(false);
        bar.add(categoryRefresh);
        bar.add(addCategoryButton);
        bar.add(toggleCategoryButton);
        bar.add(new JLabel("停用分类后不可用于新发布；已有物品不受影响。"));

        panel.add(bar, BorderLayout.NORTH);
        setWidths(categoryTable, 50, 160, 120, 60, 70);
        panel.add(tableScroll(categoryTable), BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildLogTab() {
        JPanel panel = new JPanel(new BorderLayout(0, 8));
        panel.setOpaque(false);

        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        bar.setOpaque(false);
        bar.add(logRefresh);
        bar.add(new JLabel("最近 200 条操作记录，按时间倒序。"));

        panel.add(bar, BorderLayout.NORTH);
        setWidths(logTable, 140, 70, 160, 110, 460);
        panel.add(tableScroll(logTable), BorderLayout.CENTER);
        return panel;
    }

    private JScrollPane tableScroll(JTable table) {
        table.setRowHeight(26);
        table.setFillsViewportHeight(true);
        table.setShowVerticalLines(false);
        table.setGridColor(UiTheme.BORDER);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getTableHeader().setReorderingAllowed(false);
        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(UiTheme.BORDER));
        scroll.getViewport().setBackground(Color.WHITE);
        return scroll;
    }

    /** 按列序号设置首选宽度，避免标题与时间被截断。 */
    private void setWidths(JTable table, int... widths) {
        for (int i = 0; i < widths.length && i < table.getColumnModel().getColumnCount(); i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }
    }

    private void bindEvents() {
        auditRefresh.addActionListener(e -> reloadAudit());
        approveButton.addActionListener(e -> auditSelected(true));
        rejectButton.addActionListener(e -> auditSelected(false));
        auditDetailButton.addActionListener(e -> openAuditDetail());
        auditTable.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    openAuditDetail();
                }
            }
        });

        userSearch.addActionListener(e -> reloadUsers());
        userKeyword.addActionListener(e -> reloadUsers());
        roleBox.addActionListener(e -> {
            if (loaded) {
                reloadUsers();
            }
        });
        freezeButton.addActionListener(e -> freezeSelected(true));
        unfreezeButton.addActionListener(e -> freezeSelected(false));

        categoryRefresh.addActionListener(e -> reloadCategories());
        addCategoryButton.addActionListener(e -> addCategory());
        toggleCategoryButton.addActionListener(e -> toggleCategory());

        logRefresh.addActionListener(e -> reloadLogs());
    }

    /** 首次进入管理后台时加载四个页签的数据。 */
    public void ensureLoaded() {
        if (loaded) {
            return;
        }
        loaded = true;
        reloadCategories();
        reloadAudit();
        reloadUsers();
        reloadLogs();
    }

    private void reloadAudit() {
        ItemQuery query = new ItemQuery();
        query.setStatus("PENDING");
        query.setPageNo(1);
        query.setPageSize(100);
        final long token = app.sessionToken();
        auditStatus.setText("加载中…");
        UiTasks.run(this, () -> app.searchManagedItems(query), page -> {
            if (!app.isSessionCurrent(token)) {
                return;
            }
            auditModel.setItems(page.getRecords());
            auditStatus.setText(page.getTotal() == 0 ? "没有待审核物品"
                    : "待审核 " + page.getTotal() + " 件");
        }, null, error -> {
            auditStatus.setText("加载失败");
            UiTasks.showError(this, error);
        });
    }

    private void auditSelected(boolean pass) {
        Item item = selected(auditTable, auditModel::getItemAt);
        if (item == null) {
            JOptionPane.showMessageDialog(this, "请先选中一件待审核物品", "提示",
                    JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        String remark = pass ? "审核通过" : "不符合发布规范";
        if (!pass) {
            String input = JOptionPane.showInputDialog(this, "请输入驳回理由：", remark);
            if (input == null) {
                return;
            }
            if (input.trim().isEmpty()) {
                JOptionPane.showMessageDialog(this, "驳回理由不能为空", "提示", JOptionPane.WARNING_MESSAGE);
                return;
            }
            remark = input.trim();
        }
        final String finalRemark = remark;
        final long token = app.sessionToken();
        UiTasks.run(this, () -> {
            app.auditItem(item.getId(), pass, finalRemark);
            return null;
        }, ignored -> {
            if (app.isSessionCurrent(token)) {
                reloadAudit();
                reloadLogs();
            }
        }, null, error -> UiTasks.showError(this, error));
    }

    private void openAuditDetail() {
        Item item = selected(auditTable, auditModel::getItemAt);
        if (item == null) {
            JOptionPane.showMessageDialog(this, "请先选中一件待审核物品", "提示",
                    JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        new ItemDetailDialog(SwingUtilities.getWindowAncestor(this), app, item.getId(), categoryNames)
                .setVisible(true);
        reloadAudit();
    }

    private void reloadUsers() {
        String keyword = userKeyword.getText() == null ? "" : userKeyword.getText().trim();
        int roleIndex = roleBox.getSelectedIndex();
        String role = roleIndex <= 0 ? null : ROLE_CODES[roleIndex];
        final long token = app.sessionToken();
        userStatus.setText("加载中…");
        UiTasks.run(this, () -> app.queryUsers(keyword.isEmpty() ? null : keyword, role, 1, 100),
                users -> {
                    if (!app.isSessionCurrent(token)) {
                        return;
                    }
                    userModel.setUsers(users);
                    userStatus.setText("共 " + users.size() + " 个账号");
                }, null, error -> {
                    userStatus.setText("加载失败");
                    UiTasks.showError(this, error);
                });
    }

    private void freezeSelected(boolean freeze) {
        User user = selected(userTable, userModel::getUserAt);
        if (user == null) {
            JOptionPane.showMessageDialog(this, "请先选中一个账号", "提示",
                    JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        String action = freeze ? "冻结" : "解冻";
        int choice = JOptionPane.showConfirmDialog(this,
                "确定" + action + "账号「" + user.getUsername() + "」？", action,
                JOptionPane.YES_NO_OPTION);
        if (choice != JOptionPane.YES_OPTION) {
            return;
        }
        final long token = app.sessionToken();
        UiTasks.run(this, () -> {
            if (freeze) {
                app.freezeUser(user.getId());
            } else {
                app.unfreezeUser(user.getId());
            }
            return null;
        }, ignored -> {
            if (app.isSessionCurrent(token)) {
                reloadUsers();
                reloadLogs();
            }
        }, null, error -> UiTasks.showError(this, error));
    }

    private void reloadCategories() {
        final long token = app.sessionToken();
        categoryStatus.setText("加载中…");
        UiTasks.run(this, app::allCategories, categories -> {
            if (!app.isSessionCurrent(token)) {
                return;
            }
            categoryNames.clear();
            for (Category category : categories) {
                categoryNames.put(category.getId(), category.getName());
            }
            categoryModel.setCategories(categories, categoryNames);
            auditModel.setCategoryNames(categoryNames);
            auditTable.repaint();
            categoryStatus.setText("共 " + categories.size() + " 个分类");
        }, null, error -> {
            categoryStatus.setText("加载失败");
            UiTasks.showError(this, error);
        });
    }

    private void addCategory() {
        String name = JOptionPane.showInputDialog(this, "分类名称（一级分类）：", "");
        if (name == null) {
            return;
        }
        if (name.trim().isEmpty()) {
            JOptionPane.showMessageDialog(this, "分类名称不能为空", "提示", JOptionPane.WARNING_MESSAGE);
            return;
        }
        final String trimmed = name.trim();
        final long token = app.sessionToken();
        UiTasks.run(this, () -> {
            app.addCategory(trimmed, null);
            return null;
        }, ignored -> {
            if (app.isSessionCurrent(token)) {
                reloadCategories();
                reloadLogs();
            }
        }, null, error -> UiTasks.showError(this, error));
    }

    private void toggleCategory() {
        Category category = selected(categoryTable, categoryModel::getCategoryAt);
        if (category == null) {
            JOptionPane.showMessageDialog(this, "请先选中一个分类", "提示", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        boolean enable = !Boolean.TRUE.equals(category.getEnabled());
        final long token = app.sessionToken();
        UiTasks.run(this, () -> {
            app.toggleCategory(category.getId(), enable);
            return null;
        }, ignored -> {
            if (app.isSessionCurrent(token)) {
                reloadCategories();
                reloadLogs();
            }
        }, null, error -> UiTasks.showError(this, error));
    }

    private void reloadLogs() {
        final long token = app.sessionToken();
        logStatus.setText("加载中…");
        UiTasks.run(this, () -> app.recentLogs(200), logs -> {
            if (!app.isSessionCurrent(token)) {
                return;
            }
            logModel.setLogs(logs);
            logStatus.setText("最近 " + logs.size() + " 条操作");
        }, null, error -> {
            logStatus.setText("加载失败");
            UiTasks.showError(this, error);
        });
    }

    private <T> T selected(JTable table, RowLookup<T> lookup) {
        int row = table.getSelectedRow();
        if (row < 0) {
            return null;
        }
        return lookup.at(table.convertRowIndexToModel(row));
    }

    /** 行号到实体的取值函数。 */
    private interface RowLookup<T> {
        T at(int rowIndex);
    }

    /** 供截图工具使用：切换页签。 */
    void selectTab(int index) {
        if (index >= 0 && index < tabs.getTabCount()) {
            tabs.setSelectedIndex(index);
        }
    }

    /** 供截图工具使用：当前页签下标。 */
    int selectedTab() {
        return tabs.getSelectedIndex();
    }
}
