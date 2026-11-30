package edu.campus.recycle.ui;

import edu.campus.recycle.dto.ItemQuery;
import edu.campus.recycle.exception.ValidationException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * 检索条件转换测试（迭代三成员3新增）。
 */
class SearchCriteriaTest {

    @Test
    void blankInputsBecomeNull() {
        SearchCriteria criteria = new SearchCriteria();
        criteria.setKeyword("   ");
        criteria.setMinPriceText("");
        criteria.setMaxPriceText(null);
        criteria.setTradeType("  ");

        ItemQuery query = criteria.toQuery();

        assertNull(query.getKeyword());
        assertNull(query.getMinPrice(), "空白最低价应为 null");
        assertNull(query.getMaxPrice(), "空白最高价应为 null");
        assertNull(query.getTradeType());
        assertNull(query.getStatus(), "公开检索不应由界面指定状态");
    }

    @Test
    void keywordIsTrimmed() {
        SearchCriteria criteria = new SearchCriteria();
        criteria.setKeyword("  自行车  ");

        assertEquals("自行车", criteria.toQuery().getKeyword());
    }

    @Test
    void pricesAreParsedAndPassedThrough() {
        SearchCriteria criteria = new SearchCriteria();
        criteria.setMinPriceText("10.5");
        criteria.setMaxPriceText("99");

        ItemQuery query = criteria.toQuery();

        assertEquals(0, new BigDecimal("10.5").compareTo(query.getMinPrice()));
        assertEquals(0, new BigDecimal("99").compareTo(query.getMaxPrice()));
    }

    @Test
    void reversedPriceRangeIsRejected() {
        SearchCriteria criteria = new SearchCriteria();
        criteria.setMinPriceText("100");
        criteria.setMaxPriceText("10");

        ValidationException ex = assertThrows(ValidationException.class, criteria::toQuery);
        assertEquals("VAL-002", ex.getCode());
    }

    @Test
    void malformedPriceIsRejected() {
        SearchCriteria criteria = new SearchCriteria();
        criteria.setMinPriceText("十块");

        ValidationException ex = assertThrows(ValidationException.class, criteria::toQuery);
        assertEquals("VAL-004", ex.getCode());
    }

    @Test
    void negativePriceIsRejected() {
        SearchCriteria criteria = new SearchCriteria();
        criteria.setMaxPriceText("-1");

        ValidationException ex = assertThrows(ValidationException.class, criteria::toQuery);
        assertEquals("VAL-005", ex.getCode());
    }

    @Test
    void conditionOutsideOneToTenIsRejected() {
        SearchCriteria criteria = new SearchCriteria();
        criteria.setConditionMin(0);
        assertEquals("VAL-003", assertThrows(ValidationException.class, criteria::toQuery).getCode());

        criteria.setConditionMin(11);
        assertEquals("VAL-003", assertThrows(ValidationException.class, criteria::toQuery).getCode());
    }

    @Test
    void conditionInsideRangeIsKept() {
        SearchCriteria criteria = new SearchCriteria();
        criteria.setConditionMin(7);

        assertEquals(7, criteria.toQuery().getConditionMin());
    }

    @Test
    void pageNumberAndSizeAreNormalized() {
        SearchCriteria criteria = new SearchCriteria();
        criteria.setPageNo(0);
        criteria.setPageSize(1000);

        ItemQuery query = criteria.toQuery();

        assertEquals(1, query.getPageNo());
        assertEquals(SearchCriteria.MAX_PAGE_SIZE, query.getPageSize());
    }

    @Test
    void resetPageReturnsToFirstPage() {
        SearchCriteria criteria = new SearchCriteria();
        criteria.setPageNo(9);

        criteria.resetPage();

        assertEquals(1, criteria.getPageNo());
    }

    @Test
    void sortAndTradeTypeFallBackToDefaults() {
        SearchCriteria criteria = new SearchCriteria();
        criteria.setSortBy("");
        criteria.setTradeType("SELL");

        ItemQuery query = criteria.toQuery();

        assertEquals("LATEST", query.getSortBy());
        assertEquals("SELL", query.getTradeType());
    }
}
