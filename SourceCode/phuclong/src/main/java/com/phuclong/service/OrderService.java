package com.phuclong.service;

import com.phuclong.config.AppProperties;
import com.phuclong.config.AppUserPrincipal;
import com.phuclong.dto.CancelOrderRequest;
import com.phuclong.dto.DeliveryResponse;
import com.phuclong.dto.LevelOption;
import com.phuclong.dto.OrderItemRequest;
import com.phuclong.dto.OrderItemResponse;
import com.phuclong.dto.OrderPreviewResponse;
import com.phuclong.dto.OrderRequest;
import com.phuclong.dto.OrderResponse;
import com.phuclong.dto.OrderStatsResponse;
import com.phuclong.dto.OrderSummaryResponse;
import com.phuclong.dto.ProductResponse;
import com.phuclong.dto.RecipeLineResponse;
import com.phuclong.dto.StatusHistoryResponse;
import com.phuclong.dto.StatusUpdateRequest;
import com.phuclong.dto.ToppingLine;
import com.phuclong.entity.Delivery;
import com.phuclong.entity.DeliveryMethod;
import com.phuclong.entity.DeliveryPartner;
import com.phuclong.entity.DeliveryStatus;
import com.phuclong.entity.IceLevel;
import com.phuclong.entity.Order;
import com.phuclong.entity.OrderDetail;
import com.phuclong.entity.OrderDetailTopping;
import com.phuclong.entity.OrderStatus;
import com.phuclong.entity.OrderStatusHistory;
import com.phuclong.entity.Product;
import com.phuclong.entity.Size;
import com.phuclong.entity.Topping;
import com.phuclong.entity.User;
import com.phuclong.exception.BusinessException;
import com.phuclong.exception.InvalidStatusTransitionException;
import com.phuclong.exception.ResourceNotFoundException;
import com.phuclong.repository.DeliveryPartnerRepository;
import com.phuclong.repository.DeliveryRepository;
import com.phuclong.repository.OrderDetailRepository;
import com.phuclong.repository.OrderDetailToppingRepository;
import com.phuclong.repository.OrderRepository;
import com.phuclong.repository.OrderStatusHistoryRepository;
import com.phuclong.repository.ProductRepository;
import com.phuclong.repository.SizeRepository;
import com.phuclong.repository.ToppingRepository;
import com.phuclong.repository.UserRepository;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Nghiệp vụ trung tâm của MVP (Người 4): tạo đơn, tính tiền phía server,
 * tra cứu đơn, cập nhật trạng thái theo đúng quy trình.
 *
 * Quy tắc quan trọng:
 * - Không tin giá từ trình duyệt: luôn đọc giá món/size/topping từ database.
 * - UnitPrice = giá món + phụ thu size + tổng giá topping; lưu lại vào OrderDetails.
 * - TotalAmount = tổng (UnitPrice x Quantity) của các dòng, tính trước khi lưu.
 * - Tạo đơn trong 1 transaction: lỗi ở bất kỳ bước nào => rollback toàn bộ.
 * - Tồn kho: kiểm tra sơ bộ khi tạo đơn; trừ kho thật khi chuyển sang PREPARING (xem InventoryService).
 */
@Service
public class OrderService {

    private static final Logger log = LoggerFactory.getLogger(OrderService.class);

    /** Địa chỉ ghi vào đơn khi khách chọn nhận tại cửa hàng. */
    public static final String PICKUP_ADDRESS = "Nhận tại cửa hàng";
    /** Người thao tác khi khách tự tạo / hủy đơn mà không đăng nhập. */
    public static final String CUSTOMER_ACTOR = "Khách hàng";

    /** Các trạng thái "đang xử lý" (chưa kết thúc, đã được tiếp nhận). */
    private static final List<OrderStatus> ACTIVE_STATUSES =
            List.of(OrderStatus.CONFIRMED, OrderStatus.PREPARING, OrderStatus.READY, OrderStatus.DELIVERING);
    /** Các trạng thái hiển thị trên màn hình pha chế. */
    private static final List<OrderStatus> KITCHEN_STATUSES =
            List.of(OrderStatus.CONFIRMED, OrderStatus.PREPARING, OrderStatus.READY);

    private final OrderRepository orderRepository;
    private final OrderDetailRepository orderDetailRepository;
    private final OrderDetailToppingRepository orderDetailToppingRepository;
    private final OrderStatusHistoryRepository historyRepository;
    private final ProductRepository productRepository;
    private final SizeRepository sizeRepository;
    private final ToppingRepository toppingRepository;
    private final DeliveryRepository deliveryRepository;
    private final DeliveryPartnerRepository partnerRepository;
    private final UserRepository userRepository;
    private final RecipeService recipeService;
    private final InventoryService inventoryService;
    private final AppProperties appProperties;
    private final Clock clock;

    public OrderService(OrderRepository orderRepository,
                        OrderDetailRepository orderDetailRepository,
                        OrderDetailToppingRepository orderDetailToppingRepository,
                        OrderStatusHistoryRepository historyRepository,
                        ProductRepository productRepository,
                        SizeRepository sizeRepository,
                        ToppingRepository toppingRepository,
                        DeliveryRepository deliveryRepository,
                        DeliveryPartnerRepository partnerRepository,
                        UserRepository userRepository,
                        RecipeService recipeService,
                        InventoryService inventoryService,
                        AppProperties appProperties,
                        Clock clock) {
        this.orderRepository = orderRepository;
        this.orderDetailRepository = orderDetailRepository;
        this.orderDetailToppingRepository = orderDetailToppingRepository;
        this.historyRepository = historyRepository;
        this.productRepository = productRepository;
        this.sizeRepository = sizeRepository;
        this.toppingRepository = toppingRepository;
        this.deliveryRepository = deliveryRepository;
        this.partnerRepository = partnerRepository;
        this.userRepository = userRepository;
        this.recipeService = recipeService;
        this.inventoryService = inventoryService;
        this.appProperties = appProperties;
        this.clock = clock;
    }

    // =====================================================================
    //  1. TẠO ĐƠN & TÍNH GIÁ
    // =====================================================================

    /**
     * Tạo đơn hàng mới (POST /api/orders).
     *
     * @param request   dữ liệu từ form checkout
     * @param principal tài khoản đang đăng nhập (null nếu khách vãng lai)
     * @return đơn vừa tạo, trạng thái PENDING
     */
    @Transactional
    public OrderResponse createOrder(OrderRequest request, AppUserPrincipal principal) {
        validateItemCount(request.items());

        DeliveryMethod method = parseDeliveryMethod(request.deliveryMethod());
        String address = resolveAddress(method, request.deliveryAddress());
        LocalDateTime now = LocalDateTime.now(clock);

        Order order = new Order();
        order.setCustomerName(request.customerName().trim());
        order.setPhone(request.phone().trim());
        order.setDeliveryMethod(method);
        order.setDeliveryAddress(address);
        order.setNote(blankToNull(request.note()));
        order.setOrderDate(now);
        order.setStatus(OrderStatus.PENDING);
        if (principal != null) {
            User user = userRepository.findById(principal.getUserId()).orElse(null);
            order.setUser(user);
        }

        // Dựng từng dòng chi tiết với giá lấy từ DB
        PricingContext ctx = new PricingContext();
        BigDecimal total = BigDecimal.ZERO;
        for (int i = 0; i < request.items().size(); i++) {
            OrderDetail detail = buildDetail(request.items().get(i), i, ctx);
            order.addDetail(detail);
            total = total.add(detail.computeLineTotal());
        }
        order.setTotalAmount(total);

        // Kiểm tra sơ bộ tồn kho nguyên liệu (trừ kho thật khi đơn chuyển sang "Đang pha chế")
        inventoryService.checkStockForNewOrder(order.getDetails());

        // Lưu Orders + OrderDetails + OrderDetailToppings (cascade) trong cùng transaction
        Order saved = orderRepository.save(order);
        String actor = principal != null ? principal.getUsername() : CUSTOMER_ACTOR;
        historyRepository.save(new OrderStatusHistory(saved, null, OrderStatus.PENDING, actor, now, null));

        log.info("Tạo đơn #{} - {} dòng - tổng {} - khách {}", saved.getOrderId(), saved.getDetails().size(),
                total, saved.getPhone());
        return toResponse(saved, saved.getDetails(), false);
    }

    /**
     * Tính giá giỏ hàng theo dữ liệu hiện tại trong DB, KHÔNG lưu (POST /api/orders/preview).
     * Giỏ hàng localStorage chỉ là dữ liệu tạm; giá hiển thị cuối cùng luôn lấy từ đây.
     */
    @Transactional(readOnly = true)
    public OrderPreviewResponse previewOrder(List<OrderItemRequest> items) {
        validateItemCount(items);
        PricingContext ctx = new PricingContext();
        List<OrderItemResponse> lines = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;
        int totalQty = 0;
        for (int i = 0; i < items.size(); i++) {
            OrderDetail d = buildDetail(items.get(i), i, ctx);
            lines.add(toItemResponse(d, d.getToppings().stream()
                    .map(t -> new ToppingLine(t.getTopping().getToppingId(), t.getToppingName(), t.getPrice()))
                    .toList(), ctx.sizeIdOf(d), List.of()));
            total = total.add(d.computeLineTotal());
            totalQty += d.getQuantity();
        }
        return new OrderPreviewResponse(lines, total, totalQty);
    }

    /** Bộ nhớ đệm trong 1 lần tính giá để không truy vấn lặp lại cùng 1 món/size/topping. */
    private final class PricingContext {
        private final Map<Integer, Product> products = new LinkedHashMap<>();
        private final Map<Integer, Size> sizes = new LinkedHashMap<>();
        private final Map<Integer, Topping> toppings = new LinkedHashMap<>();
        private final Map<OrderDetail, Integer> sizeIds = new LinkedHashMap<>();
        private Size defaultSize;
        private boolean defaultSizeLoaded;

        Product product(Integer id) {
            return products.computeIfAbsent(id, k -> productRepository.findById(k).orElse(null));
        }

        Size size(Integer id) {
            return sizes.computeIfAbsent(id, k -> sizeRepository.findById(k).orElse(null));
        }

        Topping topping(Integer id) {
            return toppings.computeIfAbsent(id, k -> toppingRepository.findById(k).orElse(null));
        }

        Size defaultSize() {
            if (!defaultSizeLoaded) {
                defaultSize = sizeRepository.findByIsActiveTrueOrderBySortOrderAscSizeIdAsc().stream()
                        .findFirst().orElse(null);
                defaultSizeLoaded = true;
            }
            return defaultSize;
        }

        Integer sizeIdOf(OrderDetail d) {
            return sizeIds.get(d);
        }
    }

    /**
     * Kiểm tra 1 món và dựng OrderDetail với giá lấy từ DB.
     *
     * @param item  dữ liệu khách gửi (chỉ có mã + số lượng + tùy chọn)
     * @param index vị trí dòng (để báo lỗi đúng dòng)
     */
    private OrderDetail buildDetail(OrderItemRequest item, int index, PricingContext ctx) {
        String prefix = "items[" + index + "]";
        if (item == null) {
            throw new BusinessException(prefix, "Dòng món thứ " + (index + 1) + " không hợp lệ.");
        }
        // --- Số lượng ---
        if (item.quantity() == null || item.quantity() <= 0) {
            throw new BusinessException(prefix + ".quantity", "Số lượng phải lớn hơn 0.");
        }
        if (item.quantity() > appProperties.maxQuantityPerItem()) {
            throw new BusinessException(prefix + ".quantity",
                    "Số lượng mỗi món tối đa " + appProperties.maxQuantityPerItem() + ".");
        }
        // --- Sản phẩm: phải tồn tại (404) và đang bán (400) ---
        if (item.productId() == null) {
            throw new BusinessException(prefix + ".productId", "Thiếu mã sản phẩm.");
        }
        Product product = ctx.product(item.productId());
        if (product == null) {
            throw new ResourceNotFoundException("Sản phẩm mã " + item.productId() + " không tồn tại.");
        }
        if (!Boolean.TRUE.equals(product.getIsAvailable())
                || !Boolean.TRUE.equals(product.getCategory().getIsActive())) {
            throw new BusinessException(prefix + ".productId",
                    "Món \"" + product.getProductName() + "\" hiện đã ngừng bán.");
        }
        // --- Size ---
        Size size;
        if (item.sizeId() == null) {
            size = ctx.defaultSize();
        } else {
            size = ctx.size(item.sizeId());
            if (size == null || !Boolean.TRUE.equals(size.getIsActive())) {
                throw new BusinessException(prefix + ".sizeId", "Size đã chọn không hợp lệ hoặc đã ngừng áp dụng.");
            }
        }
        // --- Mức đá ---
        IceLevel ice;
        if (item.iceLevel() == null || item.iceLevel().isBlank()) {
            ice = OptionService.DEFAULT_ICE_LEVEL;
        } else {
            try {
                ice = IceLevel.valueOf(item.iceLevel().trim().toUpperCase());
            } catch (IllegalArgumentException ex) {
                throw new BusinessException(prefix + ".iceLevel", "Mức đá không hợp lệ.");
            }
        }
        // --- Mức đường ---
        Integer sugar = item.sugarLevel() == null ? OptionService.DEFAULT_SUGAR_LEVEL : item.sugarLevel();
        if (!OptionService.SUGAR_LEVELS.contains(sugar)) {
            throw new BusinessException(prefix + ".sugarLevel", "Mức đường chỉ được chọn 0, 30, 50, 70 hoặc 100%.");
        }
        // --- Topping: bỏ trùng, tối đa N, phải đang bán ---
        Set<Integer> toppingIds = new LinkedHashSet<>();
        if (item.toppingIds() != null) {
            item.toppingIds().stream().filter(Objects::nonNull).forEach(toppingIds::add);
        }
        if (toppingIds.size() > appProperties.maxToppingsPerItem()) {
            throw new BusinessException(prefix + ".toppingIds",
                    "Mỗi ly chỉ chọn tối đa " + appProperties.maxToppingsPerItem() + " topping.");
        }
        OrderDetail detail = new OrderDetail();
        BigDecimal toppingPrice = BigDecimal.ZERO;
        for (Integer toppingId : toppingIds) {
            Topping topping = ctx.topping(toppingId);
            if (topping == null || !Boolean.TRUE.equals(topping.getIsAvailable())) {
                throw new BusinessException(prefix + ".toppingIds",
                        "Topping mã " + toppingId + " không tồn tại hoặc tạm hết.");
            }
            detail.addTopping(new OrderDetailTopping(topping));
            toppingPrice = toppingPrice.add(topping.getPrice());
        }
        // --- Tính giá: tất cả lấy từ DB ---
        BigDecimal basePrice = product.getPrice();
        BigDecimal sizeExtra = size == null ? BigDecimal.ZERO : size.getExtraPrice();
        BigDecimal unitPrice = basePrice.add(sizeExtra).add(toppingPrice);

        detail.setProduct(product);
        detail.setQuantity(item.quantity());
        detail.setBasePrice(basePrice);
        detail.setSizeId(size == null ? null : size.getSizeId());
        detail.setSizeName(size == null ? null : size.getSizeName());
        detail.setSizeExtraPrice(sizeExtra);
        detail.setIceLevel(ice);
        detail.setSugarLevel(sugar);
        detail.setToppingPrice(toppingPrice);
        detail.setUnitPrice(unitPrice);
        ctx.sizeIds.put(detail, size == null ? null : size.getSizeId());
        return detail;
    }

    private void validateItemCount(List<OrderItemRequest> items) {
        if (items == null || items.isEmpty()) {
            throw new BusinessException("items", "Giỏ hàng đang trống, vui lòng chọn ít nhất 1 món.");
        }
        if (items.size() > appProperties.maxItemsPerOrder()) {
            throw new BusinessException("items",
                    "Mỗi đơn tối đa " + appProperties.maxItemsPerOrder() + " dòng món.");
        }
    }

    private DeliveryMethod parseDeliveryMethod(String value) {
        if (value == null || value.isBlank()) {
            return DeliveryMethod.DELIVERY;
        }
        try {
            return DeliveryMethod.valueOf(value.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new BusinessException("deliveryMethod", "Hình thức nhận hàng không hợp lệ.");
        }
    }

    private String resolveAddress(DeliveryMethod method, String address) {
        if (method == DeliveryMethod.PICKUP) {
            return PICKUP_ADDRESS;
        }
        if (address == null || address.isBlank()) {
            throw new BusinessException("deliveryAddress", "Vui lòng nhập địa chỉ giao hàng.");
        }
        return address.trim();
    }

    // =====================================================================
    //  2. TRA CỨU ĐƠN (KHÁCH HÀNG)
    // =====================================================================

    /**
     * Khách tra cứu đơn (GET /api/orders/{id}?phone=...).
     * Giới hạn: phải đúng số điện thoại đặt hàng, hoặc là chủ tài khoản của đơn, hoặc là nhân viên.
     * Sai thông tin => 404 (không tiết lộ đơn có tồn tại hay không).
     */
    @Transactional(readOnly = true)
    public OrderResponse getOrderForCustomer(Long orderId, String phone, AppUserPrincipal principal) {
        Order order = orderRepository.findById(orderId).orElse(null);
        if (order == null || !canCustomerView(order, phone, principal)) {
            throw new ResourceNotFoundException("Không tìm thấy đơn hàng với mã và số điện thoại đã nhập.");
        }
        return toResponse(order, orderDetailRepository.findByOrderIdWithProduct(orderId), true);
    }

    /** Khách tự hủy đơn khi đơn còn "Chờ xác nhận" (POST /api/orders/{id}/cancel). */
    @Transactional
    public OrderResponse cancelByCustomer(Long orderId, CancelOrderRequest request, AppUserPrincipal principal) {
        Order order = orderRepository.findByIdForUpdate(orderId).orElse(null);
        String phone = request == null ? null : request.phone();
        if (order == null || !canCustomerView(order, phone, principal)) {
            throw new ResourceNotFoundException("Không tìm thấy đơn hàng với mã và số điện thoại đã nhập.");
        }
        if (order.getStatus() != OrderStatus.PENDING) {
            throw new InvalidStatusTransitionException("Đơn đang ở trạng thái \"" + order.getStatus().getLabel()
                    + "\", chỉ hủy được khi đơn còn \"Chờ xác nhận\". Vui lòng liên hệ cửa hàng.");
        }
        String reason = (request == null || request.reason() == null || request.reason().isBlank())
                ? "Khách tự hủy đơn" : request.reason().trim();
        LocalDateTime now = LocalDateTime.now(clock);
        order.setStatus(OrderStatus.CANCELLED);
        order.setCancelReason(reason);
        order.setUpdatedAt(now);
        String actor = principal != null ? principal.getUsername() : CUSTOMER_ACTOR;
        historyRepository.save(new OrderStatusHistory(order, OrderStatus.PENDING, OrderStatus.CANCELLED, actor, now, reason));
        log.info("Khách hủy đơn #{}: {}", orderId, reason);
        return toResponse(order, orderDetailRepository.findByOrderIdWithProduct(orderId), true);
    }

    private boolean canCustomerView(Order order, String phone, AppUserPrincipal principal) {
        if (principal != null) {
            if (principal.isStaff()) {
                return true;
            }
            if (order.getUser() != null && Objects.equals(order.getUser().getUserId(), principal.getUserId())) {
                return true;
            }
        }
        return phone != null && !phone.isBlank() && order.getPhone().equals(phone.trim());
    }

    /** Lịch sử đơn của khách đã đăng nhập (GET /api/me/orders). */
    @Transactional(readOnly = true)
    public List<OrderSummaryResponse> getOrdersOfUser(Integer userId) {
        return toSummaries(orderRepository.findByUserUserIdOrderByOrderDateDesc(userId));
    }

    // =====================================================================
    //  3. NHÂN VIÊN: DANH SÁCH, CHI TIẾT, ĐỔI TRẠNG THÁI
    // =====================================================================

    /**
     * Danh sách đơn cho nhân viên (GET /api/staff/orders).
     *
     * @param status  lọc trạng thái (null = tất cả)
     * @param date    lọc theo ngày đặt (null = mọi ngày)
     * @param keyword mã đơn / tên / số điện thoại
     */
    @Transactional(readOnly = true)
    public List<OrderSummaryResponse> searchForStaff(String status, LocalDate date, String keyword) {
        OrderStatus st = parseStatusOrNull(status);
        LocalDateTime from = date == null ? null : date.atStartOfDay();
        LocalDateTime to = date == null ? null : date.plusDays(1).atStartOfDay();
        String kw = (keyword == null || keyword.isBlank()) ? null : keyword.trim();
        return toSummaries(orderRepository.searchForStaff(st, from, to, kw));
    }

    /** Chi tiết đơn cho nhân viên (GET /api/staff/orders/{id}). */
    @Transactional(readOnly = true)
    public OrderResponse getOrderDetail(Long orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy đơn hàng #" + orderId + "."));
        return toResponse(order, orderDetailRepository.findByOrderIdWithProduct(orderId), true);
    }

    /**
     * Đơn cho màn hình pha chế: Đã xác nhận / Đang pha chế / Sẵn sàng, đơn cũ trước.
     * Mỗi món kèm định lượng nguyên liệu (công thức theo size + topping);
     * đơn "Đã xác nhận" kèm cảnh báo nếu tồn kho hiện tại không đủ để pha.
     */
    @Transactional(readOnly = true)
    public List<OrderResponse> getKitchenOrders() {
        List<Order> orders = orderRepository.findByStatusInOrderByOrderDateAsc(KITCHEN_STATUSES);
        if (orders.isEmpty()) {
            return List.of();
        }
        List<Long> ids = orders.stream().map(Order::getOrderId).toList();
        List<OrderDetail> allDetails = orderDetailRepository.findByOrderIdsWithProduct(ids);
        Map<Long, List<OrderDetail>> detailsByOrder = allDetails.stream()
                .collect(Collectors.groupingBy(d -> d.getOrder().getOrderId(), LinkedHashMap::new, Collectors.toList()));
        RecipeService.RecipeBook book = recipeService.loadBook(allDetails);
        List<OrderResponse> result = new ArrayList<>();
        for (Order o : orders) {
            List<OrderDetail> details = detailsByOrder.getOrDefault(o.getOrderId(), List.of());
            Map<Long, List<RecipeLineResponse>> recipes = new LinkedHashMap<>();
            details.forEach(d -> recipes.put(d.getOrderDetailId(), recipeService.recipeLines(d, book)));
            List<String> warnings = o.getStatus() == OrderStatus.CONFIRMED
                    ? inventoryService.findShortages(details, book) : List.of();
            result.add(toResponse(o, details, false, recipes, warnings));
        }
        return result;
    }

    /**
     * Đổi trạng thái đơn (PATCH /api/staff/orders/{id}/status).
     * - Khóa dòng đơn khi đọc để 2 yêu cầu đồng thời không cùng chuyển trạng thái.
     * - Chỉ cho phép chuyển theo {@link OrderStatus#nextStatuses}.
     * - Hủy phải có lý do; chuyển "Đang giao" phải chọn đối tác giao.
     */
    @Transactional
    public OrderResponse updateStatus(Long orderId, StatusUpdateRequest request, String changedBy) {
        OrderStatus target = parseStatusOrNull(request.status());
        if (target == null) {
            throw new BusinessException("status", "Thiếu trạng thái mới.");
        }
        Order order = orderRepository.findByIdForUpdate(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy đơn hàng #" + orderId + "."));
        OrderStatus current = order.getStatus();

        if (current == target) {
            throw new InvalidStatusTransitionException("Đơn #" + orderId + " đã ở trạng thái \""
                    + current.getLabel() + "\" (có thể đã được cập nhật trước đó). Vui lòng tải lại.");
        }
        if (current.isFinal()) {
            throw new InvalidStatusTransitionException("Đơn #" + orderId + " đã kết thúc (\""
                    + current.getLabel() + "\"), không thể đổi trạng thái.");
        }
        if (!current.canTransitionTo(target, order.getDeliveryMethod())) {
            throw new InvalidStatusTransitionException("Không thể chuyển đơn từ \"" + current.getLabel()
                    + "\" sang \"" + target.getLabel() + "\". Trạng thái hợp lệ tiếp theo: "
                    + current.nextStatuses(order.getDeliveryMethod()).stream()
                    .map(OrderStatus::getLabel).collect(Collectors.joining(", ")) + ".");
        }

        LocalDateTime now = LocalDateTime.now(clock);
        String note = blankToNull(request.note());

        switch (target) {
            case CANCELLED -> {
                String reason = blankToNull(request.cancelReason());
                if (reason == null) {
                    reason = note;
                }
                if (reason == null) {
                    throw new BusinessException("cancelReason", "Vui lòng nhập lý do hủy đơn.");
                }
                order.setCancelReason(reason);
                note = reason;
                if (current == OrderStatus.DELIVERING) {
                    deliveryRepository.findByOrderOrderId(orderId).ifPresent(d -> {
                        d.setStatus(DeliveryStatus.FAILED);
                        d.setCompletedAt(now);
                    });
                }
            }
            case DELIVERING -> {
                if (request.partnerId() == null) {
                    throw new BusinessException("partnerId", "Vui lòng chọn đơn vị giao hàng.");
                }
                DeliveryPartner partner = partnerRepository.findById(request.partnerId())
                        .filter(p -> Boolean.TRUE.equals(p.getIsActive()))
                        .orElseThrow(() -> new BusinessException("partnerId",
                                "Đơn vị giao hàng không tồn tại hoặc đã ngừng hoạt động."));
                Delivery delivery = deliveryRepository.findByOrderOrderId(orderId).orElseGet(Delivery::new);
                delivery.setOrder(order);
                delivery.setPartner(partner);
                delivery.setTrackingCode(blankToNull(request.trackingCode()));
                delivery.setShippingFee(request.shippingFee() == null ? BigDecimal.ZERO : request.shippingFee());
                delivery.setStatus(DeliveryStatus.DELIVERING);
                delivery.setHandedOverAt(now);
                delivery.setCompletedAt(null);
                delivery.setNote(note);
                deliveryRepository.save(delivery);
                if (note == null) {
                    note = "Giao bởi: " + partner.getPartnerName();
                }
            }
            case COMPLETED -> deliveryRepository.findByOrderOrderId(orderId).ifPresent(d -> {
                d.setStatus(DeliveryStatus.DELIVERED);
                d.setCompletedAt(now);
            });
            case PREPARING -> {
                // Thời điểm xuất kho đã chốt: trừ nguyên liệu theo công thức trong CÙNG transaction.
                // Thiếu nguyên liệu => ném lỗi, đơn giữ nguyên "Đã xác nhận", không trừ gì.
                int lines = inventoryService.consumeForOrder(order,
                        orderDetailRepository.findByOrderIdWithProduct(orderId), changedBy);
                if (note == null && lines > 0) {
                    note = "Đã trừ kho " + lines + " nguyên liệu";
                }
            }
            default -> {
                // CONFIRMED, READY: chỉ đổi trạng thái
            }
        }

        order.setStatus(target);
        order.setUpdatedAt(now);
        historyRepository.save(new OrderStatusHistory(order, current, target, changedBy, now, note));
        log.info("{} đổi trạng thái đơn #{}: {} -> {}", changedBy, orderId, current, target);
        return toResponse(order, orderDetailRepository.findByOrderIdWithProduct(orderId), true);
    }

    /** Số liệu nhanh cho dashboard nhân viên (GET /api/staff/orders/stats). */
    @Transactional(readOnly = true)
    public OrderStatsResponse getStats() {
        LocalDate today = LocalDate.now(clock);
        List<Order> todayOrders = orderRepository.findByOrderDateGreaterThanEqualAndOrderDateLessThan(
                today.atStartOfDay(), today.plusDays(1).atStartOfDay());
        Map<String, Long> counts = new LinkedHashMap<>();
        for (OrderStatus s : OrderStatus.values()) {
            counts.put(s.name(), 0L);
        }
        todayOrders.forEach(o -> counts.merge(o.getStatus().name(), 1L, Long::sum));
        long pending = orderRepository.countByStatus(OrderStatus.PENDING);
        long active = ACTIVE_STATUSES.stream().mapToLong(orderRepository::countByStatus).sum();
        return new OrderStatsResponse(today, counts, todayOrders.size(), pending, active);
    }

    private OrderStatus parseStatusOrNull(String status) {
        if (status == null || status.isBlank() || "ALL".equalsIgnoreCase(status.trim())) {
            return null;
        }
        try {
            return OrderStatus.valueOf(status.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new BusinessException("status", "Trạng thái \"" + status + "\" không hợp lệ.");
        }
    }

    // =====================================================================
    //  4. CHUYỂN ENTITY -> DTO
    // =====================================================================

    private List<OrderSummaryResponse> toSummaries(List<Order> orders) {
        if (orders.isEmpty()) {
            return List.of();
        }
        List<Long> ids = orders.stream().map(Order::getOrderId).toList();
        Map<Long, List<OrderDetail>> detailsByOrder = orderDetailRepository.findByOrderIdsWithProduct(ids).stream()
                .collect(Collectors.groupingBy(d -> d.getOrder().getOrderId()));
        List<OrderSummaryResponse> result = new ArrayList<>();
        for (Order o : orders) {
            List<OrderDetail> details = detailsByOrder.getOrDefault(o.getOrderId(), List.of());
            int count = details.stream().mapToInt(OrderDetail::getQuantity).sum();
            String summary = details.stream()
                    .map(d -> d.getQuantity() + "× " + d.getProduct().getProductName()
                            + (d.getSizeName() != null ? " (" + d.getSizeName() + ")" : ""))
                    .collect(Collectors.joining(", "));
            result.add(new OrderSummaryResponse(o.getOrderId(), o.getCustomerName(), o.getPhone(),
                    o.getDeliveryMethod().name(), o.getDeliveryMethod().getLabel(),
                    o.getStatus().name(), o.getStatus().getLabel(), o.getTotalAmount(), o.getOrderDate(),
                    count, summary));
        }
        return result;
    }

    /**
     * Chuyển đơn sang DTO.
     *
     * @param withHistory true = kèm lịch sử trạng thái + thông tin giao hàng
     */
    private OrderResponse toResponse(Order order, List<OrderDetail> details, boolean withHistory) {
        return toResponse(order, details, withHistory, Map.of(), List.of());
    }

    /**
     * @param recipes  orderDetailId -> định lượng nguyên liệu (chỉ màn hình pha chế)
     * @param warnings cảnh báo thiếu nguyên liệu
     */
    private OrderResponse toResponse(Order order, List<OrderDetail> details, boolean withHistory,
                                     Map<Long, List<RecipeLineResponse>> recipes, List<String> warnings) {
        // Topping của các dòng (1 truy vấn cho cả đơn)
        List<Long> detailIds = details.stream().map(OrderDetail::getOrderDetailId).filter(Objects::nonNull).toList();
        Map<Long, List<ToppingLine>> toppingsByDetail = new LinkedHashMap<>();
        if (!detailIds.isEmpty()) {
            for (OrderDetailTopping t : orderDetailToppingRepository.findByOrderDetailIds(detailIds)) {
                toppingsByDetail.computeIfAbsent(t.getOrderDetail().getOrderDetailId(), k -> new ArrayList<>())
                        .add(new ToppingLine(t.getTopping().getToppingId(), t.getToppingName(), t.getPrice()));
            }
        }
        List<OrderItemResponse> items = details.stream()
                .map(d -> toItemResponse(d, toppingsByDetail.getOrDefault(d.getOrderDetailId(),
                        d.getToppings().stream()
                                .map(t -> new ToppingLine(t.getTopping().getToppingId(), t.getToppingName(), t.getPrice()))
                                .toList()), d.getSizeId(),
                        recipes.getOrDefault(d.getOrderDetailId(), List.of())))
                .toList();

        List<StatusHistoryResponse> history = List.of();
        DeliveryResponse delivery = null;
        if (withHistory && order.getOrderId() != null) {
            history = historyRepository.findByOrderOrderIdOrderByChangedAtAscHistoryIdAsc(order.getOrderId()).stream()
                    .sorted(Comparator.comparing(OrderStatusHistory::getChangedAt)
                            .thenComparing(OrderStatusHistory::getHistoryId, Comparator.nullsLast(Comparator.naturalOrder())))
                    .map(h -> new StatusHistoryResponse(
                            h.getFromStatus() == null ? null : h.getFromStatus().name(),
                            h.getFromStatus() == null ? null : h.getFromStatus().getLabel(),
                            h.getToStatus().name(), h.getToStatus().getLabel(),
                            h.getChangedBy(), h.getChangedAt(), h.getNote()))
                    .toList();
            delivery = deliveryRepository.findByOrderOrderId(order.getOrderId())
                    .map(d -> new DeliveryResponse(d.getPartner().getPartnerId(), d.getPartner().getPartnerName(),
                            d.getTrackingCode(), d.getShippingFee(), d.getStatus().name(), d.getStatus().getLabel(),
                            d.getHandedOverAt(), d.getCompletedAt(), d.getNote()))
                    .orElse(null);
        }

        List<LevelOption> next = order.getStatus().nextStatuses(order.getDeliveryMethod()).stream()
                .sorted(Comparator.comparingInt(Enum::ordinal))
                .map(s -> new LevelOption(s.name(), s.getLabel()))
                .toList();

        return new OrderResponse(order.getOrderId(), order.getStatus().name(), order.getStatus().getLabel(),
                order.getCustomerName(), order.getPhone(), order.getDeliveryMethod().name(),
                order.getDeliveryMethod().getLabel(), order.getDeliveryAddress(), order.getNote(),
                order.getCancelReason(), order.getTotalAmount(), order.getOrderDate(), order.getUpdatedAt(),
                items, history, delivery, next, warnings);
    }

    private OrderItemResponse toItemResponse(OrderDetail d, List<ToppingLine> toppings, Integer sizeId,
                                             List<RecipeLineResponse> recipe) {
        Product p = d.getProduct();
        String image = (p.getImageUrl() == null || p.getImageUrl().isBlank())
                ? ProductResponse.DEFAULT_IMAGE : p.getImageUrl();
        return new OrderItemResponse(d.getOrderDetailId(), p.getProductId(), p.getProductName(), image,
                d.getQuantity(), d.getBasePrice(), sizeId, d.getSizeName(), d.getSizeExtraPrice(),
                d.getIceLevel() == null ? null : d.getIceLevel().name(),
                d.getIceLevel() == null ? null : d.getIceLevel().getLabel(),
                d.getSugarLevel(), toppings, d.getToppingPrice(), d.getUnitPrice(), d.computeLineTotal(), recipe);
    }

    /** Đếm đơn theo trạng thái trong danh sách (dùng chung với báo cáo). */
    public static Map<OrderStatus, Long> countByStatus(List<Order> orders) {
        Map<OrderStatus, Long> map = new EnumMap<>(OrderStatus.class);
        for (OrderStatus s : OrderStatus.values()) {
            map.put(s, 0L);
        }
        orders.forEach(o -> map.merge(o.getStatus(), 1L, Long::sum));
        return map;
    }

    private static String blankToNull(String s) {
        return (s == null || s.isBlank()) ? null : s.trim();
    }
}
