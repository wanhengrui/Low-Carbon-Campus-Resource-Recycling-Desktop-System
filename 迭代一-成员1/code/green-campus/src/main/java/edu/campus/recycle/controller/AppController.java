package edu.campus.recycle.controller;

import edu.campus.recycle.config.DatabaseInitializer;
import edu.campus.recycle.config.DbConfig;
import edu.campus.recycle.dto.ItemQuery;
import edu.campus.recycle.dto.LoginResult;
import edu.campus.recycle.dto.PageResult;
import edu.campus.recycle.dto.StatisticsDTO;
import edu.campus.recycle.entity.Item;
import edu.campus.recycle.entity.ItemImage;
import edu.campus.recycle.entity.Category;
import edu.campus.recycle.entity.TradeFlow;
import edu.campus.recycle.entity.User;
import edu.campus.recycle.service.AdminService;
import edu.campus.recycle.service.CategoryService;
import edu.campus.recycle.service.FavoriteService;
import edu.campus.recycle.service.ItemImageService;
import edu.campus.recycle.service.ItemService;
import edu.campus.recycle.service.ReviewService;
import edu.campus.recycle.service.StatisticService;
import edu.campus.recycle.service.TradeService;
import edu.campus.recycle.service.UserService;
import edu.campus.recycle.util.ServiceFactory;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

/**
 * 应用控制器骨架：位于 UI 与 Service 之间，负责会话状态（当前登录用户）编排。
 *
 * <p>迭代一的 Swing 界面由成员3实现，本类只提供与界面无关的调用入口；
 * 控制器不直接访问 DAO，全部经由 {@link ServiceFactory} 装配的服务接口。</p>
 */
public class AppController {

    private final UserService userService;
    private final ItemService itemService;
    private final FavoriteService favoriteService;
    private final TradeService tradeService;
    private final ReviewService reviewService;
    private final StatisticService statisticService;
    private final CategoryService categoryService;
    private final AdminService adminService;
    private final ItemImageService itemImageService;

    /** 会话代次：登录/注销时自增，界面用它丢弃旧会话的异步回调。 */
    private final AtomicLong sessionToken = new AtomicLong();

    /** 只从控制器会话取得日志查询身份，UI 不传入管理员 ID。 */
    public List<edu.campus.recycle.entity.OperationLog> recentLogs(int limit) {
        if (currentUser == null) throw edu.campus.recycle.exception.PermissionDeniedException.of("请先登录");
        return ServiceFactory.getInstance().getAdminService().recentLogs(currentUser.getId(), limit);
    }

    private User currentUser;

    public AppController() {
        ServiceFactory factory = ServiceFactory.getInstance();
        this.userService = factory.getUserService();
        this.itemService = factory.getItemService();
        this.favoriteService = factory.getFavoriteService();
        this.tradeService = factory.getTradeService();
        this.reviewService = factory.getReviewService();
        this.statisticService = factory.getStatisticService();
        this.categoryService = factory.getCategoryService();
        this.adminService = factory.getAdminService();
        this.itemImageService = factory.getItemImageService();
    }

    /**
     * 初始化数据库（界面启动时调用一次）。
     */
    public void bootstrapDatabase() {
        DbConfig.getInstance().applyToDbUtil();
        DatabaseInitializer.initialize();
    }

    /**
     * 登录并记录会话。
     *
     * @return 登录结果
     */
    public LoginResult login(String username, String rawPassword) {
        this.currentUser = null;
        LoginResult result = userService.login(username, rawPassword);
        this.currentUser = userService.findById(result.getUserId());
        this.sessionToken.incrementAndGet();
        return result;
    }

    /**
     * 退出登录。
     */
    public void logout() {
        this.currentUser = null;
        this.sessionToken.incrementAndGet();
    }

    /**
     * 当前会话代次，界面在发起后台任务时记录，回调时用于丢弃旧会话结果。
     *
     * @return 会话代次
     */
    public long sessionToken() {
        return sessionToken.get();
    }

    /**
     * 判断异步回调是否仍属于当前会话。
     *
     * @param token 发起任务时记录的会话代次
     * @return 仍属于当前会话返回 {@code true}
     */
    public boolean isSessionCurrent(long token) {
        return sessionToken.get() == token;
    }

    public User getCurrentUser() {
        return currentUser;
    }

    public Item publishItem(Item item, List<String> imagePaths) {
        if (currentUser == null) {
            throw new IllegalStateException("请先登录");
        }
        if (item != null) {
            item.setOwnerId(currentUser.getId());
        }
        return itemService.publish(item, imagePaths);
    }

    public PageResult<Item> searchItems(ItemQuery query) {
        return itemService.search(query);
    }

    /**
     * 修改本人发布的物品（迭代三新增，操作者身份取自会话）。
     *
     * @param item 待更新物品，{@code id} 必须存在
     * @return 同一物品对象
     */
    public Item updateItem(Item item) {
        if (currentUser == null) {
            throw new IllegalStateException("请先登录");
        }
        itemService.updateItem(item, currentUser.getId());
        return item;
    }

    /**
     * 下架本人发布的物品（迭代三新增，管理员同样经此入口，权限由服务层判断）。
     *
     * @param itemId 物品 ID
     */
    public void offShelf(int itemId) {
        if (currentUser == null) {
            throw new IllegalStateException("请先登录");
        }
        itemService.offShelf(itemId, currentUser.getId());
    }

    /** 本人/管理员管理列表的身份来自登录会话，UI 不得自行传入 viewerId。 */
    public PageResult<Item> searchManagedItems(ItemQuery query) {
        if (currentUser == null) {
            throw new IllegalStateException("请先登录");
        }
        return itemService.searchForViewer(query, currentUser.getId());
    }

    public Item itemDetail(int itemId) {
        return currentUser == null ? itemService.detail(itemId)
                : itemService.detailForViewer(itemId, currentUser.getId());
    }

    /**
     * 物品图片路径（迭代三 PR #4）。
     *
     * <p>先复用 {@link #itemDetail(int)} 的可见性校验，避免通过图片接口读到
     * 非公开物品的图片；随后返回已落盘的相对路径，由界面决定如何预览。</p>
     *
     * @param itemId 物品 ID
     * @return 图片列表，可能为空
     */
    public List<ItemImage> images(int itemId) {
        itemDetail(itemId);
        return itemImageService.listByItem(itemId);
    }

    public TradeFlow applyTrade(int itemId, String remark) {
        if (currentUser == null) {
            throw new IllegalStateException("请先登录");
        }
        return tradeService.apply(itemId, currentUser.getId(), remark);
    }

    public void confirmTrade(int flowId) {
        if (currentUser == null) {
            throw new IllegalStateException("请先登录");
        }
        tradeService.confirm(flowId, currentUser.getId());
    }

    public boolean toggleFavorite(int itemId) {
        if (currentUser == null) {
            throw new IllegalStateException("请先登录");
        }
        return favoriteService.toggle(currentUser.getId(), itemId);
    }

    /**
     * 当前登录用户的收藏列表（迭代三新增，身份取自会话）。
     *
     * @return 收藏的物品，可能为空列表
     */
    public List<Item> listFavorites() {
        if (currentUser == null) {
            throw new IllegalStateException("请先登录");
        }
        return favoriteService.listByUser(currentUser.getId());
    }

    /**
     * 启用分类列表，供检索筛选项与发布表单使用（迭代三新增，只读）。
     *
     * @return 启用分类，按排序值升序
     */
    public List<Category> categories() {
        return categoryService.listEnabled();
    }

    /**
     * 全部分类（含停用），供管理员分类维护使用（迭代三 PR-C）。
     *
     * @return 分类列表
     */
    public List<Category> allCategories() {
        return categoryService.listAll();
    }

    /**
     * 审核物品（迭代三 PR-C，操作者取会话，管理员身份由服务层校验）。
     *
     * @param itemId 物品 ID
     * @param pass   {@code true} 通过，{@code false} 驳回
     * @param remark 审核说明
     */
    public void auditItem(int itemId, boolean pass, String remark) {
        if (currentUser == null) {
            throw new IllegalStateException("请先登录");
        }
        itemService.audit(currentUser.getId(), itemId, pass, remark);
    }

    /**
     * 按条件查询用户（迭代三 PR-C，仅管理员可用）。
     *
     * @param keyword 用户名/姓名/学号关键词，可为 {@code null}
     * @param role    角色编码，可为 {@code null}
     * @param pageNo  页码
     * @param pageSize 每页条数
     * @return 用户列表
     */
    public List<User> queryUsers(String keyword, String role, int pageNo, int pageSize) {
        if (currentUser == null) {
            throw new IllegalStateException("请先登录");
        }
        return userService.queryUsers(keyword, role, pageNo, pageSize);
    }

    /**
     * 按 ID 批量取展示名（迭代三新增，供管理员列表显示发布者）。
     *
     * <p>取不到的用户回退为 {@code #id}，不因单个用户缺失打断整页渲染。</p>
     *
     * @param ids 用户 ID 集合，可为 {@code null}
     * @return {@code id → 姓名/用户名}，按传入顺序
     */
    public Map<Integer, String> userNames(Collection<Integer> ids) {
        if (currentUser == null) {
            throw new IllegalStateException("请先登录");
        }
        Map<Integer, String> names = new LinkedHashMap<>();
        if (ids == null) {
            return names;
        }
        for (Integer id : ids) {
            if (id == null || names.containsKey(id)) {
                continue;
            }
            try {
                User user = userService.findById(id);
                String display = user.getRealName() == null || user.getRealName().isBlank()
                        ? user.getUsername() : user.getRealName();
                names.put(id, display == null || display.isBlank() ? "#" + id : display);
            } catch (RuntimeException ex) {
                names.put(id, "#" + id);
            }
        }
        return names;
    }

    /**
     * 冻结用户（迭代三 PR-C）。
     *
     * @param userId 目标用户 ID
     */
    public void freezeUser(int userId) {
        if (currentUser == null) {
            throw new IllegalStateException("请先登录");
        }
        userService.freezeUser(currentUser.getId(), userId);
    }

    /**
     * 解冻用户（迭代三 PR-C）。
     *
     * @param userId 目标用户 ID
     */
    public void unfreezeUser(int userId) {
        if (currentUser == null) {
            throw new IllegalStateException("请先登录");
        }
        userService.unfreezeUser(currentUser.getId(), userId);
    }

    /**
     * 新增分类（迭代三 PR-C）。
     *
     * @param name     分类名
     * @param parentId 父分类 ID，{@code null} 表示一级分类
     */
    public void addCategory(String name, Integer parentId) {
        if (currentUser == null) {
            throw new IllegalStateException("请先登录");
        }
        adminService.addCategory(currentUser.getId(), name, parentId);
    }

    /**
     * 启用/停用分类（迭代三 PR-C）。
     *
     * @param categoryId 分类 ID
     * @param enabled    是否启用
     */
    public void toggleCategory(int categoryId, boolean enabled) {
        if (currentUser == null) {
            throw new IllegalStateException("请先登录");
        }
        adminService.toggleCategory(currentUser.getId(), categoryId, enabled);
    }

    public List<StatisticsDTO> statistics() {
        LocalDateTime now = LocalDateTime.now();
        return statisticService.statisticsByCategory(LocalDateTime.of(2000, 1, 1, 0, 0), now);
    }
}
