**1. Phân biệt 3 trường hợp khi tìm token, không chỉ 2 như hiện tại**

Code hiện tại gộp chung:

```java
if (isRevoked || expired) throw InvalidCredentialsException;
```

Cần tách thành 3 nhánh rõ ràng:

- Token không tồn tại trong DB → lỗi thông thường, throw bình thường
- Token tồn tại, **đã hết hạn** nhưng chưa từng bị revoke → lỗi thông thường (user quên login lại), throw bình thường
- Token tồn tại, **đã bị revoke** → đây là tín hiệu reuse → trigger revoke-all-by-user, sau đó throw

**2. Method mới cần thiết ở `RefreshTokenRepository`**

```java
@Modifying
@Query("UPDATE RefreshToken rt SET rt.isRevoked = true WHERE rt.user.id = :userId AND rt.isRevoked = false")
void revokeAllByUserId(UUID userId);
```

**3. Câu hỏi quan trọng: response trả về cho attacker và cho user thật có nên giống nhau không?**

Khi reuse bị phát hiện, hệ thống vẫn nên trả về cùng một generic error message (`InvalidCredentialsException`) như mọi trường hợp refresh thất bại khác — **không** được tiết lộ "chúng tôi phát hiện token của bạn bị đánh cắp, đã logout toàn bộ thiết bị". Tại sao? Vì nếu attacker biết được hệ thống có cơ chế detect, họ sẽ học cách né tránh nó. Đồng ý với nguyên tắc "im lặng" này chứ?

**4. Logging — đây là sự kiện bảo mật quan trọng, cần audit log riêng**

Khi reuse được phát hiện, đây không phải lỗi thông thường — nên log ở mức `WARN`, kèm `user_id` (không kèm token value), để sau này có thể audit/alert. Bạn có muốn thêm log riêng cho event này không?
