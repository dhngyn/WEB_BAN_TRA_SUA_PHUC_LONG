package com.phuclong.service;

import com.phuclong.config.AppProperties;
import com.phuclong.exception.BusinessException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

/**
 * Lưu ảnh sản phẩm do quản lý tải lên vào thư mục app.upload-dir (mặc định ./uploads).
 * Ảnh được phục vụ lại qua đường dẫn /uploads/** (xem WebConfig).
 */
@Service
public class FileStorageService {

    /** Chỉ nhận ảnh raster phổ biến (không nhận SVG để tránh chèn script). */
    private static final Map<String, String> ALLOWED_TYPES = Map.of(
            "image/jpeg", ".jpg",
            "image/png", ".png",
            "image/webp", ".webp",
            "image/gif", ".gif");

    private final Path uploadRoot;

    public FileStorageService(AppProperties appProperties) {
        this.uploadRoot = Paths.get(appProperties.uploadDir()).toAbsolutePath().normalize();
    }

    /**
     * Lưu file ảnh và trả về đường dẫn web (ví dụ /uploads/products/abc.png).
     * Trả về null nếu không có file được chọn.
     */
    public String storeProductImage(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return null;
        }
        String contentType = file.getContentType() == null ? "" : file.getContentType().toLowerCase(Locale.ROOT);
        String ext = ALLOWED_TYPES.get(contentType);
        if (ext == null) {
            throw new BusinessException("imageFile", "Chỉ chấp nhận ảnh JPG, PNG, WEBP hoặc GIF.");
        }
        try {
            Path dir = uploadRoot.resolve("products");
            Files.createDirectories(dir);
            String fileName = UUID.randomUUID() + ext;
            Path target = dir.resolve(fileName).normalize();
            if (!target.startsWith(dir)) {
                throw new BusinessException("imageFile", "Tên file không hợp lệ.");
            }
            try (InputStream in = file.getInputStream()) {
                Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
            }
            return "/uploads/products/" + fileName;
        } catch (IOException ex) {
            throw new BusinessException("imageFile", "Không lưu được ảnh: " + ex.getMessage());
        }
    }

    public Path getUploadRoot() {
        return uploadRoot;
    }
}
