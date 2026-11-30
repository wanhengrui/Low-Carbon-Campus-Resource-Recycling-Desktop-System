package edu.campus.recycle.ui;

import edu.campus.recycle.dto.ItemQuery;
import edu.campus.recycle.exception.ValidationException;

import java.math.BigDecimal;

/**
 * 检索表单条件（迭代三成员3新增）。
 *
 * <p>把界面上的原始输入收敛成 {@link ItemQuery}，集中处理"空串转 null、价格格式、
 * 成色范围、页码重置、每页条数上限"这些易漏点，使面板本身只负责摆放控件。</p>
 *
 * <p>本类不访问数据库、不依赖 Swing，可在无界面环境下单元测试。</p>
 */
public final class SearchCriteria {

    /** 每页条数上限，与服务端分页上限保持一致。 */
    public static final int MAX_PAGE_SIZE = 100;

    private String keyword = "";
    private Integer categoryId;
    private String minPriceText = "";
    private String maxPriceText = "";
    private Integer conditionMin;
    private String tradeType;
    private String sortBy = "LATEST";
    private int pageNo = 1;
    private int pageSize = 10;

    /**
     * 转换为服务层查询对象。
     *
     * @return 查询对象
     * @throws ValidationException 价格格式非法、价格区间倒置、成色越界时抛出
     */
    public ItemQuery toQuery() {
        ItemQuery query = new ItemQuery();
        String keywordText = trimToNull(keyword);
        query.setKeyword(keywordText);
        query.setCategoryId(categoryId);

        BigDecimal min = parsePrice(minPriceText, "最低价格");
        BigDecimal max = parsePrice(maxPriceText, "最高价格");
        if (min != null && max != null && min.compareTo(max) > 0) {
            throw ValidationException.ofCode("VAL-002", "最低价格不能大于最高价格");
        }
        query.setMinPrice(min);
        query.setMaxPrice(max);

        if (conditionMin != null && (conditionMin < 1 || conditionMin > 10)) {
            throw ValidationException.ofCode("VAL-003", "成色范围只能是 1–10 成新");
        }
        query.setConditionMin(conditionMin);
        query.setTradeType(trimToNull(tradeType));
        query.setSortBy(sortBy == null || sortBy.isBlank() ? "LATEST" : sortBy.trim());
        // 公开检索由 Service 固定为 ON_SALE 视角，界面不传 status。
        query.setStatus(null);
        query.setPageNo(pageNo < 1 ? 1 : pageNo);
        query.setPageSize(pageSize <= 0 ? 10 : Math.min(pageSize, MAX_PAGE_SIZE));
        return query;
    }

    private static BigDecimal parsePrice(String text, String fieldName) {
        String value = trimToNull(text);
        if (value == null) {
            return null;
        }
        BigDecimal parsed;
        try {
            parsed = new BigDecimal(value);
        } catch (NumberFormatException ex) {
            throw ValidationException.ofCode("VAL-004", fieldName + "格式不正确：" + value);
        }
        if (parsed.signum() < 0) {
            throw ValidationException.ofCode("VAL-005", fieldName + "不能为负数");
        }
        return parsed;
    }

    private static String trimToNull(String text) {
        if (text == null) {
            return null;
        }
        String trimmed = text.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    /** 回到第一页（筛选条件变化或重新检索时调用）。 */
    public void resetPage() {
        this.pageNo = 1;
    }

    public String getKeyword() {
        return keyword;
    }

    public void setKeyword(String keyword) {
        this.keyword = keyword;
    }

    public Integer getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(Integer categoryId) {
        this.categoryId = categoryId;
    }

    public String getMinPriceText() {
        return minPriceText;
    }

    public void setMinPriceText(String minPriceText) {
        this.minPriceText = minPriceText;
    }

    public String getMaxPriceText() {
        return maxPriceText;
    }

    public void setMaxPriceText(String maxPriceText) {
        this.maxPriceText = maxPriceText;
    }

    public Integer getConditionMin() {
        return conditionMin;
    }

    public void setConditionMin(Integer conditionMin) {
        this.conditionMin = conditionMin;
    }

    public String getTradeType() {
        return tradeType;
    }

    public void setTradeType(String tradeType) {
        this.tradeType = tradeType;
    }

    public String getSortBy() {
        return sortBy;
    }

    public void setSortBy(String sortBy) {
        this.sortBy = sortBy;
    }

    public int getPageNo() {
        return pageNo;
    }

    public void setPageNo(int pageNo) {
        this.pageNo = pageNo;
    }

    public int getPageSize() {
        return pageSize;
    }

    public void setPageSize(int pageSize) {
        this.pageSize = pageSize;
    }
}
