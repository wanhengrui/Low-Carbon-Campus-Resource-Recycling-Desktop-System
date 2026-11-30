package edu.campus.recycle.ui;

import edu.campus.recycle.entity.Item;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * 界面展示格式统一处理（迭代三成员3新增）。
 *
 * <p>只做编码到中文、金额与时间的显示转换，不包含任何业务判断；
 * 未知编码原样返回，避免把脏数据吞掉。</p>
 */
public final class DisplayFormats {

    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private DisplayFormats() {
    }

    /**
     * 交易方式编码转中文。
     *
     * @param code SELL/EXCHANGE/FREE
     * @return 中文名称，未知编码原样返回
     */
    public static String tradeType(String code) {
        if (code == null || code.isBlank()) {
            return "-";
        }
        switch (code.trim().toUpperCase()) {
            case "SELL":
                return "出售";
            case "EXCHANGE":
                return "交换";
            case "FREE":
                return "赠送";
            default:
                return code;
        }
    }

    /**
     * 物品状态编码转中文。
     *
     * @param code DRAFT/PENDING/ON_SALE/LOCKED/SOLD/OFF_SHELF/REJECTED
     * @return 中文名称，未知编码原样返回
     */
    public static String status(String code) {
        if (code == null || code.isBlank()) {
            return "-";
        }
        switch (code.trim().toUpperCase()) {
            case "DRAFT":
                return "草稿";
            case "PENDING":
                return "待审核";
            case "ON_SALE":
                return "在售";
            case "LOCKED":
                return "已锁定";
            case "SOLD":
                return "已成交";
            case "OFF_SHELF":
                return "已下架";
            case "REJECTED":
                return "已驳回";
            default:
                return code;
        }
    }

    /**
     * 成色展示。
     *
     * @param level 1–10，可为 {@code null}
     * @return 例如 {@code "9 成新"}
     */
    public static String condition(Integer level) {
        return level == null ? "-" : level + " 成新";
    }

    /**
     * 金额展示，保留两位小数。
     *
     * @param value 金额，可为 {@code null}
     * @return 例如 {@code "¥1,280.00"}
     */
    public static String money(BigDecimal value) {
        if (value == null) {
            return "-";
        }
        return "¥" + value.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    /**
     * 物品价格展示：赠送/交换按交易方式显示，出售显示金额。
     *
     * @param item 物品，可为 {@code null}
     * @return 展示文本
     */
    public static String price(Item item) {
        if (item == null) {
            return "-";
        }
        String type = item.getTradeType();
        if ("FREE".equalsIgnoreCase(type)) {
            return "免费赠送";
        }
        if ("EXCHANGE".equalsIgnoreCase(type)) {
            return "物品交换";
        }
        return money(item.getPrice());
    }

    /**
     * 时间展示到分钟。
     *
     * @param time 时间，可为 {@code null}
     * @return 例如 {@code "2026-11-30 18:20"}，为空返回 {@code "-"}
     */
    public static String dateTime(LocalDateTime time) {
        return time == null ? "-" : DATE_TIME.format(time);
    }

    /**
     * 用户角色编码转中文。
     *
     * @param code STUDENT/TEACHER/ADMIN
     * @return 中文名称，未知编码原样返回
     */
    public static String role(String code) {
        if (code == null || code.isBlank()) {
            return "-";
        }
        switch (code.trim().toUpperCase()) {
            case "STUDENT":
                return "学生";
            case "TEACHER":
                return "教师";
            case "ADMIN":
                return "管理员";
            default:
                return code;
        }
    }

    /**
     * 用户状态编码转中文。
     *
     * @param code ACTIVE/FROZEN/CANCELLED
     * @return 中文名称，未知编码原样返回
     */
    public static String userStatus(String code) {
        if (code == null || code.isBlank()) {
            return "-";
        }
        switch (code.trim().toUpperCase()) {
            case "ACTIVE":
                return "正常";
            case "FROZEN":
                return "已冻结";
            case "CANCELLED":
                return "已注销";
            default:
                return code;
        }
    }
}
