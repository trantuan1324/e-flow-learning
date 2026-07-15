# Issue

- Enrollment có field price_at_enroll (snapshot tại thời điểm tạo record không?) Nếu đã có enum PENDING_PAYMENT cho flow trả phí — vậy quá trình tạo Enrollment với status đó có capture giá tại thời điểm request không, hay đợi tới lúc thanh toán xong mới đọc course.price?
- Tình huống race condition cụ thể: Học viên bấm "Mua" lúc giá 500k -> tạo enrollment PENDING_PAYMENT -> trước khi họ hoàn tất thanh toán (redirect sang cổng payment), instructor PATCH giá xuống 300k -> học viên quay lại thanh toán -> hệ thống charge bao nhiêu? Nếu code đọc course.price tại thời điểm confirm payment (thay vì tại thời điểm tạo enrollment), học viên bị charge sai giá họ đã thấy lúc bấm mua.
- Xác nhận thời điểm snapshot: lúc tạo PENDING_PAYMENT hay lúc CONFIRMED?

# Analytics

## Phân tích tình huống Race Condition

Bước 1: Học viên bấm "Mua" (giá 500k) -> Hệ thống gọi enroll() -> Tạo record Enrollment với:
status = PENDING_PAYMENT
priceAtEnroll = 500,000 (được snapshot cố định vào DB).
Bước 2: Instructor PATCH giá khoá học xuống 300k -> course.price trong DB đổi thành 300,000.
Bước 3: Học viên hoàn tất thanh toán -> Cổng thanh toán / Payment Service xử lý.
Hệ thống sẽ charge bao nhiêu? -> Hệ thống charge đúng 500,000 VNĐ (giá hiển thị tại thời điểm học viên bấm Mua).

## Lý do thiết kế

1. Snapshot giá ở tầng Entity (Enrollment.java): Trong EnrollmentServiceImpl.java:

```java
BigDecimal price = course.getPrice(); // Đọc giá tại thời điểm click Mua
Enrollment enrollment = Enrollment.create(currentUser, course, price);
// -> priceAtEnroll được lưu vĩnh viễn cùng record Enrollment
```

2. Tính cam kết của Giao dịch (Contractual Snapshot):

- price_at_enroll đóng vai trò như một hóa đơn/đơn đặt hàng (Order Snapshot). Khi học viên xác nhận mua ở giá 500k, hợp đồng mua bán cho phiên giao dịch đó đã được đóng băng ở mức 500k.
- Khi webhook confirm payment gọi về để kích hoạt khóa học (enrollment.activate()), hệ thống đối soát dựa trên enrollment.getPriceAtEnroll(), tuyệt đối không đọc lại course.getPrice().

3. Bảo vệ tính toàn vẹn Chữ ký thanh toán (Payment Gateway Integrity):

- Khi redirect sang cổng thanh toán (Stripe, VNPay, MoMo...), số tiền được mã hóa và tạo chữ ký checksum (vnp_Amount, checksum) dựa trên priceAtEnroll. Cổng thanh toán sẽ thu đúng 500k.
- Việc đọc lại course.getPrice() khi confirm payment không những gây lỗi sai lệch số tiền đã thu ở cổng thanh toán mà còn vi phạm tính nhất quán dữ liệu lịch sử thanh toán của học viên.

# Solution

Thời điểm Snapshot giá là **LÚC TẠO PENDING_PAYMENT** (khi học viên bấm Mua / gọi API enroll()).

Quy trình:
Học viên bấm Mua -> Tạo Enrollment (status=PENDING_PAYMENT, priceAtEnroll=snapshot) -> Gọi API Redirect cổng thanh toán. Dữ liệu giá được đóng băng từ thời điểm này.

Lý do:

- Tính cam kết giao dịch: Giá hiển thị tại thời điểm checkout là giá học viên đồng ý trả.
- Đồng bộ với cổng thanh toán: Cổng thanh toán tạo checksum dựa trên giá tại thời điểm khởi tạo giao dịch.
- Phù hợp với enum PENDING_PAYMENT: Trạng thái này là trạng thái "đang chờ thanh toán" — hợp đồng đã được ký (dữ liệu giá đã được chốt) ngay tại thời điểm này.

Kết luận: Không có thay đổi code cần thiết.
