# Gravity Fruit 1.4.0 (Forge 1.20.1, Forge 47.3.0, Java 17)

## Build ra file .jar
**GitHub:** đẩy toàn bộ nội dung thư mục `gravityfruit/` (gồm `.github/` và `gradle/`) lên gốc một repo,
mở tab **Actions**, chờ job `Build`, tải artifact `gravityfruit-forge-1.20.1`.

**Trên máy (JDK 17):** `./gradlew build` (Windows: `gradlew.bat build`), file nằm ở `build/libs/`.

## Cài đặt
Cài Forge 47.3.0 cho 1.20.1, chép jar vào `mods/`, lấy trái trong tab creative "Gravity Fruit" rồi ăn.

## Chiêu (làm theo video)
| Phím | Chiêu | Cách dùng |
|---|---|---|
| Z | Gravity Push (0:02–0:33) | Giữ: vòm trong suốt, lưỡi liềm tím đen xoay. Thả: chớp tím, sóng co vào hút mục tiêu về phía người dùng, nền tím, khói, đá trồi |
| X | Hố đen ném đá | Giữ X: hố đen trên đầu hút đất đá và bắn về con trỏ, làm choáng. Quá 3s thì yếu dần (còn 35% sau 7s). Dùng được khi bay bằng F |
| C | Meteor Pitch | Bấm: cổng xoáy bay tới, dựng phiến đất. Giữ ≥0.5s rồi thả: tụ thiên thạch, giáng xuống lửa đỏ |
| V bấm | Meteor Control | Thiên thạch ra khỏi cổng, lái bằng chuột, bấm V lần nữa để lao xuống (tự lao sau 10s) |
| V giữ ≥1.5s | Cosmic Cataclysm | Tự kích hoạt khi nạp đủ và đang đứng trên đất. Sneak lúc nạp để hủy, sneak trong cảnh để bỏ qua |
| F | Boulder Flight | Giữ F: đứng trên tảng đá viền tím, sau 3s nóng thành thiên thạch dung nham. Thả F để phóng đá đi |
| Chuột trái | Giữ nguyên | |

## Cấu hình
- `saves/<world>/serverconfig/gravityfruit-server.toml`: hồi chiêu, sát thương, bán kính, đẩy lùi, tầm,
  hệ số người chơi/boss, chiều cao hitbox, friendly fire.
  Mục `v_meteor`, `v_cataclysm` và `terrainDestruction` chỉnh riêng cho V.
- `config/gravityfruit-client.toml`: mật độ hạt, chớp màn hình, độ rung camera, `skipCinematic`.
- `/gamerule gravityFruitGriefing true`: cho meteor của F/M1 phá block (V dùng `terrainDestruction`) (mặc định tắt).
- Đổi phím trong Options → Controls.

## Ước lượng (video không cho biết)
Sát thương, hồi chiêu, bán kính hitbox, thời gian nạp, mốc gây sát thương và mọi thông số là
suy đoán từ hình ảnh.

## Giới hạn
Không có animation xương riêng, shader bóp méo hay bloom; âm thanh dùng tiếng vanilla. Trong cảnh điện ảnh,
model người chơi của chính bạn không hiện.
