/* =====================================================================
   customer.js (Người 3) - các trang khách hàng
   - Menu: tải danh mục + sản phẩm qua API (GET /api/categories, /api/products)
   - Bảng chọn tùy chọn: size / đá / đường / topping / số lượng (GET /api/options)
   - Tra cứu đơn (GET /api/orders/{id}?phone=) + khách tự hủy đơn
   - Đơn của tôi (GET /api/me/orders)
   ===================================================================== */
(function (window, document) {
    'use strict';

    const App = window.App;
    let optionsCache = null;

    async function loadOptions() {
        if (!optionsCache) {
            optionsCache = await App.api('/api/options');
        }
        return optionsCache;
    }

    // =================================================================
    //  1. TRANG MENU
    // =================================================================
    const menuState = { categoryId: '', keyword: '', products: [] };

    async function initMenu() {
        const tabs = document.getElementById('categoryTabs');
        const keywordInput = document.getElementById('keyword');
        menuState.categoryId = tabs.dataset.selected || '';
        menuState.keyword = keywordInput.value.trim();

        // Danh mục từ API
        try {
            const categories = await App.api('/api/categories');
            tabs.innerHTML = '<button type="button" class="tab" data-category="">Tất cả</button>' +
                categories.map((c) => `<button type="button" class="tab" data-category="${c.categoryId}">${App.escape(c.categoryName)}</button>`).join('');
        } catch (e) {
            App.showMessage('menuMessage', 'Không tải được danh mục: ' + e.message);
        }
        markActiveTab();

        tabs.addEventListener('click', (e) => {
            const btn = e.target.closest('.tab');
            if (!btn) return;
            menuState.categoryId = btn.dataset.category;
            markActiveTab();
            loadProducts();
        });

        let timer = null;
        keywordInput.addEventListener('input', () => {
            clearTimeout(timer);
            timer = setTimeout(() => {
                menuState.keyword = keywordInput.value.trim();
                loadProducts();
            }, 300);
        });

        document.getElementById('productGrid').addEventListener('click', (e) => {
            const btn = e.target.closest('[data-add]');
            if (!btn) return;
            const product = menuState.products.find((p) => String(p.productId) === btn.dataset.add);
            if (product) openOptionModal(product);
        });

        loadProducts();
    }

    function markActiveTab() {
        document.querySelectorAll('#categoryTabs .tab').forEach((t) => {
            t.classList.toggle('active', (t.dataset.category || '') === String(menuState.categoryId || ''));
        });
    }

    async function loadProducts() {
        const grid = document.getElementById('productGrid');
        grid.innerHTML = '<div class="loading">Đang tải menu...</div>';
        App.showMessage('menuMessage', '');
        const params = new URLSearchParams();
        if (menuState.categoryId) params.set('categoryId', menuState.categoryId);
        if (menuState.keyword) params.set('keyword', menuState.keyword);
        // Cập nhật URL để có thể chia sẻ / tải lại trang
        const qs = params.toString();
        window.history.replaceState(null, '', '/customer/menu' + (qs ? '?' + qs : ''));
        try {
            const products = await App.api('/api/products' + (qs ? '?' + qs : ''));
            menuState.products = products;
            if (!products.length) {
                grid.innerHTML = `<div class="empty-state">${menuState.keyword
                    ? 'Không tìm thấy món phù hợp với "' + App.escape(menuState.keyword) + '".'
                    : 'Hiện chưa có sản phẩm nào trong mục này.'}</div>`;
                return;
            }
            grid.innerHTML = products.map(productCard).join('');
        } catch (e) {
            grid.innerHTML = '';
            App.showMessage('menuMessage', 'Không tải được menu: ' + e.message);
        }
    }

    function productCard(p) {
        return `
        <article class="product-card">
            <a href="/customer/products/${p.productId}" class="product-thumb">
                <img src="${App.escape(p.imageUrl)}" alt="${App.escape(p.productName)}" loading="lazy"
                     onerror="this.onerror=null;this.src='/images/default-drink.svg'">
            </a>
            <div class="product-body">
                <span class="product-cat">${App.escape(p.categoryName)}</span>
                <h3>${App.escape(p.productName)}</h3>
                <p class="product-desc">${App.escape(p.description || '')}</p>
                <div class="product-foot">
                    <span class="price">${App.money(p.price)}</span>
                    <button type="button" class="btn btn-primary btn-sm" data-add="${p.productId}">+ Thêm</button>
                </div>
            </div>
        </article>`;
    }

    async function openOptionModal(product) {
        const panel = document.getElementById('optionPanel');
        panel.innerHTML = '<div class="loading">Đang tải tùy chọn...</div>';
        App.openModal('optionModal');
        try {
            const options = await loadOptions();
            renderOptionPanel(panel, product, options, () => App.closeModal('optionModal'));
        } catch (e) {
            panel.innerHTML = `<div class="alert alert-error">${App.escape(e.message)}</div>`;
        }
    }

    // =================================================================
    //  2. BẢNG CHỌN TÙY CHỌN (dùng chung cho hộp thoại menu và trang chi tiết)
    // =================================================================
    /**
     * @param {HTMLElement} panel  vùng chứa
     * @param {object} product     sản phẩm từ API
     * @param {object} options     dữ liệu /api/options
     * @param {Function} onAdded   gọi sau khi thêm vào giỏ
     * @param {boolean} showHead   hiện ảnh + tên (dùng trong hộp thoại)
     */
    function renderOptionPanel(panel, product, options, onAdded, showHead = true) {
        const maxTop = options.maxToppingsPerItem;
        const maxQty = options.maxQuantityPerItem;
        const defaultSize = options.sizes.length ? options.sizes[0].sizeId : '';

        panel.innerHTML = `
        <div class="option-panel">
            ${showHead ? `
            <div class="option-head">
                <img src="${App.escape(product.imageUrl)}" alt="" onerror="this.onerror=null;this.src='/images/default-drink.svg'">
                <div>
                    <h2 id="optionTitle">${App.escape(product.productName)}</h2>
                    <div class="base-price">${App.money(product.price)}</div>
                </div>
            </div>` : `
            <span class="product-cat">${App.escape(product.categoryName)}</span>
            <h2 id="optionTitle">${App.escape(product.productName)}</h2>
            <div class="base-price">${App.money(product.price)}</div>`}
            <p class="desc">${App.escape(product.description || '')}</p>
            <form data-option-form>
                ${options.sizes.length ? `
                <div class="option-group">
                    <h4>Chọn size</h4>
                    <div class="choice-group">
                        ${options.sizes.map((s) => `
                        <label class="choice"><input type="radio" name="sizeId" value="${s.sizeId}" ${s.sizeId === defaultSize ? 'checked' : ''}>
                            ${App.escape(s.sizeName)} ${Number(s.extraPrice) > 0 ? '(+' + App.money(s.extraPrice) + ')' : ''}</label>`).join('')}
                    </div>
                </div>` : ''}
                <div class="option-group">
                    <h4>Mức đá</h4>
                    <div class="choice-group">
                        ${options.iceLevels.map((l) => `
                        <label class="choice"><input type="radio" name="iceLevel" value="${l.code}" ${l.code === options.defaultIceLevel ? 'checked' : ''}>
                            ${App.escape(l.label)}</label>`).join('')}
                    </div>
                </div>
                <div class="option-group">
                    <h4>Mức đường</h4>
                    <div class="choice-group">
                        ${options.sugarLevels.map((l) => `
                        <label class="choice"><input type="radio" name="sugarLevel" value="${l.code}" ${Number(l.code) === options.defaultSugarLevel ? 'checked' : ''}>
                            ${App.escape(l.label)}</label>`).join('')}
                    </div>
                </div>
                ${options.toppings.length ? `
                <div class="option-group">
                    <h4>Topping <small>tối đa ${maxTop}</small></h4>
                    <div class="choice-group" data-topping-group>
                        ${options.toppings.map((t) => `
                        <label class="choice"><input type="checkbox" name="toppingIds" value="${t.toppingId}">
                            ${App.escape(t.toppingName)} (+${App.money(t.price)})</label>`).join('')}
                    </div>
                </div>` : ''}
                <div class="option-foot">
                    <div class="qty-control">
                        <button type="button" data-qty="-1" aria-label="Giảm">−</button>
                        <input type="number" name="quantity" value="1" min="1" max="${maxQty}" aria-label="Số lượng">
                        <button type="button" data-qty="1" aria-label="Tăng">+</button>
                    </div>
                    <span class="option-total" data-total>${App.money(product.price)}</span>
                    <button type="submit" class="btn btn-primary">Thêm vào giỏ</button>
                </div>
                <p class="muted small">Giá tạm tính; giá cuối cùng do hệ thống tính khi đặt hàng.</p>
            </form>
        </div>`;

        const form = panel.querySelector('[data-option-form]');
        const qtyInput = form.querySelector('input[name="quantity"]');

        function readSelection() {
            const sizeInput = form.querySelector('input[name="sizeId"]:checked');
            const size = sizeInput ? options.sizes.find((s) => String(s.sizeId) === sizeInput.value) : null;
            const ice = form.querySelector('input[name="iceLevel"]:checked');
            const sugar = form.querySelector('input[name="sugarLevel"]:checked');
            const toppingIds = Array.from(form.querySelectorAll('input[name="toppingIds"]:checked')).map((x) => Number(x.value));
            const toppings = options.toppings.filter((t) => toppingIds.includes(t.toppingId));
            let qty = parseInt(qtyInput.value, 10);
            if (!Number.isFinite(qty) || qty < 1) qty = 1;
            if (qty > maxQty) qty = maxQty;
            const unit = Number(product.price) + (size ? Number(size.extraPrice) : 0)
                + toppings.reduce((s, t) => s + Number(t.price), 0);
            return { size, ice, sugar, toppingIds, toppings, qty, unit };
        }

        function refresh() {
            const sel = readSelection();
            form.querySelector('[data-total]').textContent = App.money(sel.unit * sel.qty);
            // Khóa các topping còn lại khi đã chọn đủ
            const reached = sel.toppingIds.length >= maxTop;
            form.querySelectorAll('input[name="toppingIds"]').forEach((cb) => {
                cb.disabled = reached && !cb.checked;
                cb.closest('.choice').classList.toggle('disabled', cb.disabled);
            });
            form.querySelector('[data-qty="-1"]').disabled = sel.qty <= 1;
            form.querySelector('[data-qty="1"]').disabled = sel.qty >= maxQty;
        }

        form.addEventListener('change', refresh);
        form.addEventListener('input', refresh);
        form.querySelectorAll('[data-qty]').forEach((b) => b.addEventListener('click', () => {
            let q = (parseInt(qtyInput.value, 10) || 1) + Number(b.dataset.qty);
            qtyInput.value = Math.max(1, Math.min(maxQty, q));
            refresh();
        }));

        form.addEventListener('submit', (e) => {
            e.preventDefault();
            const sel = readSelection();
            if (parseInt(qtyInput.value, 10) < 1 || !Number.isFinite(parseInt(qtyInput.value, 10))) {
                App.toast('Số lượng phải lớn hơn 0.', 'warning');
                qtyInput.value = 1;
                refresh();
                return;
            }
            window.Cart.add({
                productId: product.productId,
                productName: product.productName,
                imageUrl: product.imageUrl,
                sizeId: sel.size ? sel.size.sizeId : null,
                sizeName: sel.size ? sel.size.sizeName : null,
                iceLevel: sel.ice ? sel.ice.value : null,
                iceLabel: sel.ice ? sel.ice.closest('label').textContent.trim() : null,
                sugarLevel: sel.sugar ? Number(sel.sugar.value) : null,
                toppingIds: sel.toppingIds,
                toppingNames: sel.toppings.map((t) => t.toppingName),
                quantity: sel.qty,
                estimatePrice: sel.unit
            });
            App.toast(`Đã thêm ${sel.qty} × ${product.productName} vào giỏ.`);
            if (onAdded) onAdded();
        });

        refresh();
    }

    // =================================================================
    //  3. TRANG CHI TIẾT SẢN PHẨM
    // =================================================================
    async function initProductDetail() {
        const panel = document.getElementById('optionPanel');
        const id = document.body.dataset.productId;
        try {
            const [product, options] = await Promise.all([App.api('/api/products/' + id), loadOptions()]);
            renderOptionPanel(panel, product, options, null, false);
        } catch (e) {
            panel.innerHTML = `<div class="alert alert-error">${App.escape(e.message)}</div>`;
        }
    }

    // =================================================================
    //  4. TRA CỨU ĐƠN
    // =================================================================
    const FLOW_DELIVERY = ['PENDING', 'CONFIRMED', 'PREPARING', 'READY', 'DELIVERING', 'COMPLETED'];
    const FLOW_PICKUP = ['PENDING', 'CONFIRMED', 'PREPARING', 'READY', 'COMPLETED'];
    const STATUS_LABEL = {
        PENDING: 'Chờ xác nhận', CONFIRMED: 'Đã xác nhận', PREPARING: 'Đang pha chế', READY: 'Sẵn sàng',
        DELIVERING: 'Đang giao', COMPLETED: 'Hoàn tất', CANCELLED: 'Đã hủy'
    };

    function initTrack() {
        const form = document.getElementById('trackForm');
        const params = new URLSearchParams(window.location.search);
        form.addEventListener('submit', (e) => {
            e.preventDefault();
            const id = form.orderId.value.trim();
            const phone = form.phone.value.trim();
            if (!id || Number(id) < 1) {
                App.showMessage('trackMessage', 'Vui lòng nhập mã đơn hàng hợp lệ.');
                return;
            }
            const qs = new URLSearchParams({ orderId: id });
            if (phone) qs.set('phone', phone);
            window.history.replaceState(null, '', '/customer/orders/track?' + qs.toString());
            loadOrder(id, phone, false);
        });
        if (params.get('orderId')) {
            loadOrder(params.get('orderId'), params.get('phone') || '', params.get('new') === '1');
        }
    }

    async function loadOrder(id, phone, isNew) {
        const box = document.getElementById('orderResult');
        App.showMessage('trackMessage', '');
        box.innerHTML = '<div class="loading">Đang tra cứu...</div>';
        try {
            const url = `/api/orders/${encodeURIComponent(id)}` + (phone ? `?phone=${encodeURIComponent(phone)}` : '');
            const order = await App.api(url);
            box.innerHTML = renderOrder(order, isNew);
            const cancelBtn = box.querySelector('[data-cancel]');
            if (cancelBtn) {
                cancelBtn.addEventListener('click', () => cancelOrder(order, phone, cancelBtn));
            }
        } catch (e) {
            box.innerHTML = '';
            App.showMessage('trackMessage', e.message);
        }
    }

    function renderOrder(o, isNew) {
        const flow = o.deliveryMethod === 'PICKUP' ? FLOW_PICKUP : FLOW_DELIVERY;
        const reachedIdx = flow.indexOf(o.status);
        const progress = o.status === 'CANCELLED'
            ? `<div class="alert alert-error">Đơn đã hủy${o.cancelReason ? ': ' + App.escape(o.cancelReason) : ''}.</div>`
            : `<div class="progress-steps">${flow.map((s, i) =>
                `<div class="step ${i <= reachedIdx ? 'done' : ''}">${STATUS_LABEL[s]}</div>`).join('')}</div>`;

        return `
        ${isNew ? `<div class="success-banner">
            <h2>🎉 Đặt hàng thành công!</h2>
            <p>Mã đơn của bạn là <strong>#${o.orderId}</strong>. Hãy lưu lại mã đơn và số điện thoại để tra cứu.</p>
        </div>` : ''}
        <article class="card order-card">
            <div class="order-card-head">
                <div>
                    <h2>Đơn #${o.orderId}</h2>
                    <span class="muted">Đặt lúc ${App.dateTime(o.orderDate)}</span>
                </div>
                ${App.badge(o.status, o.statusLabel)}
            </div>
            ${progress}
            <div class="order-meta">
                <div><span>Người nhận</span>${App.escape(o.customerName)}</div>
                <div><span>Điện thoại</span>${App.escape(o.phone)}</div>
                <div><span>Hình thức</span>${App.escape(o.deliveryMethodLabel)}</div>
                <div><span>Địa chỉ</span>${App.escape(o.deliveryAddress)}</div>
                ${o.note ? `<div><span>Ghi chú</span>${App.escape(o.note)}</div>` : ''}
                ${o.delivery ? `<div><span>Đơn vị giao</span>${App.escape(o.delivery.partnerName)}${o.delivery.trackingCode ? ' – ' + App.escape(o.delivery.trackingCode) : ''}</div>` : ''}
            </div>
            <div>
                ${o.items.map((l) => `
                <div class="mini-line">
                    <div><strong>${l.quantity}× ${App.escape(l.productName)}</strong>
                        <small>${App.escape(window.CartUtil.optionText(l))}</small>
                        <small>Đơn giá ${App.money(l.unitPrice)}</small></div>
                    <span>${App.money(l.lineTotal)}</span>
                </div>`).join('')}
                <div class="summary-row total"><span>Tổng cộng</span><strong>${App.money(o.totalAmount)}</strong></div>
            </div>
            ${o.history && o.history.length ? `
            <h3>Lịch sử trạng thái</h3>
            <ul class="timeline">
                ${o.history.slice().reverse().map((h) => `
                <li><strong>${App.escape(h.toLabel)}</strong>${h.note ? ' – ' + App.escape(h.note) : ''}
                    <time>${App.dateTime(h.changedAt)}</time></li>`).join('')}
            </ul>` : ''}
            ${o.status === 'PENDING' ? `
            <div class="form-actions">
                <button type="button" class="btn btn-danger btn-sm" data-cancel>Hủy đơn</button>
            </div>` : ''}
        </article>`;
    }

    async function cancelOrder(order, phone, button) {
        const reason = window.prompt('Lý do hủy đơn (có thể để trống):', '');
        if (reason === null) return;
        await App.withButtonLock(button, async () => {
            try {
                await App.api(`/api/orders/${order.orderId}/cancel`, {
                    method: 'POST',
                    body: { phone: phone || order.phone, reason }
                });
                App.toast('Đã hủy đơn #' + order.orderId);
                loadOrder(order.orderId, phone || order.phone, false);
            } catch (e) {
                App.showMessage('trackMessage', e.message);
            }
        });
    }

    // =================================================================
    //  5. ĐƠN CỦA TÔI
    // =================================================================
    async function initMyOrders() {
        const body = document.getElementById('myOrdersBody');
        try {
            const orders = await App.api('/api/me/orders');
            if (!orders.length) {
                body.innerHTML = '<tr><td colspan="7" class="empty-state">Bạn chưa có đơn hàng nào. <a href="/customer/menu">Đặt món ngay</a></td></tr>';
                return;
            }
            body.innerHTML = orders.map((o) => `
                <tr>
                    <td><strong>#${o.orderId}</strong></td>
                    <td>${App.dateTime(o.orderDate)}</td>
                    <td class="items-cell" title="${App.escape(o.itemsSummary)}">${App.escape(o.itemsSummary)}</td>
                    <td>${App.escape(o.deliveryMethodLabel)}</td>
                    <td class="num">${App.money(o.totalAmount)}</td>
                    <td>${App.badge(o.status, o.statusLabel)}</td>
                    <td><a href="/customer/orders/track?orderId=${o.orderId}" class="btn btn-sm btn-outline">Chi tiết</a></td>
                </tr>`).join('');
        } catch (e) {
            body.innerHTML = '';
            App.showMessage('myOrdersMessage', e.message);
        }
    }

    // =================================================================
    //  Khởi động theo trang
    // =================================================================
    document.addEventListener('DOMContentLoaded', () => {
        const page = document.body.dataset.page;
        if (page === 'menu') initMenu();
        if (page === 'product-detail') initProductDetail();
        if (page === 'track') initTrack();
        if (page === 'my-orders') initMyOrders();
    });
})(window, document);
