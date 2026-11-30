package edu.campus.recycle.integration;

import edu.campus.recycle.config.DatabaseInitializer;
import edu.campus.recycle.dto.ItemQuery;
import edu.campus.recycle.entity.Category;
import edu.campus.recycle.entity.Item;
import edu.campus.recycle.entity.TradeFlow;
import edu.campus.recycle.entity.User;
import edu.campus.recycle.exception.DuplicateEntityException;
import edu.campus.recycle.exception.EntityNotFoundException;
import edu.campus.recycle.exception.PermissionDeniedException;
import edu.campus.recycle.exception.ValidationException;
import edu.campus.recycle.support.TestDatabase;
import edu.campus.recycle.util.DaoFactory;
import edu.campus.recycle.util.ServiceFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.api.parallel.Isolated;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 第 4 轮收口回归：公开/本人/管理员三个视角的物品可见性、分页规范化无副作用、
 * 以及重复评价（{@code DUP-003}）与分类重名（{@code DUP-004}）的错误码。
 */
@Isolated
class ItemAccessControlTest {

    private final ServiceFactory services = ServiceFactory.getInstance();
    private final DaoFactory dao = DaoFactory.getInstance();

    @TempDir
    Path temp;

    private TestDatabase database;
    private int seller;
    private int buyer;
    private int admin;
    private int categoryId;

    @BeforeEach
    void setUp() {
        database = new TestDatabase(temp);
        seller = register("acl_seller", "20261101").getId();
        buyer = register("acl_buyer", "20261102").getId();
        User adminAccount = register("acl_admin", "20261103");
        adminAccount.setRole("ADMIN");
        dao.getUserDao().update(adminAccount);
        admin = adminAccount.getId();

        Category category = new Category(null, "教材书籍", null, 0, true, LocalDateTime.now());
        dao.getCategoryDao().insert(category);
        categoryId = category.getId();
    }

    @AfterEach
    void tearDown() {
        if (database != null) {
            database.close();
        }
    }

    @Test
    void auditLogsRequireAnActiveAdminIdentity() {
        var service = services.getAdminService();
        assertThrows(PermissionDeniedException.class, () -> service.recentLogs(10));
        assertThrows(PermissionDeniedException.class, () -> service.recentLogs(seller, 10));
        org.junit.jupiter.api.Assertions.assertNotNull(service.recentLogs(admin, 10));
        User frozen = dao.getUserDao().findById(admin).orElseThrow();
        frozen.setStatus("FROZEN");
        dao.getUserDao().update(frozen);
        assertThrows(PermissionDeniedException.class, () -> service.recentLogs(admin, 10));
    }

    @Test
    void publicSearchAndDetailOnlyExposeOnSaleItems() {
        Item onSale = auditPass(publishItem());
        Item pending = publishItem();

        ItemQuery keyword = keywordQuery();
        var result = services.getItemService().search(keyword);
        assertEquals(1, result.getTotal());
        assertEquals(List.of(onSale.getId()), ids(result.getRecords()));

        ItemQuery asksPending = keywordQuery();
        asksPending.setStatus("PENDING");
        assertEquals("VAL-001", assertThrows(ValidationException.class,
                () -> services.getItemService().search(asksPending)).getCode());

        ItemQuery asksOnSale = keywordQuery();
        asksOnSale.setStatus("ON_SALE");
        assertEquals(1, services.getItemService().search(asksOnSale).getTotal());

        assertEquals("NF-011", assertThrows(EntityNotFoundException.class,
                () -> services.getItemService().detail(pending.getId())).getCode());
        assertEquals(onSale.getId(), services.getItemService().detail(onSale.getId()).getId());
    }

    @Test
    void normalUserSeesOnlyOwnItemsButAdminSeesEverything() {
        Item pending = publishItem();
        Item sold = sellOut();

        // 本人视角：自己的待审核/已成交物品都可见
        var mine = services.getItemService().searchForViewer(keywordQuery(), seller);
        assertEquals(2, mine.getTotal());
        assertTrue(mine.getRecords().stream().anyMatch(item -> item.getId().equals(pending.getId())));

        // 普通用户检索他人 ownerId 被拒绝
        ItemQuery othersOwner = keywordQuery();
        othersOwner.setOwnerId(seller);
        assertEquals("PERM-001", assertThrows(PermissionDeniedException.class,
                () -> services.getItemService().searchForViewer(othersOwner, buyer)).getCode());

        // 普通用户默认只看自己：买家看不到卖家的物品
        assertEquals(0, services.getItemService().searchForViewer(keywordQuery(), buyer).getTotal());

        // 详情：发布者可见任意状态，旁观者仅 ON_SALE，管理员可见全部
        assertEquals(pending.getId(),
                services.getItemService().detailForViewer(pending.getId(), seller).getId());
        assertEquals("NF-011", assertThrows(EntityNotFoundException.class,
                () -> services.getItemService().detailForViewer(pending.getId(), buyer)).getCode());
        assertEquals(sold.getId(),
                services.getItemService().detailForViewer(sold.getId(), admin).getId());
    }

    @Test
    void adminViewRequiresActiveAccount() {
        publishItem();
        ItemQuery pending = keywordQuery();
        pending.setStatus("PENDING");
        assertEquals(1, services.getItemService().searchForViewer(pending, admin).getTotal());

        // 管理员账号被置为 FROZEN 后不得再执行带身份检索/管理操作（需 ACTIVE）
        dao.getUserDao().updateStatus(admin, "FROZEN");
        assertEquals("PERM-001", assertThrows(PermissionDeniedException.class,
                () -> services.getItemService().searchForViewer(pending, admin)).getCode());
        assertEquals("PERM-001", assertThrows(PermissionDeniedException.class,
                () -> services.getAdminService().addCategory(admin, "数码电子", null)).getCode());
    }

    @Test
    void pageParametersAreNormalizedWithoutMutatingCallerQuery() {
        for (int i = 0; i < 3; i++) {
            auditPass(publishItem());
        }
        ItemQuery query = keywordQuery();
        query.setPageSize(0);
        query.setPageNo(-3);
        var normalized = services.getItemService().search(query);
        assertEquals(1, normalized.getPageNo());
        assertEquals(10, normalized.getPageSize());
        // 入参不被改写（无副作用）
        assertEquals(0, query.getPageSize());
        assertEquals(-3, query.getPageNo());

        ItemQuery tooLarge = keywordQuery();
        tooLarge.setPageSize(1000);
        tooLarge.setPageNo(999);
        var clamped = services.getItemService().search(tooLarge);
        assertEquals(100, clamped.getPageSize());
        // 页码不设上限（保留 long 偏移量支持深分页）
        assertEquals(999, clamped.getPageNo());
        assertEquals(1000, tooLarge.getPageSize());
        assertEquals(999, tooLarge.getPageNo());

        ItemQuery viewerQuery = keywordQuery();
        viewerQuery.setPageSize(2);
        var firstPage = services.getItemService().searchForViewer(viewerQuery, seller);
        assertEquals(2, firstPage.getPageSize());
        assertEquals(2, firstPage.getTotalPages());
        assertEquals(3, firstPage.getTotal());
        assertEquals(2, viewerQuery.getPageSize());
    }

    @Test
    void crossStatusPaginationAndSortingStayConsistent() {
        Item pending = publishItem();
        Item onSale = auditPass(publishItem());
        Item offShelf = auditPass(publishItem());
        services.getItemService().offShelf(offShelf.getId(), seller);
        Item rejected = publishItem();
        services.getItemService().audit(admin, rejected.getId(), false, "图片不合规");

        // 状态为空 → DAO 全状态检索：跨 PENDING/ON_SALE/OFF_SHELF/REJECTED 统一排序分页
        ItemQuery probe = keywordQuery();
        probe.setPageSize(2);
        probe.setSortBy("LATEST");
        var firstPage = services.getItemService().searchForViewer(probe, seller);
        assertEquals(4, firstPage.getTotal());
        assertEquals(2, firstPage.getTotalPages());
        List<Integer> collected = new ArrayList<>(ids(firstPage.getRecords()));

        for (int page = 2; page <= firstPage.getTotalPages(); page++) {
            ItemQuery next = keywordQuery();
            next.setPageSize(2);
            next.setSortBy("LATEST");
            next.setPageNo(page);
            var part = services.getItemService().searchForViewer(next, seller);
            // 各页 total 一致，且与页深无关
            assertEquals(4, part.getTotal());
            collected.addAll(ids(part.getRecords()));
        }
        assertEquals(4, collected.size());
        assertEquals(4, collected.stream().distinct().count(), "跨状态分页不得重复或漏行：" + collected);
        assertTrue(collected.containsAll(List.of(pending.getId(), onSale.getId(), offShelf.getId(), rejected.getId())));

        // 以单页全量（pageSize=100）为基准：逐页拼接后的顺序必须与数据库统一排序完全一致，
        // 即分页不改变跨状态排序（不按状态分组、不重排），与具体排序策略实现无关。
        ItemQuery oneShotQuery = keywordQuery();
        oneShotQuery.setPageSize(100);
        oneShotQuery.setSortBy("LATEST");
        List<Integer> expectedOrder = ids(services.getItemService()
                .searchForViewer(oneShotQuery, seller).getRecords());
        assertEquals(expectedOrder, collected, "逐页结果拼接应与单页全量顺序一致：" + collected);

        // 深页码不截断、不因页码大而漏行：超界页返回空页但 total 仍精确
        ItemQuery deep = keywordQuery();
        deep.setPageSize(100);
        deep.setPageNo(999);
        var beyond = services.getItemService().searchForViewer(deep, seller);
        assertTrue(beyond.getRecords().isEmpty());
        assertEquals(999, beyond.getPageNo());
        assertEquals(4, beyond.getTotal());

        // 单状态入口仍走原有 search/count，与全状态结果一致
        ItemQuery pendingOnly = keywordQuery();
        pendingOnly.setStatus("PENDING");
        var pendingPage = services.getItemService().searchForViewer(pendingOnly, seller);
        assertEquals(List.of(pending.getId()), ids(pendingPage.getRecords()));
    }

    @Test
    void duplicateReviewUsesDup003Code() {
        Item item = auditPass(publishItem());
        TradeFlow flow = services.getTradeService().apply(item.getId(), buyer, "希望流转");
        services.getTradeService().agree(flow.getId(), seller);
        services.getTradeService().confirm(flow.getId(), buyer);

        services.getReviewService().review(flow.getId(), seller, 5, "很好");
        var error = assertThrows(DuplicateEntityException.class,
                () -> services.getReviewService().review(flow.getId(), seller, 4, "再次评价"));
        assertEquals("DUP-003", error.getCode());
    }

    @Test
    void duplicateCategoryUsesDup004Code() {
        services.getAdminService().addCategory(admin, "数码电子", null);
        var error = assertThrows(DuplicateEntityException.class,
                () -> services.getAdminService().addCategory(admin, "数码电子", null));
        assertEquals("DUP-004", error.getCode());
        assertFalse(dao.getCategoryDao().findAll().isEmpty());
    }

    // ------------------------------------------------------------------ 辅助方法

    private User register(String username, String studentNumber) {
        return services.getUserService().register(username, "LocalTest123", "测试用户",
                studentNumber, null, null, null);
    }

    private Item item() {
        Item item = new Item();
        item.setOwnerId(seller);
        item.setCategoryId(categoryId);
        item.setTitle("权限测试教材");
        item.setDescription("九成新");
        item.setTradeType("SELL");
        item.setPrice(new BigDecimal("20.00"));
        item.setConditionLevel(9);
        return item;
    }

    private Item publishItem() {
        return services.getItemService().publish(item(), List.of());
    }

    private Item auditPass(Item item) {
        services.getItemService().audit(admin, item.getId(), true, "测试审核");
        return dao.getItemDao().findById(item.getId()).orElseThrow();
    }

    /** 走完申请→同意→确认，得到一件 SOLD 物品。 */
    private Item sellOut() {
        Item item = auditPass(publishItem());
        TradeFlow flow = services.getTradeService().apply(item.getId(), buyer, "希望流转");
        services.getTradeService().agree(flow.getId(), seller);
        services.getTradeService().confirm(flow.getId(), buyer);
        return dao.getItemDao().findById(item.getId()).orElseThrow();
    }

    private ItemQuery keywordQuery() {
        ItemQuery query = new ItemQuery();
        query.setKeyword("权限测试");
        return query;
    }

    private List<Integer> ids(List<Item> items) {
        return items.stream().map(Item::getId).toList();
    }
}
