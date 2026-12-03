# BƯỚC 1 – PHÂN TÍCH & TỔNG HỢP YÊU CẦU

Nguồn: *Kế hoạch phân công và hướng dẫn triển khai dự án – Website đặt trà sữa trực tuyến và quản lý vận hành cửa hàng* (5 thành viên).

## 1. Công nghệ 

| Hạng mục | Lựa chọn | Ghi chú |
|---|---|---|
| Ngôn ngữ | Java 21 | Tài liệu quy định |
| Framework | Spring Boot 4.1.3 (dòng 4.x) | Tài liệu quy định "Spring Boot 4.x" |
| Build | Maven + Maven Wrapper (`mvnw`, `mvnw.cmd`) | Tài liệu quy định |
| CSDL | SQL Server, database `PHUCLONG`, `localhost:1433` | Tài liệu quy định |
| Kiến trúc | Spring MVC + Spring Data JPA + Thymeleaf + HTML/CSS/JavaScript (fetch API) | Tài liệu quy định |
| Bảo mật | Spring Security (đăng nhập form, BCrypt, CSRF bật, phân quyền CUSTOMER/STAFF/MANAGER) | Mục 10.4 |
| Kiểm thử | JUnit 5 + MockMvc + H2 (chỉ khi chạy test) | Tài liệu chưa quy định → chọn chuẩn phổ biến, chạy `mvnw test` không cần SQL Server |
| Schema | Quản lý bằng script SQL, `ddl-auto=validate`, `open-in-view=false` | Mục 1.3, 5.1 |

## 2. Chức năng phía Khách hàng

- Xem danh mục, sản phẩm đang bán (tải bằng `fetch /api/products`, không hard-code); tìm kiếm, lọc theo danh mục.
- Xem chi tiết món; chọn size (M/L, phụ thu), mức đá, mức đường, tối đa 3 topping.
- Giỏ hàng lưu `localStorage`; thêm/xóa/sửa số lượng; **giá trong giỏ luôn được backend tính lại** (`POST /api/orders/preview`).
- Checkout: tên, điện thoại, hình thức nhận (giao tận nơi/nhận tại quầy), địa chỉ, ghi chú → `POST /api/orders`; hiển thị mã đơn + trạng thái ban đầu.
- Tra cứu đơn bằng mã đơn + số điện thoại; tự hủy đơn khi còn "Chờ xác nhận".
- Đăng ký/đăng nhập (tùy chọn – khách vãng lai vẫn đặt được); khách có tài khoản xem lịch sử đơn.

## 3. Chức năng phía Nhân viên (STAFF) và Quản lý (MANAGER)

- Dashboard: số đơn theo trạng thái hôm nay, đơn chờ xác nhận mới nhất, tự làm mới.
- Danh sách đơn: lọc trạng thái/ngày/từ khóa; xem chi tiết món + topping + lịch sử trạng thái.
- Đổi trạng thái chỉ theo luồng hợp lệ; chỉ hiện nút phù hợp; hủy phải có lý do; khi giao hàng chọn đối tác, mã vận đơn, phí giao.
- Màn hình pha chế (kitchen): đơn Đã xác nhận/Đang pha chế; mỗi món hiện định lượng nguyên liệu cần pha; đơn thiếu nguyên liệu có cảnh báo.
- Kho nguyên liệu (bản cập nhật, mục 10.1): xem tồn, cảnh báo sắp hết/hết hàng, lập phiếu nhập kho, xem lịch sử phiếu kho; kho tự trừ theo công thức khi đơn chuyển sang "Đang pha chế".
- (MANAGER) Kiểm kê/điều chỉnh tồn, quản lý nguyên liệu và nhà cung cấp, sửa công thức pha chế từng món theo size, gắn nguyên liệu cho topping.
- (MANAGER) Báo cáo ngày: tổng đơn, đơn hoàn tất, đơn hủy, doanh thu (chỉ COMPLETED), giá trị TB/đơn, top sản phẩm; biểu đồ 7 ngày.
- (MANAGER) Quản lý sản phẩm (thêm/sửa/ẩn, tải ảnh), danh mục, size, topping, đối tác giao, tài khoản nhân viên.

## 4. Quy tắc nghiệp vụ bắt buộc (đã cài đặt)

1. Không tin giá từ trình duyệt: request chỉ có `productId`, `quantity`, `sizeId`, `iceLevel`, `sugarLevel`, `toppingIds`; mọi trường `unitPrice/totalAmount` gửi lên đều bị bỏ qua.
2. `UnitPrice = giá món + phụ thu size + tổng giá topping` (đọc từ DB lúc đặt) và lưu lại vào `OrderDetails` để không sai lịch sử.
3. `TotalAmount = Σ LineTotal`, tính trong Service trước khi lưu.
4. Tên, điện thoại không rỗng; địa chỉ bắt buộc khi giao tận nơi; `quantity` 1–50; đơn có 1–30 dòng; sản phẩm/size/topping phải đang bán.
5. Tạo đơn trong một `@Transactional`: lỗi ở bất kỳ dòng nào → rollback toàn bộ.
6. Luồng trạng thái:
   - `PENDING → CONFIRMED → PREPARING → READY → DELIVERING → COMPLETED` (giao tận nơi)
   - `PENDING → CONFIRMED → PREPARING → READY → COMPLETED` (nhận tại quầy)
   - `CANCELLED` chỉ từ `PENDING`, `CONFIRMED` (hoặc `DELIVERING` khi giao thất bại), bắt buộc lý do.
   - `COMPLETED`, `CANCELLED` là trạng thái cuối.
7. Không xóa cứng đơn; hủy = đổi trạng thái. Sản phẩm/danh mục chỉ "ẩn", không xóa.
8. Doanh thu chỉ tính đơn `COMPLETED`, ngày kinh doanh theo múi giờ `Asia/Ho_Chi_Minh`.
9. Ghi log (bảng `OrderStatusHistory`) mỗi lần đổi trạng thái: ai, lúc nào, ghi chú.

## 5. Cấu trúc thư mục

```
PhucLong-JavaWeb/
├── README.md                         # Bước 4: hướng dẫn cài đặt & chạy
├── Database/
│   ├── 00_create_database.sql        # tạo database PHUCLONG
│   ├── 01_create_schema.sql          # 15 bảng + khóa + ràng buộc
│   ├── 02_seed_data.sql              # dữ liệu mẫu + tài khoản test
│   └── 03_check_queries.sql          # truy vấn kiểm tra (Phụ lục B)
├── docs/
│   ├── 01_PHAN_TICH_YEU_CAU.md       # file này
│   ├── 02_THIET_KE_CSDL.md           # thiết kế bảng + ERD
│   ├── 03_API.md                     # hợp đồng API
│   └── 04_TEST_REPORT.md             # kết quả kiểm thử TC01–TC12
└── SourceCode/phuclong/
    ├── pom.xml, mvnw, mvnw.cmd, .mvn/
    └── src/
        ├── main/java/com/phuclong/
        │   ├── PhuclongApplication.java
        │   ├── config/      SecurityConfig, WebConfig, AppProperties, GlobalModelAttributes,
        │   │                LoginSuccessHandler, DatabaseConnectionFailureAnalyzer
        │   ├── controller/  HomeController, CustomerPageController, AuthController,
        │   │                CategoryController, ProductController, OptionController,
        │   │                OrderController, AccountController,
        │   │                StaffPageController, StaffOrderController, ReportController,
        │   │                AdminProductController, AdminCategoryController,
        │   │                AdminOptionController, AdminUserController
        │   ├── service/     CategoryService, ProductService, OptionService, OrderService,
        │   │                ReportService, UserService, CustomUserDetailsService, FileStorageService
        │   ├── repository/  11 JpaRepository
        │   ├── entity/      11 Entity + enum (OrderStatus, DeliveryMethod, IceLevel, Role, DeliveryStatus)
        │   ├── dto/         Request/Response/Form
        │   └── exception/   ResourceNotFoundException, BusinessException,
        │                    InvalidStatusTransitionException, GlobalExceptionHandler
        ├── main/resources/
        │   ├── application.properties, application-local.properties.example
        │   ├── templates/fragments/  layout dùng chung (header/footer)
        │   ├── templates/customer/   home, menu, product-detail, cart, checkout,
        │   │                         track-order, my-orders, login, register
        │   ├── templates/staff/      dashboard, orders, kitchen, reports
        │   ├── templates/admin/      products, product-form, categories, options, users
        │   ├── templates/error.html
        │   ├── static/css/           style.css, customer.css, admin.css
        │   ├── static/js/            common.js, customer.js, cart.js, staff.js, admin.js
        │   └── static/images/        default-drink.svg, products/*.svg
        └── test/java/com/phuclong/   test nghiệp vụ + API (H2)
```
