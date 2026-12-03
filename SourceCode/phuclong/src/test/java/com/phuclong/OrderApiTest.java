package com.phuclong;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/** Kiểm thử API theo đúng hợp đồng mục 6 (mã HTTP, JSON, phân quyền, CSRF). */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class OrderApiTest {

    @Autowired
    private MockMvc mvc;

    private static final String VALID_ORDER = """
            {"customerName":"Nguyen Van A","phone":"0900000000","deliveryAddress":"Thu Duc, TP. Ho Chi Minh",
             "note":"Ít đá, ít đường","items":[{"productId":1,"quantity":2},{"productId":3,"quantity":1}]}
            """;

    @Test
    @DisplayName("TC01 (API) - GET /api/products trả 4 sản phẩm đang bán, không có món ẩn")
    void listProducts() throws Exception {
        mvc.perform(get("/api/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(4)))
                .andExpect(jsonPath("$[0].imageUrl").value("/images/default-drink.svg"));
        mvc.perform(get("/api/products/4")).andExpect(status().isNotFound());
        mvc.perform(get("/api/categories")).andExpect(jsonPath("$", hasSize(2)));
    }

    @Test
    @DisplayName("TC04 (API) - POST /api/orders hợp lệ => 201 + Location")
    void createOrder201() throws Exception {
        mvc.perform(post("/api/orders").with(csrf()).contentType(MediaType.APPLICATION_JSON).content(VALID_ORDER))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.orderId").value(greaterThan(0)))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.totalAmount").value(132000.0));
    }

    @Test
    @DisplayName("TC07 - Giả mạo unitPrice/totalAmount từ trình duyệt bị bỏ qua")
    void ignoreFakePrices() throws Exception {
        String fake = """
                {"customerName":"Hacker","phone":"0900000000","deliveryAddress":"HCM","totalAmount":1000,
                 "items":[{"productId":1,"quantity":2,"unitPrice":1,"lineTotal":2}]}
                """;
        mvc.perform(post("/api/orders").with(csrf()).contentType(MediaType.APPLICATION_JSON).content(fake))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.items[0].unitPrice").value(45000.0))
                .andExpect(jsonPath("$.totalAmount").value(90000.0));
    }

    @Test
    @DisplayName("TC05/TC06 (API) - quantity 0 => 400; productId không tồn tại => 404; giỏ rỗng => 400")
    void badRequests() throws Exception {
        mvc.perform(post("/api/orders").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_ORDER.replace("\"quantity\":2", "\"quantity\":0")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").exists());
        mvc.perform(post("/api/orders").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_ORDER.replace("\"productId\":3", "\"productId\":999")))
                .andExpect(status().isNotFound());
        mvc.perform(post("/api/orders").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"customerName\":\"A\",\"phone\":\"0900000000\",\"deliveryAddress\":\"x\",\"items\":[]}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/orders").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_ORDER.replace("0900000000", "12345")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.phone").exists());
    }

    @Test
    @DisplayName("Thiếu CSRF token => 403 (CSRF không bị tắt)")
    void csrfRequired() throws Exception {
        mvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON).content(VALID_ORDER))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Phân quyền: chưa đăng nhập => 401; khách hàng => 403; nhân viên => 200; báo cáo chỉ quản lý")
    void security() throws Exception {
        mvc.perform(get("/api/staff/orders")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/staff/orders").with(user("user").roles("CUSTOMER"))).andExpect(status().isForbidden());
        mvc.perform(get("/api/staff/orders").with(user("staff").roles("STAFF"))).andExpect(status().isOk());
        mvc.perform(get("/api/staff/reports/daily").with(user("staff").roles("STAFF"))).andExpect(status().isForbidden());
        mvc.perform(get("/api/staff/reports/daily").with(user("admin").roles("MANAGER"))).andExpect(status().isOk());
    }

    @Test
    @DisplayName("TC08-TC10 (API) - nhân viên thấy đơn PENDING, PATCH hợp lệ 200, sai quy trình 409")
    void staffFlow() throws Exception {
        String body = mvc.perform(post("/api/orders").with(csrf()).contentType(MediaType.APPLICATION_JSON).content(VALID_ORDER))
                .andReturn().getResponse().getContentAsString();
        String id = body.replaceAll("^.*?\"orderId\":(\\d+).*$", "$1");

        mvc.perform(get("/api/staff/orders?status=PENDING").with(user("staff").roles("STAFF")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].orderId").value(Integer.parseInt(id)));
        mvc.perform(patch("/api/staff/orders/" + id + "/status").with(csrf()).with(user("staff").roles("STAFF"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"COMPLETED\"}"))
                .andExpect(status().isConflict());
        mvc.perform(patch("/api/staff/orders/" + id + "/status").with(csrf()).with(user("staff").roles("STAFF"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"CONFIRMED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONFIRMED"))
                .andExpect(jsonPath("$.statusLabel").value("Đã xác nhận"));
        mvc.perform(get("/api/staff/orders/" + id).with(user("staff").roles("STAFF")))
                .andExpect(jsonPath("$.items", hasSize(2)))
                .andExpect(jsonPath("$.history", hasSize(2)));
    }

    @Test
    @DisplayName("Kho (trang HTML): nhân viên xem & nhập kho được; chỉ quản lý được kiểm kê và quản trị nguyên liệu/công thức")
    void inventoryPages() throws Exception {
        var staff = user("staff").roles("STAFF");
        var admin = user("admin").roles("MANAGER");
        mvc.perform(get("/staff/inventory").with(staff)).andExpect(status().isOk())
                .andExpect(content().string(containsString("Nguyên liệu hiếm")));
        mvc.perform(get("/staff/inventory/history").with(staff)).andExpect(status().isOk());
        mvc.perform(get("/staff/dashboard").with(staff)).andExpect(status().isOk())
                .andExpect(content().string(containsString("Nguyên liệu sắp hết")));
        mvc.perform(post("/staff/inventory/import").with(csrf()).with(staff)
                        .param("ingredientId", "1").param("quantity", "200"))
                .andExpect(redirectedUrl("/staff/inventory"))
                .andExpect(flash().attributeExists("success"));
        mvc.perform(get("/staff/inventory/history?ingredientId=1&type=IMPORT").with(staff))
                .andExpect(content().string(containsString("+200")));
        // Nhân viên không được kiểm kê / vào trang quản trị kho
        mvc.perform(post("/admin/inventory/adjust").with(csrf()).with(staff)
                        .param("ingredientId", "1").param("actualQuantity", "0").param("reason", "x"))
                .andExpect(redirectedUrl("/access-denied"));
        mvc.perform(get("/admin/ingredients").with(staff)).andExpect(redirectedUrl("/access-denied"));
        // Quản lý
        mvc.perform(post("/admin/inventory/adjust").with(csrf()).with(admin)
                        .param("ingredientId", "1").param("actualQuantity", "1100").param("reason", "Kiểm kê"))
                .andExpect(redirectedUrl("/staff/inventory"))
                .andExpect(flash().attributeExists("success"));
        mvc.perform(get("/admin/ingredients").with(admin)).andExpect(status().isOk());
        mvc.perform(get("/admin/products").with(admin)).andExpect(status().isOk())
                .andExpect(content().string(containsString("Thêm công thức")));
        mvc.perform(get("/admin/products/1/recipe").with(admin)).andExpect(status().isOk())
                .andExpect(content().string(containsString("Hồng trà")));
        mvc.perform(post("/admin/products/1/recipe").with(csrf()).with(admin)
                        .param("rows[0].ingredientId", "1").param("rows[0].quantities[1]", "9")
                        .param("rows[0].quantities[2]", "12"))
                .andExpect(redirectedUrl("/admin/products/1/recipe"));
        mvc.perform(get("/admin/options").with(admin)).andExpect(status().isOk())
                .andExpect(content().string(containsString("Trân châu đen 50 g")));
    }
}
