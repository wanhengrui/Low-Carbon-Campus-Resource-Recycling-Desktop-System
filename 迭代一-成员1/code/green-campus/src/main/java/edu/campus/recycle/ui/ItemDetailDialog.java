package edu.campus.recycle.ui;

import edu.campus.recycle.controller.AppController;
import edu.campus.recycle.entity.Item;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Window;
import java.util.Map;

/**
 * 物品详情对话框（迭代三成员3新增）。
 *
 * <p>通过 {@link AppController#itemDetail(int)} 读取详情；收藏动作走
 * {@link AppController#toggleFavorite(int)}，按钮状态与提示由本对话框维护。
 * 后台任务完成后会校验会话代次，避免注销后旧数据回写。</p>
 */
public class ItemDetailDialog extends JDialog {

    private final AppController app;
    private final int itemId;
    private final Map<Integer, String> categoryNames;

    private final JLabel titleLabel = new JLabel("正在加载…");
    private final JLabel priceLabel = new JLabel(" ");
    private final JLabel metaLabel = new JLabel(" ");
    private final JLabel tagsLabel = new JLabel(" ");
    private final JLabel hintLabel = new JLabel(" ");
    private final JTextArea descriptionArea = new JTextArea(7, 40);
    private final JButton favoriteButton = UiTheme.primaryButton("收藏 / 取消收藏");
    private final JButton closeButton = UiTheme.secondaryButton("关闭");

    private Item item;
    private SwingWorker<?, ?> worker;

    public ItemDetailDialog(Window owner, AppController app, int itemId, Map<Integer, String> categoryNames) {
        super(owner, "物品详情", Dialog.ModalityType.APPLICATION_MODAL);
        this.app = app;
        this.itemId = itemId;
        this.categoryNames = categoryNames;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setContentPane(buildContent());
        setMinimumSize(new Dimension(640, 560));
        pack();
        setLocationRelativeTo(owner);
        loadDetail();
    }

    private JPanel buildContent() {
        JPanel root = new JPanel(new BorderLayout(0, 12));
        root.setBackground(UiTheme.BACKGROUND);
        root.setBorder(BorderFactory.createEmptyBorder(20, 22, 18, 22));

        JPanel header = new JPanel();
        header.setOpaque(false);
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));

        titleLabel.setFont(new Font("Microsoft YaHei", Font.BOLD, 20));
        titleLabel.setForeground(UiTheme.NAVY);
        titleLabel.setAlignmentX(LEFT_ALIGNMENT);
        priceLabel.setFont(new Font("Microsoft YaHei", Font.BOLD, 22));
        priceLabel.setForeground(UiTheme.GREEN);
        priceLabel.setAlignmentX(LEFT_ALIGNMENT);
        metaLabel.setFont(new Font("Microsoft YaHei", Font.PLAIN, 13));
        metaLabel.setForeground(UiTheme.INK);
        metaLabel.setAlignmentX(LEFT_ALIGNMENT);

        header.add(titleLabel);
        header.add(Box.createVerticalStrut(6));
        header.add(priceLabel);
        header.add(Box.createVerticalStrut(12));
        header.add(metaLabel);

        JPanel body = new JPanel();
        body.setOpaque(false);
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        JLabel descTitle = new JLabel("物品描述");
        descTitle.setFont(new Font("Microsoft YaHei", Font.BOLD, 13));
        descTitle.setForeground(UiTheme.MUTED);
        descTitle.setAlignmentX(LEFT_ALIGNMENT);

        descriptionArea.setEditable(false);
        descriptionArea.setLineWrap(true);
        descriptionArea.setWrapStyleWord(true);
        descriptionArea.setFont(new Font("Microsoft YaHei", Font.PLAIN, 13));
        descriptionArea.setForeground(UiTheme.INK);
        descriptionArea.setBackground(Color.WHITE);
        descriptionArea.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
        JScrollPane descScroll = new JScrollPane(descriptionArea);
        descScroll.setBorder(BorderFactory.createLineBorder(UiTheme.BORDER));
        descScroll.setAlignmentX(LEFT_ALIGNMENT);

        tagsLabel.setFont(new Font("Microsoft YaHei", Font.PLAIN, 12));
        tagsLabel.setForeground(UiTheme.MUTED);
        tagsLabel.setAlignmentX(LEFT_ALIGNMENT);
        tagsLabel.setHorizontalAlignment(SwingConstants.LEFT);

        body.add(Box.createVerticalStrut(10));
        body.add(descTitle);
        body.add(Box.createVerticalStrut(6));
        body.add(descScroll);
        body.add(Box.createVerticalStrut(8));
        body.add(tagsLabel);

        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);
        hintLabel.setFont(new Font("Microsoft YaHei", Font.PLAIN, 12));
        hintLabel.setForeground(UiTheme.GREEN);
        footer.add(hintLabel, BorderLayout.WEST);

        JPanel actions = new JPanel();
        actions.setOpaque(false);
        favoriteButton.addActionListener(e -> toggleFavorite());
        closeButton.addActionListener(e -> dispose());
        actions.add(favoriteButton);
        actions.add(closeButton);
        footer.add(actions, BorderLayout.EAST);

        root.add(header, BorderLayout.NORTH);
        root.add(body, BorderLayout.CENTER);
        root.add(footer, BorderLayout.SOUTH);
        return root;
    }

    private void loadDetail() {
        final long token = app.sessionToken();
        worker = UiTasks.run(this, () -> app.itemDetail(itemId),
                loaded -> {
                    if (!app.isSessionCurrent(token)) {
                        return;
                    }
                    this.item = loaded;
                    render(loaded);
                },
                null,
                error -> {
                    UiTasks.showError(this, error);
                    dispose();
                });
    }

    private void render(Item loaded) {
        titleLabel.setText("<html><body style='width:520px'>" + escape(loaded.getTitle()) + "</body></html>");
        priceLabel.setText(DisplayFormats.price(loaded));

        String category = loaded.getCategoryId() == null ? "-"
                : (categoryNames == null ? "分类#" + loaded.getCategoryId()
                        : categoryNames.getOrDefault(loaded.getCategoryId(), "分类#" + loaded.getCategoryId()));
        StringBuilder meta = new StringBuilder("<html><body style='width:520px'>");
        meta.append("分类：").append(escape(category))
                .append("　　交易方式：").append(DisplayFormats.tradeType(loaded.getTradeType()))
                .append("<br>成色：").append(DisplayFormats.condition(loaded.getConditionLevel()))
                .append("　　状态：").append(DisplayFormats.status(loaded.getStatus()))
                .append("<br>发布者：#").append(loaded.getOwnerId() == null ? "-" : loaded.getOwnerId())
                .append("　　发布时间：").append(DisplayFormats.dateTime(loaded.getCreatedAt()))
                .append("<br>浏览 ").append(loaded.getViewCount() == null ? 0 : loaded.getViewCount())
                .append(" 次　　收藏 ").append(loaded.getFavoriteCount() == null ? 0 : loaded.getFavoriteCount())
                .append(" 次");
        if (loaded.getAuditRemark() != null && !loaded.getAuditRemark().isBlank()) {
            meta.append("<br>审核说明：").append(escape(loaded.getAuditRemark()));
        }
        meta.append("</body></html>");
        metaLabel.setText(meta.toString());

        descriptionArea.setText(loaded.getDescription() == null || loaded.getDescription().isBlank()
                ? "（发布者未填写描述）" : loaded.getDescription());
        descriptionArea.setCaretPosition(0);
        tagsLabel.setText(loaded.getTags() == null || loaded.getTags().isBlank()
                ? "标签：无" : "标签：" + loaded.getTags());
        hintLabel.setText(" ");
    }

    private void toggleFavorite() {
        if (item == null) {
            return;
        }
        favoriteButton.setEnabled(false);
        final long token = app.sessionToken();
        worker = UiTasks.run(this, () -> app.toggleFavorite(item.getId()),
                added -> {
                    if (!app.isSessionCurrent(token)) {
                        return;
                    }
                    int count = item.getFavoriteCount() == null ? 0 : item.getFavoriteCount();
                    count = added ? count + 1 : Math.max(count - 1, 0);
                    item.setFavoriteCount(count);
                    render(item);
                    hintLabel.setText(added ? "已加入收藏（收藏数 " + count + "）"
                            : "已取消收藏（收藏数 " + count + "）");
                },
                () -> favoriteButton.setEnabled(true));
    }

    private static String escape(String text) {
        if (text == null) {
            return "";
        }
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
