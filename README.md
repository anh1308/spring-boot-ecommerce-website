# 🛒 Spring Boot E-Commerce Website (Website Bán Hàng Trực Tuyến)

Hệ thống website thương mại điện tử bán hàng trực tuyến được xây dựng theo mô hình kiến trúc **Spring MVC** sử dụng **Java Spring Boot**, **Spring Data JPA**, **Thymeleaf**, **Bootstrap 5** và **Microsoft SQL Server**. Dự án cung cấp trải nghiệm mua sắm trực quan cho khách hàng cùng hệ thống quản lý bán hàng toàn diện cho quản trị viên.

---

## 🚀 Tính năng chính

### 👤 Dành cho Khách hàng (User)
* **Tài khoản & Bảo mật:** Đăng ký tài khoản mới, đăng nhập, cập nhật hồ sơ cá nhân, đổi mật khẩu và khôi phục mật khẩu qua email.
* **Tìm kiếm & Duyệt sản phẩm:** Xem danh sách sản phẩm theo danh mục, tìm kiếm theo từ khóa, lọc theo khoảng giá và phân trang mượt mà (Spring Data JPA `Pageable`).
* **Giỏ hàng & Đặt hàng:** Thêm/sửa/xóa sản phẩm trong giỏ hàng, kiểm tra dữ liệu đầu vào (Form Validation), đặt hàng và theo dõi lịch sử trạng thái đơn hàng.

### 🛡️ Dành cho Quản trị viên (Admin)
* **Phân quyền truy cập:** Kiểm soát quyền hạn truy cập trang quản trị nghiêm ngặt thông qua **Spring Interceptor / Security**.
* **Quản lý Sản phẩm & Danh mục:** Thêm mới, chỉnh sửa, xóa và cập nhật hình ảnh sản phẩm, phân loại danh mục hàng hóa.
* **Quản lý Đơn hàng:** Xem chi tiết đơn hàng của khách và cập nhật trạng thái xử lý (Chờ xác nhận, Đang giao, Đã giao, Hủy đơn).
* **Quản lý Người dùng:** Theo dõi danh sách tài khoản, phân quyền vai trò (Admin/User) và quản lý trạng thái hoạt động.
* **Thống kê Doanh thu:** Báo cáo tổng hợp doanh thu và số lượng bán ra theo từng loại hàng hóa.

---

## 🛠️ Công nghệ sử dụng

* **Backend:** Java 17+, Spring Boot, Spring MVC, Spring Data JPA
* **Frontend:** Thymeleaf, HTML5, CSS3, JavaScript, Bootstrap 5
* **Database:** Microsoft SQL Server
* **Build Tool & IDE:** Maven, Visual Studio Code / IntelliJ IDEA / Eclipse

---

## 📂 Cấu trúc thư mục dự án

```text
spring-boot-ecommerce-website/
├── src/main/
│   ├── java/com/.../
│   │   ├── controller/        # Xử lý điều hướng request (User & Admin)
│   │   ├── entity/            # Ánh xạ bảng cơ sở dữ liệu (JPA Entities)
│   │   ├── repository/        # Truy vấn dữ liệu (Spring Data JPA Repositories)
│   │   ├── service/           # Xử lý nghiệp vụ (Business Logic)
│   │   └── interceptor/       # Cấu hình kiểm tra đăng nhập và phân quyền
│   └── resources/
│       ├── static/            # Tài nguyên tĩnh (CSS, JS, Hình ảnh sản phẩm)
│       ├── templates/         # Giao diện người dùng và quản trị (Thymeleaf HTML)
│       └── application.properties # Cấu hình kết nối SQL Server & Spring Boot
├── database.sql               # Script khởi tạo cơ sở dữ liệu mẫu
└── pom.xml                    # Quản lý các thư viện phụ thuộc Maven
