package edu.campus.recycle.ui;

import edu.campus.recycle.controller.AppController;
import edu.campus.recycle.entity.Category;
import edu.campus.recycle.entity.Item;
import edu.campus.recycle.exception.AppException;

import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingWorker;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;
import java.io.File;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * 发布 / 修改物品对话框（迭代三成员3新增，PR-B）。
 *
 * <p>发布：图片由 {@link ImageStore} 复制进 {@code data/images} 后把相对路径交给
 * {@link AppController#publishItem}，失败时清理已复制文件；发布后状态为 PENDING，
 * 需管理员审核才进入公开检索。修改：只改文本类字段，图片不在本迭代修改。</p>
 */
public class PublishItemDialog extends JDialog {

    private static final String[] TRADE_CODES = {"SELL", "EXCHANGE", "FREE"};
    private static final Integer[] CONDITIONS = {1, 2, 3, 4, 5, 6, 7, 8, 9, 10};

    private final AppController app;
    private final Item existing;
    private final Runnable onSaved;
    private final ImageStore imageStore = new ImageStore();
    private final List<Path> selectedImages = new ArrayList<>();

    private final JTextField titleField = new JTextField(26);
    private final JComboBox<CategoryOption> categoryBox = new JComboBox<>();
    private final JComboBox<String> tradeBox = new JComboBox<>(new String[]{"出售", "交换", "赠送"});
    private final JTextField priceField = new JTextField(8);
    private final JTextField originalPriceField = new JTextField(8);
    private final JComboBox<Integer> conditionBox = new JComboBox<>(CONDITIONS);
    private final JTextField tagsField = new JTextField(26);
    private final JTextArea descArea = new JTextArea(6, 40);

    private final DefaultListModel<String> imageModel = new DefaultListModel<>();
    private final JList<String> imageList = new JList<>(imageModel);
    private final JButton addImageButton = UiTheme.secondaryButton("添加图片…");
    private final JButton removeImageButton = UiTheme.secondaryButton("移除所选");
    private final JButton submitButton = UiTheme.primaryButton("提 交");
    private final JButton cancelButton = UiTheme.secondaryButton("取消");
    private final JLabel hintLabel = new JLabel(" ");

    private Integer pendingCategoryId;
    private SwingWorker<?, ?> currentWorker;

    public PublishItemDialog(Window owner, AppController app, Item existing, Runnable onSaved) {
        super(owner, existing == null ? "发布物品" : "修改物品", Dialog.ModalityType.APPLICATION_MODAL);
        this.app = app;
        this.existing = existing;
        this.onSaved = onSaved;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setContentPane(buildContent());
        setMinimumSize(new Dimension(720, 620));
        pack();
        setLocationRelativeTo(owner);
        bindEvents();
        if (existing != null) {
            fillForm(existing);
        }
        conditionBox.setSelectedItem(existing != null && existing.getConditionLevel() != null
                ? existing.getConditionLevel() : 9);
        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowClosed(java.awt.event.WindowEvent e) {
                if (currentWorker != null) {
                    currentWorker.cancel(true);
                }
            }
        });
        loadCategories();
    }

    private JPanel buildContent() {
        JPanel root = new JPanel(new BorderLayout(0, 10));
        root.setBackground(UiTheme.BACKGROUND);
        root.setBorder(BorderFactory.createEmptyBorder(18, 20, 16, 20));

        JLabel header = new JLabel(existing == null ? "发布闲置物品" : "修改物品信息");
        header.setFont(new Font("Microsoft YaHei", Font.BOLD, 18));
        header.setForeground(UiTheme.NAVY);

        JPanel card = new JPanel(new GridBagLayout());
        UiTheme.cardBorder(card);
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(5, 6, 5, 6);
        c.anchor = GridBagConstraints.WEST;
        c.fill = GridBagConstraints.HORIZONTAL;

        int y = 0;
        addLabel(card, c, 0, y, "标题");
        c.gridx = 1;
        c.gridy = y;
        c.gridwidth = 5;
        c.weightx = 1;
        card.add(titleField, c);
        resetSpan(c);

        y++;
        addLabel(card, c, 0, y, "分类");
        c.gridx = 1;
        c.gridy = y;
        c.weightx = 0.4;
        card.add(categoryBox, c);
        addLabel(card, c, 2, y, "交易方式");
        c.gridx = 3;
        c.gridy = y;
        c.weightx = 0.2;
        card.add(tradeBox, c);
        resetSpan(c);

        y++;
        addLabel(card, c, 0, y, "价格(元)");
        c.gridx = 1;
        c.gridy = y;
        c.weightx = 0.25;
        card.add(priceField, c);
        addLabel(card, c, 2, y, "原价(选填)");
        c.gridx = 3;
        c.gridy = y;
        c.weightx = 0.25;
        card.add(originalPriceField, c);
        addLabel(card, c, 4, y, "成色");
        c.gridx = 5;
        c.gridy = y;
        c.weightx = 0.25;
        card.add(conditionBox, c);
        resetSpan(c);

        y++;
        addLabel(card, c, 0, y, "标签");
        c.gridx = 1;
        c.gridy = y;
        c.gridwidth = 5;
        c.weightx = 1;
        card.add(tagsField, c);
        resetSpan(c);

        y++;
        addLabel(card, c, 0, y, "描述");
        c.gridx = 1;
        c.gridy = y;
        c.gridwidth = 5;
        c.weightx = 1;
        c.weighty = 1;
        c.fill = GridBagConstraints.BOTH;
        descArea.setLineWrap(true);
        descArea.setWrapStyleWord(true);
        card.add(new JScrollPane(descArea), c);
        c.weighty = 0;
        c.fill = GridBagConstraints.HORIZONTAL;
        resetSpan(c);

        if (existing == null) {
            y++;
            addLabel(card, c, 0, y, "图片");
            c.gridx = 1;
            c.gridy = y;
            c.gridwidth = 5;
            c.weightx = 1;
            card.add(buildImagePanel(), c);
            resetSpan(c);
        }

        JLabel note = new JLabel(existing == null
                ? "发布后为「待审核」，管理员通过后才出现在公开检索。最多 5 张图片，单张不超过 2 MiB。"
                : "仅修改文字信息；图片与状态不在本页修改。已成交或被锁定的物品不可修改。");
        note.setFont(new Font("Microsoft YaHei", Font.PLAIN, 12));
        note.setForeground(UiTheme.MUTED);

        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);
        hintLabel.setFont(new Font("Microsoft YaHei", Font.PLAIN, 12));
        hintLabel.setForeground(UiTheme.GREEN);
        footer.add(hintLabel, BorderLayout.WEST);

        JPanel actions = new JPanel();
        actions.setOpaque(false);
        actions.add(submitButton);
        actions.add(cancelButton);
        footer.add(actions, BorderLayout.EAST);

        JPanel top = new JPanel(new BorderLayout(0, 4));
        top.setOpaque(false);
        top.add(header, BorderLayout.NORTH);
        top.add(note, BorderLayout.SOUTH);

        root.add(top, BorderLayout.NORTH);
        root.add(card, BorderLayout.CENTER);
        root.add(footer, BorderLayout.SOUTH);
        return root;
    }

    private JPanel buildImagePanel() {
        JPanel panel = new JPanel(new BorderLayout(8, 0));
        panel.setOpaque(false);

        imageList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        imageList.setVisibleRowCount(4);
        imageList.setFont(new Font("Microsoft YaHei", Font.PLAIN, 12));
        JScrollPane scroll = new JScrollPane(imageList);
        scroll.setPreferredSize(new Dimension(420, 90));
        scroll.setBorder(BorderFactory.createLineBorder(UiTheme.BORDER));
        scroll.getViewport().setBackground(Color.WHITE);

        JPanel buttons = new JPanel();
        buttons.setOpaque(false);
        buttons.setLayout(new javax.swing.BoxLayout(buttons, javax.swing.BoxLayout.Y_AXIS));
        buttons.add(addImageButton);
        buttons.add(javax.swing.Box.createVerticalStrut(6));
        buttons.add(removeImageButton);

        JLabel hint = new JLabel("尚未选择图片（可多选）");
        hint.setFont(new Font("Microsoft YaHei", Font.PLAIN, 11));
        hint.setForeground(UiTheme.MUTED);

        panel.add(scroll, BorderLayout.CENTER);
        panel.add(buttons, BorderLayout.EAST);
        panel.add(hint, BorderLayout.SOUTH);
        return panel;
    }

    private void addLabel(JPanel panel, GridBagConstraints c, int x, int y, String text) {
        c.gridx = x;
        c.gridy = y;
        c.gridwidth = 1;
        c.weightx = 0;
        c.weighty = 0;
        c.anchor = GridBagConstraints.NORTHWEST;
        c.fill = GridBagConstraints.NONE;
        JLabel label = new JLabel(text);
        label.setFont(new Font("Microsoft YaHei", Font.PLAIN, 13));
        label.setForeground(UiTheme.INK);
        panel.add(label, c);
        c.anchor = GridBagConstraints.WEST;
        c.fill = GridBagConstraints.HORIZONTAL;
    }

    private void resetSpan(GridBagConstraints c) {
        c.gridwidth = 1;
        c.weightx = 0;
        c.weighty = 0;
        c.fill = GridBagConstraints.HORIZONTAL;
    }

    private void bindEvents() {
        cancelButton.addActionListener(e -> dispose());
        submitButton.addActionListener(e -> submit());
        addImageButton.addActionListener(e -> chooseImages());
        removeImageButton.addActionListener(e -> removeSelectedImage());
        tradeBox.addActionListener(e -> applyTradeType());
    }

    private void applyTradeType() {
        boolean free = "FREE".equals(selectedTradeCode());
        priceField.setEnabled(!free);
        if (free) {
            priceField.setText("0");
        }
    }

    private void fillForm(Item item) {
        titleField.setText(item.getTitle() == null ? "" : item.getTitle());
        priceField.setText(item.getPrice() == null ? "" : item.getPrice().stripTrailingZeros().toPlainString());
        originalPriceField.setText(item.getOriginalPrice() == null ? ""
                : item.getOriginalPrice().stripTrailingZeros().toPlainString());
        tagsField.setText(item.getTags() == null ? "" : item.getTags());
        descArea.setText(item.getDescription() == null ? "" : item.getDescription());
        for (int i = 0; i < TRADE_CODES.length; i++) {
            if (TRADE_CODES[i].equalsIgnoreCase(item.getTradeType())) {
                tradeBox.setSelectedIndex(i);
                break;
            }
        }
        conditionBox.setSelectedItem(item.getConditionLevel() == null ? 9 : item.getConditionLevel());
        pendingCategoryId = item.getCategoryId();
        applyTradeType();
    }

    private void loadCategories() {
        final long token = app.sessionToken();
        currentWorker = UiTasks.run(this, () -> app.categories(), categories -> {
            if (!app.isSessionCurrent(token)) {
                return;
            }
            categoryBox.removeAllItems();
            for (Category category : categories) {
                categoryBox.addItem(new CategoryOption(category.getId(), category.getName()));
            }
            if (pendingCategoryId != null) {
                selectCategory(pendingCategoryId);
            }
        }, null, error -> UiTasks.showError(this, error));
    }

    private void selectCategory(Integer categoryId) {
        for (int i = 0; i < categoryBox.getItemCount(); i++) {
            CategoryOption option = categoryBox.getItemAt(i);
            if (categoryId.equals(option.id())) {
                categoryBox.setSelectedIndex(i);
                return;
            }
        }
    }

    private void chooseImages() {
        if (selectedImages.size() >= 5) {
            hintLabel.setText("最多 5 张图片");
            return;
        }
        JFileChooser chooser = new JFileChooser();
        chooser.setMultiSelectionEnabled(true);
        chooser.setDialogTitle("选择物品图片（jpg / jpeg / png）");
        chooser.setFileFilter(new FileNameExtensionFilter("图片 (*.jpg, *.jpeg, *.png)", "jpg", "jpeg", "png"));
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        for (File file : chooser.getSelectedFiles()) {
            Path path = file.toPath();
            if (selectedImages.contains(path)) {
                continue;
            }
            if (selectedImages.size() >= 5) {
                hintLabel.setText("最多 5 张图片，已忽略多余选择");
                break;
            }
            selectedImages.add(path);
            imageModel.addElement(file.getName());
        }
        hintLabel.setText("已选择 " + selectedImages.size() + " 张，提交时复制到图片目录");
    }

    private void removeSelectedImage() {
        int index = imageList.getSelectedIndex();
        if (index < 0) {
            hintLabel.setText("请先在列表中选中要移除的图片");
            return;
        }
        selectedImages.remove(index);
        imageModel.remove(index);
        hintLabel.setText("已选择 " + selectedImages.size() + " 张");
    }

    private void submit() {
        PublishForm form = readForm();
        final Item item;
        try {
            item = form.toItem();
        } catch (AppException ex) {
            UiTasks.showError(this, ex);
            return;
        }
        setBusy(true);
        final long token = app.sessionToken();
        if (existing == null) {
            final List<Path> files = new ArrayList<>(selectedImages);
            currentWorker = UiTasks.run(this, () -> {
                List<String> staged = imageStore.stage(files);
                try {
                    return app.publishItem(item, staged);
                } catch (RuntimeException ex) {
                    imageStore.discard(staged);
                    throw ex;
                }
            }, saved -> afterSaved(token, "已提交，等待管理员审核。"),
                    () -> setBusy(false), error -> UiTasks.showError(this, error));
        } else {
            item.setId(existing.getId());
            currentWorker = UiTasks.run(this, () -> app.updateItem(item),
                    saved -> afterSaved(token, "修改已保存。"),
                    () -> setBusy(false), error -> UiTasks.showError(this, error));
        }
    }

    private void afterSaved(long token, String message) {
        if (!app.isSessionCurrent(token)) {
            return;
        }
        dispose();
        JOptionPane.showMessageDialog(getOwner(), message, "提示", JOptionPane.INFORMATION_MESSAGE);
        if (onSaved != null) {
            onSaved.run();
        }
    }

    private PublishForm readForm() {
        PublishForm form = new PublishForm();
        form.setTitle(titleField.getText());
        CategoryOption category = (CategoryOption) categoryBox.getSelectedItem();
        form.setCategoryId(category == null ? null : category.id());
        form.setTradeType(selectedTradeCode());
        form.setPriceText(priceField.getText());
        form.setOriginalPriceText(originalPriceField.getText());
        form.setConditionLevel((Integer) conditionBox.getSelectedItem());
        form.setTags(tagsField.getText());
        form.setDescription(descArea.getText());
        return form;
    }

    private String selectedTradeCode() {
        int index = tradeBox.getSelectedIndex();
        return index < 0 ? "SELL" : TRADE_CODES[index];
    }

    private void setBusy(boolean busy) {
        submitButton.setEnabled(!busy);
        cancelButton.setEnabled(!busy);
        submitButton.setText(busy ? "提交中…" : "提 交");
    }
}
