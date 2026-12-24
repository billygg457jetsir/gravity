# Gravity Devil Fruit (Fabric 1.20.1)

**Trạng thái: source chưa được biên dịch và chưa chạy thử trong game.**

## Build
Cách 1 (không cần cài gì): đưa toàn bộ thư mục này (gồm cả `.github`) lên một repository GitHub
→ tab Actions → đợi workflow `build` xong → tải artifact `gravity-jar`.

Cách 2: cài JDK 17 và Gradle 8.7, chạy `gradle build`. JAR nằm ở `build/libs/`
(dùng file không có đuôi `-sources`). Chạy thử: `gradle runClient`.

## Cài đặt
Cài Fabric Loader 0.15+ cho 1.20.1, chép Fabric API 0.92.x và JAR của mod vào thư mục `mods`.
Multiplayer: cả server và mọi client đều cần mod.

## Cách dùng
Lấy trái: tab Food & Drinks trong Creative, hoặc `/give @p gravity:gravity_fruit`, rồi ăn.
`/gravity reset` xóa năng lực, `/gravity reload` tải lại cấu hình (cần quyền OP).

| Phím | Chiêu (thiết kế đề xuất) | Tác dụng |
|---|---|---|
| Z | Trọng Áp | Ép mục tiêu tại điểm nhắm xuống đất, làm choáng |
| X | Lực Đẩy | Đẩy văng xung quanh; đập tường thì thêm sát thương |
| C | Hố Đen | Trường hút 5 giây, nổ khi kết thúc |
| V | Thiên Thạch | Thiên thạch rơi vào điểm nhắm |
| F | Chuyển Lực | Lướt theo hướng nhìn; Shift+F nhấc đối thủ rồi ném xuống |
| M1 | Combo 5 đòn | Chỉ khi tay chính trống |

Phím đổi được trong Controls. C, X, F trùng phím vanilla: mục phím có thể hiện màu đỏ.
Nếu C/X làm kích hoạt hotbar đã lưu (Creative), hãy bỏ gán hai phím vanilla đó.

## Cấu hình
`config/gravity.json` (tạo sau lần chạy đầu). `cooldown` và `duration` tính bằng tick (20 = 1 giây).
Phá địa hình mặc định TẮT (`blockDestruction`). Server tắt PvP thì chiêu không tác động người chơi.
`friendlyFire: false` bảo vệ đồng đội cùng team.
