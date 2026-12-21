# CodeGraph AI

Ứng dụng khám phá repository Java bằng static analysis,
đồ thị quan hệ và hỏi đáp AI chạy local.

## Thành phần

| Thư mục | Công nghệ | Cổng development |
|---|---|---|
| CodeGraph_AI | Spring Boot | 8080 |
| frontend | React + TypeScript + Vite | 5173 |
| ai-service | Python + FastAPI | 8000 |

## Trạng thái

Đã khởi tạo và kiểm tra chạy được cả ba thành phần.

## API quản lý repository

Tất cả endpoint yêu cầu `Authorization: Bearer <accessToken>` từ API login.
Chủ sở hữu được lấy từ JWT. Repository không tồn tại hoặc thuộc tài khoản khác đều trả `404`.

| Method | Endpoint | Kết quả |
|---|---|---|
| POST | `/api/repositories` | Đăng ký nguồn mã, trả `201` |
| GET | `/api/repositories?page=0&size=20` | Danh sách của tài khoản hiện tại, trả `200` |
| GET | `/api/repositories/{id}` | Chi tiết, trả `200` |
| PATCH | `/api/repositories/{id}` | Sửa tên/mô tả, trả `200` |
| DELETE | `/api/repositories/{id}` | Xóa bản ghi và analysis/chat liên quan, trả `204` |

Ví dụ body POST từ remote:

```json
{
  "name": "spring-petclinic",
  "description": "Project tìm hiểu Spring",
  "remoteUrl": "https://github.com/spring-projects/spring-petclinic.git"
}
```

Hoặc từ local (đường dẫn tuyệt đối trên máy backend):

```json
{
  "name": "my-project",
  "localPath": "D:/Projects/my-project"
}
```

POST yêu cầu tên và đúng một nguồn `localPath`/`remoteUrl`; chưa clone, kiểm tra
repository remote có tồn tại hay phân tích mã nguồn. URL phải dùng HTTPS, không chứa
credentials, query hay fragment. Các Git host cho phép cấu hình bằng
`REPOSITORY_ALLOWED_REMOTE_HOSTS` (mặc định `github.com,gitlab.com,bitbucket.org`).

Với nguồn local, đặt `REPOSITORY_LOCAL_ROOT` trong `CodeGraph_AI/.env`, ví dụ
`REPOSITORY_LOCAL_ROOT=D:/Projects`. Mặc định là `./repositories`, tính từ thư mục
chạy backend. Thư mục gốc phải tồn tại; đường dẫn nguồn được kiểm tra sau khi giải
quyết symlink và phải là thư mục đọc được trong vùng này.

PATCH nhận `name` và/hoặc `description`; trường bỏ qua hoặc `null` được giữ nguyên,
`description: ""` xóa mô tả. Không thay đổi nguồn mã qua PATCH. Tên không được để trống;
các trường chuỗi tối đa 255 ký tự, tương ứng cột database hiện tại.

Danh sách trả `{content, page, size, totalElements, totalPages}`, sắp xếp mới nhất
trước; `page >= 0`, `1 <= size <= 100`. Dữ liệu đầu vào không hợp lệ trả `400`.
Xóa repository không xóa bất kỳ file/thư mục mã nguồn nào trên đĩa.

Chạy test riêng cho chức năng này từ thư mục `CodeGraph_AI`:

```powershell
.\mvnw.cmd "-Dtest=RepositoryServiceImplTests,RepositoryControllerTests,RepositoryPersistenceTests" test
```
