package edu.campus.recycle.ui;

/**
 * 分类下拉项（迭代三成员3新增）。
 *
 * @param id   分类 ID，{@code null} 表示"全部分类"
 * @param name 展示名称
 */
public record CategoryOption(Integer id, String name) {

    @Override
    public String toString() {
        return name;
    }
}
