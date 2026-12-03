/* =====================================================================
   admin.js (Người 5) - tiện ích cho các trang quản trị
   - Hỏi xác nhận trước khi ẩn/khóa (form có data-confirm)
   - Xem trước ảnh sản phẩm khi chọn file hoặc nhập đường dẫn
   ===================================================================== */
(function (document) {
    'use strict';

    document.addEventListener('submit', (e) => {
        const form = e.target;
        const message = form.dataset ? form.dataset.confirm : null;
        if (message && !window.confirm(message)) {
            e.preventDefault();
        }
    });

    document.addEventListener('DOMContentLoaded', () => {
        const preview = document.getElementById('imagePreview');
        const fileInput = document.getElementById('imageFile');
        const urlInput = document.querySelector('input[name="imageUrl"]');
        if (!preview) return;

        if (fileInput) {
            fileInput.addEventListener('change', () => {
                const file = fileInput.files && fileInput.files[0];
                if (!file) return;
                if (file.size > 2 * 1024 * 1024) {
                    window.alert('Ảnh vượt quá 2MB, vui lòng chọn ảnh nhỏ hơn.');
                    fileInput.value = '';
                    return;
                }
                const reader = new FileReader();
                reader.onload = (ev) => { preview.src = ev.target.result; };
                reader.readAsDataURL(file);
            });
        }
        if (urlInput) {
            urlInput.addEventListener('change', () => {
                const v = urlInput.value.trim();
                preview.src = v || '/images/default-drink.svg';
            });
        }
    });
})(document);
