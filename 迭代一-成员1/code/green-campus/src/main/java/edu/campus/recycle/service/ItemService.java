package edu.campus.recycle.service;

import edu.campus.recycle.dto.ItemQuery;
import edu.campus.recycle.dto.PageResult;
import edu.campus.recycle.entity.Item;
import edu.campus.recycle.exception.BusinessRuleException;
import edu.campus.recycle.exception.EntityNotFoundException;
import edu.campus.recycle.exception.PermissionDeniedException;
import edu.campus.recycle.exception.ValidationException;

import java.util.List;

/**
 * 物品服务：发布（含图片，同一事务）、修改、下架、检索、详情、审核。
 *
 * <p>方法签名逐字对齐《共享契约-实体与接口基线》第 6 节。</p>
 *
 * <p><b>两个视角</b>（第 4 轮收口）：</p>
 * <ul>
 *   <li><b>公开视角</b>：{@link #search(ItemQuery)} 与 {@link #detail(int)} 只暴露
 *       {@code ON_SALE} 物品，任何非在售状态都不得经由公开接口泄漏；公开检索若显式传入
 *       非 {@code ON_SALE} 的 {@code status}，按参数非法拒绝（{@code VAL-001}）。</li>
 *   <li><b>带身份视角</b>：{@link #searchForViewer(ItemQuery, int)} 与
 *       {@link #detailForViewer(int, int)} 要求调用者身份明确（{@code viewerId}，且账号必须
 *       {@code ACTIVE}）：普通用户只能查看<b>本人</b>发布的任意状态物品；管理员可查看任意
 *       发布者、任意状态的物品。</li>
 * </ul>
 *
 * <p><b>分页约定</b>：所有列表入口对 {@code pageNo}/{@code pageSize} 做规范化
 * （{@code pageNo ∈ [1, 50]}、{@code pageSize ∈ [1, 100]}，{@code pageSize ≤ 0} 取默认 10），
 * 规范化只作用于内部副本，<b>不修改调用方传入的 {@link ItemQuery}</b>。</p>
 */
public interface ItemService {

    /**
     * 发布物品并批量保存图片（BR-04 信用分门槛、BR-12 图片规则）。
     *
     * @param item       物品实体（ownerId/categoryId/title 必填）
     * @param imagePaths 图片相对路径列表，可为空
     * @return 已回填主键的物品
     */
    Item publish(Item item, List<String> imagePaths) throws ValidationException, BusinessRuleException;

    void updateItem(Item item, int operatorId) throws PermissionDeniedException, EntityNotFoundException;

    void offShelf(int itemId, int operatorId) throws PermissionDeniedException;

    /**
     * 公开检索：仅返回 {@code ON_SALE}（在售）物品。
     *
     * <p>调用方传入的 {@code status} 为空时按 {@code ON_SALE} 处理；传入非 {@code ON_SALE}
     * 状态时按参数非法拒绝（{@code VAL-001}），既不泄漏待审核/下架等私有状态，也不静默
     * 改写语义。查看本人或其它状态请使用 {@link #searchForViewer(ItemQuery, int)}。</p>
     *
     * @param query 检索条件，可为 {@code null}
     * @return 当前页结果
     */
    PageResult<Item> search(ItemQuery query);

    /**
     * 公开详情：仅当物品为 {@code ON_SALE} 时可见，否则视为不存在（{@code NF-011}）。
     *
     * @param itemId 物品ID
     * @return 物品
     * @throws EntityNotFoundException 物品不存在或当前不对外公开
     */
    Item detail(int itemId) throws EntityNotFoundException;

    /**
     * 带身份的检索（本人/管理员视角）。
     *
     * <p>普通用户：只能检索本人发布的物品，可指定任意状态；若显式指定他人
     * {@code ownerId} 则拒绝（{@code PERM-001}）。管理员：可指定任意 {@code ownerId} 或不指定
     * （全量），可指定任意状态。状态为空时由 DAO 全状态检索在数据库内统一排序与分页
     * （不在内存中聚合，也不限制页码深度）；{@code pageSize} 规范化到 1–100。</p>
     *
     * @param query    检索条件，可为 {@code null}
     * @param viewerId 调用者ID，必须存在且状态为 {@code ACTIVE}
     * @return 当前页结果
     * @throws PermissionDeniedException 调用者不存在/非 ACTIVE，或普通用户越权指定他人资源
     */
    PageResult<Item> searchForViewer(ItemQuery query, int viewerId) throws PermissionDeniedException;

    /**
     * 带身份的详情。
     *
     * <p>管理员可查看任意物品；物品发布者可查看本人发布的任意状态物品；其余用户仅可查看
     * {@code ON_SALE} 物品，其余情况一律视为不存在（{@code NF-011}），不泄漏私有状态。</p>
     *
     * @param itemId   物品ID
     * @param viewerId 调用者ID，必须存在且状态为 {@code ACTIVE}
     * @return 物品
     * @throws EntityNotFoundException   物品不存在或对当前调用者不可见
     * @throws PermissionDeniedException 调用者不存在或非 ACTIVE
     */
    Item detailForViewer(int itemId, int viewerId) throws EntityNotFoundException, PermissionDeniedException;

    void audit(int operatorId, int itemId, boolean pass, String remark) throws PermissionDeniedException;
}
