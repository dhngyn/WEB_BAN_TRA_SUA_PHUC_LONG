package com.phuclong;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.phuclong.dto.OrderItemRequest;
import com.phuclong.dto.OrderRequest;
import com.phuclong.dto.OrderResponse;
import com.phuclong.dto.RecipeForm;
import com.phuclong.dto.StatusUpdateRequest;
import com.phuclong.dto.StockAdjustForm;
import com.phuclong.dto.StockImportForm;
import com.phuclong.entity.InventoryTransaction;
import com.phuclong.entity.InventoryTransactionType;
import com.phuclong.entity.Order;
import com.phuclong.exception.BusinessException;
import com.phuclong.repository.IngredientRepository;
import com.phuclong.repository.InventoryTransactionRepository;
import com.phuclong.repository.OrderDetailRepository;
import com.phuclong.repository.OrderRepository;
import com.phuclong.repository.ProductRecipeRepository;
import com.phuclong.service.InventoryService;
import com.phuclong.service.OrderService;
import com.phuclong.service.RecipeService;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

/**
 * Kiểm thử tồn kho nguyên liệu & công thức pha chế (mục 10.1 kế hoạch) - chạy trên H2, mỗi test tự rollback.
 * Dữ liệu: src/test/resources/data-h2.sql
 *   NL1 Hồng trà 1000g, NL2 Sữa tươi 5000ml, NL3 Trân châu đen 500g (topping 1 = 50g),
 *   NL4 Bột matcha 1000g, NL5 Nguyên liệu hiếm 10g (món 6 cần 8g/ly M).
 *   Món 1: M = 8g trà + 50ml sữa; L = 10g trà + 70ml sữa. Món 3 không có công thức.
 */
@SpringBootTest
@Transactional
class InventoryServiceTest {

    @Autowired
    private OrderService orderService;
    @Autowired
    private InventoryService inventoryService;
    @Autowired
    private RecipeService recipeService;
    @Autowired
    private IngredientRepository ingredientRepository;
    @Autowired
    private InventoryTransactionRepository transactionRepository;
    @Autowired
    private OrderRepository orderRepository;
    @Autowired
    private OrderDetailRepository orderDetailRepository;
    @Autowired
    private ProductRecipeRepository recipeRepository;

    private static OrderRequest request(List<OrderItemRequest> items) {
        return new OrderRequest("Khách test kho", "0912345678", "PICKUP", null, null, items);
    }

    private static StatusUpdateRequest status(String s) {
        return new StatusUpdateRequest(s, null, null, null, null, null);
    }

    private BigDecimal stock(int ingredientId) {
        return ingredientRepository.findById(ingredientId).orElseThrow().getStockQuantity();
    }

    private Long confirmedOrder(List<OrderItemRequest> items) {
        Long id = orderService.createOrder(request(items), null).orderId();
        orderService.updateStatus(id, status("CONFIRMED"), "staff");
        return id;
    }

    @Test
    @DisplayName("KHO01 - Chuyển sang Đang pha chế: trừ kho đúng công thức theo size + topping, ghi phiếu xuất")
    void deductOnPreparing() {
        // 2 ly món 1 size L + topping trân châu đen; 1 ly món 1 size M
        Long id = confirmedOrder(List.of(
                new OrderItemRequest(1, 2, 2, null, null, List.of(1)),
                new OrderItemRequest(1, 1, 1, null, null, List.of())));
        // Xác nhận đơn KHÔNG trừ kho
        assertThat(stock(1)).isEqualByComparingTo("1000");

        OrderResponse r = orderService.updateStatus(id, status("PREPARING"), "staff");

        assertThat(r.status()).isEqualTo("PREPARING");
        // Hồng trà: 2 x 10 + 1 x 8 = 28 ; Sữa: 2 x 70 + 1 x 50 = 190 ; Trân châu: 2 x 50 = 100
        assertThat(stock(1)).isEqualByComparingTo("972");
        assertThat(stock(2)).isEqualByComparingTo("4810");
        assertThat(stock(3)).isEqualByComparingTo("400");
        assertThat(stock(4)).isEqualByComparingTo("1000");
        List<InventoryTransaction> txs = inventoryService.transactionsOfOrder(id);
        assertThat(txs).hasSize(3)
                .allMatch(t -> t.getTransactionType() == InventoryTransactionType.EXPORT)
                .allMatch(t -> t.getQuantity().signum() < 0)
                .allMatch(t -> "staff".equals(t.getCreatedBy()));
        assertThat(txs).filteredOn(t -> t.getIngredient().getIngredientId() == 1)
                .singleElement()
                .satisfies(t -> {
                    assertThat(t.getQuantity()).isEqualByComparingTo("-28");
                    assertThat(t.getStockAfter()).isEqualByComparingTo("972");
                });
        assertThat(r.history().get(r.history().size() - 1).note()).contains("Đã trừ kho");
    }

    @Test
    @DisplayName("KHO02 - Chống trừ kho 2 lần: gọi trừ kho lại cho cùng đơn không trừ thêm")
    void noDoubleDeduction() {
        Long id = confirmedOrder(List.of(new OrderItemRequest(1, 1, 1, null, null, List.of())));
        orderService.updateStatus(id, status("PREPARING"), "staff");
        assertThat(stock(1)).isEqualByComparingTo("992");

        Order order = orderRepository.findById(id).orElseThrow();
        int lines = inventoryService.consumeForOrder(order, orderDetailRepository.findByOrderIdWithProduct(id), "staff");

        assertThat(lines).isZero();
        assertThat(stock(1)).isEqualByComparingTo("992");
        assertThat(inventoryService.transactionsOfOrder(id)).hasSize(2);
        // Bấm "Bắt đầu pha chế" lần 2 cũng bị chặn bởi quy trình trạng thái
        assertThatThrownBy(() -> orderService.updateStatus(id, status("PREPARING"), "staff"))
                .hasMessageContaining("đã ở trạng thái");
    }

    @Test
    @DisplayName("KHO03 - Thiếu nguyên liệu khi bắt đầu pha: báo lỗi, đơn giữ Đã xác nhận, không trừ kho")
    void rejectPreparingWhenShort() {
        Long id = confirmedOrder(List.of(new OrderItemRequest(6, 1, 1, null, null, List.of())));
        // Kiểm kê thấy hỏng bớt: còn 5g, không đủ 8g cho 1 ly
        StockAdjustForm adjust = new StockAdjustForm();
        adjust.setIngredientId(5);
        adjust.setActualQuantity(new BigDecimal("5"));
        adjust.setReason("Hỏng 5g");
        inventoryService.adjustStock(adjust, "admin");

        assertThatThrownBy(() -> orderService.updateStatus(id, status("PREPARING"), "staff"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Không đủ nguyên liệu")
                .hasMessageContaining("Nguyên liệu hiếm cần 8 g, còn 5 g");
        assertThat(orderRepository.findById(id).orElseThrow().getStatus().name()).isEqualTo("CONFIRMED");
        assertThat(stock(5)).isEqualByComparingTo("5");
        assertThat(inventoryService.transactionsOfOrder(id)).isEmpty();
    }

    @Test
    @DisplayName("KHO04 - Đặt món khi tồn không đủ: báo món tạm hết, không tạo đơn")
    void rejectNewOrderWhenShort() {
        long before = orderRepository.count();
        assertThatThrownBy(() -> orderService.createOrder(
                request(List.of(new OrderItemRequest(6, 2, 1, null, null, List.of()))), null))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("tạm hết nguyên liệu")
                .hasMessageContaining("Trà sữa nguyên liệu hiếm");
        assertThat(orderRepository.count()).isEqualTo(before);
        // 1 ly (8g <= 10g) vẫn đặt được
        assertThat(orderService.createOrder(
                request(List.of(new OrderItemRequest(6, 1, 1, null, null, List.of()))), null).status())
                .isEqualTo("PENDING");
    }

    @Test
    @DisplayName("KHO05 - Món chưa có công thức vẫn pha được, không trừ kho; hủy đơn chưa pha không cần hoàn kho")
    void noRecipeAndCancel() {
        Long id = confirmedOrder(List.of(new OrderItemRequest(3, 2, 1, null, null, List.of())));
        orderService.updateStatus(id, status("PREPARING"), "staff");
        assertThat(inventoryService.transactionsOfOrder(id)).isEmpty();

        Long id2 = confirmedOrder(List.of(new OrderItemRequest(1, 1, 1, null, null, List.of())));
        orderService.updateStatus(id2, new StatusUpdateRequest("CANCELLED", null, "Khách đổi ý", null, null, null), "staff");
        assertThat(inventoryService.transactionsOfOrder(id2)).isEmpty();
        assertThat(stock(1)).isEqualByComparingTo("1000");
    }

    @Test
    @DisplayName("KHO06 - Nhập kho cộng tồn; kiểm kê đặt tồn = số thực tế; dữ liệu sai bị từ chối")
    void importAndAdjust() {
        StockImportForm in = new StockImportForm();
        in.setIngredientId(1);
        in.setQuantity(new BigDecimal("500"));
        in.setUnitCost(new BigDecimal("300"));
        InventoryTransaction tx = inventoryService.importStock(in, "staff");
        assertThat(tx.getTransactionType()).isEqualTo(InventoryTransactionType.IMPORT);
        assertThat(tx.getStockAfter()).isEqualByComparingTo("1500");
        assertThat(tx.getSupplier()).isNotNull(); // lấy nhà cung cấp mặc định của nguyên liệu
        assertThat(stock(1)).isEqualByComparingTo("1500");

        StockAdjustForm adj = new StockAdjustForm();
        adj.setIngredientId(1);
        adj.setActualQuantity(new BigDecimal("1450"));
        adj.setReason("Kiểm kê cuối ngày");
        InventoryTransaction a = inventoryService.adjustStock(adj, "admin");
        assertThat(a.getQuantity()).isEqualByComparingTo("-50");
        assertThat(stock(1)).isEqualByComparingTo("1450");

        // Số thực tế bằng tồn hệ thống => không cần điều chỉnh
        assertThatThrownBy(() -> inventoryService.adjustStock(adj, "admin")).isInstanceOf(BusinessException.class);
        // Nhập số lượng 0 => từ chối
        in.setQuantity(BigDecimal.ZERO);
        assertThatThrownBy(() -> inventoryService.importStock(in, "staff")).isInstanceOf(BusinessException.class);
        // Lịch sử lọc theo nguyên liệu và loại phiếu
        assertThat(inventoryService.history(1, "IMPORT", null, null)).hasSize(1);
        assertThat(inventoryService.findLowStock()).extracting(i -> i.getIngredientId()).containsExactly(5);
    }

    @Test
    @DisplayName("KHO07 - Màn hình pha chế: có định lượng từng món và cảnh báo thiếu nguyên liệu")
    void kitchenShowsRecipeAndWarnings() {
        Long id = confirmedOrder(List.of(new OrderItemRequest(1, 2, 2, null, null, List.of(1))));
        Long rare = confirmedOrder(List.of(new OrderItemRequest(6, 1, 1, null, null, List.of())));
        StockAdjustForm adjust = new StockAdjustForm();
        adjust.setIngredientId(5);
        adjust.setActualQuantity(new BigDecimal("3"));
        adjust.setReason("Hỏng");
        inventoryService.adjustStock(adjust, "admin");

        List<OrderResponse> kitchen = orderService.getKitchenOrders();
        OrderResponse o1 = kitchen.stream().filter(o -> o.orderId().equals(id)).findFirst().orElseThrow();
        assertThat(o1.stockWarnings()).isEmpty();
        assertThat(o1.items().get(0).recipe())
                .extracting(r -> r.ingredientName() + "=" + r.total().stripTrailingZeros().toPlainString())
                .containsExactlyInAnyOrder("Hồng trà=20", "Sữa tươi=140", "Trân châu đen=100");
        OrderResponse o2 = kitchen.stream().filter(o -> o.orderId().equals(rare)).findFirst().orElseThrow();
        assertThat(o2.stockWarnings()).singleElement().asString().contains("Nguyên liệu hiếm cần 8 g, còn 3 g");
    }

    @Test
    @DisplayName("KHO08 - Sửa công thức: lưu thay thế công thức cũ; chọn trùng nguyên liệu bị từ chối")
    void saveRecipe() {
        RecipeForm form = new RecipeForm();
        RecipeForm.Row tea = new RecipeForm.Row(1);
        tea.getQuantities().put(1, new BigDecimal("6"));
        tea.getQuantities().put(2, new BigDecimal("9"));
        RecipeForm.Row blank = new RecipeForm.Row();
        form.getRows().add(tea);
        form.getRows().add(blank);
        assertThat(recipeService.saveRecipe(3, form)).isEqualTo(2);
        assertThat(recipeRepository.findByProductId(3)).hasSize(2);

        RecipeForm dup = new RecipeForm();
        RecipeForm.Row a = new RecipeForm.Row(1);
        a.getQuantities().put(1, BigDecimal.ONE);
        RecipeForm.Row b = new RecipeForm.Row(1);
        b.getQuantities().put(2, BigDecimal.ONE);
        dup.getRows().add(a);
        dup.getRows().add(b);
        assertThatThrownBy(() -> recipeService.saveRecipe(3, dup))
                .isInstanceOf(BusinessException.class).hasMessageContaining("2 lần");
    }
}
