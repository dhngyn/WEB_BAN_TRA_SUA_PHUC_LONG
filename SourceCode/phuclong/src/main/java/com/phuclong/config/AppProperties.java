package com.phuclong.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Các cấu hình riêng của ứng dụng, đọc từ tiền tố "app." trong application.properties.
 *
 * @param storeName          tên cửa hàng hiển thị trên giao diện
 * @param storeTagline       dòng mô tả ngắn dưới tên cửa hàng
 * @param timeZone           múi giờ dùng để tính "ngày kinh doanh" (mặc định Asia/Ho_Chi_Minh)
 * @param uploadDir          thư mục lưu ảnh sản phẩm do quản lý tải lên
 * @param maxItemsPerOrder   số dòng món tối đa trong 1 đơn
 * @param maxQuantityPerItem số lượng tối đa của 1 dòng món
 * @param maxToppingsPerItem số topping tối đa cho 1 ly
 */
@ConfigurationProperties(prefix = "app")
public record AppProperties(
        String storeName,
        String storeTagline,
        String timeZone,
        String uploadDir,
        int maxItemsPerOrder,
        int maxQuantityPerItem,
        int maxToppingsPerItem) {

    public AppProperties {
        if (storeName == null || storeName.isBlank()) {
            storeName = "Tea Shop";
        }
        if (storeTagline == null) {
            storeTagline = "";
        }
        if (timeZone == null || timeZone.isBlank()) {
            timeZone = "Asia/Ho_Chi_Minh";
        }
        if (uploadDir == null || uploadDir.isBlank()) {
            uploadDir = "uploads";
        }
        if (maxItemsPerOrder <= 0) {
            maxItemsPerOrder = 30;
        }
        if (maxQuantityPerItem <= 0) {
            maxQuantityPerItem = 50;
        }
        if (maxToppingsPerItem <= 0) {
            maxToppingsPerItem = 3;
        }
    }
}
