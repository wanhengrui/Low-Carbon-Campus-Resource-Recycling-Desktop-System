package edu.campus.recycle.ui;

import edu.campus.recycle.entity.Item;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * 物品表格模型测试（迭代三成员3新增）。
 */
class ItemTableModelTest {

    @Test
    void defaultModelHasBrowseColumns() {
        ItemTableModel model = new ItemTableModel();

        assertEquals(8, model.getColumnCount());
        assertEquals("标题", model.getColumnName(0));
        assertEquals("收藏", model.getColumnName(7));
    }

    @Test
    void statusVariantAddsStatusColumn() {
        ItemTableModel model = new ItemTableModel(true);

        assertEquals(9, model.getColumnCount());
        assertEquals("状态", model.getColumnName(5));
        assertEquals("发布时间", model.getColumnName(6));
    }

    @Test
    void ownerColumnAppearsOnlyInAdminView() {
        ItemTableModel model = new ItemTableModel(true, true);
        model.setItems(List.of(sample()));

        assertEquals(10, model.getColumnCount());
        assertEquals("发布者", model.getColumnName(6));
        assertEquals("#2", model.getValueAt(0, 6), "没有名字映射时回退为 #id");
        assertEquals("2026-11-30 10:00", model.getValueAt(0, 7));
        assertEquals(12, model.getValueAt(0, 8));

        model.setOwnerNames(Map.of(2, "张三"));
        assertEquals("张三", model.getValueAt(0, 6));
    }

    @Test
    void cellsMapItemFields() {
        ItemTableModel model = new ItemTableModel();
        model.setCategoryNames(Map.of(3, "图书教材"));
        model.setItems(List.of(sample()));

        assertEquals(1, model.getRowCount());
        assertEquals("二手自行车", model.getValueAt(0, 0));
        assertEquals("图书教材", model.getValueAt(0, 1));
        assertEquals("出售", model.getValueAt(0, 2));
        assertEquals("¥120.00", model.getValueAt(0, 3));
        assertEquals("8 成新", model.getValueAt(0, 4));
        assertEquals("2026-11-30 10:00", model.getValueAt(0, 5));
        assertEquals(12, model.getValueAt(0, 6));
        assertEquals(4, model.getValueAt(0, 7));
    }

    @Test
    void unknownCategoryFallsBackToId() {
        ItemTableModel model = new ItemTableModel();
        model.setItems(List.of(sample()));

        assertEquals("分类#3", model.getValueAt(0, 1));
    }

    @Test
    void nullCountsAndTimesRenderSafely() {
        ItemTableModel model = new ItemTableModel();
        Item item = new Item();
        item.setId(1);
        item.setTitle("无描述物品");
        model.setItems(List.of(item));

        assertEquals("-", model.getValueAt(0, 3));
        assertEquals(0, model.getValueAt(0, 6));
        assertEquals(0, model.getValueAt(0, 7));
        assertEquals("-", model.getValueAt(0, 5));
    }

    @Test
    void outOfRangeRowReturnsNull() {
        ItemTableModel model = new ItemTableModel();
        model.setItems(List.of(sample()));

        assertNull(model.getItemAt(-1));
        assertNull(model.getItemAt(1));
    }

    @Test
    void countColumnsUseIntegerClass() {
        ItemTableModel model = new ItemTableModel();

        assertEquals(String.class, model.getColumnClass(0));
        assertEquals(Integer.class, model.getColumnClass(6));
        assertEquals(Integer.class, model.getColumnClass(7));
    }

    private Item sample() {
        Item item = new Item();
        item.setId(11);
        item.setOwnerId(2);
        item.setCategoryId(3);
        item.setTitle("二手自行车");
        item.setTradeType("SELL");
        item.setPrice(new BigDecimal("120"));
        item.setConditionLevel(8);
        item.setStatus("ON_SALE");
        item.setViewCount(12);
        item.setFavoriteCount(4);
        item.setCreatedAt(LocalDateTime.of(2026, 11, 30, 10, 0));
        return item;
    }
}
