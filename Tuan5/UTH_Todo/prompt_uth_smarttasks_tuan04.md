# Bộ Prompt Chi Tiết Làm Bài Tập Tuần 04 — UTH SmartTasks (Flow Trang Chủ: UI + API)

Tài liệu này cung cấp bộ **Prompt chi tiết** đã tích hợp sẵn **Mock API thực tế, Bearer Token (`TuanTruong-uth-student`) và toàn bộ cấu trúc JSON 6 công việc** để bạn copy-paste trực tiếp vào các công cụ AI hỗ trợ lập trình (Cursor, GitHub Copilot, ChatGPT, Claude, Windsurf) nhằm hoàn thiện bài tập **Tuần 04: Dựng Flow Trang chủ (UI + API) — Danh sách công việc và thống kê**.

---

## 1. Thông Số Kỹ Thuật & Giải Mã Logic Từ Dữ Liệu Mock API

Từ dữ liệu trả về của endpoint `GET https://share.tryapps.store/mock/teach/tasks` (gồm 6 công việc), dưới đây là quy tắc tính toán khớp chính xác 100% với giao diện mẫu:

| Hạng mục | Chi tiết kỹ thuật & Quy tắc tính toán |
| :--- | :--- |
| **API Endpoint** | `GET https://share.tryapps.store/mock/teach/tasks` |
| **Authorization Header** | `Authorization: Bearer TuanTruong-uth-student` |
| **Lệnh cURL** | `curl "https://share.tryapps.store/mock/teach/tasks" -H "Authorization: Bearer TuanTruong-uth-student"` |
| **Ngày hiện tại (mốc "Hôm nay")** | `"2026-10-20"` (Hiển thị trên Header: `Thứ Ba, 20 tháng 10`) |
| **Logic "Việc hôm nay" & "Tiến độ hôm nay"** | Lọc các task có `date == "2026-10-20"` (có **4 việc**: `id: 4, 1, 2, 3`). Trong đó có **2 việc** `done == true` (`id: 4, 1`) $\rightarrow$ Hiển thị **`2/4 việc`** và vòng tròn tiến độ **`50%`** |
| **Logic 2 thẻ Danh mục ("Học tập" & "Cuộc sống")** | Đếm tổng số việc chưa hoàn thành (`done == false`) trên toàn bộ danh sách 6 việc theo từng `category`:<br>• **Học tập (`category == "study"`)**: còn `id: 2` (20/10) và `id: 5` (25/10) $\rightarrow$ **`2 việc còn lại`**<br>• **Cuộc sống (`category == "life"`)**: còn `id: 3` (20/10) và `id: 6` (21/10) $\rightarrow$ **`2 việc còn lại`** |
| **Cấu trúc `Subtask`** | Mảng `subtasks` chứa các object gồm 2 trường: `title` (`string`) và `done` (`boolean`) |

---

## 2. Master Prompt (Copy-Paste Một Lần Cho AI Tạo Toàn Bộ Flow)

> **Hướng dẫn sử dụng:** Copy toàn bộ khối prompt dưới đây, thay thế phần `[NGÔN NGỮ / FRAMEWORK CỦA BẠN]` (ví dụ: *Flutter*, *Kotlin Jetpack Compose*, hoặc *React Native Expo*) rồi gửi cho AI.

```text
Bạn là một Senior Mobile Developer. Hãy giúp tôi xây dựng hoàn chỉnh tính năng "Màn hình Trang chủ (Home Screen - UI + API)" cho ứng dụng quản lý công việc "UTH SmartTasks" (Bài tập Tuần 04) sử dụng [THAY BẰNG: Flutter / Kotlin Jetpack Compose / React Native].

Hãy tuân thủ nghiêm ngặt các yêu cầu về Kiến trúc, API, Logic nghiệp vụ và Giao diện (UI) dưới đây:

### 1. KIẾN TRÚC TỔNG THỂ
- Áp dụng kiến trúc rõ ràng, tách biệt các tầng:
  + Data Layer: Model (`TaskModel`, `SubtaskModel`), API Service / Repository.
  + State Management / ViewModel: Quản lý trạng thái bất đồng bộ (`Loading`, `Success`, `Error`), tính toán thống kê tự động khi dữ liệu thay đổi.
  + UI Layer: Tách nhỏ các Widget/Component tái sử dụng được (`HomeHeader`, `ProgressSummaryCard`, `CategorySummaryRow`, `TodayTaskList`, `TaskItemTile`, `BottomNavBar`).
- Xử lý lỗi mạng (HTTP 500, timeout, mất kết nối) và trạng thái chờ (Loading khi API có độ trễ 1s - 3s).

### 2. THÔNG SỐ TÍCH HỢP MOCK API & JSON SAMPLE CHÍNH XÁC
- Lệnh cURL gốc:
  curl "https://share.tryapps.store/mock/teach/tasks" -H "Authorization: Bearer TuanTruong-uth-student"
- Chi tiết cấu hình HTTP Request khi mở màn hình Trang chủ:
  + Method: `GET`
  + URL: `https://share.tryapps.store/mock/teach/tasks`
  + Headers:
    * `Authorization`: `Bearer TuanTruong-uth-student`
    * `Accept`: `application/json`
- Dữ liệu JSON Response (`200 OK`) thực tế từ server:
[
  {
    "id": 4,
    "title": "Tập thể dục 30 phút",
    "note": "",
    "category": "life",
    "date": "2026-10-20",
    "time": "06:30",
    "priority": "medium",
    "remind": true,
    "done": true,
    "subtasks": []
  },
  {
    "id": 1,
    "title": "Nộp bài tập Lập trình di động",
    "note": "Nộp file .zip lên hệ thống của trường. Nhớ kèm ảnh chụp màn hình app.",
    "category": "study",
    "date": "2026-10-20",
    "time": "09:00",
    "priority": "high",
    "remind": true,
    "done": true,
    "subtasks": [
      {
        "title": "Hoàn thiện màn hình đăng nhập",
        "done": true
      },
      {
        "title": "Chụp ảnh màn hình app",
        "done": true
      },
      {
        "title": "Nén file và nộp bài",
        "done": true
      }
    ]
  },
  {
    "id": 2,
    "title": "Ôn chương 3 – Cấu trúc dữ liệu",
    "note": "Tập trung phần cây nhị phân và bảng băm.",
    "category": "study",
    "date": "2026-10-20",
    "time": "14:00",
    "priority": "medium",
    "remind": true,
    "done": false,
    "subtasks": [
      {
        "title": "Đọc lại slide bài giảng",
        "done": true
      },
      {
        "title": "Làm 10 bài tập cuối chương",
        "done": false
      }
    ]
  },
  {
    "id": 3,
    "title": "Đi chợ mua đồ cho tuần",
    "note": "",
    "category": "life",
    "date": "2026-10-20",
    "time": "17:30",
    "priority": "low",
    "remind": false,
    "done": false,
    "subtasks": []
  },
  {
    "id": 6,
    "title": "Gọi điện về nhà",
    "note": "",
    "category": "life",
    "date": "2026-10-21",
    "time": "21:00",
    "priority": "low",
    "remind": true,
    "done": false,
    "subtasks": []
  },
  {
    "id": 5,
    "title": "Họp nhóm đồ án",
    "note": "Chuẩn bị phần demo giao diện.",
    "category": "study",
    "date": "2026-10-25",
    "time": "20:00",
    "priority": "high",
    "remind": true,
    "done": false,
    "subtasks": []
  }
]

### 3. LOGIC THỐNG KÊ & TƯƠNG TÁC TRÊN TRANG CHỦ (KHỚP 100% VỚI PROTOTYPE)
Đặt ngày hiện tại mặc định của màn hình là `todayDate = "2026-10-20"` (hoặc lấy ngày đầu tiên trong danh sách nếu không có ngày `"2026-10-20"`). Từ danh sách `allTasks` tải về từ API, hãy tính toán động (reactive) các thông số sau:
1. Danh sách "Việc hôm nay" (`todayTasks`):
   - Lọc các công việc có `task.date == "2026-10-20"` (sẽ lấy ra 4 việc có `id: 4, 1, 2, 3`).
2. Thống kê trên thẻ "Tiến độ hôm nay":
   - `totalTodayTasks` = `todayTasks.length` (bằng 4).
   - `completedTodayTasks` = số task trong `todayTasks` có `done == true` (bằng 2).
   - `progressPercent` = `totalTodayTasks > 0 ? round((completedTodayTasks / totalTodayTasks) * 100) : 0` (bằng 50%).
   - Thông điệp khích lệ theo `progressPercent`:
     + 0%: "Bắt đầu ngày mới năng suất nhé!"
     + 1% - 49%: "Khởi đầu tốt đẹp, tiếp tục nhé!"
     + 50% - 99%: "Đã hơn nửa chặng, cố lên!"
     + 100%: "Xuất sắc! Bạn đã hoàn thành mọi việc!"
3. Thống kê trên 2 thẻ Danh mục (tính trên toàn bộ `allTasks`):
   - Thẻ "Học tập" (`category == "study"`): đếm tổng số việc có `category == "study"` và `done == false` (gồm `id: 2` và `id: 5` -> hiển thị `2 việc còn lại`).
   - Thẻ "Cuộc sống" (`category == "life"`): đếm tổng số việc có `category == "life"` và `done == false` (gồm `id: 3` và `id: 6` -> hiển thị `2 việc còn lại`).
4. Tương tác người dùng:
   - Khi người dùng bấm vào nút checkbox tròn ở đầu mỗi công việc trong danh sách "Việc hôm nay", đảo trạng thái `done` (`true` <-> `false`) ngay lập tức trên UI và tự động cập nhật lại thẻ "Tiến độ hôm nay" (`completedTodayTasks/totalTodayTasks`, `%`) cũng như số việc còn lại ở 2 thẻ "Học tập" / "Cuộc sống".
   - Hỗ trợ kéo xuống để làm mới dữ liệu (`Pull-to-Refresh` gọi lại API `GET https://share.tryapps.store/mock/teach/tasks`).

### 4. CHI TIẾT GIAO DIỆN (UI DESIGN CHUẨN PROTOTYPE)
Thiết kế giao diện sáng sủa, hiện đại (nền chính màu xám nhạt `#F8FAFC`, các thẻ màu trắng `#FFFFFF`, bo góc `16px`, đổ bóng nhẹ):
1. **Header (Đầu trang)**:
   - Bên trái: Avatar tròn nền xanh nhạt hiển thị chữ `K`.
   - Kế bên Avatar: Dòng trên hiển thị thứ/ngày màu xám nhỏ `Thứ Ba, 20 tháng 10`, dòng dưới là lời chào in đậm lớn `Chào bạn!`.
   - Bên phải: Nút icon chuông thông báo trong khung tròn trắng, có chấm đỏ nhỏ ở góc trên.
2. **Card "Tiến độ hôm nay" (Banner chính)**:
   - Khung bo góc lớn (`20px`), nền màu xanh dương đậm (`#2563EB`).
   - Bên trái (chữ trắng):
     + Dòng 1 (nhỏ, mờ nhẹ): `Tiến độ hôm nay`
     + Dòng 2 (cỡ chữ lớn 24-28sp, in đậm): `2/4 việc` (`[completedTodayTasks]/[totalTodayTasks] việc`)
     + Dòng 3 (nhỏ): `Đã hơn nửa chặng, cố lên!`
   - Bên phải: Vòng tròn tiến độ (`CircularProgressIndicator`) màu trắng/xanh nhạt có hiển thị số `50%` (`[progressPercent]%`) nằm chính giữa vòng tròn.
3. **Khu vực 2 Card Danh mục (Grid 2 cột ngang nhau)**:
   - Cột 1 (Card Học tập): Nền trắng, icon quyển sách xanh dương đặt trong ô vuông bo góc nền xanh nhạt (`#EFF6FF`), tiêu đề đậm `Học tập`, dòng phụ màu xám `2 việc còn lại`.
   - Cột 2 (Card Cuộc sống): Nền trắng, icon ngôi nhà màu cam đặt trong ô vuông bo góc nền cam nhạt (`#FFF7ED`), tiêu đề đậm `Cuộc sống`, dòng phụ màu xám `2 việc còn lại`.
4. **Khu vực "Việc hôm nay"**:
   - Thanh tiêu đề: Bên trái là chữ đậm `Việc hôm nay`, bên phải là nút chữ màu xanh `Xem tất cả`.
   - Danh sách 4 thẻ công việc của ngày `2026-10-20`:
     + Bên trái: Checkbox hình tròn (nếu `done == true` thì tô đặc màu xanh dương kèm dấu tick trắng; nếu `done == false` thì viền tròn xám rỗng).
     + Ở giữa:
       * Dòng trên: Tên công việc (`title`). Nếu `done == true` thì gạch ngang chữ (`line-through`) và đổi màu chữ xám mờ; nếu `done == false` thì chữ màu đen đậm.
       * Dòng dưới: Badge danh mục (`Học tập` nền xanh nhạt `#EFF6FF` chữ xanh dương `#2563EB`, hoặc `Cuộc sống` nền cam nhạt `#FFF7ED` chữ cam `#EA580C`) + Giờ thực hiện (`time`: `06:30`, `09:00`, `14:00`, `17:30`) màu xám.
     + Bên phải: Icon mũi tên `>` (`chevron_right`) màu xám.
5. **Bottom Navigation Bar & FAB**:
   - Thanh điều hướng dưới cùng gồm 4 mục: `Trang chủ` (đang active màu xanh), `Danh sách`, `Thông báo`, `Cài đặt`.
   - Chính giữa thanh điều hướng là nút Floating Action Button (`+`) hình tròn lớn màu xanh dương nổi lên trên.

Hãy viết code đầy đủ cho từng file, kèm hướng dẫn cấu trúc thư mục và cách chạy ứng dụng.
```

---

## 3. Bộ Prompt Chia Nhỏ Theo Từng Bước (Dành Cho Làm Việc Từng Phần)

Nếu bạn muốn tạo và kiểm tra code theo từng lớp (Data $\rightarrow$ State $\rightarrow$ UI), hãy dùng lần lượt 3 prompt dưới đây:

### Bước 1: Tạo Data Model & API Service
```text
Hãy viết tầng Data cho ứng dụng UTH SmartTasks bằng [Flutter / Kotlin / React Native]:
1. Tạo model `Subtask` gồm:
   - `title` (String)
   - `done` (bool)
2. Tạo model `Task` ánh xạ chính xác từ JSON của endpoint `GET https://share.tryapps.store/mock/teach/tasks`:
   - `id` (int)
   - `title` (String)
   - `note` (String)
   - `category` (String: "study" hoặc "life")
   - `date` (String: định dạng "YYYY-MM-DD", ví dụ "2026-10-20")
   - `time` (String: định dạng "HH:mm", ví dụ "06:30")
   - `priority` (String: "low", "medium", "high")
   - `remind` (bool)
   - `done` (bool)
   - `subtasks` (List<Subtask>)
   Viết đầy đủ hàm `fromJson`, `toJson` và `copyWith`.
3. Tạo `TaskApiService`:
   - Gọi `GET https://share.tryapps.store/mock/teach/tasks`
   - Truyền Header: `Authorization: Bearer TuanTruong-uth-student`
   - Xử lý timeout (10 giây), bắt lỗi HTTP 500 hoặc lỗi mất mạng, đồng thời tích hợp sẵn mảng 6 công việc mẫu làm dữ liệu dự phòng (fallback) nếu mất kết nối.
```

### Bước 2: Xây Dựng ViewModel / State Management (Thống Kê & Lọc Dữ Liệu)
```text
Dựa trên `Task` model và `TaskApiService` ở Bước 1, hãy viết tầng State Management / ViewModel cho màn hình Trang chủ (`HomeViewModel` / `HomeController` / `HomeCubit`):
1. Quản lý các trạng thái: `isLoading`, `errorMessage`, danh sách `allTasks`, và hằng số `selectedDate = "2026-10-20"`.
2. Tự động gọi hàm tải danh sách công việc từ `https://share.tryapps.store/mock/teach/tasks` ngay khi mở màn hình.
3. Viết các getter tính toán thống kê:
   - `todayTasks`: lọc các việc trong `allTasks` có `date == "2026-10-20"` (trả về 4 việc).
   - `totalTodayCount`: `todayTasks.length` (4 việc).
   - `completedTodayCount`: số việc trong `todayTasks` có `done == true` (2 việc).
   - `progressRatio`: `completedTodayCount / totalTodayCount` (0.5) và phần trăm `50%`.
   - `remainingStudyCount`: đếm trong `allTasks` số việc có `category == 'study'` và `done == false` (2 việc).
   - `remainingLifeCount`: đếm trong `allTasks` số việc có `category == 'life'` và `done == false` (2 việc).
4. Viết hàm `toggleTaskDone(int id)` để đảo trạng thái `done` của công việc có `id` tương ứng và tự động cập nhật lại toàn bộ các chỉ số thống kê trên UI.
```

### Bước 3: Dựng Giao Diện Màn Hình Trang Chủ (Home Screen UI)
```text
Hãy viết code UI hoàn chỉnh cho màn hình `HomeScreen` kết nối với ViewModel ở Bước 2, bám sát thiết kế UTH SmartTasks:
- Đầu trang: Avatar chữ "K", ngày tháng "Thứ Ba, 20 tháng 10", tiêu đề "Chào bạn!" và nút chuông thông báo.
- Thẻ "Tiến độ hôm nay": Nền xanh dương `#2563EB`, hiển thị "[completedTodayCount]/[totalTodayCount] việc" (2/4 việc), lời nhắc "Đã hơn nửa chặng, cố lên!" và vòng tròn tiến độ `50%` bên phải.
- Hàng 2 thẻ thống kê danh mục:
  + Thẻ "Học tập" (icon sách xanh, hiển thị "[remainingStudyCount] việc còn lại").
  + Thẻ "Cuộc sống" (icon ngôi nhà cam, hiển thị "[remainingLifeCount] việc còn lại").
- Danh sách "Việc hôm nay" (hiển thị `todayTasks`) kèm nút "Xem tất cả":
  + Mỗi dòng có nút tick tròn bên trái (bấm vào gọi `toggleTaskDone`), tiêu đề công việc (gạch ngang và làm mờ nếu `done == true`), nhãn danh mục màu tương ứng (`Học tập` xanh / `Cuộc sống` cam), giờ thực hiện (`06:30`, `09:00`, `14:00`, `17:30`) và mũi tên `>` bên phải.
- Hiển thị vòng xoay loading khi đang tải API, màn hình báo lỗi kèm nút "Thử lại" nếu API lỗi, và thanh Bottom Navigation Bar có nút `+` nổi ở giữa.
```