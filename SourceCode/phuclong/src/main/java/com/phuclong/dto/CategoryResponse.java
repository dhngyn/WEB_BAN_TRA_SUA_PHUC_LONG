package com.phuclong.dto;

import com.phuclong.entity.Category;

/** Danh mục trả về cho giao diện. */
public record CategoryResponse(Integer categoryId, String categoryName, String description, Boolean isActive) {

    public static CategoryResponse from(Category c) {
        return new CategoryResponse(c.getCategoryId(), c.getCategoryName(), c.getDescription(), c.getIsActive());
    }
}
