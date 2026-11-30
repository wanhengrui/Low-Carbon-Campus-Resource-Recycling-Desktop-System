package edu.campus.recycle.service.impl;

import edu.campus.recycle.dao.CategoryDao;
import edu.campus.recycle.entity.Category;
import edu.campus.recycle.service.CategoryService;

import java.util.List;
import java.util.Objects;

/**
 * 分类只读服务实现：直接委托 {@link CategoryDao#findEnabled()}，不引入业务规则。
 */
public class CategoryServiceImpl implements CategoryService {

    private final CategoryDao categoryDao;

    public CategoryServiceImpl(CategoryDao categoryDao) {
        this.categoryDao = Objects.requireNonNull(categoryDao, "categoryDao");
    }

    @Override
    public List<Category> listEnabled() {
        return categoryDao.findEnabled();
    }

    @Override
    public List<Category> listAll() {
        return categoryDao.findAll();
    }
}
