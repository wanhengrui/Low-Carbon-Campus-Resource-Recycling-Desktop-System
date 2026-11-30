package edu.campus.recycle.ui;

import edu.campus.recycle.entity.Item;
import edu.campus.recycle.exception.ValidationException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * 发布/修改表单测试（迭代三成员3新增）。
 */
class PublishFormTest {

    @Test
    void validFormProducesItem() {
        PublishForm form = form();
        form.setTitle("  二手自行车  ");
        form.setPriceText("120.50");
        form.setOriginalPriceText("399");
        form.setTags("出行, 自行车 ，出行");
        form.setDescription("  九成新，市区自取。  ");

        Item item = form.toItem();

        assertEquals("二手自行车", item.getTitle());
        assertEquals(0, new BigDecimal("120.50").compareTo(item.getPrice()));
        assertEquals(0, new BigDecimal("399").compareTo(item.getOriginalPrice()));
        assertEquals("出行,自行车", item.getTags(), "标签应去空、去重并按逗号归一");
        assertEquals("九成新，市区自取。", item.getDescription());
        assertEquals("SELL", item.getTradeType());
    }

    @Test
    void titleLengthIsChecked() {
        PublishForm form = form();
        form.setTitle("书");

        assertEquals("VAL-006", assertThrows(ValidationException.class, form::toItem).getCode());

        form.setTitle("字".repeat(51));
        assertThrows(ValidationException.class, form::toItem);
    }

    @Test
    void categoryIsRequired() {
        PublishForm form = form();
        form.setCategoryId(null);

        assertEquals("VAL-006", assertThrows(ValidationException.class, form::toItem).getCode());
    }

    @Test
    void freeItemMustHaveZeroPrice() {
        PublishForm form = form();
        form.setTradeType("FREE");
        form.setPriceText("10");

        assertThrows(ValidationException.class, form::toItem);

        form.setPriceText("");
        assertEquals(0, BigDecimal.ZERO.compareTo(form.toItem().getPrice()));
    }

    @Test
    void malformedAndNegativeMoneyIsRejected() {
        PublishForm form = form();
        form.setPriceText("一百");

        assertThrows(ValidationException.class, form::toItem);

        form.setPriceText("-1");
        assertThrows(ValidationException.class, form::toItem);

        form.setPriceText("1.234");
        assertThrows(ValidationException.class, form::toItem);
    }

    @Test
    void conditionMustBeOneToTen() {
        PublishForm form = form();
        form.setConditionLevel(0);
        assertThrows(ValidationException.class, form::toItem);

        form.setConditionLevel(11);
        assertThrows(ValidationException.class, form::toItem);
    }

    @Test
    void tooManyTagsAreRejected() {
        PublishForm form = form();
        form.setTags("a,b,c,d,e,f");

        assertThrows(ValidationException.class, form::toItem);
    }

    @Test
    void longDescriptionIsRejected() {
        PublishForm form = form();
        form.setDescription("字".repeat(501));

        assertThrows(ValidationException.class, form::toItem);
    }

    @Test
    void blankTagsBecomeNull() {
        PublishForm form = form();
        form.setTags("   ");

        assertNull(form.toItem().getTags());
    }

    @Test
    void formRoundTripsExistingItem() {
        Item item = new Item();
        item.setTitle("台灯");
        item.setCategoryId(4);
        item.setTradeType("EXCHANGE");
        item.setPrice(new BigDecimal("0"));
        item.setConditionLevel(8);
        item.setTags("宿舍,照明");
        item.setDescription("暖光");

        PublishForm form = PublishForm.from(item);
        Item rebuilt = form.toItem();

        assertEquals(item.getTitle(), rebuilt.getTitle());
        assertEquals(item.getCategoryId(), rebuilt.getCategoryId());
        assertEquals("EXCHANGE", rebuilt.getTradeType());
        assertEquals(8, rebuilt.getConditionLevel());
        assertEquals("宿舍,照明", rebuilt.getTags());
    }

    private PublishForm form() {
        PublishForm form = new PublishForm();
        form.setTitle("二手教材");
        form.setCategoryId(1);
        form.setTradeType("SELL");
        form.setPriceText("20");
        form.setConditionLevel(8);
        return form;
    }
}
