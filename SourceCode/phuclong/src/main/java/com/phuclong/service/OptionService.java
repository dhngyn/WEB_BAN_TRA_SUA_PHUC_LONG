package com.phuclong.service;

import com.phuclong.config.AppProperties;
import com.phuclong.dto.DeliveryPartnerResponse;
import com.phuclong.dto.LevelOption;
import com.phuclong.dto.OptionsResponse;
import com.phuclong.dto.PartnerForm;
import com.phuclong.dto.SizeForm;
import com.phuclong.dto.SizeResponse;
import com.phuclong.dto.ToppingForm;
import com.phuclong.dto.ToppingResponse;
import com.phuclong.entity.DeliveryPartner;
import com.phuclong.entity.IceLevel;
import com.phuclong.entity.PartnerType;
import com.phuclong.entity.Size;
import com.phuclong.entity.Topping;
import com.phuclong.exception.BusinessException;
import com.phuclong.exception.ResourceNotFoundException;
import com.phuclong.repository.DeliveryPartnerRepository;
import com.phuclong.repository.SizeRepository;
import com.phuclong.repository.IngredientRepository;
import com.phuclong.repository.ToppingRepository;
import java.util.Arrays;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Nghiệp vụ tùy chọn món (size, topping, đá, đường) và đối tác giao hàng. */
@Service
public class OptionService {

    /** Các mức đường hợp lệ (%), khớp CHECK constraint CK_OrderDetails_SugarLevel. */
    public static final List<Integer> SUGAR_LEVELS = List.of(0, 30, 50, 70, 100);
    public static final int DEFAULT_SUGAR_LEVEL = 70;
    public static final IceLevel DEFAULT_ICE_LEVEL = IceLevel.NORMAL;

    private final SizeRepository sizeRepository;
    private final ToppingRepository toppingRepository;
    private final DeliveryPartnerRepository partnerRepository;
    private final IngredientRepository ingredientRepository;
    private final AppProperties appProperties;

    public OptionService(SizeRepository sizeRepository, ToppingRepository toppingRepository,
                         DeliveryPartnerRepository partnerRepository, IngredientRepository ingredientRepository,
                         AppProperties appProperties) {
        this.sizeRepository = sizeRepository;
        this.toppingRepository = toppingRepository;
        this.partnerRepository = partnerRepository;
        this.ingredientRepository = ingredientRepository;
        this.appProperties = appProperties;
    }

    /** Tùy chọn cho khách khi chọn món (GET /api/options). */
    @Transactional(readOnly = true)
    public OptionsResponse getOptions() {
        List<SizeResponse> sizes = sizeRepository.findByIsActiveTrueOrderBySortOrderAscSizeIdAsc().stream()
                .map(SizeResponse::from).toList();
        List<ToppingResponse> toppings = toppingRepository.findByIsAvailableTrueOrderByToppingIdAsc().stream()
                .map(ToppingResponse::from).toList();
        List<LevelOption> ice = Arrays.stream(IceLevel.values())
                .map(l -> new LevelOption(l.name(), l.getLabel())).toList();
        List<LevelOption> sugar = SUGAR_LEVELS.stream()
                .map(s -> new LevelOption(String.valueOf(s), sugarLabel(s))).toList();
        return new OptionsResponse(sizes, toppings, ice, sugar, DEFAULT_ICE_LEVEL.name(), DEFAULT_SUGAR_LEVEL,
                appProperties.maxToppingsPerItem(), appProperties.maxQuantityPerItem());
    }

    /** Nhãn hiển thị mức đường. */
    public static String sugarLabel(Integer level) {
        if (level == null) {
            return "";
        }
        return switch (level) {
            case 0 -> "Không đường";
            case 100 -> "100% đường";
            default -> level + "% đường";
        };
    }

    // ===================== SIZE (quản trị) =====================

    @Transactional(readOnly = true)
    public List<Size> findAllSizes() {
        return sizeRepository.findAllByOrderBySortOrderAscSizeIdAsc();
    }

    @Transactional
    public Size saveSize(SizeForm form) {
        String name = form.getSizeName().trim();
        boolean duplicated = form.getSizeId() == null
                ? sizeRepository.existsBySizeNameIgnoreCase(name)
                : sizeRepository.existsBySizeNameIgnoreCaseAndSizeIdNot(name, form.getSizeId());
        if (duplicated) {
            throw new BusinessException("sizeName", "Tên size đã tồn tại.");
        }
        Size s = form.getSizeId() == null ? new Size() : getSize(form.getSizeId());
        s.setSizeName(name);
        s.setExtraPrice(form.getExtraPrice());
        s.setSortOrder(form.getSortOrder());
        s.setIsActive(form.getIsActive() == null || form.getIsActive());
        return sizeRepository.save(s);
    }

    @Transactional
    public Size toggleSize(Integer id) {
        Size s = getSize(id);
        s.setIsActive(!Boolean.TRUE.equals(s.getIsActive()));
        return s;
    }

    @Transactional(readOnly = true)
    public Size getSize(Integer id) {
        return sizeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy size mã " + id + "."));
    }

    // ===================== TOPPING (quản trị) =====================

    @Transactional(readOnly = true)
    public List<Topping> findAllToppings() {
        return toppingRepository.findAllByOrderByToppingIdAsc();
    }

    @Transactional
    public Topping saveTopping(ToppingForm form) {
        Topping t = form.getToppingId() == null ? new Topping() : getTopping(form.getToppingId());
        t.setToppingName(form.getToppingName().trim());
        t.setPrice(form.getPrice());
        t.setIsAvailable(form.getIsAvailable() == null || form.getIsAvailable());
        // Nguyên liệu trừ kho cho 1 phần topping (tùy chọn)
        if (form.getIngredientId() == null) {
            t.setIngredient(null);
            t.setIngredientQuantity(null);
        } else {
            if (form.getIngredientQuantity() == null || form.getIngredientQuantity().signum() <= 0) {
                throw new BusinessException("ingredientQuantity", "Vui lòng nhập định lượng nguyên liệu cho 1 phần topping.");
            }
            t.setIngredient(ingredientRepository.findById(form.getIngredientId())
                    .orElseThrow(() -> new BusinessException("ingredientId", "Nguyên liệu không tồn tại.")));
            t.setIngredientQuantity(form.getIngredientQuantity());
        }
        return toppingRepository.save(t);
    }

    @Transactional
    public Topping toggleTopping(Integer id) {
        Topping t = getTopping(id);
        t.setIsAvailable(!Boolean.TRUE.equals(t.getIsAvailable()));
        return t;
    }

    @Transactional(readOnly = true)
    public Topping getTopping(Integer id) {
        return toppingRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy topping mã " + id + "."));
    }

    // ===================== ĐỐI TÁC GIAO HÀNG =====================

    /** Đối tác đang hoạt động (GET /api/staff/delivery-partners). */
    @Transactional(readOnly = true)
    public List<DeliveryPartnerResponse> findActivePartners() {
        return partnerRepository.findByIsActiveTrueOrderByPartnerIdAsc().stream()
                .map(DeliveryPartnerResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<DeliveryPartner> findAllPartners() {
        return partnerRepository.findAllByOrderByPartnerIdAsc();
    }

    @Transactional
    public DeliveryPartner savePartner(PartnerForm form) {
        PartnerType type;
        try {
            type = PartnerType.valueOf(form.getPartnerType());
        } catch (IllegalArgumentException | NullPointerException ex) {
            throw new BusinessException("partnerType", "Loại đối tác không hợp lệ.");
        }
        DeliveryPartner p = form.getPartnerId() == null ? new DeliveryPartner() : getPartner(form.getPartnerId());
        p.setPartnerName(form.getPartnerName().trim());
        p.setPartnerType(type);
        p.setContactPhone(form.getContactPhone() == null || form.getContactPhone().isBlank()
                ? null : form.getContactPhone().trim());
        p.setIsActive(form.getIsActive() == null || form.getIsActive());
        return partnerRepository.save(p);
    }

    @Transactional
    public DeliveryPartner togglePartner(Integer id) {
        DeliveryPartner p = getPartner(id);
        p.setIsActive(!Boolean.TRUE.equals(p.getIsActive()));
        return p;
    }

    @Transactional(readOnly = true)
    public DeliveryPartner getPartner(Integer id) {
        return partnerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy đối tác giao hàng mã " + id + "."));
    }
}
