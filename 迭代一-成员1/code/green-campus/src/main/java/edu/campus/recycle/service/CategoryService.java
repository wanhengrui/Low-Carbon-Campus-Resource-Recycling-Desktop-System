package edu.campus.recycle.service;

import edu.campus.recycle.entity.Category;

import java.util.List;

/**
 * 分类只读服务（迭代三新增，供检索筛选与发布下拉使用）。
 *
 * <p>分类的增删改仍由 {@link AdminService} 负责；本接口只暴露启用分类的读取，
 * 避免界面直接依赖 {@code CategoryDao}。</p>
 */
public interface CategoryService {

    /**
     * 查询全部启用分类，按 {@code sort_order} 升序。
     *
     * @return 启用分类列表，可能为空但不为 {@code null}
     */
    List<Category> listEnabled();

    /**
     * 查询全部分类（含停用），供管理员分类维护使用。
     *
     * @return 分类列表，可能为空但不为 {@code null}
     */
    List<Category> listAll();
}
