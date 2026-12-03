/* =====================================================================
   cart.js (Người 3) - giỏ hàng phía trình duyệt + trang giỏ hàng + checkout
   - Giỏ hàng lưu tạm trong localStorage (KHÔNG phải dữ liệu có thẩm quyền).
   - Giá hiển thị luôn được backend tính lại bằng POST /api/orders/preview.
   - Đặt hàng gửi POST /api/orders chỉ với productId, quantity, sizeId,
     iceLevel, sugarLevel, toppingIds (không gửi giá).
   ===================================================================== */
(function (window, document) {
    'use strict';

    const STORAGE_KEY = 'teashop_cart_v1';
    const MAX_QTY = 50;

    // ---------------------------------------------------------------
    //  1. Kho giỏ hàng (localStorage)
    // ---------------------------------------------------------------
    const Cart = {
        /** @returns {Array<{key, productId, productName, imageUrl, sizeId, sizeName, iceLevel, iceLabel, sugarLevel, toppingIds, toppingNames, quantity, estimatePrice}>} */
        items() {
            try {
                const raw = localStorage.getItem(STORAGE_KEY);
                const list = raw ? JSON.parse(raw) : [];
                return Array.isArray(list) ? list.filter((x) => x && x.productId && x.quantity > 0) : [];
            } catch (e) {
                return [];
            }
        },

        save(list) {
            try {
                localStorage.setItem(STORAGE_KEY, JSON.stringify(list));
            } catch (e) {
                window.App.toast('Trình duyệt không cho lưu giỏ hàng (chế độ ẩn danh?).', 'warning');
            }
            Cart.updateBadge();
        },

        /** Khóa nhận diện 1 dòng: cùng món + cùng tùy chọn thì gộp số lượng. */
        keyOf(item) {
            const tops = (item.toppingIds || []).slice().sort((a, b) => a - b).join('-');
            return [item.productId, item.sizeId || 0, item.iceLevel || '', item.sugarLevel ?? '', tops].join('|');
        },

        add(item) {
            const list = Cart.items();
            const key = Cart.keyOf(item);
            const existing = list.find((x) => x.key === key);
            if (existing) {
                existing.quantity = Math.min(MAX_QTY, existing.quantity + item.quantity);
            } else {
                list.push({ ...item, key, quantity: Math.min(MAX_QTY, item.quantity) });
            }
            Cart.save(list);
        },

        setQuantity(key, quantity) {
            const list = Cart.items();
            const it = list.find((x) => x.key === key);
            if (!it) return;
            it.quantity = Math.max(1, Math.min(MAX_QTY, quantity));
            Cart.save(list);
        },

        remove(key) {
            Cart.save(Cart.items().filter((x) => x.key !== key));
        },

        clear() {
            Cart.save([]);
        },

        count() {
            return Cart.items().reduce((sum, x) => sum + x.quantity, 0);
        },

        /** Dữ liệu gửi lên server: chỉ mã và số lượng, không có giá. */
        toRequestItems() {
            return Cart.items().map((x) => ({
                productId: x.productId,
                quantity: x.quantity,
                sizeId: x.sizeId || null,
                iceLevel: x.iceLevel || null,
                sugarLevel: x.sugarLevel ?? null,
                toppingIds: x.toppingIds || []
            }));
        },

        updateBadge() {
            const n = Cart.count();
            document.querySelectorAll('[data-cart-count]').forEach((el) => { el.textContent = n; });
        }
    };

    function optionText(line) {
        const parts = [];
        if (line.sizeName) parts.push('Size ' + line.sizeName);
        if (line.iceLevelLabel || line.iceLabel) parts.push(line.iceLevelLabel || line.iceLabel);
        if (line.sugarLevel !== null && line.sugarLevel !== undefined) {
            parts.push(line.sugarLevel === 0 ? 'Không đường' : line.sugarLevel + '% đường');
        }
        const tops = line.toppings ? line.toppings.map((t) => t.toppingName) : (line.toppingNames || []);
        if (tops.length) parts.push('Topping: ' + tops.join(', '));
        return parts.join(' • ');
    }

    /**
     * Gọi backend tính giá. Nếu có món lỗi (ngừng bán...), trả về lỗi để hiển thị.
     * @returns {Promise<{preview: object|null, error: App.ApiError|null}>}
     */
    async function fetchPreview() {
        const items = Cart.toRequestItems();
        if (!items.length) return { preview: null, error: null };
        try {
            const preview = await window.App.api('/api/orders/preview', { method: 'POST', body: { items } });
            return { preview, error: null };
        } catch (error) {
            return { preview: null, error };
        }
    }

    /** Từ lỗi dạng "items[2].productId" tìm ra vị trí dòng bị lỗi. */
    function errorIndexes(error) {
        const idx = new Set();
        Object.keys((error && error.errors) || {}).forEach((k) => {
            const m = k.match(/^items\[(\d+)\]/);
            if (m) idx.add(Number(m[1]));
        });
        return idx;
    }

    // ---------------------------------------------------------------
    //  2. Trang giỏ hàng
    // ---------------------------------------------------------------
    async function renderCartPage() {
        const box = document.getElementById('cartItems');
        const list = Cart.items();
        const checkoutBtn = document.getElementById('goCheckout');
        window.App.showMessage('cartMessage', '');

        if (!list.length) {
            box.innerHTML = `<div class="card empty-state">Giỏ hàng đang trống.<br><br>
                <a href="/customer/menu" class="btn btn-primary">Xem menu</a></div>`;
            document.getElementById('cartQty').textContent = '0';
            document.getElementById('cartTotal').textContent = window.App.money(0);
            checkoutBtn.classList.add('hidden');
            return;
        }
        checkoutBtn.classList.remove('hidden');

        const { preview, error } = await fetchPreview();
        const badIdx = errorIndexes(error);
        if (error) {
            window.App.showMessage('cartMessage', error.message + ' Vui lòng xóa hoặc sửa món được đánh dấu đỏ.', 'error');
            checkoutBtn.classList.add('hidden');
        }

        box.innerHTML = list.map((item, i) => {
            const line = preview ? preview.items[i] : null;
            const price = line ? line.lineTotal : item.estimatePrice * item.quantity;
            const unit = line ? line.unitPrice : item.estimatePrice;
            const errMsg = badIdx.has(i) && error && error.errors
                ? Object.entries(error.errors).filter(([k]) => k.startsWith(`items[${i}]`)).map(([, v]) => v).join(' ')
                : '';
            return `
            <article class="cart-item ${badIdx.has(i) ? 'has-error' : ''}" data-key="${window.App.escape(item.key)}">
                <img src="${window.App.escape(item.imageUrl || '/images/default-drink.svg')}" alt=""
                     onerror="this.onerror=null;this.src='/images/default-drink.svg'">
                <div>
                    <h3>${window.App.escape(item.productName)}</h3>
                    <div class="opts">${window.App.escape(optionText(line || item))}</div>
                    <div class="opts">Đơn giá: ${window.App.money(unit)}</div>
                    ${errMsg ? `<div class="item-error">${window.App.escape(errMsg)}</div>` : ''}
                </div>
                <div class="item-right">
                    <div class="qty-control">
                        <button type="button" data-act="dec" ${item.quantity <= 1 ? 'disabled' : ''} aria-label="Giảm">−</button>
                        <input type="number" min="1" max="${MAX_QTY}" value="${item.quantity}" data-act="qty" aria-label="Số lượng">
                        <button type="button" data-act="inc" ${item.quantity >= MAX_QTY ? 'disabled' : ''} aria-label="Tăng">+</button>
                    </div>
                    <span class="line-total">${window.App.money(price)}</span>
                    <button type="button" class="btn btn-link btn-sm" data-act="remove">Xóa</button>
                </div>
            </article>`;
        }).join('');

        const qty = list.reduce((s, x) => s + x.quantity, 0);
        document.getElementById('cartQty').textContent = qty;
        document.getElementById('cartTotal').textContent = preview
            ? window.App.money(preview.totalAmount)
            : '—';
    }

    function bindCartPage() {
        const box = document.getElementById('cartItems');
        box.addEventListener('click', (e) => {
            const btn = e.target.closest('[data-act]');
            if (!btn || btn.tagName === 'INPUT') return;
            const key = btn.closest('.cart-item').dataset.key;
            const item = Cart.items().find((x) => x.key === key);
            if (!item) return;
            if (btn.dataset.act === 'inc') Cart.setQuantity(key, item.quantity + 1);
            if (btn.dataset.act === 'dec') Cart.setQuantity(key, item.quantity - 1);
            if (btn.dataset.act === 'remove') Cart.remove(key);
            renderCartPage();
        });
        box.addEventListener('change', (e) => {
            if (e.target.dataset.act !== 'qty') return;
            const key = e.target.closest('.cart-item').dataset.key;
            let q = parseInt(e.target.value, 10);
            if (!Number.isFinite(q) || q < 1) {
                q = 1;
                window.App.toast('Số lượng phải lớn hơn 0.', 'warning');
            }
            Cart.setQuantity(key, q);
            renderCartPage();
        });
        document.getElementById('clearCart').addEventListener('click', () => {
            if (window.confirm('Xóa toàn bộ món trong giỏ?')) {
                Cart.clear();
                renderCartPage();
            }
        });
        renderCartPage();
    }

    // ---------------------------------------------------------------
    //  3. Trang checkout
    // ---------------------------------------------------------------
    async function renderCheckoutSummary() {
        const box = document.getElementById('checkoutItems');
        const btn = document.getElementById('placeOrderBtn');
        if (!Cart.items().length) {
            box.innerHTML = '<p class="muted">Giỏ hàng đang trống.</p>';
            document.getElementById('checkoutTotal').textContent = window.App.money(0);
            btn.disabled = true;
            window.App.showMessage('checkoutMessage', 'Giỏ hàng đang trống, vui lòng chọn món trước khi đặt hàng.', 'warning');
            return false;
        }
        const { preview, error } = await fetchPreview();
        if (error) {
            box.innerHTML = '';
            btn.disabled = true;
            window.App.showMessage('checkoutMessage', error.message + ' Vui lòng quay lại giỏ hàng để chỉnh sửa.', 'error');
            return false;
        }
        box.innerHTML = preview.items.map((l) => `
            <div class="mini-line">
                <div><strong>${l.quantity}× ${window.App.escape(l.productName)}</strong>
                    <small>${window.App.escape(optionText(l))}</small></div>
                <span>${window.App.money(l.lineTotal)}</span>
            </div>`).join('');
        document.getElementById('checkoutTotal').textContent = window.App.money(preview.totalAmount);
        btn.disabled = false;
        return true;
    }

    async function prefillFromAccount(form) {
        if (document.body.dataset.loggedIn !== 'true') return;
        try {
            const me = await window.App.api('/api/me');
            if (me.fullName && !form.customerName.value) form.customerName.value = me.fullName;
            if (me.phone && !form.phone.value) form.phone.value = me.phone;
            if (me.address && !form.deliveryAddress.value) form.deliveryAddress.value = me.address;
        } catch (e) {
            // Không điền sẵn được cũng không sao
        }
    }

    function validateCheckout(form) {
        const errors = {};
        const name = form.customerName.value.trim();
        const phone = form.phone.value.trim();
        const method = form.querySelector('input[name="deliveryMethod"]:checked').value;
        const address = form.deliveryAddress.value.trim();
        if (!name) errors.customerName = 'Vui lòng nhập họ tên.';
        if (!phone) errors.phone = 'Vui lòng nhập số điện thoại.';
        else if (!/^0\d{9,10}$/.test(phone)) errors.phone = 'Số điện thoại phải gồm 10-11 chữ số và bắt đầu bằng 0.';
        if (method === 'DELIVERY' && !address) errors.deliveryAddress = 'Vui lòng nhập địa chỉ giao hàng.';
        return errors;
    }

    function bindCheckoutPage() {
        const form = document.getElementById('checkoutForm');
        const addressRow = document.getElementById('addressRow');
        const btn = document.getElementById('placeOrderBtn');

        form.querySelectorAll('input[name="deliveryMethod"]').forEach((r) => {
            r.addEventListener('change', () => {
                addressRow.classList.toggle('hidden', r.value === 'PICKUP' && r.checked);
            });
        });

        prefillFromAccount(form);
        renderCheckoutSummary();

        form.addEventListener('submit', async (e) => {
            e.preventDefault();
            // Kiểm tra phía trình duyệt cho nhanh; backend vẫn kiểm tra lại toàn bộ
            const clientErrors = validateCheckout(form);
            window.App.showFieldErrors(form, clientErrors);
            if (Object.keys(clientErrors).length) {
                window.App.showMessage('checkoutMessage', 'Vui lòng kiểm tra lại thông tin.', 'error');
                return;
            }
            const method = form.querySelector('input[name="deliveryMethod"]:checked').value;
            const body = {
                customerName: form.customerName.value.trim(),
                phone: form.phone.value.trim(),
                deliveryMethod: method,
                deliveryAddress: method === 'DELIVERY' ? form.deliveryAddress.value.trim() : '',
                note: form.note.value.trim(),
                items: Cart.toRequestItems()
            };
            await window.App.withButtonLock(btn, async () => {
                window.App.showMessage('checkoutMessage', '');
                try {
                    const order = await window.App.api('/api/orders', { method: 'POST', body });
                    Cart.clear();
                    const url = `/customer/orders/track?orderId=${order.orderId}&phone=${encodeURIComponent(order.phone)}&new=1`;
                    window.location.href = url;
                } catch (error) {
                    window.App.showFieldErrors(form, error.errors);
                    window.App.showMessage('checkoutMessage', error.message, 'error');
                    if (error.status === 404 || Object.keys(error.errors || {}).some((k) => k.startsWith('items'))) {
                        renderCheckoutSummary();
                    }
                }
            });
        });
    }

    // ---------------------------------------------------------------
    //  Khởi động theo trang
    // ---------------------------------------------------------------
    document.addEventListener('DOMContentLoaded', () => {
        Cart.updateBadge();
        const page = document.body.dataset.page;
        if (page === 'cart') bindCartPage();
        if (page === 'checkout') bindCheckoutPage();
    });

    // Đồng bộ số lượng giỏ khi mở nhiều tab
    window.addEventListener('storage', (e) => {
        if (e.key === STORAGE_KEY) Cart.updateBadge();
    });

    window.Cart = Cart;
    window.CartUtil = { optionText };
})(window, document);
