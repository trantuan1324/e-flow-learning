des: refresh() - AuthServiceImpl.java

### 🔴 Critical

**1. Token rotation hiện tại CHO PHÉP reuse detection bị bỏ lỡ — không revoke toàn bộ chain khi phát hiện reuse**

```java
if (Boolean.TRUE.equals(refreshTokenEntity.getIsRevoked()) || ...) {
    throw new InvalidCredentialsException("Refresh token is invalid or expired");
}
```

Đây là lỗ hổng nghiêm trọng nhất, quan trọng hơn cả ownership check mà bạn đã nêu ra ban đầu.

Kịch bản tấn công:

1. Attacker đánh cắp refresh token hợp lệ của user A
2. Attacker dùng token đó để lấy access token mới → token cũ bị revoke, token mới được tạo
3. User A (chủ sở hữu thật) sau đó cũng dùng refresh token cũ (token gốc trên thiết bị của họ) → bị reject vì đã revoked → **nhưng hệ thống chỉ throw exception, không làm gì thêm**

Đây chính là tín hiệu "có người khác đã dùng token của tôi" — một refresh token đã bị revoked mà vẫn được dùng lại nghĩa là **có khả năng bị đánh cắp**. Pattern chuẩn trong industry (OAuth2 refresh token rotation) là: khi phát hiện một token **đã revoked** bị dùng lại, hệ thống phải **revoke toàn bộ refresh token chain** của user đó (toàn bộ session), buộc họ đăng nhập lại ở mọi thiết bị.

Code hiện tại không phân biệt được giữa "token không tồn tại / hết hạn" (lỗi thông thường) và "token đã từng dùng rồi" (dấu hiệu bị đánh cắp) — cả hai đều rơi vào cùng một nhánh xử lý.

**2. Đây mới là vấn đề ownership thực sự — không phải như bạn nghĩ ban đầu**

Quay lại nhận định gốc của bạn: "thiếu ownership check trong refresh". Nhìn vào code, thực ra **không có bước nào lấy current user để so sánh** — token tự nó định danh user (`refreshTokenEntity.getUser()`), đây là thiết kế đúng, không cần "ownership check" theo nghĩa so sánh với JWT principal nào đó, vì refresh endpoint **không có access token kèm theo** để so sánh.

Vấn đề thực sự không phải "thiếu ownership check" — mà là **thiếu reuse detection** như mục 1.

---

### 🟡 Major

**3. Race condition tiềm ẩn nếu cùng một refresh token bị gọi đồng thời (concurrent requests)**

```java
refreshTokenEntity.setIsRevoked(true);
refreshTokenRepository.save(refreshTokenEntity);
```

Nếu attacker và user thật cùng gọi refresh với cùng token gần như đồng thời, cả hai request có thể đọc được `isRevoked = false` trước khi request kia kịp ghi `true` — dẫn đến **hai access token mới được cấp từ cùng một refresh token**. Đây là race condition cổ điển, cần xử lý bằng pessimistic lock hoặc unique constraint kết hợp atomic update (`UPDATE ... WHERE token = ? AND is_revoked = false`).

**4. `request.refreshToken() == null` check thừa nếu DTO đã có validation**

```java
if (request.refreshToken() == null) {
    throw new InvalidCredentialsException(...);
}
```

Nếu `RefreshTokenRequest` đã có `@NotBlank` + `@Valid` ở Controller, đoạn check này redundant — giống pattern duplicate validation đã từng sửa ở Course module. Xác nhận `RefreshTokenRequest` đã có validation annotation chưa.

**5. Không có giới hạn số lượng refresh token active cho một user**

Một user có thể có vô hạn refresh token chưa hết hạn (đăng nhập trên N thiết bị, không bao giờ logout). Không phải lỗi nghiêm trọng ngay, nhưng đáng cân nhắc giới hạn (ví dụ: max 5 active sessions) cho production thực tế.

---

### 🔵 Minor

**6. Log refresh token ở mức debug — rủi ro nếu log level bị đổi nhầm**

```java
log.debug("Refresh token: {}", request.refreshToken());
```

Bạn đã có nguyên tắc "never log credentials at any level". Refresh token là bearer credential — nếu log level vô tình bật DEBUG ở production (config sai), token sẽ lộ trong log file. Nên mask hoặc bỏ hẳn dòng log này.

---

### Việc cần làm theo thứ tự ưu tiên

| #   | Mức | Việc                                                                                           |
| --- | --- | ---------------------------------------------------------------------------------------------- |
| 1   | 🔴  | Implement reuse detection: nếu token đã revoked mà bị dùng lại → revoke toàn bộ chain của user |
| 2   | 🟡  | Xử lý race condition bằng atomic update hoặc lock                                              |
| 3   | 🔵  | Bỏ log refresh token raw                                                                       |
| 4   | 🟡  | Xác nhận validation ở DTO, bỏ check thừa                                                       |

Câu hỏi thiết kế trước khi code: bạn muốn implement reuse detection bằng cách nào — thêm field `family_id` (token family/chain) vào `RefreshToken` entity để revoke theo nhóm, hay đơn giản hơn là khi phát hiện reuse thì revoke **toàn bộ** refresh token của `user_id` đó (không cần family tracking)?
