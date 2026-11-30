package edu.campus.recycle.ui;

import edu.campus.recycle.entity.Item;

import javax.swing.table.AbstractTableModel;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * 物品列表表格模型（迭代三成员3新增）。
 *
 * <p>只做实体到列的映射；分类名与发布者名由外部以 {@code id → name} 映射注入，
 * 避免表格模型自己去查库。列集合按需组装：状态列用于本人/管理视图，
 * 发布者列只在管理员的全量视图里出现。</p>
 */
public class ItemTableModel extends AbstractTableModel {

    /** 列语义，避免用下标硬编码。 */
    private enum Column {
        TITLE, CATEGORY, TRADE, PRICE, CONDITION, STATUS, OWNER, TIME, VIEWS, FAVORITES
    }

    private final List<Column> kinds = new ArrayList<>();
    private final List<String> columns = new ArrayList<>();

    private List<Item> items = Collections.emptyList();
    private Map<Integer, String> categoryNames = Collections.emptyMap();
    private Map<Integer, String> ownerNames = Collections.emptyMap();

    public ItemTableModel() {
        this(false, false);
    }

    public ItemTableModel(boolean withStatus) {
        this(withStatus, false);
    }

    /**
     * @param withStatus 是否显示状态列
     * @param withOwner  是否显示发布者列（管理员全量视图使用）
     */
    public ItemTableModel(boolean withStatus, boolean withOwner) {
        add(Column.TITLE, "标题");
        add(Column.CATEGORY, "分类");
        add(Column.TRADE, "交易方式");
        add(Column.PRICE, "价格");
        add(Column.CONDITION, "成色");
        if (withStatus) {
            add(Column.STATUS, "状态");
        }
        if (withOwner) {
            add(Column.OWNER, "发布者");
        }
        add(Column.TIME, "发布时间");
        add(Column.VIEWS, "浏览");
        add(Column.FAVORITES, "收藏");
    }

    private void add(Column kind, String name) {
        kinds.add(kind);
        columns.add(name);
    }

    /**
     * 替换当前页数据。
     *
     * @param items 物品列表，可为 {@code null}
     */
    public void setItems(List<Item> items) {
        this.items = items == null ? Collections.emptyList() : new ArrayList<>(items);
        fireTableDataChanged();
    }

    /**
     * 设置分类 ID 到名称的映射。
     *
     * @param categoryNames 映射，可为 {@code null}
     */
    public void setCategoryNames(Map<Integer, String> categoryNames) {
        this.categoryNames = categoryNames == null ? Collections.emptyMap() : categoryNames;
        fireTableDataChanged();
    }

    /**
     * 设置发布者 ID 到名称的映射（仅发布者列可见时使用）。
     *
     * @param ownerNames 映射，可为 {@code null}
     */
    public void setOwnerNames(Map<Integer, String> ownerNames) {
        this.ownerNames = ownerNames == null ? Collections.emptyMap() : ownerNames;
        fireTableDataChanged();
    }

    /**
     * 取指定行的物品。
     *
     * @param rowIndex 视图/模型行号
     * @return 越界返回 {@code null}
     */
    public Item getItemAt(int rowIndex) {
        if (rowIndex < 0 || rowIndex >= items.size()) {
            return null;
        }
        return items.get(rowIndex);
    }

    public List<Item> getItems() {
        return Collections.unmodifiableList(items);
    }

    @Override
    public int getRowCount() {
        return items.size();
    }

    @Override
    public int getColumnCount() {
        return columns.size();
    }

    @Override
    public String getColumnName(int column) {
        return columns.get(column);
    }

    @Override
    public Class<?> getColumnClass(int columnIndex) {
        Column kind = kinds.get(columnIndex);
        return kind == Column.VIEWS || kind == Column.FAVORITES ? Integer.class : String.class;
    }

    @Override
    public Object getValueAt(int rowIndex, int columnIndex) {
        Item item = items.get(rowIndex);
        switch (kinds.get(columnIndex)) {
            case TITLE:
                return item.getTitle() == null ? "-" : item.getTitle();
            case CATEGORY:
                return categoryName(item.getCategoryId());
            case TRADE:
                return DisplayFormats.tradeType(item.getTradeType());
            case PRICE:
                return DisplayFormats.price(item);
            case CONDITION:
                return DisplayFormats.condition(item.getConditionLevel());
            case STATUS:
                return DisplayFormats.status(item.getStatus());
            case OWNER:
                return ownerName(item.getOwnerId());
            case TIME:
                return DisplayFormats.dateTime(item.getCreatedAt());
            case VIEWS:
                return item.getViewCount() == null ? 0 : item.getViewCount();
            default:
                return item.getFavoriteCount() == null ? 0 : item.getFavoriteCount();
        }
    }

    private String categoryName(Integer categoryId) {
        if (categoryId == null) {
            return "-";
        }
        String name = categoryNames.get(categoryId);
        return name == null ? "分类#" + categoryId : name;
    }

    private String ownerName(Integer ownerId) {
        if (ownerId == null) {
            return "-";
        }
        String name = ownerNames.get(ownerId);
        return name == null ? "#" + ownerId : name;
    }
}
