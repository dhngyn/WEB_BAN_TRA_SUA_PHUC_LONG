/* =====================================================================
   common.js - hàm dùng chung cho mọi trang
   - App.api(): gọi API bằng fetch, tự gửi CSRF token, chuẩn hóa lỗi
   - App.money(), App.dateTime(): định dạng tiền / thời gian
   - App.toast(), App.showMessage(): hiển thị thông báo
   - App.escape(): chống chèn HTML khi render dữ liệu
   - App.openModal() / App.closeModal(): hộp thoại
   ===================================================================== */
(function (window, document) {
    'use strict';

    const csrfToken = document.querySelector('meta[name="_csrf"]')?.content || '';
    const csrfHeader = document.querySelector('meta[name="_csrf_header"]')?.content || 'X-CSRF-TOKEN';

    /** Lỗi trả về từ API, giữ lại mã HTTP và lỗi từng trường. */
    class ApiError extends Error {
        constructor(status, message, errors) {
            super(message);
            this.status = status;
            this.errors = errors || {};
        }
    }

    /**
     * Gọi API JSON.
     * @param {string} url
     * @param {{method?: string, body?: any, signal?: AbortSignal}} options
     * @returns {Promise<any>} dữ liệu JSON (hoặc null nếu không có nội dung)
     */
    async function api(url, options = {}) {
        const method = (options.method || 'GET').toUpperCase();
        const headers = { 'Accept': 'application/json' };
        if (options.body !== undefined) {
            headers['Content-Type'] = 'application/json';
        }
        if (method !== 'GET' && csrfToken) {
            headers[csrfHeader] = csrfToken;
        }
        let response;
        try {
            response = await fetch(url, {
                method,
                headers,
                credentials: 'same-origin',
                body: options.body !== undefined ? JSON.stringify(options.body) : undefined,
                signal: options.signal
            });
        } catch (networkError) {
            if (networkError.name === 'AbortError') {
                throw networkError;
            }
            throw new ApiError(0, 'Không kết nối được máy chủ. Vui lòng kiểm tra mạng và thử lại.');
        }
        const text = await response.text();
        let data = null;
        if (text) {
            try {
                data = JSON.parse(text);
            } catch (e) {
                data = null;
            }
        }
        if (!response.ok) {
            const message = (data && data.message) ? data.message : defaultMessage(response.status);
            throw new ApiError(response.status, message, data ? data.errors : {});
        }
        return data;
    }

    function defaultMessage(status) {
        switch (status) {
            case 400: return 'Dữ liệu không hợp lệ.';
            case 401: return 'Vui lòng đăng nhập để tiếp tục.';
            case 403: return 'Bạn không có quyền hoặc phiên làm việc đã hết hạn. Vui lòng tải lại trang.';
            case 404: return 'Không tìm thấy dữ liệu.';
            case 409: return 'Dữ liệu đã thay đổi, vui lòng tải lại.';
            default: return 'Máy chủ đang gặp sự cố, vui lòng thử lại.';
        }
    }

    /** 45000 -> "45.000đ" */
    function money(value) {
        const n = Number(value || 0);
        return n.toLocaleString('vi-VN', { maximumFractionDigits: 0 }) + 'đ';
    }

    /** "2026-11-18T10:15:00" -> "10:15 18/11/2026" */
    function dateTime(iso) {
        if (!iso) return '';
        const d = new Date(iso);
        if (isNaN(d.getTime())) return iso;
        const pad = (x) => String(x).padStart(2, '0');
        return `${pad(d.getHours())}:${pad(d.getMinutes())} ${pad(d.getDate())}/${pad(d.getMonth() + 1)}/${d.getFullYear()}`;
    }

    function timeOnly(iso) {
        if (!iso) return '';
        const d = new Date(iso);
        if (isNaN(d.getTime())) return iso;
        return String(d.getHours()).padStart(2, '0') + ':' + String(d.getMinutes()).padStart(2, '0');
    }

    /** Số phút đã trôi qua kể từ thời điểm iso. */
    function minutesSince(iso) {
        const d = new Date(iso);
        if (isNaN(d.getTime())) return 0;
        return Math.max(0, Math.floor((Date.now() - d.getTime()) / 60000));
    }

    /** yyyy-MM-dd theo giờ máy người dùng. */
    function todayIso() {
        const d = new Date();
        const pad = (x) => String(x).padStart(2, '0');
        return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`;
    }

    /** Chống chèn HTML (XSS) khi đưa dữ liệu vào innerHTML. */
    function escape(value) {
        if (value === null || value === undefined) return '';
        return String(value)
            .replace(/&/g, '&amp;')
            .replace(/</g, '&lt;')
            .replace(/>/g, '&gt;')
            .replace(/"/g, '&quot;')
            .replace(/'/g, '&#39;');
    }

    function badge(status, label) {
        return `<span class="badge badge-${escape(status)}">${escape(label || status)}</span>`;
    }

    /** Thông báo nổi góc màn hình. type: success | error | warning */
    function toast(message, type = 'success') {
        let host = document.getElementById('toastHost');
        if (!host) {
            host = document.createElement('div');
            host.id = 'toastHost';
            host.className = 'toast-host';
            document.body.appendChild(host);
        }
        const el = document.createElement('div');
        el.className = 'toast ' + (type === 'success' ? '' : type);
        el.textContent = message;
        host.appendChild(el);
        setTimeout(() => el.remove(), 4000);
    }

    /** Hiển thị thông báo trong 1 vùng (id). type: success | error | info | warning; message rỗng = xóa. */
    function showMessage(containerId, message, type = 'error') {
        const box = document.getElementById(containerId);
        if (!box) return;
        box.innerHTML = message ? `<div class="alert alert-${type}">${escape(message)}</div>` : '';
    }

    /** Hiển thị lỗi theo từng trường của form (data-error-for="tenTruong"). */
    function showFieldErrors(form, errors) {
        form.querySelectorAll('[data-error-for]').forEach((el) => { el.textContent = ''; });
        form.querySelectorAll('.is-invalid').forEach((el) => el.classList.remove('is-invalid'));
        Object.entries(errors || {}).forEach(([field, msg]) => {
            const holder = form.querySelector(`[data-error-for="${field}"]`);
            if (holder) holder.textContent = msg;
            const input = form.querySelector(`[name="${field}"]`);
            if (input) input.classList.add('is-invalid');
        });
    }

    // ---------- Hộp thoại ----------
    function openModal(id) {
        const modal = document.getElementById(id);
        if (!modal) return;
        modal.hidden = false;
        document.body.classList.add('modal-open');
    }

    function closeModal(id) {
        const modal = document.getElementById(id);
        if (!modal) return;
        modal.hidden = true;
        if (!document.querySelector('.modal:not([hidden])')) {
            document.body.classList.remove('modal-open');
        }
    }

    // Đóng hộp thoại khi bấm nền / nút có data-close / phím Esc
    document.addEventListener('click', (e) => {
        const closer = e.target.closest('[data-close]');
        if (closer) {
            const modal = closer.closest('.modal');
            if (modal) closeModal(modal.id);
        }
    });
    document.addEventListener('keydown', (e) => {
        if (e.key === 'Escape') {
            document.querySelectorAll('.modal:not([hidden])').forEach((m) => closeModal(m.id));
        }
    });

    /** Khóa nút trong lúc gửi request để tránh bấm 2 lần. */
    async function withButtonLock(button, fn) {
        if (!button || button.disabled) return;
        button.disabled = true;
        button.classList.add('is-loading');
        try {
            return await fn();
        } finally {
            button.disabled = false;
            button.classList.remove('is-loading');
        }
    }

    window.App = {
        api, ApiError, money, dateTime, timeOnly, minutesSince, todayIso, escape, badge,
        toast, showMessage, showFieldErrors, openModal, closeModal, withButtonLock
    };
})(window, document);
