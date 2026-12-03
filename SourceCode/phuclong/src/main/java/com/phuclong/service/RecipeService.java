package com.phuclong.service;

import com.phuclong.dto.RecipeForm;
import com.phuclong.dto.RecipeLineResponse;
import com.phuclong.entity.Ingredient;
import com.phuclong.entity.OrderDetail;
import com.phuclong.entity.OrderDetailTopping;
import com.phuclong.entity.Product;
import com.phuclong.entity.ProductRecipe;
import com.phuclong.entity.Size;
import com.phuclong.entity.Topping;
import com.phuclong.exception.BusinessException;
import com.phuclong.exception.ResourceNotFoundException;
import com.phuclong.repository.IngredientRepository;
import com.phuclong.repository.ProductRecipeRepository;
import com.phuclong.repository.ProductRepository;
import com.phuclong.repository.SizeRepository;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Công thức pha chế (ProductRecipes) và tính định lượng nguyên liệu cho từng dòng món.
 *
 * Định lượng 1 dòng món = (công thức của món theo size + nguyên liệu của từng topping) x số ly.
 * Mức đá / mức đường KHÔNG làm thay đổi định lượng trừ kho (đơn giản hóa cho đồ án).
 */
@Service
public class RecipeService {

    public static final String SOURCE_RECIPE = "RECIPE";
    public static final String SOURCE_TOPPING = "TOPPING";

    /** Số dòng trống thêm vào form để quản lý nhập nguyên liệu mới cho công thức. */
    private static final int BLANK_ROWS = 3;

    private final ProductRecipeRepository recipeRepository;
    private final ProductRepository productRepository;
    private final SizeRepository sizeRepository;
    private final IngredientRepository ingredientRepository;

    public RecipeService(ProductRecipeRepository recipeRepository, ProductRepository productRepository,
                         SizeRepository sizeRepository, IngredientRepository ingredientRepository) {
        this.recipeRepository = recipeRepository;
        this.productRepository = productRepository;
        this.sizeRepository = sizeRepository;
        this.ingredientRepository = ingredientRepository;
    }

    // =====================================================================
    //  1. TÍNH ĐỊNH LƯỢNG CHO ĐƠN HÀNG
    // =====================================================================

    /** Lượng 1 nguyên liệu cần cho 1 dòng món. */
    public record Need(Ingredient ingredient, BigDecimal perUnit, BigDecimal total, String source) {
    }

    /** Công thức đã nạp sẵn của một nhóm món (tránh truy vấn lặp). */
    public static final class RecipeBook {
        private final Map<Integer, Map<Integer, List<ProductRecipe>>> byProductAndSize = new HashMap<>();

        void add(ProductRecipe r) {
            byProductAndSize
                    .computeIfAbsent(r.getProduct().getProductId(), k -> new LinkedHashMap<>())
                    .computeIfAbsent(r.getSize().getSizeId(), k -> new ArrayList<>())
                    .add(r);
        }

        /** Công thức của món theo size; size null => size đầu tiên có công thức. */
        public List<ProductRecipe> lines(Integer productId, Integer sizeId) {
            Map<Integer, List<ProductRecipe>> bySize = byProductAndSize.get(productId);
            if (bySize == null || bySize.isEmpty()) {
                return List.of();
            }
            if (sizeId == null) {
                return bySize.values().iterator().next();
            }
            return bySize.getOrDefault(sizeId, List.of());
        }
    }

    /** Nạp công thức của các món xuất hiện trong danh sách dòng món. */
    @Transactional(readOnly = true)
    public RecipeBook loadBook(Collection<OrderDetail> details) {
        Set<Integer> productIds = new HashSet<>();
        details.forEach(d -> productIds.add(d.getProduct().getProductId()));
        RecipeBook book = new RecipeBook();
        if (!productIds.isEmpty()) {
            recipeRepository.findByProductIds(productIds).forEach(book::add);
        }
        return book;
    }

    /** Định lượng cần cho 1 dòng món (công thức + topping), đã nhân số ly. */
    public List<Need> needsOf(OrderDetail detail, RecipeBook book) {
        BigDecimal cups = BigDecimal.valueOf(detail.getQuantity() == null ? 0 : detail.getQuantity());
        List<Need> needs = new ArrayList<>();
        for (ProductRecipe r : book.lines(detail.getProduct().getProductId(), detail.getSizeId())) {
            needs.add(new Need(r.getIngredient(), r.getQuantity(), r.getQuantity().multiply(cups), SOURCE_RECIPE));
        }
        for (OrderDetailTopping t : detail.getToppings()) {
            Topping topping = t.getTopping();
            if (topping != null && topping.getIngredient() != null && topping.getIngredientQuantity() != null) {
                needs.add(new Need(topping.getIngredient(), topping.getIngredientQuantity(),
                        topping.getIngredientQuantity().multiply(cups), SOURCE_TOPPING));
            }
        }
        return needs;
    }

    /** Cộng dồn định lượng theo nguyên liệu cho cả đơn: ingredientId -> tổng lượng. */
    public Map<Integer, BigDecimal> totalNeeds(List<OrderDetail> details, RecipeBook book,
                                               Map<Integer, Ingredient> ingredientsOut) {
        Map<Integer, BigDecimal> totals = new LinkedHashMap<>();
        for (OrderDetail d : details) {
            for (Need n : needsOf(d, book)) {
                Integer id = n.ingredient().getIngredientId();
                totals.merge(id, n.total(), BigDecimal::add);
                if (ingredientsOut != null) {
                    ingredientsOut.putIfAbsent(id, n.ingredient());
                }
            }
        }
        return totals;
    }

    /** Dòng định lượng để hiện trên màn hình pha chế. */
    public List<RecipeLineResponse> recipeLines(OrderDetail detail, RecipeBook book) {
        return needsOf(detail, book).stream()
                .map(n -> new RecipeLineResponse(n.ingredient().getIngredientId(), n.ingredient().getIngredientName(),
                        n.ingredient().getUnit(), n.perUnit(), n.total(), n.source()))
                .toList();
    }

    // =====================================================================
    //  2. QUẢN TRỊ CÔNG THỨC (trang /admin/products/{id}/recipe)
    // =====================================================================

    @Transactional(readOnly = true)
    public Product getProduct(Integer productId) {
        return productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy sản phẩm mã " + productId + "."));
    }

    /** Các size dùng làm cột của bảng công thức (gồm cả size đang tắt để không mất dữ liệu cũ). */
    @Transactional(readOnly = true)
    public List<Size> recipeSizes() {
        return sizeRepository.findAllByOrderBySortOrderAscSizeIdAsc();
    }

    /** Dựng form từ công thức hiện có + vài dòng trống. */
    @Transactional(readOnly = true)
    public RecipeForm getForm(Integer productId) {
        getProduct(productId);
        Map<Integer, RecipeForm.Row> rows = new LinkedHashMap<>();
        for (ProductRecipe r : recipeRepository.findByProductId(productId)) {
            rows.computeIfAbsent(r.getIngredient().getIngredientId(), RecipeForm.Row::new)
                    .getQuantities().put(r.getSize().getSizeId(), InventoryService.plain(r.getQuantity()));
        }
        RecipeForm form = new RecipeForm();
        form.getRows().addAll(rows.values());
        addBlankRows(form);
        return form;
    }

    /** Thêm dòng trống vào form (dùng cả khi hiển thị lại form bị lỗi). */
    public void addBlankRows(RecipeForm form) {
        for (int i = 0; i < BLANK_ROWS; i++) {
            form.getRows().add(new RecipeForm.Row());
        }
    }

    /**
     * Lưu công thức: thay toàn bộ công thức cũ của món bằng nội dung form.
     * Dòng không chọn nguyên liệu và không nhập số => bỏ qua.
     *
     * @return số dòng công thức đã lưu
     */
    @Transactional
    public int saveRecipe(Integer productId, RecipeForm form) {
        Product product = getProduct(productId);
        Map<Integer, Size> sizes = new HashMap<>();
        recipeSizes().forEach(s -> sizes.put(s.getSizeId(), s));

        List<ProductRecipe> toSave = new ArrayList<>();
        Set<Integer> seen = new HashSet<>();
        List<RecipeForm.Row> rows = form.getRows() == null ? List.of() : form.getRows();
        for (int i = 0; i < rows.size(); i++) {
            RecipeForm.Row row = rows.get(i);
            Map<Integer, BigDecimal> qty = row.getQuantities() == null ? Map.of() : row.getQuantities();
            boolean hasAnyQty = qty.values().stream().anyMatch(q -> q != null);
            if (row.getIngredientId() == null) {
                if (hasAnyQty) {
                    throw new BusinessException("rows", "Dòng " + (i + 1) + ": vui lòng chọn nguyên liệu.");
                }
                continue;
            }
            int lineNo = i + 1;
            Ingredient ingredient = ingredientRepository.findById(row.getIngredientId())
                    .orElseThrow(() -> new BusinessException("rows", "Dòng " + lineNo + ": nguyên liệu không tồn tại."));
            if (!seen.add(ingredient.getIngredientId())) {
                throw new BusinessException("rows", "Nguyên liệu \"" + ingredient.getIngredientName()
                        + "\" bị chọn 2 lần. Mỗi nguyên liệu chỉ nhập 1 dòng.");
            }
            boolean added = false;
            for (Map.Entry<Integer, BigDecimal> e : qty.entrySet()) {
                BigDecimal q = e.getValue();
                if (q == null || q.signum() == 0) {
                    continue;
                }
                if (q.signum() < 0) {
                    throw new BusinessException("rows", "Định lượng của \"" + ingredient.getIngredientName()
                            + "\" không được âm.");
                }
                Size size = sizes.get(e.getKey());
                if (size == null) {
                    throw new BusinessException("rows", "Size không hợp lệ.");
                }
                toSave.add(new ProductRecipe(product, size, ingredient, q));
                added = true;
            }
            if (!added) {
                throw new BusinessException("rows", "Vui lòng nhập định lượng cho \"" + ingredient.getIngredientName()
                        + "\" ít nhất ở 1 size (hoặc bỏ chọn nguyên liệu này).");
            }
        }
        recipeRepository.deleteByProductId(productId);
        recipeRepository.saveAll(toSave);
        return toSave.size();
    }

    /** productId -> số dòng công thức. */
    @Transactional(readOnly = true)
    public Map<Integer, Long> recipeCountByProduct() {
        Map<Integer, Long> map = new HashMap<>();
        for (Object[] row : recipeRepository.countByProduct()) {
            map.put((Integer) row[0], (Long) row[1]);
        }
        return map;
    }
}
