package edu.campus.recycle.ui;

import edu.campus.recycle.entity.Category;

import javax.swing.table.AbstractTableModel;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * 分类列表表格模型（迭代三成员3新增，PR-C）。
 */
public class CategoryTableModel extends AbstractTableModel {

    private static final String[] COLUMNS = {"ID", "名称", "父分类", "排序", "状态"};

    private List<Category> categories = Collections.emptyList();
    private Map<Integer, String> names = Collections.emptyMap();

    public void setCategories(List<Category> categories, Map<Integer, String> names) {
        this.categories = categories == null ? Collections.emptyList() : new ArrayList<>(categories);
        this.names = names == null ? Collections.emptyMap() : names;
        fireTableDataChanged();
    }

    public Category getCategoryAt(int rowIndex) {
        if (rowIndex < 0 || rowIndex >= categories.size()) {
            return null;
        }
        return categories.get(rowIndex);
    }

    @Override
    public int getRowCount() {
        return categories.size();
    }

    @Override
    public int getColumnCount() {
        return COLUMNS.length;
    }

    @Override
    public String getColumnName(int column) {
        return COLUMNS[column];
    }

    @Override
    public Class<?> getColumnClass(int columnIndex) {
        return columnIndex == 0 || columnIndex == 3 ? Integer.class : String.class;
    }

    @Override
    public Object getValueAt(int rowIndex, int columnIndex) {
        Category category = categories.get(rowIndex);
        switch (columnIndex) {
            case 0:
                return category.getId() == null ? 0 : category.getId();
            case 1:
                return category.getName() == null ? "-" : category.getName();
            case 2:
                if (category.getParentId() == null) {
                    return "—（一级）";
                }
                return names.getOrDefault(category.getParentId(), "#" + category.getParentId());
            case 3:
                return category.getSortOrder() == null ? 0 : category.getSortOrder();
            default:
                return Boolean.TRUE.equals(category.getEnabled()) ? "启用" : "停用";
        }
    }
}
