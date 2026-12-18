# EduFlow · Quản lý học sinh THPT

## Chạy tại máy phát triển

1. Dùng JDK 21 và MySQL có sẵn cấu trúc dữ liệu của dự án.
2. Trong cấu hình chạy `HighschoolManagementApplication` của IntelliJ, đặt `DB_URL` trỏ đến cơ sở dữ liệu của bạn, ví dụ `jdbc:mysql://localhost:3306/quan_ly_hoc_sinh_thpt`. Đặt `DB_USERNAME` và `DB_PASSWORD` cho tài khoản MySQL.
3. Đặt `JWT_SIGNER_KEY` (khóa ngẫu nhiên riêng, tối thiểu 64 byte cho HS512) và `ADMIN_PASSWORD` (mật khẩu khởi tạo tài khoản `admin`). Ứng dụng giữ nguyên mật khẩu của tài khoản đã tồn tại. Có thể điều chỉnh `JWT_VALID_DURATION` và `JWT_REFRESHABLE_DURATION` theo giây. Không đưa mật khẩu hoặc khóa thật vào Git.
4. Khởi động lại ứng dụng từ IntelliJ hoặc chạy `.\mvnw.cmd spring-boot:run` trong PowerShell đã có các biến trên. Mở [EduFlow tại máy phát triển](http://localhost:8081/highschool_management/). Trang web và API dùng cùng máy chủ. Bootstrap, biểu tượng và font đều được phục vụ tại chỗ.

Khi chạy với cấu hình `dev` từ thư mục gốc dự án, bạn cũng có thể lưu riêng `spring.datasource.password` và `app.admin.mat-khau` trong `config/application-dev.yaml`. Git bỏ qua tệp này.

## Trình tự kiểm tra

| Vai trò | Màn hình và thao tác |
|---|---|
| Quản trị trường | Mở **Phân quyền**, thêm cán bộ nếu chưa có hồ sơ. Chọn **Cấp tài khoản**, đặt tên đăng nhập và mật khẩu từ 10 ký tự, chọn giáo vụ hoặc giáo viên. Để ngừng truy cập, bỏ chọn **Cho phép đăng nhập**. |
| Quản trị trường | UC01 tạo năm học, hai học kỳ, lớp và sức chứa. Vào **Môn và cột điểm**, chọn kỳ, thêm cột cho môn trong danh mục rồi gán môn cho lớp. Mẫu cột dùng chung theo kỳ và môn. |
| Quản trị trường | UC02 chọn học kỳ và lớp. Gán giáo viên chủ nhiệm và giáo viên từng môn. Giáo viên cần tài khoản đang mở và phân công đúng kỳ. Tải lại trang giáo viên sau khi đổi phân công. |
| Giáo vụ | UC03 thêm học sinh, chọn học sinh có sẵn hoặc nhập tệp .xlsx theo **Tải mẫu Excel**. Giữ nguyên tiêu đề các cột. Đọc kết quả từng dòng. |
| Giáo vụ | UC04 mở **Phân lớp**, chọn học sinh và lớp khối 10. Thứ tự nhỏ hơn nhận nhóm điểm cao trước. Có thể chọn một lớp thủ công. Kiểm tra bản xem trước rồi xác nhận. |
| Giáo vụ | UC05 bấm tên trong **Hồ sơ học sinh** để sửa, xem lịch sử, chuyển lớp hoặc đăng ký môn. Dùng **Danh sách lớp** kiểm tra lớp tại ngày hiệu lực. |
| Giáo viên chủ nhiệm | UC06 chọn lớp, ngày và buổi đã có trong kế hoạch điểm danh. Các ngày cũ chỉ sửa được khi giáo vụ mở theo quy tắc hệ thống. |
| Quản trị trường | UC12 tạo đợt nhập điểm và chọn cột. UC13 chọn lớp và nội dung khóa. Kiểm tra phạm vi trước khi ghi lý do và xác nhận. |
| Giáo viên bộ môn | UC07 chọn lớp, môn và đợt trong **Sổ điểm**. Chỉ các ô có quyền mới cho sửa. |
| Giáo viên chủ nhiệm | UC08 xem số buổi nghỉ và kết quả từng môn, điền nhận xét hoặc mức rèn luyện. Hai trường có thể khóa độc lập. |
| Giáo vụ | UC09 chọn lớp và giai đoạn, bấm **Tính và xem trước** để tạo bản nháp. Xem chi tiết thiếu, bổ sung và tính lại trước khi chốt. Đánh giá lại môn hoặc rèn luyện cần bản chốt cả năm hợp lệ. |
| Giáo vụ | UC10 mở **Báo cáo**. Nếu đủ bản chốt còn hiệu lực, tải Excel. Khi dữ liệu đổi, mở lại báo cáo. |
| Giáo vụ | UC11 chọn năm kế tiếp đã thiết lập lớp và học kỳ, chọn lớp đích cho từng học sinh đủ điều kiện. Chỉ được kết chuyển trong học kỳ I của năm đích. Kiểm tra bản xem trước, xác nhận hoặc hủy kết chuyển theo điều kiện của hệ thống. |

## UC14 · Nhật ký hoạt động

Mở **Nhật ký hoạt động** ở cuối menu. Quản trị trường xem toàn trường và có thể lọc tên hoặc tài khoản. Giáo vụ và giáo viên chỉ xem thao tác của mình. Nhật ký dùng giờ Việt Nam, bao gồm cả ngày bắt đầu và ngày kết thúc, độc lập với năm học ở đầu trang.

Chọn nghiệp vụ, thao tác hoặc nhập mã nhật ký hay mã đối tượng rồi bấm **Tìm kiếm**. Chọn **Chi tiết** để xem nội dung đã ghi. Một số bản ghi chỉ có kết quả, không đủ dữ liệu trước và sau. Dùng **Đặt lại** để xóa bộ lọc và **Tải lại** để cập nhật.

Màn hình `ui/audit.js` gọi hai API chỉ đọc `GET /api/v1/audit-logs` và `GET /api/v1/audit-logs/{id}`. Luồng xử lý đi qua `NhatKyController`, `TraCuuNhatKyServiceImpl` và `TraCuuNhatKyDaoImpl`. Máy chủ giới hạn các truy vấn theo người thực hiện trong bảng `nhat_ky_thay_doi`.

## Đọc mã

- `src/main/resources/static/index.html` chứa màn hình đăng nhập và khung ứng dụng. `ui/start.js` lấy danh tính, tạo menu và đồng bộ năm học, học kỳ.
- `ui/data.js` gửi yêu cầu, chuẩn hóa phản hồi và tải tệp. `ui/portal.js` chứa bảng, điều hướng thao tác và tổng quan.
- `ui/admin.js` quản trị. `ui/app.js` danh sách và hồ sơ. `ui/office.js` tiếp nhận, phân lớp và chuyển lớp. `ui/teacher.js` điểm danh, sổ điểm và rèn luyện. `ui/results.js` tổng hợp, báo cáo và kết chuyển.
- Máy chủ kiểm tra vai trò từ tài khoản và JWT. Thử mở đường dẫn của vai trò khác sẽ quay về tổng quan. Gọi trực tiếp API ngoài quyền bị từ chối. Mỗi tab lưu phiên trong sessionStorage. Đăng xuất khi dùng máy chung.
- **Quên mật khẩu** hướng dẫn liên hệ quản trị viên. Hệ thống chưa cung cấp chức năng tự đặt lại mật khẩu qua email.
