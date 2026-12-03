package com.phuclong.service;

import com.phuclong.dto.IngredientForm;
import com.phuclong.dto.StockAdjustForm;
import com.phuclong.dto.StockImportForm;
import com.phuclong.dto.SupplierForm;
import com.phuclong.entity.Ingredient;
import com.phuclong.entity.InventoryTransaction;
import com.phuclong.entity.InventoryTransactionType;
import com.phuclong.entity.Order;
import com.phuclong.entity.OrderDetail;
import com.phuclong.entity.Supplier;
import com.phuclong.exception.BusinessException;
import com.phuclong.exception.ResourceNotFoundException;
import com.phuclong.repository.IngredientRepository;
import com.phuclong.repository.InventoryTransactionRepository;
import com.phuclong.repository.SupplierRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceContext;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Quản lý tồn kho nguyên liệu (mục 10.1 kế hoạch).
 *
 * Quy tắc đã chốt:
 * - Thời điểm xuất kho: khi đơn chuyển sang PREPARING ("Đang pha chế"). Trừ kho chạy trong cùng
 *   transaction với việc đổi trạng thái: thiếu nguyên liệu => không đổi trạng thái, không trừ gì.
 * - Chống trừ kho 2 lần: (1) đơn bị khóa dòng khi đổi trạng thái, (2) kiểm tra đơn đã có phiếu EXPORT chưa,
 *   (3) index UNIQUE (OrderId, IngredientId) cho phiếu EXPORT trong SQL Server.
 * - Hủy đơn: đơn chỉ hủy được khi chưa pha (PENDING/CONFIRMED, chưa trừ kho nên không cần hoàn)
 *   hoặc khi đang giao (ly đã pha xong, nguyên liệu đã dùng nên KHÔNG hoàn kho).
 * - Tồn kho chỉ thay đổi qua phiếu kho (nhập / xuất / điều chỉnh) để luôn truy vết được.
 */
@Service
public class InventoryService {

    private static final Logger log = LoggerFactory.getLogger(InventoryService.class);

    /** Số phiếu kho tối đa hiển thị ở trang lịch sử. */
    public static final int HISTORY_LIMIT = 300;

    private final IngredientRepository ingredientRepository;
    private final SupplierRepository supplierRepository;
    private final InventoryTransactionRepository transactionRepository;
    private final RecipeService recipeService;
    private final Clock clock;

    @PersistenceContext
    private EntityManager entityManager;

    public InventoryService(IngredientRepository ingredientRepository, SupplierRepository supplierRepository,
                            InventoryTransactionRepository transactionRepository, RecipeService recipeService,
                            Clock clock) {
        this.ingredientRepository = ingredientRepository;
        this.supplierRepository = supplierRepository;
        this.transactionRepository = transactionRepository;
        this.recipeService = recipeService;
        this.clock = clock;
    }

    // =====================================================================
    //  1. KIỂM TRA & TRỪ KHO THEO ĐƠN
    // =====================================================================

    /**
     * Kiểm tra sơ bộ khi khách đặt đơn: nếu tồn hiện tại không đủ thì báo món tạm hết.
     * (Chưa giữ hàng; việc trừ kho thật diễn ra khi đơn chuyển sang "Đang pha chế".)
     */
    @Transactional(readOnly = true)
    public void checkStockForNewOrder(List<OrderDetail> details) {
        RecipeService.RecipeBook book = recipeService.loadBook(details);
        Map<Integer, Ingredient> ingredients = new HashMap<>();
        Map<Integer, BigDecimal> needs = recipeService.totalNeeds(details, book, ingredients);
        Set<Integer> shortIds = new LinkedHashSet<>();
        needs.forEach((id, need) -> {
            if (ingredients.get(id).getStockQuantity().compareTo(need) < 0) {
                shortIds.add(id);
            }
        });
        if (shortIds.isEmpty()) {
            return;
        }
        Set<String> products = new LinkedHashSet<>();
        for (OrderDetail d : details) {
            boolean affected = recipeService.needsOf(d, book).stream()
                    .anyMatch(n -> shortIds.contains(n.ingredient().getIngredientId()));
            if (affected) {
                products.add(d.getProduct().getProductName());
            }
        }
        throw new BusinessException("items", "Rất tiếc, cửa hàng tạm hết nguyên liệu cho: "
                + String.join(", ", products) + ". Vui lòng giảm số lượng hoặc chọn món khác.");
    }

    /**
     * Danh sách cảnh báo thiếu nguyên liệu của 1 đơn so với tồn hiện tại (không khóa, không trừ).
     * Dùng cho màn hình pha chế để báo trước khi bấm "Bắt đầu pha chế".
     */
    public List<String> findShortages(List<OrderDetail> details, RecipeService.RecipeBook book) {
        Map<Integer, Ingredient> ingredients = new HashMap<>();
        Map<Integer, BigDecimal> needs = recipeService.totalNeeds(details, book, ingredients);
        List<String> warnings = new ArrayList<>();
        needs.forEach((id, need) -> {
            Ingredient i = ingredients.get(id);
            if (i.getStockQuantity().compareTo(need) < 0) {
                warnings.add(shortageText(i, need));
            }
        });
        return warnings;
    }

    /**
     * Xuất kho cho đơn khi bắt đầu pha chế. PHẢI được gọi bên trong transaction đổi trạng thái đơn.
     *
     * @return số dòng phiếu xuất đã ghi (0 nếu món chưa có công thức hoặc đơn đã trừ kho trước đó)
     */
    @Transactional
    public int consumeForOrder(Order order, List<OrderDetail> details, String actor) {
        Long orderId = order.getOrderId();
        if (transactionRepository.existsByOrderOrderIdAndTransactionType(orderId, InventoryTransactionType.EXPORT)) {
            log.warn("Đơn #{} đã được trừ kho trước đó, bỏ qua để tránh trừ 2 lần.", orderId);
            return 0;
        }
        RecipeService.RecipeBook book = recipeService.loadBook(details);
        Map<Integer, Ingredient> ingredients = new HashMap<>();
        Map<Integer, BigDecimal> needs = recipeService.totalNeeds(details, book, ingredients);
        if (needs.isEmpty()) {
            return 0;
        }
        // Khóa từng dòng nguyên liệu theo thứ tự mã (tránh deadlock) và đọc lại tồn MỚI NHẤT từ DB,
        // để 2 đơn bắt đầu pha cùng lúc không cùng trừ trên 1 số tồn cũ.
        entityManager.flush();
        List<Ingredient> locked = new ArrayList<>(ingredients.values());
        locked.sort(Comparator.comparing(Ingredient::getIngredientId));
        for (Ingredient i : locked) {
            entityManager.refresh(i, LockModeType.PESSIMISTIC_WRITE);
        }
        List<String> shortages = new ArrayList<>();
        for (Ingredient i : locked) {
            BigDecimal need = needs.get(i.getIngredientId());
            if (i.getStockQuantity().compareTo(need) < 0) {
                shortages.add(shortageText(i, need));
            }
        }
        if (!shortages.isEmpty()) {
            throw new BusinessException("stock", "Không đủ nguyên liệu để pha chế đơn #" + orderId + ": "
                    + String.join("; ", shortages) + ". Vui lòng nhập kho rồi thử lại, hoặc hủy đơn.");
        }
        LocalDateTime now = LocalDateTime.now(clock);
        for (Ingredient i : locked) {
            BigDecimal need = needs.get(i.getIngredientId());
            if (need.signum() <= 0) {
                continue;
            }
            BigDecimal after = i.getStockQuantity().subtract(need);
            i.setStockQuantity(after);
            i.setUpdatedAt(now);
            InventoryTransaction tx = newTransaction(i, InventoryTransactionType.EXPORT, need.negate(), after, actor, now);
            tx.setOrder(order);
            tx.setReason("Xuất pha chế đơn #" + orderId);
            transactionRepository.save(tx);
        }
        log.info("Trừ kho cho đơn #{}: {} nguyên liệu", orderId, locked.size());
        return locked.size();
    }

    private static String shortageText(Ingredient i, BigDecimal need) {
        return i.getIngredientName() + " cần " + fmt(need) + " " + i.getUnit()
                + ", còn " + fmt(i.getStockQuantity()) + " " + i.getUnit();
    }

    // =====================================================================
    //  2. NHẬP KHO & KIỂM KÊ
    // =====================================================================

    /** Phiếu nhập kho: cộng tồn. */
    @Transactional
    public InventoryTransaction importStock(StockImportForm form, String actor) {
        Ingredient i = ingredientRepository.findByIdForUpdate(form.getIngredientId())
                .orElseThrow(() -> new BusinessException("ingredientId", "Nguyên liệu không tồn tại."));
        if (form.getQuantity() == null || form.getQuantity().signum() <= 0) {
            throw new BusinessException("quantity", "Số lượng nhập phải lớn hơn 0.");
        }
        Supplier supplier = null;
        if (form.getSupplierId() != null) {
            supplier = supplierRepository.findById(form.getSupplierId())
                    .orElseThrow(() -> new BusinessException("supplierId", "Nhà cung cấp không tồn tại."));
        } else if (i.getSupplier() != null) {
            supplier = i.getSupplier();
        }
        LocalDateTime now = LocalDateTime.now(clock);
        BigDecimal after = i.getStockQuantity().add(form.getQuantity());
        i.setStockQuantity(after);
        i.setUpdatedAt(now);
        InventoryTransaction tx = newTransaction(i, InventoryTransactionType.IMPORT, form.getQuantity(), after, actor, now);
        tx.setSupplier(supplier);
        tx.setUnitCost(form.getUnitCost());
        tx.setReason(blankToNull(form.getNote()) == null ? "Nhập kho" : form.getNote().trim());
        log.info("{} nhập kho {} {} {}", actor, fmt(form.getQuantity()), i.getUnit(), i.getIngredientName());
        return transactionRepository.save(tx);
    }

    /** Phiếu điều chỉnh sau kiểm kê: đưa tồn hệ thống về đúng số đếm thực tế. */
    @Transactional
    public InventoryTransaction adjustStock(StockAdjustForm form, String actor) {
        Ingredient i = ingredientRepository.findByIdForUpdate(form.getIngredientId())
                .orElseThrow(() -> new BusinessException("ingredientId", "Nguyên liệu không tồn tại."));
        String reason = blankToNull(form.getReason());
        if (reason == null) {
            throw new BusinessException("reason", "Vui lòng nhập lý do điều chỉnh.");
        }
        BigDecimal actual = form.getActualQuantity();
        if (actual == null || actual.signum() < 0) {
            throw new BusinessException("actualQuantity", "Số lượng thực tế không được âm.");
        }
        BigDecimal delta = actual.subtract(i.getStockQuantity());
        if (delta.signum() == 0) {
            throw new BusinessException("actualQuantity", "Số thực tế bằng tồn trên hệ thống, không cần điều chỉnh.");
        }
        LocalDateTime now = LocalDateTime.now(clock);
        i.setStockQuantity(actual);
        i.setUpdatedAt(now);
        InventoryTransaction tx = newTransaction(i, InventoryTransactionType.ADJUST, delta, actual, actor, now);
        tx.setReason(reason);
        log.info("{} điều chỉnh kho {}: {} {}", actor, i.getIngredientName(), fmt(delta), i.getUnit());
        return transactionRepository.save(tx);
    }

    private static InventoryTransaction newTransaction(Ingredient i, InventoryTransactionType type, BigDecimal qty,
                                                       BigDecimal after, String actor, LocalDateTime now) {
        InventoryTransaction tx = new InventoryTransaction();
        tx.setIngredient(i);
        tx.setTransactionType(type);
        tx.setQuantity(qty);
        tx.setStockAfter(after);
        tx.setCreatedBy(actor);
        tx.setCreatedAt(now);
        return tx;
    }

    // =====================================================================
    //  3. TRUY VẤN
    // =====================================================================

    @Transactional(readOnly = true)
    public List<Ingredient> findAllIngredients() {
        return ingredientRepository.findAllWithSupplier();
    }

    @Transactional(readOnly = true)
    public List<Ingredient> findActiveIngredients() {
        return ingredientRepository.findByIsActiveTrueOrderByIngredientNameAsc();
    }

    /** Nguyên liệu sắp hết / hết hàng (tồn <= mức tối thiểu). */
    @Transactional(readOnly = true)
    public List<Ingredient> findLowStock() {
        return ingredientRepository.findLowStock();
    }

    /**
     * Lịch sử phiếu kho (mới nhất trước, tối đa {@link #HISTORY_LIMIT} dòng).
     *
     * @param type IMPORT / EXPORT / ADJUST hoặc rỗng = tất cả
     */
    @Transactional(readOnly = true)
    public List<InventoryTransaction> history(Integer ingredientId, String type, LocalDate from, LocalDate to) {
        InventoryTransactionType t = null;
        if (type != null && !type.isBlank()) {
            try {
                t = InventoryTransactionType.valueOf(type.trim().toUpperCase());
            } catch (IllegalArgumentException ex) {
                throw new BusinessException("type", "Loại phiếu kho không hợp lệ.");
            }
        }
        return transactionRepository.search(ingredientId, t,
                from == null ? null : from.atStartOfDay(),
                to == null ? null : to.plusDays(1).atStartOfDay(),
                PageRequest.of(0, HISTORY_LIMIT));
    }

    @Transactional(readOnly = true)
    public List<InventoryTransaction> transactionsOfOrder(Long orderId) {
        return transactionRepository.findByOrderOrderIdOrderByTransactionIdAsc(orderId);
    }

    // =====================================================================
    //  4. QUẢN TRỊ NGUYÊN LIỆU & NHÀ CUNG CẤP
    // =====================================================================

    @Transactional(readOnly = true)
    public Ingredient getIngredient(Integer id) {
        return ingredientRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy nguyên liệu mã " + id + "."));
    }

    @Transactional(readOnly = true)
    public IngredientForm getIngredientForm(Integer id) {
        Ingredient i = getIngredient(id);
        IngredientForm f = new IngredientForm();
        f.setIngredientId(i.getIngredientId());
        f.setIngredientName(i.getIngredientName());
        f.setUnit(i.getUnit());
        f.setMinStock(plain(i.getMinStock()));
        f.setSupplierId(i.getSupplier() == null ? null : i.getSupplier().getSupplierId());
        f.setIsActive(i.getIsActive());
        return f;
    }

    /** Thêm/sửa nguyên liệu. Nguyên liệu mới có tồn = 0, muốn có hàng phải lập phiếu nhập kho. */
    @Transactional
    public Ingredient saveIngredient(IngredientForm form) {
        String name = form.getIngredientName().trim();
        boolean duplicated = form.getIngredientId() == null
                ? ingredientRepository.existsByIngredientNameIgnoreCase(name)
                : ingredientRepository.existsByIngredientNameIgnoreCaseAndIngredientIdNot(name, form.getIngredientId());
        if (duplicated) {
            throw new BusinessException("ingredientName", "Đã có nguyên liệu tên \"" + name + "\".");
        }
        Ingredient i = form.getIngredientId() == null ? new Ingredient() : getIngredient(form.getIngredientId());
        i.setIngredientName(name);
        i.setUnit(form.getUnit().trim());
        i.setMinStock(form.getMinStock());
        i.setSupplier(form.getSupplierId() == null ? null : getSupplier(form.getSupplierId()));
        i.setIsActive(form.getIsActive() == null || form.getIsActive());
        i.setUpdatedAt(LocalDateTime.now(clock));
        return ingredientRepository.save(i);
    }

    /** Ngừng / dùng lại nguyên liệu (không xóa để giữ lịch sử kho và công thức cũ). */
    @Transactional
    public Ingredient toggleIngredient(Integer id) {
        Ingredient i = getIngredient(id);
        i.setIsActive(!Boolean.TRUE.equals(i.getIsActive()));
        i.setUpdatedAt(LocalDateTime.now(clock));
        return i;
    }

    @Transactional(readOnly = true)
    public List<Supplier> findAllSuppliers() {
        return supplierRepository.findAllByOrderBySupplierIdAsc();
    }

    @Transactional(readOnly = true)
    public List<Supplier> findActiveSuppliers() {
        return supplierRepository.findByIsActiveTrueOrderBySupplierNameAsc();
    }

    @Transactional(readOnly = true)
    public Supplier getSupplier(Integer id) {
        return supplierRepository.findById(id)
                .orElseThrow(() -> new BusinessException("supplierId", "Nhà cung cấp không tồn tại."));
    }

    @Transactional(readOnly = true)
    public SupplierForm getSupplierForm(Integer id) {
        Supplier s = getSupplier(id);
        SupplierForm f = new SupplierForm();
        f.setSupplierId(s.getSupplierId());
        f.setSupplierName(s.getSupplierName());
        f.setPhone(s.getPhone());
        f.setAddress(s.getAddress());
        f.setIsActive(s.getIsActive());
        return f;
    }

    @Transactional
    public Supplier saveSupplier(SupplierForm form) {
        Supplier s = form.getSupplierId() == null ? new Supplier() : getSupplier(form.getSupplierId());
        s.setSupplierName(form.getSupplierName().trim());
        s.setPhone(blankToNull(form.getPhone()));
        s.setAddress(blankToNull(form.getAddress()));
        s.setIsActive(form.getIsActive() == null || form.getIsActive());
        return supplierRepository.save(s);
    }

    @Transactional
    public Supplier toggleSupplier(Integer id) {
        Supplier s = getSupplier(id);
        s.setIsActive(!Boolean.TRUE.equals(s.getIsActive()));
        return s;
    }

    // =====================================================================
    //  Tiện ích
    // =====================================================================

    /** Định dạng số lượng: bỏ số 0 thừa (150.00 -> 150, 12.50 -> 12.5). */
    public static String fmt(BigDecimal value) {
        if (value == null) {
            return "0";
        }
        return value.stripTrailingZeros().toPlainString();
    }

    /** Bỏ số 0 thừa nhưng KHÔNG dùng ký hiệu khoa học (20.00 -> 20, không phải 2E+1) để hiện đúng trong ô nhập. */
    public static BigDecimal plain(BigDecimal value) {
        return value == null ? null : new BigDecimal(value.stripTrailingZeros().toPlainString());
    }

    private static String blankToNull(String s) {
        return (s == null || s.isBlank()) ? null : s.trim();
    }
}
