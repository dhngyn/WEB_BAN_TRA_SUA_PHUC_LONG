package com.phuclong.dto;

import java.util.List;

/**
 * Toàn bộ tùy chọn khi chọn món: size, topping, mức đá, mức đường.
 *
 * @param defaultIceLevel    mức đá mặc định
 * @param defaultSugarLevel  mức đường mặc định
 * @param maxToppingsPerItem số topping tối đa / ly
 * @param maxQuantityPerItem số lượng tối đa / dòng
 */
public record OptionsResponse(List<SizeResponse> sizes, List<ToppingResponse> toppings,
                              List<LevelOption> iceLevels, List<LevelOption> sugarLevels,
                              String defaultIceLevel, Integer defaultSugarLevel,
                              int maxToppingsPerItem, int maxQuantityPerItem) {
}
