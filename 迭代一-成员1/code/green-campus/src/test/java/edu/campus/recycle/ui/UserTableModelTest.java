package edu.campus.recycle.ui;

import edu.campus.recycle.entity.User;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * 用户表格模型测试（迭代三成员3新增，PR-C）。
 */
class UserTableModelTest {

    @Test
    void columnsCoverAccountBasics() {
        UserTableModel model = new UserTableModel();

        assertEquals(7, model.getColumnCount());
        assertEquals("用户名", model.getColumnName(0));
        assertEquals("状态", model.getColumnName(5));
    }

    @Test
    void cellsMapUserFields() {
        UserTableModel model = new UserTableModel();
        model.setUsers(List.of(user()));

        assertEquals("zhangsan", model.getValueAt(0, 0));
        assertEquals("张三", model.getValueAt(0, 1));
        assertEquals("2023001", model.getValueAt(0, 2));
        assertEquals("学生", model.getValueAt(0, 3));
        assertEquals(105, model.getValueAt(0, 4));
        assertEquals("正常", model.getValueAt(0, 5));
        assertEquals("2026-09-01 09:00", model.getValueAt(0, 6));
    }

    @Test
    void nullFieldsRenderAsDashOrZero() {
        UserTableModel model = new UserTableModel();
        User user = new User();
        user.setId(2);
        model.setUsers(List.of(user));

        assertEquals("-", model.getValueAt(0, 0));
        assertEquals("-", model.getValueAt(0, 3));
        assertEquals(0, model.getValueAt(0, 4));
        assertEquals("-", model.getValueAt(0, 6));
    }

    @Test
    void frozenUserIsShownAsFrozen() {
        UserTableModel model = new UserTableModel();
        User user = user();
        user.setStatus("FROZEN");
        model.setUsers(List.of(user));

        assertEquals("已冻结", model.getValueAt(0, 5));
    }

    @Test
    void outOfRangeRowReturnsNull() {
        UserTableModel model = new UserTableModel();
        model.setUsers(List.of(user()));

        assertNull(model.getUserAt(-1));
        assertNull(model.getUserAt(1));
    }

    private User user() {
        User user = new User();
        user.setId(3);
        user.setUsername("zhangsan");
        user.setRealName("张三");
        user.setStudentNo("2023001");
        user.setRole("STUDENT");
        user.setCreditScore(105);
        user.setStatus("ACTIVE");
        user.setCreatedAt(LocalDateTime.of(2026, 9, 1, 9, 0));
        return user;
    }
}
