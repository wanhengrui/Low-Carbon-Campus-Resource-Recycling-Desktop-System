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
 * <p>只做实体到列的映射；分类名由外部以 {@code id → name} 映射注入，
 * 避免表格模型自己去查库。</p>
 */
public class ItemTableModel extends AbstractTableModel {

    private static final String[] BASE_COLUMNS = {
            "标题", "分类", "交易方式", "价格", "成色", "发布时间", "浏览", "收藏"
    };

    private static final String[] STATUS_COLUMNS = {
            "标题", "分类", "交易方式", "价格", "成色", "状态", "发布时间", "浏览", "收藏"
    };

    private final boolean withStatus;
    private final String[] columns;

    private List<Item> items = Collections.emptyList();
    private Map<Integer, String> categoryNames = Collections.emptyMap();

    public ItemTableModel() {
        this(false);
    }

    public ItemTableModel(boolean withStatus) {
        this.withStatus = withStatus;
        this.columns = withStatus ? STATUS_COLUMNS.clone() : BASE_COLUMNS.clone();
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
        return columns.length;
    }

    @Override
    public String getColumnName(int column) {
        return columns[column];
    }

    @Override
    public Class<?> getColumnClass(int columnIndex) {
        int countColumn = withStatus ? 7 : 6;
        return columnIndex >= countColumn ? Integer.class : String.class;
    }

    @Override
    public Object getValueAt(int rowIndex, int columnIndex) {
        Item item = items.get(rowIndex);
        switch (columnIndex) {
            case 0:
                return item.getTitle() == null ? "-" : item.getTitle();
            case 1:
                return categoryName(item.getCategoryId());
            case 2:
                return DisplayFormats.tradeType(item.getTradeType());
            case 3:
                return DisplayFormats.price(item);
            case 4:
                return DisplayFormats.condition(item.getConditionLevel());
            default:
                break;
        }
        if (withStatus && columnIndex == 5) {
            return DisplayFormats.status(item.getStatus());
        }
        int timeColumn = withStatus ? 6 : 5;
        if (columnIndex == timeColumn) {
            return DisplayFormats.dateTime(item.getCreatedAt());
        }
        if (columnIndex == timeColumn + 1) {
            return item.getViewCount() == null ? 0 : item.getViewCount();
        }
        return item.getFavoriteCount() == null ? 0 : item.getFavoriteCount();
    }

    private String categoryName(Integer categoryId) {
        if (categoryId == null) {
            return "-";
        }
        String name = categoryNames.get(categoryId);
        return name == null ? "分类#" + categoryId : name;
    }
}
