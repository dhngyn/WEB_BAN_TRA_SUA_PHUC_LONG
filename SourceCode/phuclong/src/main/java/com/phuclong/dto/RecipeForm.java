package com.phuclong.dto;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Form sửa công thức của 1 món: mỗi dòng là 1 nguyên liệu,
 * mỗi cột là định lượng cho 1 size (để trống = size đó không dùng nguyên liệu này).
 */
public class RecipeForm {

    private List<Row> rows = new ArrayList<>();

    public List<Row> getRows() {
        return rows;
    }

    public void setRows(List<Row> rows) {
        this.rows = rows;
    }

    /** Một dòng nguyên liệu trong công thức. */
    public static class Row {

        private Integer ingredientId;

        /** sizeId -> định lượng cho 1 ly. */
        private Map<Integer, BigDecimal> quantities = new HashMap<>();

        public Row() {
        }

        public Row(Integer ingredientId) {
            this.ingredientId = ingredientId;
        }

        public Integer getIngredientId() {
            return ingredientId;
        }

        public void setIngredientId(Integer ingredientId) {
            this.ingredientId = ingredientId;
        }

        public Map<Integer, BigDecimal> getQuantities() {
            return quantities;
        }

        public void setQuantities(Map<Integer, BigDecimal> quantities) {
            this.quantities = quantities;
        }
    }
}
