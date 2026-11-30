package edu.campus.recycle.ui;

import edu.campus.recycle.entity.User;

import javax.swing.table.AbstractTableModel;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 用户列表表格模型（迭代三成员3新增，PR-C）。
 */
public class UserTableModel extends AbstractTableModel {

    private static final String[] COLUMNS = {
            "用户名", "姓名", "学号", "角色", "信用分", "状态", "注册时间"
    };

    private List<User> users = Collections.emptyList();

    public void setUsers(List<User> users) {
        this.users = users == null ? Collections.emptyList() : new ArrayList<>(users);
        fireTableDataChanged();
    }

    public User getUserAt(int rowIndex) {
        if (rowIndex < 0 || rowIndex >= users.size()) {
            return null;
        }
        return users.get(rowIndex);
    }

    @Override
    public int getRowCount() {
        return users.size();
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
        return columnIndex == 4 ? Integer.class : String.class;
    }

    @Override
    public Object getValueAt(int rowIndex, int columnIndex) {
        User user = users.get(rowIndex);
        switch (columnIndex) {
            case 0:
                return user.getUsername() == null ? "-" : user.getUsername();
            case 1:
                return user.getRealName() == null ? "-" : user.getRealName();
            case 2:
                return user.getStudentNo() == null ? "-" : user.getStudentNo();
            case 3:
                return DisplayFormats.role(user.getRole());
            case 4:
                return user.getCreditScore() == null ? 0 : user.getCreditScore();
            case 5:
                return DisplayFormats.userStatus(user.getStatus());
            default:
                return DisplayFormats.dateTime(user.getCreatedAt());
        }
    }
}
