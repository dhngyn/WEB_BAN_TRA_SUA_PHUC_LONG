/* =====================================================================
   staff.js (Người 5) - màn hình nhân viên / quản lý
   - Dashboard: GET /api/staff/orders/stats, /api/staff/orders?status=PENDING,
                /api/staff/reports/daily + /range (chỉ quản lý)
   - Đơn hàng:  GET /api/staff/orders, GET /api/staff/orders/{id},
                PATCH /api/staff/orders/{id}/status
   - Pha chế:   GET /api/staff/orders/kitchen
   - Báo cáo:   GET /api/staff/reports/daily?date=..., /range?from=..&to=..
   Chỉ hiện nút chuyển trạng thái hợp lệ (backend trả về nextStatuses).
   ===================================================================== */
(function (window, document) {
    'use strict';

    const App = window.App;
    const REFRESH_MS = 15000;

    /** Chữ trên nút cho từng trạng thái đích. */
    const ACTION_TEXT = {
        CONFIRMED: '✔ Xác nhận đơn',
        PREPARING: '🍵 Bắt đầu pha chế',
        READY: '✅ Pha xong - Sẵn sàng',
        DELIVERING: '🛵 Bàn giao giao hàng',
        COMPLETED: '🏁 Hoàn tất',
        CANCELLED: '✖ Hủy đơn'
    };

    function setLastRefresh() {
        const el = document.getElementById('lastRefresh');
        if (el) el.textContent = 'cập nhật lúc ' + new Date().toLocaleTimeString('vi-VN');
    }

    /** Lặp lại hàm tải dữ liệu định kỳ; tạm dừng khi tab ẩn hoặc đang mở hộp thoại. */
    function autoRefresh(fn) {
        setInterval(() => {
            if (document.hidden || document.querySelector('.modal:not([hidden])')) return;
            fn(true);
        }, REFRESH_MS);
        const btn = document.getElementById('refreshBtn');
        if (btn) btn.addEventListener('click', () => fn(false));
    }

    // =================================================================
    //  ĐỔI TRẠNG THÁI (dùng chung cho trang Đơn hàng và Pha chế)
    // =================================================================
    let pendingAction = null;          // { order, onDone }
    let partnersLoaded = false;

    /**
     * Thực hiện đổi trạng thái. Hủy đơn / giao hàng sẽ mở hộp thoại để nhập thêm thông tin.
     * @param {object} order   đơn (cần orderId, status)
     * @param {string} target  trạng thái mới
     * @param {HTMLButtonElement} button nút vừa bấm (để khóa chống bấm 2 lần)
     * @param {Function} onDone gọi lại sau khi thành công
     */
    async function changeStatus(order, target, button, onDone) {
        if (target === 'CANCELLED') {
            pendingAction = { order, onDone };
            const modal = document.getElementById('cancelModal');
            modal.querySelector('[data-order-label]').textContent = '#' + order.orderId;
            modal.querySelector('form').reset();
            App.openModal('cancelModal');
            return;
        }
        if (target === 'DELIVERING') {
            pendingAction = { order, onDone };
            await ensurePartners();
            const modal = document.getElementById('deliveryModal');
            modal.querySelector('[data-order-label]').textContent = '#' + order.orderId;
            App.openModal('deliveryModal');
            return;
        }
        await App.withButtonLock(button, () => sendStatus(order.orderId, { status: target }, onDone));
    }

    async function sendStatus(orderId, body, onDone) {
        try {
            const updated = await App.api(`/api/staff/orders/${orderId}/status`, { method: 'PATCH', body });
            App.toast(`Đơn #${orderId}: ${updated.statusLabel}`);
            if (onDone) onDone(updated);
            return true;
        } catch (e) {
            // 409: đơn đã được người khác cập nhật / sai quy trình -> tải lại để đồng bộ
            App.toast(e.message, 'error');
            if (e.status === 409 && onDone) onDone(null);
            return false;
        }
    }

    async function ensurePartners() {
        if (partnersLoaded) return;
        const select = document.querySelector('#deliveryForm select[name="partnerId"]');
        try {
            const partners = await App.api('/api/staff/delivery-partners');
            select.innerHTML = partners.map((p) =>
                `<option value="${p.partnerId}">${App.escape(p.partnerName)} (${App.escape(p.partnerTypeLabel)})</option>`).join('');
            partnersLoaded = true;
        } catch (e) {
            App.toast('Không tải được danh sách đơn vị giao: ' + e.message, 'error');
        }
    }

    function bindStatusModals() {
        const cancelForm = document.getElementById('cancelForm');
        if (cancelForm) {
            cancelForm.addEventListener('submit', async (e) => {
                e.preventDefault();
                if (!pendingAction) return;
                const preset = cancelForm.preset.value;
                const extra = cancelForm.reason.value.trim();
                const reason = [preset, extra].filter(Boolean).join(' - ');
                if (!reason) {
                    App.toast('Vui lòng nhập lý do hủy.', 'warning');
                    return;
                }
                const btn = cancelForm.querySelector('button[type="submit"]');
                const { order, onDone } = pendingAction;
                await App.withButtonLock(btn, async () => {
                    const ok = await sendStatus(order.orderId, { status: 'CANCELLED', cancelReason: reason }, onDone);
                    if (ok) App.closeModal('cancelModal');
                });
            });
        }
        const deliveryForm = document.getElementById('deliveryForm');
        if (deliveryForm) {
            deliveryForm.addEventListener('submit', async (e) => {
                e.preventDefault();
                if (!pendingAction) return;
                const fee = deliveryForm.shippingFee.value === '' ? 0 : Number(deliveryForm.shippingFee.value);
                if (fee < 0) {
                    App.toast('Phí giao không được âm.', 'warning');
                    return;
                }
                const btn = deliveryForm.querySelector('button[type="submit"]');
                const { order, onDone } = pendingAction;
                await App.withButtonLock(btn, async () => {
                    const ok = await sendStatus(order.orderId, {
                        status: 'DELIVERING',
                        partnerId: Number(deliveryForm.partnerId.value),
                        trackingCode: deliveryForm.trackingCode.value.trim(),
                        shippingFee: fee
                    }, onDone);
                    if (ok) {
                        App.closeModal('deliveryModal');
                        deliveryForm.reset();
                    }
                });
            });
        }
    }

    function actionButtons(order) {
        return (order.nextStatuses || []).map((s) => `
            <button type="button" class="btn btn-sm ${s.code === 'CANCELLED' ? 'btn-danger' : 'btn-primary'}"
                    data-next="${s.code}">${ACTION_TEXT[s.code] || s.label}</button>`).join('');
    }

    function itemLines(order) {
        return order.items.map((l) => `
            <li>
                <div><strong>${l.quantity}× ${App.escape(l.productName)}</strong>
                    <small>${App.escape(optionText(l))}</small></div>
                <span>${App.money(l.lineTotal)}</span>
            </li>`).join('');
    }

    function optionText(l) {
        const parts = [];
        if (l.sizeName) parts.push('Size ' + l.sizeName);
        if (l.iceLevelLabel) parts.push(l.iceLevelLabel);
        if (l.sugarLevel !== null && l.sugarLevel !== undefined) parts.push(l.sugarLevel === 0 ? 'Không đường' : l.sugarLevel + '% đường');
        if (l.toppings && l.toppings.length) parts.push('+ ' + l.toppings.map((t) => t.toppingName).join(', '));
        return parts.join(' • ');
    }

    // =================================================================
    //  1. DASHBOARD
    // =================================================================
    let knownPending = new Set();

    async function loadDashboard(silent) {
        const isManager = document.body.dataset.manager === 'true';
        try {
            const [stats, pending] = await Promise.all([
                App.api('/api/staff/orders/stats'),
                App.api('/api/staff/orders?status=PENDING')
            ]);
            setStat('pendingAll', stats.pendingAll);
            setStat('activeAll', stats.activeAll);
            setStat('todayTotal', stats.todayTotal);
            setStat('COMPLETED', stats.todayCounts.COMPLETED);
            setStat('CANCELLED', stats.todayCounts.CANCELLED);

            const list = document.getElementById('pendingList');
            const newOnes = pending.filter((o) => !knownPending.has(o.orderId));
            if (silent && newOnes.length && knownPending.size) {
                App.toast(`Có ${newOnes.length} đơn mới chờ xác nhận!`, 'warning');
            }
            list.innerHTML = pending.length ? pending.slice(0, 8).map((o) => `
                <div class="pending-item ${silent && !knownPending.has(o.orderId) ? 'is-new' : ''}">
                    <div>
                        <strong>#${o.orderId} • ${App.escape(o.customerName)}</strong>
                        <small>${App.timeOnly(o.orderDate)} • ${App.escape(o.itemsSummary)}</small>
                    </div>
                    <a href="/staff/orders?status=PENDING#${o.orderId}" class="btn btn-sm btn-primary">Xử lý</a>
                </div>`).join('') : '<p class="muted">Không có đơn nào đang chờ. 🎉</p>';
            knownPending = new Set(pending.map((o) => o.orderId));

            const activeBox = document.getElementById('activeStatusList');
            if (activeBox) {
                const c = stats.todayCounts;
                activeBox.innerHTML = ['CONFIRMED', 'PREPARING', 'READY', 'DELIVERING'].map((s) => `
                    <div class="pending-item"><span>${App.badge(s, labelOf(s))}</span><strong>${c[s] || 0}</strong></div>`).join('');
            }

            if (isManager) {
                const [daily, range] = await Promise.all([
                    App.api('/api/staff/reports/daily'),
                    App.api('/api/staff/reports/range')
                ]);
                setStat('revenue', App.money(daily.revenue));
                renderBarChart(document.getElementById('revenueChart'), range);
            }
            App.showMessage('dashMessage', '');
            setLastRefresh();
        } catch (e) {
            App.showMessage('dashMessage', 'Không tải được dữ liệu: ' + e.message);
        }
    }

    function setStat(name, value) {
        const el = document.querySelector(`[data-stat="${name}"]`);
        if (el) el.textContent = value ?? 0;
    }

    function labelOf(status) {
        return {
            PENDING: 'Chờ xác nhận', CONFIRMED: 'Đã xác nhận', PREPARING: 'Đang pha chế', READY: 'Sẵn sàng',
            DELIVERING: 'Đang giao', COMPLETED: 'Hoàn tất', CANCELLED: 'Đã hủy'
        }[status] || status;
    }

    function renderBarChart(box, points) {
        if (!box) return;
        if (!points || !points.length) {
            box.innerHTML = '<p class="muted">Chưa có dữ liệu.</p>';
            return;
        }
        const max = Math.max(1, ...points.map((p) => Number(p.revenue)));
        box.innerHTML = points.map((p) => {
            const h = Math.round((Number(p.revenue) / max) * 100);
            const d = new Date(p.date + 'T00:00:00');
            const label = String(d.getDate()).padStart(2, '0') + '/' + String(d.getMonth() + 1).padStart(2, '0');
            return `<div class="bar" title="${label}: ${App.money(p.revenue)} (${p.completedOrders} đơn hoàn tất)">
                <span class="bar-value">${Number(p.revenue) ? Math.round(Number(p.revenue) / 1000) + 'k' : ''}</span>
                <div class="bar-fill" style="height:${h}%"></div>
                <span class="bar-label">${label}</span>
            </div>`;
        }).join('');
    }

    // =================================================================
    //  2. TRANG ĐƠN HÀNG
    // =================================================================
    const orderState = { status: '', date: '', keyword: '', selectedId: null, orders: [] };

    function initOrders() {
        orderState.status = document.body.dataset.initialStatus || '';
        const hashId = window.location.hash.replace('#', '');
        if (hashId) orderState.selectedId = Number(hashId);

        document.querySelectorAll('#statusTabs .tab').forEach((t) => {
            t.classList.toggle('active', t.dataset.status === orderState.status);
            t.addEventListener('click', () => {
                orderState.status = t.dataset.status;
                document.querySelectorAll('#statusTabs .tab').forEach((x) => x.classList.toggle('active', x === t));
                loadOrders(false);
            });
        });
        const filter = document.getElementById('filterForm');
        filter.date.addEventListener('change', () => { orderState.date = filter.date.value; loadOrders(false); });
        let timer = null;
        filter.keyword.addEventListener('input', () => {
            clearTimeout(timer);
            timer = setTimeout(() => { orderState.keyword = filter.keyword.value.trim(); loadOrders(false); }, 300);
        });
        document.getElementById('clearFilter').addEventListener('click', () => {
            filter.reset();
            orderState.date = '';
            orderState.keyword = '';
            loadOrders(false);
        });
        document.getElementById('ordersBody').addEventListener('click', (e) => {
            const row = e.target.closest('tr[data-id]');
            if (row) selectOrder(Number(row.dataset.id));
        });
        document.getElementById('orderDetail').addEventListener('click', async (e) => {
            const btn = e.target.closest('[data-next]');
            if (!btn || !orderState.current) return;
            await changeStatus(orderState.current, btn.dataset.next, btn, afterChange);
        });
        bindStatusModals();
        loadOrders(false);
        autoRefresh(loadOrders);
    }

    async function afterChange() {
        await loadOrders(true);
        if (orderState.selectedId) await selectOrder(orderState.selectedId);
    }

    async function loadOrders(silent) {
        const body = document.getElementById('ordersBody');
        const params = new URLSearchParams();
        if (orderState.status) params.set('status', orderState.status);
        if (orderState.date) params.set('date', orderState.date);
        if (orderState.keyword) params.set('keyword', orderState.keyword);
        if (!silent) body.innerHTML = '<tr><td colspan="7" class="loading">Đang tải...</td></tr>';
        try {
            const orders = await App.api('/api/staff/orders?' + params.toString());
            orderState.orders = orders;
            App.showMessage('ordersMessage', '');
            if (!orders.length) {
                body.innerHTML = '<tr><td colspan="7" class="empty-state">Không có đơn hàng nào phù hợp.</td></tr>';
            } else {
                body.innerHTML = orders.map((o) => `
                    <tr data-id="${o.orderId}" class="${o.orderId === orderState.selectedId ? 'selected' : ''}">
                        <td><strong>#${o.orderId}</strong></td>
                        <td>${App.dateTime(o.orderDate)}</td>
                        <td>${App.escape(o.customerName)}<div class="muted small">${App.escape(o.phone)}</div></td>
                        <td class="items-cell" title="${App.escape(o.itemsSummary)}">${App.escape(o.itemsSummary)}</td>
                        <td>${App.escape(o.deliveryMethodLabel)}</td>
                        <td class="num">${App.money(o.totalAmount)}</td>
                        <td>${App.badge(o.status, o.statusLabel)}</td>
                    </tr>`).join('');
            }
            setLastRefresh();
            if (!silent && orderState.selectedId) selectOrder(orderState.selectedId);
        } catch (e) {
            if (!silent) body.innerHTML = '';
            App.showMessage('ordersMessage', 'Không tải được danh sách đơn: ' + e.message);
        }
    }

    async function selectOrder(id) {
        orderState.selectedId = id;
        window.history.replaceState(null, '', window.location.pathname + window.location.search + '#' + id);
        document.querySelectorAll('#ordersBody tr').forEach((r) => r.classList.toggle('selected', Number(r.dataset.id) === id));
        const box = document.getElementById('orderDetail');
        box.innerHTML = '<div class="loading">Đang tải chi tiết...</div>';
        try {
            const o = await App.api('/api/staff/orders/' + id);
            orderState.current = o;
            box.innerHTML = renderDetail(o);
        } catch (e) {
            orderState.current = null;
            box.innerHTML = `<div class="alert alert-error">${App.escape(e.message)}</div>`;
        }
    }

    function renderDetail(o) {
        return `
            <h2>Đơn #${o.orderId} ${App.badge(o.status, o.statusLabel)}</h2>
            <div class="detail-meta">
                <div><span>Khách hàng</span>${App.escape(o.customerName)}</div>
                <div><span>Điện thoại</span><a href="tel:${App.escape(o.phone)}">${App.escape(o.phone)}</a></div>
                <div><span>Thời gian đặt</span>${App.dateTime(o.orderDate)}</div>
                <div><span>Hình thức</span>${App.escape(o.deliveryMethodLabel)}</div>
                <div style="grid-column:1/-1"><span>Địa chỉ</span>${App.escape(o.deliveryAddress)}</div>
            </div>
            ${o.note ? `<div class="note-box">📝 ${App.escape(o.note)}</div>` : ''}
            ${o.cancelReason ? `<div class="alert alert-error">Lý do hủy: ${App.escape(o.cancelReason)}</div>` : ''}
            <ul class="detail-items">${itemLines(o)}</ul>
            <div class="detail-total"><span>Tổng tiền</span><span>${App.money(o.totalAmount)}</span></div>
            ${o.delivery ? `<div class="note-box">🛵 ${App.escape(o.delivery.partnerName)} • ${App.escape(o.delivery.statusLabel)}
                ${o.delivery.trackingCode ? ' • Mã: ' + App.escape(o.delivery.trackingCode) : ''}
                • Phí giao: ${App.money(o.delivery.shippingFee)}</div>` : ''}
            <div class="action-bar">${o.nextStatuses.length ? actionButtons(o)
                : '<span class="muted">Đơn đã kết thúc, không còn thao tác.</span>'}</div>
            <h3>Lịch sử</h3>
            <ul class="detail-items">
                ${o.history.map((h) => `<li><div><strong>${App.escape(h.toLabel)}</strong>
                    <small>${App.escape(h.changedBy)}${h.note ? ' – ' + App.escape(h.note) : ''}</small></div>
                    <small>${App.dateTime(h.changedAt)}</small></li>`).join('')}
            </ul>`;
    }

    // =================================================================
    //  3. MÀN HÌNH PHA CHẾ
    // =================================================================
    let kitchenOrders = [];

    function initKitchen() {
        document.querySelector('.kitchen-board').addEventListener('click', async (e) => {
            const btn = e.target.closest('[data-next]');
            if (!btn) return;
            const id = Number(btn.closest('[data-order]').dataset.order);
            const order = kitchenOrders.find((o) => o.orderId === id);
            if (order) await changeStatus(order, btn.dataset.next, btn, () => loadKitchen(true));
        });
        bindStatusModals();
        loadKitchen(false);
        autoRefresh(loadKitchen);
    }

    async function loadKitchen() {
        try {
            kitchenOrders = await App.api('/api/staff/orders/kitchen');
            ['CONFIRMED', 'PREPARING', 'READY'].forEach((s) => {
                const col = document.querySelector(`[data-kcol="${s}"]`);
                const list = kitchenOrders.filter((o) => o.status === s);
                col.innerHTML = list.length ? list.map(kitchenCard).join('') : '<p class="muted center">Trống</p>';
            });
            App.showMessage('kitchenMessage', '');
            setLastRefresh();
        } catch (e) {
            App.showMessage('kitchenMessage', 'Không tải được đơn: ' + e.message);
        }
    }

    function kitchenCard(o) {
        const mins = App.minutesSince(o.orderDate);
        // Chỉ hiện nút tiến tới (không hiện nút hủy trên màn hình pha chế)
        const next = (o.nextStatuses || []).filter((s) => s.code !== 'CANCELLED');
        return `
        <article class="kcard" data-order="${o.orderId}">
            <header>
                <strong>#${o.orderId}</strong>
                <span class="age ${mins >= 15 ? 'late' : ''}">${mins} phút trước</span>
            </header>
            <div class="muted small">${App.escape(o.customerName)} • ${App.escape(o.deliveryMethodLabel)}</div>
            ${o.note ? `<div class="note-box">📝 ${App.escape(o.note)}</div>` : ''}
            ${(o.stockWarnings || []).length ? `<div class="stock-warning">⚠️ Không đủ nguyên liệu để pha:
                <ul>${o.stockWarnings.map((w) => `<li>${App.escape(w)}</li>`).join('')}</ul></div>` : ''}
            <ul>${o.items.map((l) => `<li><b>${l.quantity}×</b> ${App.escape(l.productName)}
                <small>${App.escape(optionText(l))}</small>${recipeList(l)}</li>`).join('')}</ul>
            <div class="action-bar">${next.map((s) => `<button type="button" class="btn btn-sm btn-primary" data-next="${s.code}">
                ${ACTION_TEXT[s.code] || s.label}</button>`).join('')}</div>
        </article>`;
    }

    /** Định lượng nguyên liệu của 1 dòng món (đã nhân số ly) - phần "chế biến món". */
    function recipeList(l) {
        const lines = l.recipe || [];
        if (!lines.length) return '<div class="recipe-missing">Chưa có công thức (không trừ kho)</div>';
        const num = (v) => Number(v).toLocaleString('vi-VN', { maximumFractionDigits: 2 });
        return `<ul class="recipe">${lines.map((r) => `<li class="${r.source === 'TOPPING' ? 'topping' : ''}">
            <span>${App.escape(r.ingredientName)}</span><span>${num(r.total)} ${App.escape(r.unit)}</span></li>`).join('')}</ul>`;
    }

    // =================================================================
    //  4. BÁO CÁO
    // =================================================================
    function initReports() {
        const input = document.getElementById('reportDate');
        input.value = App.todayIso();
        input.max = App.todayIso();
        input.addEventListener('change', loadReport);
        document.getElementById('printReport').addEventListener('click', () => window.print());
        loadReport();
    }

    async function loadReport() {
        const date = document.getElementById('reportDate').value || App.todayIso();
        const to = new Date(date + 'T00:00:00');
        const from = new Date(to);
        from.setDate(from.getDate() - 6);
        const iso = (d) => `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`;
        try {
            const [r, range] = await Promise.all([
                App.api('/api/staff/reports/daily?date=' + date),
                App.api(`/api/staff/reports/range?from=${iso(from)}&to=${iso(to)}`)
            ]);
            document.querySelector('[data-report="revenue"]').textContent = App.money(r.revenue);
            document.querySelector('[data-report="averageOrderValue"]').textContent = App.money(r.averageOrderValue);
            ['completedOrders', 'cancelledOrders', 'inProgressOrders', 'totalOrders'].forEach((k) => {
                document.querySelector(`[data-report="${k}"]`).textContent = r[k];
            });
            document.getElementById('topProducts').innerHTML = r.topProducts.length
                ? r.topProducts.map((p, i) => `<tr><td>${i + 1}</td><td>${App.escape(p.productName)}</td>
                    <td class="num">${p.quantity}</td><td class="num">${App.money(p.revenue)}</td></tr>`).join('')
                : '<tr><td colspan="4" class="empty-state">Chưa có đơn hoàn tất trong ngày.</td></tr>';
            renderBarChart(document.getElementById('revenueChart'), range);
            document.getElementById('rangeTable').innerHTML = range.slice().reverse().map((p) => `
                <tr><td>${p.date.split('-').reverse().join('/')}</td><td class="num">${p.totalOrders}</td>
                <td class="num">${p.completedOrders}</td><td class="num">${p.cancelledOrders}</td>
                <td class="num">${App.money(p.revenue)}</td></tr>`).join('');
            App.showMessage('reportMessage', '');
        } catch (e) {
            App.showMessage('reportMessage', 'Không tải được báo cáo: ' + e.message);
        }
    }

    // =================================================================
    //  Khởi động theo trang
    // =================================================================
    document.addEventListener('DOMContentLoaded', () => {
        const page = document.body.dataset.page;
        if (page === 'dashboard') {
            loadDashboard(false);
            autoRefresh(loadDashboard);
        }
        if (page === 'orders') initOrders();
        if (page === 'kitchen') initKitchen();
        if (page === 'reports') initReports();
    });
})(window, document);
