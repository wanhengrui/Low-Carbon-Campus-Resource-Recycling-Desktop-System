package edu.campus.recycle.service;

import edu.campus.recycle.entity.ItemImage;

import java.util.List;

/**
 * 物品图片只读服务（迭代三成员3新增，PR #4）。
 *
 * <p>图片的写入口仍在 {@code ItemService.publish}；本接口只负责按物品读取已存路径，
 * 供界面预览使用，避免 UI 直接依赖 {@code ItemImageDao}。</p>
 */
public interface ItemImageService {

    /**
     * 查询某物品的全部图片，按 {@code sort_order} 升序。
     *
     * @param itemId 物品 ID
     * @return 图片列表，可能为空但不为 {@code null}
     */
    List<ItemImage> listByItem(int itemId);
}
