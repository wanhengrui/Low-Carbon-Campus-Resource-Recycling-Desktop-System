package edu.campus.recycle.ui;

import edu.campus.recycle.controller.AppController;
import edu.campus.recycle.entity.Item;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 我的收藏面板（迭代三成员3新增）。
 *
 * <p>列表来自 {@link AppController#listFavorites()}，身份取自登录会话；
 * 取消收藏复用 {@link AppController#toggleFavorite(int)}，成功后重新拉取列表。</p>
 */
public class FavoritePanel extends JPanel {

    private final AppController app;
    private final ItemTableModel model = new ItemTableModel(true);
    private final JTable table = new JTable(model);
    private final JLabel countLabel = new JLabel("共 0 件收藏");
    private final JLabel statusLabel = new JLabel(" ");
    private final JButton refreshButton = UiTheme.secondaryButton("刷新");
    private final JButton detailButton = UiTheme.secondaryButton("查看详情");
    private final JButton removeButton = UiTheme.secondaryButton("取消收藏");

    private final Map<Integer, String> categoryNames = new HashMap<>();
    private boolean loaded;
    private SwingWorker<?, ?> currentWorker;

    public FavoritePanel(AppController app) {
        super(new BorderLayout(0, 12));
        this.app = app;
        setOpaque(false);
        buildUi();
        bindEvents();
    }

    private void buildUi() {
        JPanel card = new JPanel(new BorderLayout());
        UiTheme.cardBorder(card);

        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        bar.setOpaque(false);
        countLabel.setFont(new Font("Microsoft YaHei", Font.BOLD, 14));
        countLabel.setForeground(UiTheme.NAVY);
        statusLabel.setFont(new Font("Microsoft YaHei", Font.PLAIN, 12));
        statusLabel.setForeground(UiTheme.MUTED);
        bar.add(countLabel);
        bar.add(statusLabel);
        bar.add(refreshButton);
        bar.add(detailButton);
        bar.add(removeButton);

        table.setRowHeight(28);
        table.setFillsViewportHeight(true);
        table.setShowVerticalLines(false);
        table.setGridColor(UiTheme.BORDER);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getTableHeader().setReorderingAllowed(false);
        Map<String, Integer> widths = Map.of(
                "标题", 260, "分类", 100, "交易方式", 90, "价格", 110, "成色", 85,
                "状态", 80, "发布时间", 150, "浏览", 60, "收藏", 60);
        for (int i = 0; i < model.getColumnCount(); i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(
                    widths.getOrDefault(model.getColumnName(i), 80));
        }

        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(UiTheme.BORDER));
        scroll.getViewport().setBackground(Color.WHITE);

        card.add(bar, BorderLayout.NORTH);
        card.add(scroll, BorderLayout.CENTER);
        add(card, BorderLayout.CENTER);
    }

    private void bindEvents() {
        refreshButton.addActionListener(e -> reload());
        detailButton.addActionListener(e -> openDetail());
        removeButton.addActionListener(e -> removeSelected());
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    openDetail();
                }
            }
        });
    }

    /**
     * 首次进入页面时加载分类名与收藏列表（由主框架在切换卡片时调用）。
     */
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
            categoryNames.clear();
            for (var category : categories) {
                categoryNames.put(category.getId(), category.getName());
            }
            model.setCategoryNames(categoryNames);
        }, null);
        reload();
    }

    private void reload() {
        if (currentWorker != null && !currentWorker.isDone()) {
            currentWorker.cancel(true);
        }
        setBusy(true);
        final long token = app.sessionToken();
        currentWorker = UiTasks.run(this, () -> app.listFavorites(), items -> {
            if (!app.isSessionCurrent(token)) {
                return;
            }
            model.setItems(items);
            countLabel.setText("共 " + items.size() + " 件收藏");
            statusLabel.setText(items.isEmpty() ? "还没有收藏任何物品，去检索页看看吧" : " ");
        }, () -> setBusy(false), error -> UiTasks.showError(this, error));
    }

    private void removeSelected() {
        Item item = selectedItem();
        if (item == null) {
            JOptionPane.showMessageDialog(this, "请先选中一条收藏记录", "提示",
                    JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        int choice = JOptionPane.showConfirmDialog(this,
                "确定取消收藏《" + item.getTitle() + "》？", "取消收藏", JOptionPane.YES_NO_OPTION);
        if (choice != JOptionPane.YES_OPTION) {
            return;
        }
        final long token = app.sessionToken();
        setBusy(true);
        UiTasks.run(this, () -> app.toggleFavorite(item.getId()), removed -> {
            if (!app.isSessionCurrent(token)) {
                return;
            }
            setBusy(false);
            reload();
        }, null, error -> {
            setBusy(false);
            UiTasks.showError(this, error);
        });
    }

    private void openDetail() {
        Item item = selectedItem();
        if (item == null) {
            JOptionPane.showMessageDialog(this, "请先选中一条收藏记录", "提示",
                    JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        ItemDetailDialog dialog = new ItemDetailDialog(
                SwingUtilities.getWindowAncestor(this), app, item.getId(), categoryNames);
        dialog.setVisible(true);
        reload();
    }

    private Item selectedItem() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            return null;
        }
        return model.getItemAt(table.convertRowIndexToModel(viewRow));
    }

    private void setBusy(boolean busy) {
        refreshButton.setEnabled(!busy);
        removeButton.setEnabled(!busy);
        detailButton.setEnabled(!busy);
    }

    /** 关窗/注销时取消在跑的后台任务（回调由会话代次兜底）。 */
    public void cancelWorkers() {
        if (currentWorker != null && !currentWorker.isDone()) {
            currentWorker.cancel(true);
        }
    }
}