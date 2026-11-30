package edu.campus.recycle.ui;

import edu.campus.recycle.controller.AppController;
import edu.campus.recycle.dto.ItemQuery;
import edu.campus.recycle.dto.PageResult;
import edu.campus.recycle.entity.Item;
import edu.campus.recycle.entity.User;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 我的物品面板（迭代三成员3新增，PR-B）。
 *
 * <p>列表走 {@link AppController#searchManagedItems(ItemQuery)}：普通用户只看本人、
 * 管理员可看全量，身份由会话决定。支持按状态筛选、发布新物品、修改与下架；
 * 已成交/已锁定的物品按服务层规则禁用修改与下架。</p>
 */
public class MyItemPanel extends JPanel {

    private static final String[] STATUS_LABELS = {
            "全部状态", "待审核", "在售", "已下架", "已成交", "已锁定", "已驳回"
    };
    private static final String[] STATUS_CODES = {
            null, "PENDING", "ON_SALE", "OFF_SHELF", "SOLD", "LOCKED", "REJECTED"
    };

    private final AppController app;
    private final boolean adminView;
    private final int currentUserId;
    private final ItemTableModel model;
    private final JTable table;

    private final JTextField keywordField = new JTextField(16);
    private final JComboBox<String> statusBox = new JComboBox<>(STATUS_LABELS);
    private final JLabel totalLabel = new JLabel("共 0 件");
    private final JLabel pageLabel = new JLabel("第 1 / 1 页");
    private final JLabel statusLabel = new JLabel(" ");

    private final JButton searchButton = UiTheme.primaryButton("查 询");
    private final JButton publishButton = UiTheme.secondaryButton("发布新物品");
    private final JButton editButton = UiTheme.secondaryButton("编辑");
    private final JButton offShelfButton = UiTheme.secondaryButton("下架");
    private final JButton detailButton = UiTheme.secondaryButton("查看详情");
    private final JButton prevButton = UiTheme.secondaryButton("‹ 上一页");
    private final JButton nextButton = UiTheme.secondaryButton("下一页 ›");

    private final Map<Integer, String> categoryNames = new HashMap<>();
    private final Map<Integer, String> ownerNames = new HashMap<>();
    private int pageNo = 1;
    private boolean loaded;
    private SwingWorker<?, ?> currentWorker;

    public MyItemPanel(AppController app) {
        super(new BorderLayout(0, 12));
        this.app = app;
        User current = app.getCurrentUser();
        this.adminView = current != null && "ADMIN".equalsIgnoreCase(current.getRole());
        this.currentUserId = current == null || current.getId() == null ? 0 : current.getId();
        this.model = new ItemTableModel(true, adminView);
        this.table = new JTable(model);
        setOpaque(false);
        buildUi();
        bindEvents();
    }

    private void buildUi() {
        JPanel filter = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        UiTheme.cardBorder(filter);
        filter.add(label("状态"));
        statusBox.setPreferredSize(new Dimension(120, 28));
        filter.add(statusBox);
        filter.add(label("关键词"));
        filter.add(keywordField);
        filter.add(searchButton);
        filter.add(publishButton);
        filter.add(editButton);
        filter.add(offShelfButton);
        filter.add(detailButton);
        if (adminView) {
            JLabel scope = label("管理员视图：显示全部用户的物品");
            scope.setForeground(UiTheme.MUTED);
            filter.add(scope);
        }

        JPanel card = new JPanel(new BorderLayout());
        UiTheme.cardBorder(card);
        table.setRowHeight(28);
        table.setFillsViewportHeight(true);
        table.setShowVerticalLines(false);
        table.setGridColor(UiTheme.BORDER);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getTableHeader().setReorderingAllowed(false);
        Map<String, Integer> widths = Map.of(
                "标题", 240, "分类", 100, "交易方式", 90, "价格", 110, "成色", 80,
                "状态", 80, "发布时间", 145, "浏览", 55, "收藏", 55);
        for (int i = 0; i < model.getColumnCount(); i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(
                    widths.getOrDefault(model.getColumnName(i), 80));
        }
        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(UiTheme.BORDER));
        scroll.getViewport().setBackground(Color.WHITE);
        card.add(scroll, BorderLayout.CENTER);

        JPanel pager = new JPanel(new BorderLayout());
        pager.setOpaque(false);
        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        left.setOpaque(false);
        totalLabel.setFont(new Font("Microsoft YaHei", Font.PLAIN, 12));
        statusLabel.setFont(new Font("Microsoft YaHei", Font.PLAIN, 12));
        statusLabel.setForeground(UiTheme.MUTED);
        left.add(totalLabel);
        left.add(statusLabel);
        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        right.setOpaque(false);
        pageLabel.setFont(new Font("Microsoft YaHei", Font.PLAIN, 12));
        right.add(prevButton);
        right.add(pageLabel);
        right.add(nextButton);
        pager.add(left, BorderLayout.WEST);
        pager.add(right, BorderLayout.EAST);

        add(filter, BorderLayout.NORTH);
        add(card, BorderLayout.CENTER);
        add(pager, BorderLayout.SOUTH);
    }

    private JLabel label(String text) {
        JLabel label = new JLabel(text);
        label.setFont(new Font("Microsoft YaHei", Font.PLAIN, 13));
        label.setForeground(UiTheme.INK);
        return label;
    }

    private void bindEvents() {
        searchButton.addActionListener(e -> reload(1));
        publishButton.addActionListener(e -> openPublishDialog());
        editButton.addActionListener(e -> editSelected());
        offShelfButton.addActionListener(e -> offShelfSelected());
        detailButton.addActionListener(e -> openDetail());
        prevButton.addActionListener(e -> reload(Math.max(pageNo - 1, 1)));
        nextButton.addActionListener(e -> reload(pageNo + 1));
        statusBox.addActionListener(e -> {
            if (loaded) {
                reload(1);
            }
        });
        keywordField.addActionListener(e -> reload(1));
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    openDetail();
                }
            }
        });
    }

    /** 首次进入页面时加载分类与第一页（由主框架切换卡片时调用）。 */
    public void ensureLoaded() {
        if (loaded) {
            return;
        }
        loaded = true;
        final long token = app.sessionToken();
        UiTasks.run(this, () -> app.categories(), categories -> {
            if (!app.isSessionCurrent(token)) {
                return;
            }
            for (var category : categories) {
                categoryNames.put(category.getId(), category.getName());
            }
            model.setCategoryNames(categoryNames);
        }, null);
        reload(1);
    }

    /** 打开"发布新物品"对话框，成功后刷新列表。 */
    public void openPublishDialog() {
        PublishItemDialog dialog = new PublishItemDialog(
                SwingUtilities.getWindowAncestor(this), app, null, () -> reload(1));
        dialog.setVisible(true);
    }

    private void reload(int targetPage) {
        pageNo = Math.max(targetPage, 1);
        ItemQuery query = new ItemQuery();
        String keyword = keywordField.getText() == null ? "" : keywordField.getText().trim();
        query.setKeyword(keyword.isEmpty() ? null : keyword);
        int statusIndex = statusBox.getSelectedIndex();
        query.setStatus(statusIndex <= 0 ? null : STATUS_CODES[statusIndex]);
        query.setPageNo(pageNo);
        query.setPageSize(10);
        setBusy(true);
        final long token = app.sessionToken();
        if (currentWorker != null && !currentWorker.isDone()) {
            currentWorker.cancel(true);
        }
        currentWorker = UiTasks.run(this, () -> {
            PageResult<Item> page = app.searchManagedItems(query);
            Map<Integer, String> names = adminView ? app.userNames(ownerIds(page)) : Map.of();
            return new Loaded(page, names);
        }, loaded -> {
            if (!app.isSessionCurrent(token)) {
                return;
            }
            ownerNames.clear();
            ownerNames.putAll(loaded.names());
            model.setOwnerNames(ownerNames);
            render(loaded.page());
        }, () -> setBusy(false), error -> UiTasks.showError(this, error));
    }

    /** 当前页涉及的发布者 ID（去重，供批量取名字）。 */
    private List<Integer> ownerIds(PageResult<Item> page) {
        List<Integer> ids = new ArrayList<>();
        for (Item item : page.getRecords()) {
            if (item.getOwnerId() != null && !ids.contains(item.getOwnerId())) {
                ids.add(item.getOwnerId());
            }
        }
        return ids;
    }

    /** 后台加载结果：当前页 + 发布者名字。 */
    private record Loaded(PageResult<Item> page, Map<Integer, String> names) {
    }

    private void render(PageResult<Item> page) {
        model.setItems(page.getRecords());
        int totalPages = Math.max(page.getTotalPages(), 1);
        pageNo = Math.max(page.getPageNo(), 1);
        pageLabel.setText("第 " + pageNo + " / " + totalPages + " 页");
        totalLabel.setText("共 " + page.getTotal() + " 件");
        prevButton.setEnabled(page.getPageNo() > 1);
        nextButton.setEnabled(page.getPageNo() < page.getTotalPages());
        if (!page.isEmpty()) {
            statusLabel.setText(" ");
            return;
        }
        if (page.getTotal() > 0 && page.getPageNo() > page.getTotalPages()) {
            reload(totalPages);
            return;
        }
        statusLabel.setText(page.getTotal() == 0 ? "还没有物品，点「发布新物品」试试" : "该页没有数据");
    }

    private Item selectedItem() {
        int row = table.getSelectedRow();
        if (row < 0) {
            return null;
        }
        return model.getItemAt(table.convertRowIndexToModel(row));
    }

    /** 发布者展示名，取不到时回退为 #id。 */
    private String ownerLabel(Integer ownerId) {
        if (ownerId == null) {
            return "-";
        }
        String name = ownerNames.get(ownerId);
        return name == null ? "#" + ownerId : name;
    }

    private void editSelected() {
        Item item = selectedItem();
        if (item == null) {
            JOptionPane.showMessageDialog(this, "请先选中一件物品", "提示", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        if ("SOLD".equalsIgnoreCase(item.getStatus()) || "LOCKED".equalsIgnoreCase(item.getStatus())) {
            JOptionPane.showMessageDialog(this, "已成交或被锁定的物品不可修改", "提示",
                    JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        if (adminView && item.getOwnerId() != null && item.getOwnerId() != currentUserId) {
            JOptionPane.showMessageDialog(this, "管理员不能修改他人发布的物品，可用「下架」处理违规内容",
                    "提示", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        PublishItemDialog dialog = new PublishItemDialog(
                SwingUtilities.getWindowAncestor(this), app, item, () -> reload(pageNo));
        dialog.setVisible(true);
    }

    private void offShelfSelected() {
        Item item = selectedItem();
        if (item == null) {
            JOptionPane.showMessageDialog(this, "请先选中一件物品", "提示", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        if ("SOLD".equalsIgnoreCase(item.getStatus()) || "OFF_SHELF".equalsIgnoreCase(item.getStatus())) {
            JOptionPane.showMessageDialog(this, "当前状态不可下架：" + DisplayFormats.status(item.getStatus()),
                    "提示", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        String ownerHint = adminView ? "（发布者：" + ownerLabel(item.getOwnerId()) + "）" : "";
        int choice = JOptionPane.showConfirmDialog(this,
                "确定下架《" + item.getTitle() + "》" + ownerHint + "？进行中的流转申请会被自动取消。", "下架物品",
                JOptionPane.YES_NO_OPTION);
        if (choice != JOptionPane.YES_OPTION) {
            return;
        }
        final long token = app.sessionToken();
        setBusy(true);
        UiTasks.run(this, () -> {
            app.offShelf(item.getId());
            return null;
        }, ignored -> {
            if (app.isSessionCurrent(token)) {
                setBusy(false);
                reload(pageNo);
            }
        }, null, error -> {
            setBusy(false);
            UiTasks.showError(this, error);
        });
    }

    private void openDetail() {
        Item item = selectedItem();
        if (item == null) {
            JOptionPane.showMessageDialog(this, "请先选中一件物品", "提示", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        ItemDetailDialog dialog = new ItemDetailDialog(
                SwingUtilities.getWindowAncestor(this), app, item.getId(), categoryNames);
        dialog.setVisible(true);
        reload(pageNo);
    }

    private void setBusy(boolean busy) {
        searchButton.setEnabled(!busy);
        editButton.setEnabled(!busy);
        offShelfButton.setEnabled(!busy);
        searchButton.setText(busy ? "查询中…" : "查 询");
    }

    /** 关窗/注销时取消在跑的后台任务（回调由会话代次兜底）。 */
    public void cancelWorkers() {
        if (currentWorker != null && !currentWorker.isDone()) {
            currentWorker.cancel(true);
        }
    }
}