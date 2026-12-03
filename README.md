# Website đặt trà sữa Phúc Long – Đồ án Java Web

Đồ án học tập: khách xem menu, chọn size/đá/đường/topping và đặt món; nhân viên xử lý đơn, pha chế theo công thức và quản lý kho nguyên liệu; quản lý quản trị sản phẩm, công thức, kho và xem thống kê doanh thu.

Hướng dẫn này dùng được cho cả **Windows** và **macOS**. Mỗi bước cài đặt có 2 phần riêng: 🪟 **Windows** và 🍎 **macOS**. Bước nào không ghi riêng thì hai máy làm giống nhau.

| Thành phần | Công nghệ |
|---|---|
| Ngôn ngữ | Java 21 |
| Framework | Spring Boot 4.1.3 (Spring MVC, Spring Data JPA, Spring Security, Thymeleaf, Bean Validation) |
| Cơ sở dữ liệu | Microsoft SQL Server 2019/2022, database `PHUCLONG` (Windows cài trực tiếp; Mac chạy trong Docker) |
| Build | Maven Wrapper (`mvnw.cmd` trên Windows, `./mvnw` trên Mac) – không cần cài Maven |
| Giao diện | Thymeleaf + HTML/CSS/JavaScript thuần |
| Kiểm thử | JUnit 5 + Spring Boot Test + MockMvc, CSDL H2 trong bộ nhớ (không cần SQL Server khi chạy test) |

---

## 1. Cấu trúc thư mục

```
PhucLong-JavaWeb/
├── README.md
├── Database/
│   ├── 00_create_database.sql    # tạo database PHUCLONG
│   ├── 01_create_schema.sql      # tạo 15 bảng, khóa, ràng buộc (gồm 4 bảng kho)
│   ├── 02_seed_data.sql          # dữ liệu mẫu: tài khoản, 18 món, size, topping, 28 nguyên liệu, công thức, đơn mẫu
│   └── 03_check_queries.sql      # truy vấn kiểm tra nhanh (đơn hàng, doanh thu, tồn kho, đối chiếu phiếu kho)
├── docs/
│   ├── 01_PHAN_TICH_YEU_CAU.md   # phân tích chức năng, nghiệp vụ, công nghệ, phân công
│   ├── 02_THIET_KE_CSDL.md       # thiết kế CSDL, ERD
│   ├── 03_API.md                 # hợp đồng API giữa frontend và backend
│   ├── 04_TEST_REPORT.md         # kết quả kiểm thử TC01–TC12 và KHO01–KHO08
│   └── screenshots/              # ảnh chụp màn hình khi chạy thử
└── SourceCode/phuclong/          # project Spring Boot (mở bằng VS Code / IntelliJ / Eclipse)
    ├── .mvn/                     # thư mục ẨN của Maven Wrapper – bắt buộc phải có
    ├── mvnw, mvnw.cmd
    └── src/
```

> Thư mục `.mvn/` là thư mục ẩn. Nếu sao chép project bằng cách kéo thả, đôi khi nó bị bỏ sót và lệnh `mvnw` sẽ lỗi. Cách chắc nhất là giải nén lại từ file zip.
> Xem file ẩn: 🪟 File Explorer → *View* → bật *Hidden items*. 🍎 Finder → nhấn `Cmd + Shift + .`

---

## 2. Cài đặt và chạy (làm lần lượt 6 bước)

### Bước 1 – Cài JDK 21 và trình soạn code

🪟 **Windows**

1. Tải **Temurin 21 (JDK, .msi, x64)** tại https://adoptium.net/ rồi cài. Khi cài, tích chọn *Set JAVA_HOME variable*.
2. Mở **Command Prompt (CMD)** gõ `java -version`, phải thấy số `21`.
3. Cài **VS Code** (https://code.visualstudio.com/) kèm 2 extension: **Extension Pack for Java** và **Spring Boot Extension Pack**. Có thể dùng IntelliJ IDEA Community thay cho VS Code.

🍎 **macOS**

1. Nếu đã có Homebrew (https://brew.sh), mở **Terminal** và chạy:
   ```bash
   brew install --cask temurin@21
   java -version          # phải thấy số 21
   ```
   Không dùng Homebrew thì tải bản **macOS .pkg** của Temurin 21 tại https://adoptium.net/ (chọn **aarch64** cho máy chip Apple M1/M2/M3/M4, **x64** cho máy chip Intel).
2. Cài **VS Code** kèm 2 extension: **Extension Pack for Java** và **Spring Boot Extension Pack**.

> Không cần cài Maven: project có sẵn Maven Wrapper, lần chạy đầu sẽ tự tải thư viện (cần Internet).

---

### Bước 2 – Cài và bật SQL Server

Ứng dụng kết nối SQL Server qua **cổng 1433** bằng tài khoản **`sa`** (SQL Server Authentication).

🪟 **Windows – cài SQL Server trực tiếp**

1. Cài **SQL Server 2022 Express** hoặc **Developer** (https://www.microsoft.com/sql-server/sql-server-downloads) và **SSMS** (SQL Server Management Studio).
2. **Bật TCP/IP**: mở *SQL Server Configuration Manager* → *SQL Server Network Configuration* → *Protocols for SQLEXPRESS* (hoặc *MSSQLSERVER*) → chuột phải **TCP/IP** → *Enable*.
   - Bản Express: mở *Properties* của TCP/IP → tab *IP Addresses* → mục **IPAll**: xóa ô *TCP Dynamic Ports*, điền **TCP Port = 1433**.
3. **Bật đăng nhập bằng tài khoản SQL**: trong SSMS, chuột phải tên server → *Properties* → *Security* → chọn **SQL Server and Windows Authentication mode**. Vào *Security → Logins → sa* → đặt mật khẩu, trang *Status* chọn *Login: Enabled*.
4. **Khởi động lại dịch vụ**: Configuration Manager → *SQL Server Services* → chuột phải *SQL Server (...)* → *Restart*.

🍎 **macOS – chạy SQL Server trong Docker**

SQL Server không có bản cài trực tiếp cho Mac, nên chạy trong Docker.

1. Cài **Docker Desktop** (https://www.docker.com/products/docker-desktop/) và mở nó lên.
2. Máy chip Apple (M1 trở lên): vào *Docker Desktop → Settings → General* → bật **"Use Rosetta for x86_64/amd64 emulation on Apple Silicon"** (SQL Server chỉ có bản cho chip Intel/AMD).
3. Nếu **đã có** container SQL Server thì bỏ qua bước này, chỉ cần nhớ **tên container** và **mật khẩu sa** (xem tên bằng `docker ps -a`). Nếu **chưa có**, chạy trong Terminal:
   ```bash
   docker run -d --name sql2022 \
     --platform linux/amd64 \
     -e "ACCEPT_EULA=Y" -e "MSSQL_SA_PASSWORD=MatKhau@123" \
     -p 1433:1433 mcr.microsoft.com/mssql/server:2022-latest
   ```
   - Mật khẩu `sa` phải đủ mạnh (ít nhất 8 ký tự, có chữ hoa, chữ thường, số, ký tự đặc biệt), nếu không container sẽ tự tắt.
   - Kiểm tra container đang chạy: `docker ps`. Lần sau mở máy chỉ cần: `docker start sql2022`.

> Windows cũng có thể dùng Docker Desktop giống Mac (chạy lệnh trên trong PowerShell, viết trên 1 dòng và bỏ các dấu `\`). Cách này không bắt buộc.

---

### Bước 3 – Tạo database và dữ liệu mẫu

Chạy **lần lượt** 3 file trong thư mục `Database/`: `00_create_database.sql` → `01_create_schema.sql` → `02_seed_data.sql`.

🪟 **Windows – dùng SSMS**

Mở SSMS, kết nối server (ví dụ `localhost\SQLEXPRESS` hoặc `localhost`), *File → Open → File...* mở từng file, bấm **Execute (F5)** theo đúng thứ tự trên.

🍎 **macOS – dùng Terminal**

Mở Terminal **tại thư mục `PhucLong-JavaWeb`** (thư mục chứa `Database/`). Sửa 2 dòng đầu cho đúng tên container và mật khẩu của mình, rồi chạy:

```bash
CONTAINER=sql2022
SA_PASSWORD='MatKhau@123'
for f in 00_create_database.sql 01_create_schema.sql 02_seed_data.sql; do
  docker cp "Database/$f" "$CONTAINER:/tmp/$f"
  docker exec "$CONTAINER" /opt/mssql-tools18/bin/sqlcmd -C -S localhost -U sa -P "$SA_PASSWORD" -b -i "/tmp/$f"
done
```

- Nếu báo `no such file or directory` ở `sqlcmd` (image cũ): đổi `mssql-tools18` thành `mssql-tools` và bỏ `-C`.
- Cách khác: cài extension **SQL Server (mssql)** trong VS Code, kết nối `localhost` với user `sa`, mở từng file `.sql` và bấm *Execute Query* theo đúng thứ tự.

**Kết quả đúng (cả hai máy)** – thấy 3 thông báo:
`Database PHUCLONG đã sẵn sàng.` → `Đã tạo xong 15 bảng...` → `Đã nạp dữ liệu mẫu...`

> - Muốn đưa dữ liệu về ban đầu: chạy lại file `01` rồi `02` (file 01 tự xóa bảng cũ). **Thao tác này xóa toàn bộ dữ liệu hiện có.**
> - Database tạo từ bản cũ (11 bảng, chưa có kho) cũng phải chạy lại `01` rồi `02`.
> - `03_check_queries.sql` dùng để xem nhanh dữ liệu, không bắt buộc.

---

### Bước 4 – Khai báo mật khẩu SQL Server cho ứng dụng

Mật khẩu **không** ghi trong `application.properties`. Chọn 1 trong 2 cách.

**Cách 1 (khuyên dùng, giống nhau trên Windows và Mac) – file cấu hình riêng**

Vào `SourceCode/phuclong/src/main/resources/`, sao chép file `application-local.properties.example` thành `application-local.properties`, rồi sửa mật khẩu:

```properties
spring.datasource.username=sa
spring.datasource.password=MatKhauCuaBan
```

File này đã nằm trong `.gitignore`: mỗi thành viên giữ mật khẩu riêng, không gửi cho người khác. Cách này dùng được cả khi chạy bằng Terminal lẫn bằng nút **Run** trong VS Code.

**Cách 2 – biến môi trường** (chỉ có tác dụng trong cửa sổ dòng lệnh đang mở)

🪟 Windows – CMD:
```bat
set DB_USERNAME=sa
set DB_PASSWORD=MatKhauCuaBan
```
🪟 Windows – PowerShell:
```powershell
$env:DB_USERNAME="sa"
$env:DB_PASSWORD="MatKhauCuaBan"
```
🍎 macOS – Terminal:
```bash
export DB_USERNAME=sa
export DB_PASSWORD='MatKhauCuaBan'
```

Nếu SQL Server không dùng cổng 1433, khai báo thêm `DB_URL` (cùng cách trên), ví dụ:
`jdbc:sqlserver://localhost:1434;databaseName=PHUCLONG;encrypt=true;trustServerCertificate=true`

---

### Bước 5 – Chạy ứng dụng

🪟 **Windows** (CMD):
```bat
cd SourceCode\phuclong
mvnw.cmd spring-boot:run
```
Dùng PowerShell thì gõ `.\mvnw.cmd spring-boot:run`.

🍎 **macOS** (Terminal):
```bash
cd SourceCode/phuclong
chmod +x mvnw            # chỉ cần lần đầu, nếu báo "permission denied"
./mvnw spring-boot:run
```

Khi log hiện `Started PhuclongApplication` thì mở trình duyệt: **http://localhost:8080**. Dừng ứng dụng: nhấn `Ctrl + C` trong cửa sổ lệnh (Mac cũng là `Ctrl + C`).

**Chạy bằng VS Code (cả hai máy):** *File → Open Folder* chọn thư mục `SourceCode/phuclong` → chờ Java tải xong (góc dưới báo *Java: Ready*) → mở `src/main/java/com/phuclong/PhuclongApplication.java` → bấm **Run** phía trên hàm `main`. Khi chạy bằng nút Run nên dùng Cách 1 ở Bước 4.

---

### Bước 6 – Chạy kiểm thử tự động (không cần SQL Server)

| 🪟 Windows | 🍎 macOS |
|---|---|
| `mvnw.cmd test` | `./mvnw test` |

Kết quả đúng: `Tests run: 29, Failures: 0, Errors: 0`.

---

### Bảng tóm tắt lệnh

| Việc cần làm | 🪟 Windows | 🍎 macOS |
|---|---|---|
| Kiểm tra Java | `java -version` | `java -version` |
| Bật SQL Server | Tự chạy khi mở máy (dịch vụ Windows) | `docker start sql2022` |
| Tạo database | SSMS: chạy file 00 → 01 → 02 | Vòng lặp `docker exec ... sqlcmd` ở Bước 3 |
| Đặt mật khẩu tạm | `set DB_PASSWORD=...` | `export DB_PASSWORD='...'` |
| Chạy ứng dụng | `mvnw.cmd spring-boot:run` | `./mvnw spring-boot:run` |
| Chạy test | `mvnw.cmd test` | `./mvnw test` |
| Mở web | http://localhost:8080 | http://localhost:8080 |

---

## 3. Tài khoản test

| Vai trò | Tên đăng nhập | Mật khẩu | Vào được |
|---|---|---|---|
| Quản lý (Admin) | `admin` | `Admin@123` | Toàn bộ: tổng quan, đơn hàng, pha chế, kho (gồm kiểm kê), thống kê, quản trị sản phẩm/công thức/danh mục/tùy chọn/nguyên liệu/tài khoản |
| Nhân viên | `staff` | `Staff@123` | Tổng quan, đơn hàng, pha chế, kho nguyên liệu (xem tồn, nhập kho, lịch sử). Không vào được thống kê, kiểm kê và quản trị |
| Khách hàng (User) | `user` | `User@123` | Đặt món, xem "Đơn của tôi" |

Khách **không cần đăng nhập** vẫn đặt món được; tra cứu đơn bằng mã đơn + số điện thoại. Khách có thể tự đăng ký tại `/register`.

## 4. Các trang chính

| Đường dẫn | Mô tả |
|---|---|
| `/` | Trang chủ |
| `/customer/menu` | Thực đơn, lọc theo danh mục, tìm kiếm, chọn size/đá/đường/topping |
| `/customer/cart` → `/customer/checkout` | Giỏ hàng và đặt hàng |
| `/customer/orders/track` | Tra cứu đơn (mã đơn + SĐT), khách tự hủy khi đơn còn chờ xác nhận |
| `/customer/account/orders` | Đơn của tôi (khách đã đăng nhập) |
| `/login`, `/register` | Đăng nhập, đăng ký |
| `/staff/dashboard` | Tổng quan: số đơn theo trạng thái, đơn chờ xác nhận, nguyên liệu sắp hết |
| `/staff/orders` | Danh sách đơn, lọc, xem chi tiết, chuyển trạng thái, giao cho đối tác |
| `/staff/kitchen` | Màn hình pha chế: định lượng nguyên liệu từng món; đơn thiếu nguyên liệu có cảnh báo đỏ |
| `/staff/inventory` | Kho nguyên liệu: tồn kho, sắp hết/hết hàng, phiếu nhập kho; quản lý có thêm kiểm kê |
| `/staff/inventory/history` | Lịch sử phiếu kho (nhập / xuất pha chế / điều chỉnh), lọc theo nguyên liệu, loại, ngày |
| `/staff/reports` | Thống kê doanh thu theo ngày, món bán chạy (chỉ quản lý) |
| `/admin/products`, `/admin/categories`, `/admin/options`, `/admin/users` | Quản trị (chỉ quản lý) |
| `/admin/products/{id}/recipe` | Công thức pha chế của 1 món theo size (chỉ quản lý) |
| `/admin/ingredients` | Danh mục nguyên liệu và nhà cung cấp (chỉ quản lý) |

## 5. Kịch bản demo gợi ý

**Luồng đặt món và xử lý đơn (khoảng 5 phút)**

1. Mở `/customer/menu`, chọn 1 món → size L, ít đá, 50% đường, thêm 2 topping → thêm vào giỏ. Thêm 1 món nữa.
2. Vào giỏ hàng, đổi số lượng, thấy tạm tính cập nhật → Đặt hàng, nhập tên, SĐT, địa chỉ → nhận mã đơn.
3. Mở cửa sổ ẩn danh, đăng nhập `staff` → Tổng quan thấy đơn mới → Đơn hàng → Xác nhận → Bắt đầu pha chế → Sẵn sàng → Giao hàng (chọn đối tác, nhập mã vận đơn) → Hoàn tất.
4. Thử chuyển sai quy trình bằng API (xem `docs/03_API.md`) để thấy backend từ chối (409).
5. Quay lại trang tra cứu đơn của khách, thấy trạng thái "Hoàn tất".
6. Đăng nhập `admin` → Thống kê doanh thu → Quản trị sản phẩm: sửa giá, ẩn món, thấy menu khách cập nhật.

**Kho nguyên liệu và chế biến món (khoảng 3 phút)** – dữ liệu mẫu có sẵn "Bột matcha" chỉ còn 150 g (dưới mức tối thiểu 200 g) và "Thạch lô hội" hết hàng:

1. Đăng nhập `staff` → **Tổng quan** thấy thẻ "Nguyên liệu sắp hết" → **Kho nguyên liệu** xem tồn và trạng thái.
2. Ở cửa sổ khách, đặt **11 ly Trà sữa matcha size M** (cần 165 g) → hệ thống báo "tạm hết nguyên liệu", không tạo đơn. Đặt **10 ly** → thành công. Đặt thêm 1 ly ở đơn khác.
3. Nhân viên xác nhận cả 2 đơn → **Pha chế**: mỗi món hiện định lượng (bột matcha, sữa, đường, đá, ly...). Bấm *Bắt đầu pha chế* đơn 10 ly → kho tự trừ 150 g matcha.
4. Đơn 1 ly hiện cảnh báo đỏ "Bột matcha cần 15 g, còn 0 g"; bấm *Bắt đầu pha chế* bị từ chối, đơn vẫn ở "Đã xác nhận".
5. **Kho nguyên liệu** → lập phiếu nhập 500 g bột matcha → quay lại pha đơn 1 ly, lần này thành công.
6. **Lịch sử phiếu kho**: thấy phiếu nhập và các phiếu xuất gắn với từng mã đơn.
7. Đăng nhập `admin` → Kho nguyên liệu → **Kiểm kê** (nhập số đếm thực tế + lý do) → **Sản phẩm → Công thức** sửa định lượng 1 món.

## 6. Quy tắc nghiệp vụ quan trọng

- **Giá do backend tính**: đơn giá = giá món + phụ thu size + tổng giá topping; trình duyệt chỉ gửi mã món, số lượng và tùy chọn. Giá gửi kèm từ trình duyệt bị bỏ qua.
- **Tạo đơn trong 1 transaction**: lỗi giữa chừng thì không lưu gì (không có đơn thiếu chi tiết).
- **Quy trình trạng thái**: Chờ xác nhận → Đã xác nhận → Đang pha chế → Sẵn sàng → Đang giao (đơn giao tận nơi) → Hoàn tất. Đơn nhận tại quầy đi thẳng từ Sẵn sàng sang Hoàn tất. Được hủy ở Chờ xác nhận, Đã xác nhận, Đang giao và bắt buộc có lý do.
- **Doanh thu** chỉ tính đơn **Hoàn tất**, theo giờ Việt Nam.
- **Trừ kho** chỉ diễn ra **một lần**, khi đơn chuyển sang **Đang pha chế**. Định lượng = (công thức của món theo size + nguyên liệu của topping) × số ly. Trừ kho và đổi trạng thái nằm chung 1 transaction: thiếu nguyên liệu thì không đổi trạng thái, không trừ gì.
- **Chống trừ kho 2 lần**: khóa dòng đơn khi đổi trạng thái, kiểm tra đơn đã có phiếu xuất chưa, và index UNIQUE `(OrderId, IngredientId)` cho phiếu xuất trong SQL Server. Dòng nguyên liệu cũng được khóa khi trừ, nên 2 đơn pha cùng lúc không trừ chồng lên nhau.
- **Hủy đơn và hoàn kho**: đơn chỉ hủy được khi chưa pha (chưa trừ kho nên không cần hoàn) hoặc khi đang giao (ly đã pha xong, nguyên liệu đã dùng nên không hoàn kho).
- Khi khách đặt món, hệ thống kiểm tra sơ bộ tồn kho và báo "tạm hết nguyên liệu" nếu không đủ (chưa giữ hàng cho đơn).
- Tồn kho **không sửa tay**: mọi thay đổi đi qua phiếu nhập / xuất / điều chỉnh, nên luôn đối chiếu được (truy vấn số 10 trong `03_check_queries.sql`).
- Món chưa có công thức vẫn pha được nhưng không trừ kho. Mức đá/đường không làm thay đổi định lượng trừ kho (đơn giản hóa cho đồ án).
- Tối đa 3 topping mỗi ly, 50 ly mỗi món, 30 dòng món mỗi đơn (chỉnh trong `application.properties`, mục `app.*`).

## 7. Xử lý lỗi thường gặp

**Lỗi chung (cả hai máy)**

| Hiện tượng | Nguyên nhân và cách sửa |
|---|---|
| Log báo **"KHÔNG KẾT NỐI ĐƯỢC SQL SERVER (database PHUCLONG)"** | SQL Server chưa chạy, sai mật khẩu (Bước 4), sai cổng, hoặc chưa tạo database (Bước 3). Ứng dụng in kèm hướng dẫn tiếng Việt. |
| `Login failed for user 'sa'` | Sai mật khẩu `sa`. Windows: kiểm tra thêm đã bật *SQL Server and Windows Authentication mode* và `sa` đang *Enabled* (Bước 2). |
| `Cannot open database "PHUCLONG"` | Chưa chạy `00_create_database.sql`. |
| `Schema-validation: missing table [...]` (ví dụ `Ingredients`) | Database còn là bản cũ hoặc chưa tạo bảng. Chạy lại `01` rồi `02`. |
| `Port 8080 was already in use` | Đang có một ứng dụng khác chạy. Tắt nó, hoặc thêm `server.port=8081` vào `application-local.properties`. |
| `invalid target release: 21` / `release version 21 not supported` | Máy đang dùng JDK cũ. Cài JDK 21 (Bước 1); trong VS Code chọn JDK 21 (*Ctrl/Cmd + Shift + P* → *Java: Configure Java Runtime*). |
| `Could not find or load main class org.apache.maven.wrapper.MavenWrapperMain` | Thiếu thư mục ẩn `.mvn/`. Giải nén lại từ file zip. |
| Bấm "Bắt đầu pha chế" báo "Không đủ nguyên liệu" | Đúng nghiệp vụ: nhập kho nguyên liệu bị thiếu rồi bấm lại, hoặc hủy đơn. |
| Ảnh sản phẩm tải lên không thấy | Ảnh lưu ở thư mục `uploads/` cạnh nơi chạy lệnh; tối đa 2MB, định dạng JPG/PNG/WEBP/GIF. |

**Riêng 🪟 Windows**

| Hiện tượng | Cách sửa |
|---|---|
| Không kết nối được dù SQL Server đang chạy | Chưa bật TCP/IP hoặc SQLEXPRESS đang dùng cổng động. Làm lại Bước 2 mục 2, rồi Restart dịch vụ. |
| `'mvnw.cmd' is not recognized` | Chưa `cd` vào `SourceCode\phuclong`. Trong PowerShell phải gõ `.\mvnw.cmd`. |
| `JAVA_HOME is not set` | Cài lại Temurin và tích *Set JAVA_HOME variable*, rồi mở cửa sổ CMD mới. |
| Chữ tiếng Việt trong database bị lỗi | Mở file `.sql` bằng SSMS (UTF-8) rồi chạy; các chuỗi trong script đã viết dạng `N'...'`. |

**Riêng 🍎 macOS**

| Hiện tượng | Cách sửa |
|---|---|
| `./mvnw: Permission denied` | Chạy `chmod +x mvnw` trong `SourceCode/phuclong`. |
| Container SQL Server tự tắt ngay sau khi chạy | Mật khẩu `sa` chưa đủ mạnh, hoặc máy chip Apple chưa bật Rosetta / thiếu `--platform linux/amd64`. Xem lý do: `docker logs sql2022`. |
| `Cannot connect to the Docker daemon` | Docker Desktop chưa mở. Mở Docker Desktop, chờ biểu tượng cá voi ổn định rồi chạy lại. |
| Lỗi kết nối sau khi khởi động lại máy | Container đang tắt: `docker start sql2022`. |
| `Bind for 0.0.0.0:1433 failed: port is already allocated` | Đã có container SQL Server khác dùng cổng 1433. Dùng container đó (`docker ps`), hoặc đổi thành `-p 1434:1433` và khai báo `DB_URL` với cổng 1434. |
| `sqlcmd: no such file or directory` | Image cũ: đổi `mssql-tools18` thành `mssql-tools` và bỏ tham số `-C`. |

## 8. Lưu ý

Đây là đồ án học tập. Tên và hình ảnh thương hiệu chỉ dùng để chạy trên máy cá nhân phục vụ môn học, không dùng cho mục đích thương mại hay công khai. Muốn đổi tên cửa hàng, sửa `app.store-name` trong `application.properties`.
