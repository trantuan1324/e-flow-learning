# Issue

400 BAD_REQUEST cho BusinessRuleViolationException — đúng cho hầu hết case, nhưng có mâu thuẫn ở 1 case cụ thể
Nhớ lại: Course.publish() ném BusinessRuleViolationException cho 2 lý do khác nhau:

```java
if (this.price == null)
    throw new BusinessRuleViolationException("Course must have a price to be published");
if (!this.status.canTransitionTo(CourseStatus.PUBLISHED))
    throw new BusinessRuleViolationException("Course cannot be published from status " + this.status);
```

Case 1 (thiếu giá) đúng là 400 — dữ liệu không đủ điều kiện. Nhưng case 2 (sai state để transition, ví dụ archive course rồi cố publish lại), đây là "request xung đột với state hiện tại của resource" — định nghĩa kinh điển của 409.

# Analytics

Hiện tại có 2 loại lỗi cùng bản chất (sai state để thực hiện action) nhưng trả về 2 status code khác nhau tùy nó nằm trong entity hay service — đây là inconsistency ở tầng API, không phải lỗi logic, nhưng sẽ gây khó hiểu cho FE: "tại sao có lúc sai state trả 400, có lúc trả 409?"

# Solution

Đây không phải bug cần fix ngay — chỉ là điểm cần ý thức được trade-off đã chọn: gộp chung BusinessRuleViolationException → 400 là đơn giản hóa có chủ đích (1 exception = 1 status code, dễ maintain), đổi lấy việc mất đi độ chính xác semantic HTTP status. Với dự án học tập, đây là lựa chọn hợp lý — nhưng nên document rõ trong code comment hoặc README: "BusinessRuleViolationException luôn map 400, kể cả các trường hợp về mặt lý thuyết gần với 409, để đơn giản hóa exception hierarchy".
