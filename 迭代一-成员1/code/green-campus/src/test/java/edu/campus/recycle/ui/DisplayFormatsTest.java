package edu.campus.recycle.ui;

import edu.campus.recycle.entity.Item;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * 展示格式单元测试（迭代三成员3新增）。
 */
class DisplayFormatsTest {

    @Test
    void tradeTypeMapsKnownCodes() {
        assertEquals("出售", DisplayFormats.tradeType("SELL"));
        assertEquals("交换", DisplayFormats.tradeType("exchange"));
        assertEquals("赠送", DisplayFormats.tradeType("FREE"));
    }

    @Test
    void tradeTypeKeepsUnknownCodeAndHandlesEmpty() {
        assertEquals("AUCTION", DisplayFormats.tradeType("AUCTION"));
        assertEquals("-", DisplayFormats.tradeType(null));
        assertEquals("-", DisplayFormats.tradeType("  "));
    }

    @Test
    void statusMapsKnownCodes() {
        assertEquals("待审核", DisplayFormats.status("PENDING"));
        assertEquals("在售", DisplayFormats.status("ON_SALE"));
        assertEquals("已成交", DisplayFormats.status("SOLD"));
        assertEquals("已下架", DisplayFormats.status("OFF_SHELF"));
        assertEquals("已驳回", DisplayFormats.status("REJECTED"));
    }

    @Test
    void conditionShowsLevelOrDash() {
        assertEquals("9 成新", DisplayFormats.condition(9));
        assertEquals("-", DisplayFormats.condition(null));
    }

    @Test
    void moneyRoundsToTwoDecimals() {
        assertEquals("¥12.35", DisplayFormats.money(new BigDecimal("12.345")));
        assertEquals("¥0.00", DisplayFormats.money(BigDecimal.ZERO));
        assertEquals("-", DisplayFormats.money(null));
    }

    @Test
    void priceFollowsTradeType() {
        assertEquals("免费赠送", DisplayFormats.price(item("FREE", "0")));
        assertEquals("物品交换", DisplayFormats.price(item("EXCHANGE", "0")));
        assertEquals("¥88.00", DisplayFormats.price(item("SELL", "88")));
        assertEquals("-", DisplayFormats.price(null));
    }

    @Test
    void dateTimeFormatsToMinute() {
        assertEquals("2026-11-30 18:20",
                DisplayFormats.dateTime(LocalDateTime.of(2026, 11, 30, 18, 20, 59)));
        assertEquals("-", DisplayFormats.dateTime(null));
    }

    @Test
    void roleAndUserStatusAreLocalized() {
        assertEquals("学生", DisplayFormats.role("STUDENT"));
        assertEquals("教师", DisplayFormats.role("teacher"));
        assertEquals("管理员", DisplayFormats.role("ADMIN"));
        assertEquals("-", DisplayFormats.role(null));

        assertEquals("正常", DisplayFormats.userStatus("ACTIVE"));
        assertEquals("已冻结", DisplayFormats.userStatus("FROZEN"));
        assertEquals("已注销", DisplayFormats.userStatus("CANCELLED"));
        assertEquals("LEGACY", DisplayFormats.userStatus("LEGACY"));
    }

    private Item item(String tradeType, String price) {
        Item item = new Item();
        item.setTradeType(tradeType);
        item.setPrice(new BigDecimal(price));
        return item;
    }
}
