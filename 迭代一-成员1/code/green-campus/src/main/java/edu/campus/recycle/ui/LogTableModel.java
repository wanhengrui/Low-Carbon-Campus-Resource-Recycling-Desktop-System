package edu.campus.recycle.ui;

import edu.campus.recycle.entity.OperationLog;

import javax.swing.table.AbstractTableModel;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 操作日志表格模型（迭代三成员3新增，PR-C）。
 */
public class LogTableModel extends AbstractTableModel {

    private static final String[] COLUMNS = {"时间", "操作人", "操作", "对象", "详情"};

    private List<OperationLog> logs = Collections.emptyList();

    public void setLogs(List<OperationLog> logs) {
        this.logs = logs == null ? Collections.emptyList() : new ArrayList<>(logs);
        fireTableDataChanged();
    }

    @Override
    public int getRowCount() {
        return logs.size();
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
    public Object getValueAt(int rowIndex, int columnIndex) {
        OperationLog log = logs.get(rowIndex);
        switch (columnIndex) {
            case 0:
                return DisplayFormats.dateTime(log.getCreatedAt());
            case 1:
                return log.getOperatorId() == null ? "-" : "#" + log.getOperatorId();
            case 2:
                return log.getOperation() == null ? "-" : log.getOperation();
            case 3:
                return (log.getTargetType() == null ? "-" : log.getTargetType())
                        + (log.getTargetId() == null ? "" : "#" + log.getTargetId());
            default:
                return log.getDetail() == null ? "" : log.getDetail();
        }
    }
}
