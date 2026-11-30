package edu.campus.recycle.ui;

import edu.campus.recycle.entity.Item;
import edu.campus.recycle.exception.ValidationException;
import edu.campus.recycle.util.Validator;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * 发布/修改物品表单（迭代三成员3新增）。
 *
 * <p>把界面输入收敛为 {@link Item}，在提交前做与 Service 同口径的快速校验，
 * 让用户在点提交时立刻看到问题，而不是等一次数据库往返。真正的唯一性、权限、
 * 状态规则仍由 Service 负责。</p>
 */
public final class PublishForm {

    private String title = "";
    private Integer categoryId;
    private String tradeType = "SELL";
    private String priceText = "";
    private String originalPriceText = "";
    private Integer conditionLevel = 9;
    private String tags = "";
    private String description = "";

    public PublishForm() {
    }

    /**
     * 用已有物品填充表单（修改模式）。
     *
     * @param item 已有物品
     * @return 表单
     */
    public static PublishForm from(Item item) {
        PublishForm form = new PublishForm();
        if (item == null) {
            return form;
        }
        form.title = item.getTitle() == null ? "" : item.getTitle();
        form.categoryId = item.getCategoryId();
        form.tradeType = item.getTradeType() == null ? "SELL" : item.getTradeType();
        form.priceText = item.getPrice() == null ? "" : item.getPrice().stripTrailingZeros().toPlainString();
        form.originalPriceText = item.getOriginalPrice() == null ? ""
                : item.getOriginalPrice().stripTrailingZeros().toPlainString();
        form.conditionLevel = item.getConditionLevel() == null ? 9 : item.getConditionLevel();
        form.tags = item.getTags() == null ? "" : item.getTags();
        form.description = item.getDescription() == null ? "" : item.getDescription();
        return form;
    }

    /**
     * 生成待提交的物品对象。
     *
     * @return 物品（未设置 id/owner/status，由调用方或 Service 补齐）
     * @throws ValidationException 标题、分类、价格、成色、标签或描述不合法
     */
    public Item toItem() {
        String trimmedTitle = title == null ? "" : title.trim();
        if (trimmedTitle.length() < Validator.TITLE_MIN || trimmedTitle.length() > Validator.TITLE_MAX) {
            throw invalid("标题长度必须为 2–50 字");
        }
        if (categoryId == null) {
            throw invalid("请选择物品分类");
        }
        String type = normalizeTradeType(tradeType);
        BigDecimal price = parseMoney(priceText, "价格");
        BigDecimal originalPrice = parseMoney(originalPriceText, "原价");
        if ("FREE".equals(type) && price.signum() != 0) {
            throw invalid("赠送物品的价格必须为 0 元");
        }
        if (conditionLevel == null || conditionLevel < 1 || conditionLevel > 10) {
            throw invalid("成色必须在 1–10 成新之间");
        }
        String normalizedTags = normalizeTags(tags);
        String desc = description == null ? "" : description.trim();
        if (desc.length() > Validator.DESCRIPTION_MAX) {
            throw invalid("物品描述不能超过 " + Validator.DESCRIPTION_MAX + " 字");
        }

        Item item = new Item();
        item.setTitle(trimmedTitle);
        item.setCategoryId(categoryId);
        item.setTradeType(type);
        item.setPrice(price);
        item.setOriginalPrice(originalPrice);
        item.setConditionLevel(conditionLevel);
        item.setTags(normalizedTags);
        item.setDescription(desc);
        return item;
    }

    private static String normalizeTradeType(String value) {
        String type = value == null || value.isBlank() ? "SELL" : value.trim().toUpperCase(Locale.ROOT);
        if (!"SELL".equals(type) && !"EXCHANGE".equals(type) && !"FREE".equals(type)) {
            throw invalid("交易方式无效");
        }
        return type;
    }

    private static BigDecimal parseMoney(String text, String field) {
        String value = text == null ? "" : text.trim();
        if (value.isEmpty()) {
            return BigDecimal.ZERO;
        }
        BigDecimal parsed;
        try {
            parsed = new BigDecimal(value);
        } catch (NumberFormatException ex) {
            throw invalid(field + "格式不正确：" + value);
        }
        if (parsed.signum() < 0) {
            throw invalid(field + "不能为负数");
        }
        if (parsed.scale() > 2) {
            throw invalid(field + "最多保留两位小数");
        }
        return parsed;
    }

    private static String normalizeTags(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        Set<String> tags = new LinkedHashSet<>();
        for (String part : raw.split("[,，;；\\s]+")) {
            String tag = part.trim();
            if (!tag.isEmpty()) {
                tags.add(tag);
            }
        }
        if (tags.isEmpty()) {
            return null;
        }
        if (tags.size() > 5) {
            throw invalid("物品最多填写 5 个标签");
        }
        List<String> ordered = new ArrayList<>(tags);
        return String.join(",", ordered);
    }

    private static ValidationException invalid(String message) {
        return ValidationException.ofCode("VAL-006", message);
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public Integer getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(Integer categoryId) {
        this.categoryId = categoryId;
    }

    public String getTradeType() {
        return tradeType;
    }

    public void setTradeType(String tradeType) {
        this.tradeType = tradeType;
    }

    public String getPriceText() {
        return priceText;
    }

    public void setPriceText(String priceText) {
        this.priceText = priceText;
    }

    public String getOriginalPriceText() {
        return originalPriceText;
    }

    public void setOriginalPriceText(String originalPriceText) {
        this.originalPriceText = originalPriceText;
    }

    public Integer getConditionLevel() {
        return conditionLevel;
    }

    public void setConditionLevel(Integer conditionLevel) {
        this.conditionLevel = conditionLevel;
    }

    public String getTags() {
        return tags;
    }

    public void setTags(String tags) {
        this.tags = tags;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }
}
