package edu.campus.recycle.ui;

import edu.campus.recycle.controller.AppController;
import edu.campus.recycle.dto.ItemQuery;
import edu.campus.recycle.dto.PageResult;
import edu.campus.recycle.entity.Category;
import edu.campus.recycle.entity.Item;
import edu.campus.recycle.exception.AppException;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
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
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 物品检索面板（迭代三成员3新增，对应 FR-04/FR-05 的浏览与筛选）。
 *
 * <p>只在 EDT 里创建与更新控件；检索、分类加载通过 {@link SwingWorker} 后台执行。
 * 数据入口是 {@link AppController#searchItems(ItemQuery)}，公开视角由服务层固定为在售。</p>
 */
public class ItemSearchPanel extends JPanel {

    private static final String[] TRADE_LABELS = {"全部方式", "出售", "交换", "赠送"};
    private static final String[] TRADE_CODES = {null, "SELL", "EXCHANGE", "FREE"};
    private static final String[] SORT_LABELS = {"最新发布", "价格从低到高", "价格从高到低", "信用优先"};
    private static final String[] SORT_CODES = {"LATEST", "PRICE_ASC", "PRICE_DESC", "CREDIT_FIRST"};
    private static final Integer[] PAGE_SIZES = {10, 20, 50};

    private final AppController app;
    private final SearchCriteria criteria = new SearchCriteria();
    private final ItemTableModel model = new ItemTableModel();
    private final JTable table = new JTable(model);

    private final JTextField keywordField = new JTextField(16);
    private final JTextField minPriceField = new JTextField(6);
    private final JTextField maxPriceField = new JTextField(6);
    private final JComboBox<CategoryChoice> categoryBox = new JComboBox<>();
    private final JComboBox<String> tradeBox = new JComboBox<>(TRADE_LABELS);
    private final JComboBox<String> conditionBox = new JComboBox<>(conditionLabels());
    private final JComboBox<String> sortBox = new JComboBox<>(SORT_LABELS);
    private final JComboBox<Integer> pageSizeBox = new JComboBox<>(PAGE_SIZES);

    private final JLabel pageLabel = new JLabel("第 1 / 1 页");
    private final JLabel totalLabel = new JLabel("共 0 条");
    private final JLabel statusLabel = new JLabel(" ");

    private final JButton searchButton = UiTheme.primaryButton("查 询");
    private final JButton resetButton = UiTheme.secondaryButton("重置");
    private final JButton detailButton = UiTheme.secondaryButton("查看详情");
    private final JButton prevButton = UiTheme.secondaryButton("‹ 上一页");
    private final JButton nextButton = UiTheme.secondaryButton("下一页 ›");

    private final Map<Integer, String> categoryNames = new HashMap<>();
    private boolean loaded;
    private boolean adjustingForm;
    private SwingWorker<?, ?> currentWorker;

    public ItemSearchPanel(AppController app) {
        super(new BorderLayout(0, 12));
        this.app = app;
        setOpaque(false);
        buildUi();
        bindEvents();
    }

    private static String[] conditionLabels() {
        String[] labels = new String[11];
        labels[0] = "不限";
        for (int i = 1; i <= 10; i++) {
            labels[i] = i + " 成新及以上";
        }
        return labels;
    }

    private void buildUi() {
        add(buildFilterCard(), BorderLayout.NORTH);
        add(buildTableCard(), BorderLayout.CENTER);
        add(buildPagerBar(), BorderLayout.SOUTH);
    }

    private JPanel buildFilterCard() {
        JPanel card = new JPanel(new BorderLayout());
        UiTheme.cardBorder(card);

        JPanel rows = new JPanel();
        rows.setOpaque(false);
        rows.setLayout(new BoxLayout(rows, BoxLayout.Y_AXIS));

        JPanel row1 = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        row1.setOpaque(false);
        row1.add(label("关键词"));
        keywordField.setToolTipText("按标题、描述或标签检索");
        row1.add(keywordField);
        row1.add(Box.createHorizontalStrut(4));
        row1.add(label("分类"));
        categoryBox.setPreferredSize(new Dimension(130, 28));
        row1.add(categoryBox);
        row1.add(Box.createHorizontalStrut(4));
        row1.add(label("价格"));
        minPriceField.setPreferredSize(new Dimension(70, 28));
        maxPriceField.setPreferredSize(new Dimension(70, 28));
        row1.add(minPriceField);
        row1.add(new JLabel("–"));
        row1.add(maxPriceField);

        JPanel row2 = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        row2.setOpaque(false);
        row2.add(label("成色"));
        conditionBox.setPreferredSize(new Dimension(130, 28));
        row2.add(conditionBox);
        row2.add(Box.createHorizontalStrut(4));
        row2.add(label("交易方式"));
        tradeBox.setPreferredSize(new Dimension(100, 28));
        row2.add(tradeBox);
        row2.add(Box.createHorizontalStrut(4));
        row2.add(label("排序"));
        sortBox.setPreferredSize(new Dimension(130, 28));
        row2.add(sortBox);
        row2.add(Box.createHorizontalStrut(12));
        row2.add(searchButton);
        row2.add(resetButton);
        row2.add(detailButton);

        rows.add(row1);
        rows.add(Box.createVerticalStrut(8));
        rows.add(row2);
        card.add(rows, BorderLayout.CENTER);
        return card;
    }

    private JPanel buildTableCard() {
        JPanel card = new JPanel(new BorderLayout());
        UiTheme.cardBorder(card);

        table.setRowHeight(28);
        table.setFillsViewportHeight(true);
        table.setShowVerticalLines(false);
        table.setGridColor(UiTheme.BORDER);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getTableHeader().setReorderingAllowed(false);
        table.setAutoResizeMode(JTable.AUTO_RESIZE_SUBSEQUENT_COLUMNS);
        Map<String, Integer> widths = Map.of(
                "标题", 260, "分类", 100, "交易方式", 90, "价格", 110, "成色", 85,
                "状态", 80, "发布时间", 150, "浏览", 60, "收藏", 60);
        for (int i = 0; i < model.getColumnCount(); i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(
                    widths.getOrDefault(model.getColumnName(i), 80));
        }

        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(UiTheme.BORDER));
        scroll.getViewport().setBackground(java.awt.Color.WHITE);
        card.add(scroll, BorderLayout.CENTER);
        return card;
    }

    private JPanel buildPagerBar() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setOpaque(false);

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        left.setOpaque(false);
        totalLabel.setFont(new Font("Microsoft YaHei", Font.PLAIN, 12));
        totalLabel.setForeground(UiTheme.INK);
        statusLabel.setFont(new Font("Microsoft YaHei", Font.PLAIN, 12));
        statusLabel.setForeground(UiTheme.MUTED);
        left.add(totalLabel);
        left.add(statusLabel);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        right.setOpaque(false);
        pageSizeBox.setPreferredSize(new Dimension(70, 28));
        right.add(label("每页"));
        right.add(pageSizeBox);
        right.add(Box.createHorizontalStrut(8));
        right.add(prevButton);
        pageLabel.setFont(new Font("Microsoft YaHei", Font.PLAIN, 12));
        pageLabel.setForeground(UiTheme.INK);
        right.add(pageLabel);
        right.add(nextButton);

        bar.add(left, BorderLayout.WEST);
        bar.add(right, BorderLayout.EAST);
        return bar;
    }

    private JLabel label(String text) {
        JLabel label = new JLabel(text);
        label.setFont(new Font("Microsoft YaHei", Font.PLAIN, 13));
        label.setForeground(UiTheme.INK);
        return label;
    }

    private void bindEvents() {
        searchButton.addActionListener(e -> doSearch(true));
        resetButton.addActionListener(e -> resetForm());
        detailButton.addActionListener(e -> openDetail());
        prevButton.addActionListener(e -> {
            criteria.setPageNo(Math.max(criteria.getPageNo() - 1, 1));
            doSearch(false);
        });
        nextButton.addActionListener(e -> {
            criteria.setPageNo(criteria.getPageNo() + 1);
            doSearch(false);
        });
        pageSizeBox.addActionListener(e -> {
            if (loaded && !adjustingForm) {
                doSearch(true);
            }
        });
        keywordField.addActionListener(e -> doSearch(true));
        minPriceField.addActionListener(e -> doSearch(true));
        maxPriceField.addActionListener(e -> doSearch(true));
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
     * 首次进入页面时加载分类与第一页数据（由主框架在切换卡片时调用）。
     */
    public void ensureLoaded() {
        if (loaded) {
            return;
        }
        loaded = true;
        loadCategories();
        doSearch(true);
    }

    private void loadCategories() {
        final long token = app.sessionToken();
        UiTasks.run(this, () -> app.categories(), categories -> {
            if (!app.isSessionCurrent(token)) {
                return;
            }
            applyCategories(categories);
        }, null);
    }

    private void applyCategories(List<Category> categories) {
        Integer selected = selectedCategoryId();
        categoryNames.clear();
        categoryBox.removeAllItems();
        categoryBox.addItem(new CategoryChoice(null, "全部分类"));
        for (Category category : categories) {
            categoryNames.put(category.getId(), category.getName());
            categoryBox.addItem(new CategoryChoice(category.getId(), category.getName()));
        }
        model.setCategoryNames(categoryNames);
        if (selected != null) {
            for (int i = 0; i < categoryBox.getItemCount(); i++) {
                CategoryChoice choice = categoryBox.getItemAt(i);
                if (selected.equals(choice.id())) {
                    categoryBox.setSelectedIndex(i);
                    break;
                }
            }
        }
    }

    private void resetForm() {
        adjustingForm = true;
        try {
            keywordField.setText("");
            minPriceField.setText("");
            maxPriceField.setText("");
            categoryBox.setSelectedIndex(0);
            tradeBox.setSelectedIndex(0);
            conditionBox.setSelectedIndex(0);
            sortBox.setSelectedIndex(0);
            pageSizeBox.setSelectedItem(10);
        } finally {
            adjustingForm = false;
        }
        criteria.resetPage();
        doSearch(true);
    }

    private void doSearch(boolean resetPage) {
        if (currentWorker != null && !currentWorker.isDone()) {
            currentWorker.cancel(true);
        }
        readForm(resetPage);
        final ItemQuery query;
        try {
            query = criteria.toQuery();
        } catch (AppException ex) {
            UiTasks.showError(this, ex);
            return;
        }
        setBusy(true);
        final long token = app.sessionToken();
        currentWorker = UiTasks.run(this, () -> app.searchItems(query),
                page -> {
                    if (!app.isSessionCurrent(token)) {
                        return;
                    }
                    render(page);
                },
                () -> setBusy(false),
                error -> UiTasks.showError(this, error));
    }

    private void render(PageResult<Item> page) {
        model.setItems(page.getRecords());
        int totalPages = Math.max(page.getTotalPages(), 1);
        criteria.setPageNo(Math.max(page.getPageNo(), 1));
        pageLabel.setText("第 " + criteria.getPageNo() + " / " + totalPages + " 页");
        totalLabel.setText("共 " + page.getTotal() + " 条");
        prevButton.setEnabled(page.getPageNo() > 1);
        nextButton.setEnabled(page.getPageNo() < page.getTotalPages());
        if (!page.isEmpty()) {
            statusLabel.setText(" ");
            return;
        }
        if (page.getTotal() > 0 && page.getPageNo() > page.getTotalPages()) {
            // 筛选后停在过深的页码：回到最后一页重新查询，避免"空页"假象。
            criteria.setPageNo(totalPages);
            doSearch(false);
            return;
        }
        statusLabel.setText(page.getTotal() == 0
                ? "没有找到符合条件的物品，试试放宽筛选条件" : "该页没有数据");
    }

    private void readForm(boolean resetPage) {
        criteria.setKeyword(keywordField.getText());
        criteria.setCategoryId(selectedCategoryId());
        criteria.setMinPriceText(minPriceField.getText());
        criteria.setMaxPriceText(maxPriceField.getText());
        int conditionIndex = conditionBox.getSelectedIndex();
        criteria.setConditionMin(conditionIndex <= 0 ? null : conditionIndex);
        int tradeIndex = tradeBox.getSelectedIndex();
        criteria.setTradeType(tradeIndex <= 0 ? null : TRADE_CODES[tradeIndex]);
        int sortIndex = sortBox.getSelectedIndex();
        criteria.setSortBy(sortIndex < 0 ? "LATEST" : SORT_CODES[sortIndex]);
        Integer pageSize = (Integer) pageSizeBox.getSelectedItem();
        criteria.setPageSize(pageSize == null ? 10 : pageSize);
        if (resetPage) {
            criteria.resetPage();
        }
    }

    private Integer selectedCategoryId() {
        Object selected = categoryBox.getSelectedItem();
        return selected instanceof CategoryChoice ? ((CategoryChoice) selected).id() : null;
    }

    private void openDetail() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            JOptionPane.showMessageDialog(this, "请先在列表中选中一件物品", "提示",
                    JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        Item item = model.getItemAt(table.convertRowIndexToModel(viewRow));
        if (item == null || item.getId() == null) {
            return;
        }
        ItemDetailDialog dialog = new ItemDetailDialog(
                SwingUtilities.getWindowAncestor(this), app, item.getId(), categoryNames);
        dialog.setVisible(true);
        // 详情页可能改变收藏数，返回后刷新当前页。
        doSearch(false);
    }

    private void setBusy(boolean busy) {
        searchButton.setEnabled(!busy);
        resetButton.setEnabled(!busy);
        searchButton.setText(busy ? "查询中…" : "查 询");
    }

    /** 分类下拉项：ID 为 {@code null} 表示"全部分类"。 */
    private record CategoryChoice(Integer id, String name) {
        @Override
        public String toString() {
            return name;
        }
    }
}
