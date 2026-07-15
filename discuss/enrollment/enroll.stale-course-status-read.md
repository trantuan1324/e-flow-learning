# issue

Về việc bảo đảm cho race condition giữa "check course PUBLISHED" và "save enrollment" — 2 request đồng thời, 1 request enroll xong, ngay sau đó instructor unpublish course, request thứ 2 đang giữa chừng vẫn dựa vào course status đã đọc trước đó (stale read). Đây không phải race condition unique-index, mà là race condition giữa 2 entity khác nhau (Course status vs Enrollment). Có chấp nhận được (mức độ rủi ro thấp, business không critical) hay cần xử lý?

# solution

## Phương án A: Sử dụng Optimistic Lock (LockModeType.OPTIMISTIC / READ)

Cách hoạt động: Khi load Course để check status trong enroll(), ta dùng lock mode OPTIMISTIC (yêu cầu entity Course phải có trường @Version). Khi transaction commit, Hibernate sẽ thực hiện select lại version của Course để đảm bảo nó không bị thay đổi bởi transaction khác (unpublish).
Ưu điểm: Hiệu năng cao cho luồng đọc (không block database lock), tránh được stale read.
Nhược điểm: Phải thêm trường @Version vào entity Course (nếu chưa có) và tăng số lượng câu query SELECT check version lúc commit.

## Phương án B: Sử dụng Pessimistic Read Lock (LockModeType.PESSIMISTIC_READ)

Cách hoạt động: Khi tìm Course trong service enroll(), ta thực hiện query với SELECT ... FOR SHARE (Pessimistic Read). Luồng unpublish khóa học sẽ phải thực hiện SELECT ... FOR UPDATE (Pessimistic Write) để cập nhật status và sẽ bị block cho đến khi transaction enroll hoàn thành.
Ưu điểm: Đơn giản, đảm bảo tuyệt đối không có stale read tại tầng DB mà không cần sửa cấu trúc entity (không cần @Version). Nhiều student vẫn có thể đồng thời lấy Shared Lock để enroll cùng một lúc mà không bị block lẫn nhau.
Nhược điểm: Có chi phí database locking overhead nhẹ tại thời điểm query.

## Phương án C: Chấp nhận rủi ro (No Action)

Giữ nguyên code hiện tại. Ghi nhận đây là một trade-off về hiệu năng và độ phức tạp của code.

**Tần suất xảy ra (Likelihood)**: Cực kỳ thấp. Việc Instructor chủ động Unpublish/Draft/Archive một khóa học xảy ra rất ít so với tần suất học viên đăng ký học. Thời gian tồn tại của race condition này chỉ kéo dài vài phần mười giây (millisecond) của transaction.

**Tác động nghiệp vụ (Impact)**: Học viên có thể đăng ký thành công vào một khóa học vừa bị Unpublish ngay tại millisecond đó. Tuy nhiên, học viên vẫn trả tiền (nếu có phí) hoặc bắt đầu học bình thường. Hệ thống không bị crash hay lỗi dữ liệu nghiêm trọng, chỉ là học viên được học một khóa học mà instructor định đóng.

**Kết luận**: Mức độ rủi ro này chấp nhận được để đổi lấy hiệu năng cao (throughput) do không phải lock bảng courses khi đăng ký.
