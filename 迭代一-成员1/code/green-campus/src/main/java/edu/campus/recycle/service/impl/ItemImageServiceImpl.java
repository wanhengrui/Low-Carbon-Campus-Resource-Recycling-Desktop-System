package edu.campus.recycle.service.impl;

import edu.campus.recycle.dao.ItemImageDao;
import edu.campus.recycle.entity.ItemImage;
import edu.campus.recycle.service.ItemImageService;

import java.util.List;
import java.util.Objects;

/**
 * 物品图片只读服务实现：直接委托 {@link ItemImageDao#findByItemId(int)}，不含业务规则。
 */
public class ItemImageServiceImpl implements ItemImageService {

    private final ItemImageDao itemImageDao;

    public ItemImageServiceImpl(ItemImageDao itemImageDao) {
        this.itemImageDao = Objects.requireNonNull(itemImageDao, "itemImageDao");
    }

    @Override
    public List<ItemImage> listByItem(int itemId) {
        return itemImageDao.findByItemId(itemId);
    }
}
