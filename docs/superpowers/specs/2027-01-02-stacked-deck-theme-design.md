# Thiết Kế Theme Màn Hình Khóa "Stacked Deck" (Xếp Lớp) cho KLock

**Ngày:** 2027-01-02  
**Phạm vi:** Thêm theme màn hình khóa mới chạy song song với theme Kính Mờ (Classic Frosted Glass) hiện tại.  
**Kiến trúc được chọn:** Hướng A — Tách module Theme độc lập, tái sử dụng state/sheets/cache chung từ `LockScreenContent.kt`.

---

## 1. Mục tiêu & Lý do (Intent & Why)

Người dùng muốn bổ sung cho KLock một giao diện màn hình khóa mang phong cách **thẻ xếp lớp tối giản / industrial hardware** (lấy cảm hứng từ 3 ảnh mẫu tham khảo):
- **Khi mở máy (trạng thái đóng):** Màn hình gọn gàng, chỉ hiển thị lớp nền cố định (màu trơn với chi tiết hardware mờ nhẹ hoặc ảnh tải lên) và **thẻ Đồng hồ cỡ lớn** ở phía trên với kiểu chữ số siêu cao mảnh phủ kín thẻ. Toàn bộ phần Lịch và Tiện ích được giấu gọn phía sau/dưới thẻ Đồng hồ.
- **Khi chạm vào màn hình (trạng thái mở):** Thẻ Đồng hồ thu gọn mượt lên phía trên, đồng thời trượt mở ra **Thẻ Lịch tháng đầy đủ** và **Thẻ Tiện ích** (câu nói truyền động lực ngẫu nhiên + Thời tiết + nút Camera) xếp chồng với nhau, giữ nguyên vùng cảm biến vân tay (FOD) ở đáy.
- **Tùy biến linh hoạt:** Người dùng có thể đổi nhanh qua 5 bộ phối màu chuẩn, chỉnh màu chi tiết từng lớp (swatch + Hue/Độ sáng/Hex), hoặc tải ảnh nền cho lớp Nền và lớp Thẻ đồng hồ.

---

## 2. Mục tiêu, Phi mục tiêu & Tiêu chí tránh lỗi

### Goals (Mục tiêu)
- Chạy song song 2 theme màn hình khóa (`CLASSIC_GLASS` và `STACKED_DECK`) và chuyển đổi trực tiếp trong tab **Hình nền** của app KLock.
- Giữ nguyên tốc độ hiển thị **tức thì (~0ms warm start)** của KLock qua `KLockRuntimeCache` (không decode ảnh hay gọi mạng trên main thread khi đánh thức màn hình).
- Hoạt động mượt mà với **vùng FOD** (`fodHeightDp`) trên Xiaomi HyperOS / Android 8.0+ (`minSdk 26`).
- Tự động thu gọn về trạng thái đóng mỗi khi màn hình tắt/mở lại (`wakeToken` thay đổi hoặc `ACTION_SCREEN_OFF`).
- Giữ đầy đủ tương tác lịch (ngày Dương + ngày Âm, chấm sự kiện Google Calendar, nút đồng bộ `↻`, bấm ngày mở Day Detail Sheet) và Thời tiết (bấm mở Weather Sheet).

### Non-Goals (Không nằm trong phạm vi)
- Không thay đổi hay làm thay đổi giao diện của theme **Kính Mờ (`CLASSIC_GLASS`)** cũ.
- Không gọi API mạng để lấy câu nói động lực (dùng kho offline 0ms).
- Không thay đổi cấu trúc đồng bộ IUH Portal hay Google Calendar Repository.

### Anti-Goals (Tránh bằng mọi giá)
- Không để thẻ Lịch / Tiện ích đè lên vùng cảm biến vân tay FOD ở đáy màn hình.
- Không để thẻ Đồng hồ khi ở trạng thái mở bị mất khả năng chạm để đóng lại.
- Không để chữ trên thẻ Lịch / Tiện ích bị chìm màu khi người dùng chọn màu nền thẻ sáng hoặc tối bất kỳ (phải tự tính màu chữ tương phản theo độ sáng nền thẻ).

---

## 3. Ràng buộc kỹ thuật

- **Nền tảng:** Android (`minSdk = 26`, `targetSdk = 35`), Kotlin + Jetpack Compose (Compose BOM `2024.10.01`, Material 3).
- **Hiệu năng:** Ảnh nền tải lên cho lớp Nền và lớp Thẻ đồng hồ phải được pre-warm vào `KLockRuntimeCache.wallpaperBitmapMap` giống như 3 slot ảnh nền hiện tại để đảm bảo 0ms frame-0 render.
- **Bảo mật / Khóa màn hình:** Nút Camera ưu tiên dùng `MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA_SECURE` để mở thẳng Camera trên màn hình khóa mà không cần mở khóa; có fallback an toàn nếu thiết bị không hỗ trợ intent này.
- **Quản lý quyền URI:** Ảnh tải lên qua `ActivityResultContracts.OpenDocument` phải gọi `takePersistableUriPermission(uri, FLAG_GRANT_READ_URI_PERMISSION)`.

---

## 4. Các hướng kiến trúc đã cân nhắc

### Hướng A (Đã chọn) — Tách module Theme độc lập + dùng chung state/sheets
- Giữ `LockScreenContent.kt` làm bộ điều phối dữ liệu và vòng đời chung (clock ticker, battery receiver, weather, calendar sync, wakeToken, Day Detail / Weather / Battery / Clock sheets, FOD callback).
- Thêm điều phối `when (settings.lockScreenTheme)` để render `ClassicGlassLockContent` (giữ nguyên code cũ) hoặc `StackedDeckLockTheme`.
- Tách các file mới rõ ràng:
  - `data/StackedDeckConfig.kt` — Enum `LockScreenTheme`, `StackedDeckColors`, 5 preset màu phối chuẩn, helper tính màu tương phản.
  - `data/MotivationalQuotes.kt` — Kho 80–100 câu nói hay/truyền động lực chọn lọc offline (Việt + Anh kinh điển kèm tác giả).
  - `lockscreen/StackedDeckLockTheme.kt` — Giao diện & animation xếp lớp (đóng/mở, đồng hồ siêu cao mảnh, nền hardware tối giản, thẻ Lịch tháng, thẻ Tiện ích).
  - `ui/StackedDeckCustomizer.kt` — Giao diện tùy biến trong tab Hình nền (chọn theme, 5 preset, bộ chọn màu từng lớp gồm swatch + Hue/Độ sáng + Hex, chọn/xóa ảnh cho lớp Nền và Thẻ đồng hồ).
- **Lý do chọn:** `LockScreenContent.kt` (1.758 dòng) và `MainAppScreen.kt` (2.077 dòng) đã rất lớn; tách module giúp bảo trì sạch sẽ, không gây hồi quy cho theme cũ và dễ mở rộng thêm theme thứ 3–4 sau này.

### Hướng B (Đã loại) — Nhánh `if/else` trực tiếp trong `LockScreenContent.kt` và `MainAppScreen.kt`
- **Lý do loại:** Làm phình hai file gốc lên >2.500 dòng, khó đọc, khó kiểm thử và dễ vô tình ảnh hưởng theme Kính Mờ cũ.

---

## 5. Thiết kế Giao diện & Tương tác chi tiết

### 5.1. Bố cục 4 lớp (Layer Stack)
1. **Lớp 0 — Lớp Nền cố định (Base Backdrop):**
   - Hiển thị màu trơn (tùy chọn) **hoặc** ảnh người dùng tải lên (`ContentScale.Crop`).
   - Khi dùng **màu trơn** (chưa tải ảnh nền): vẽ chi tiết hardware tối giản mờ nhẹ ở nửa dưới màn hình (đường kẻ chia mảnh ngang/dọc + lưới chấm dot-matrix tinh tế kiểu ảnh tham khảo 1 & 2, opacity thấp để không rối mắt). Tự động ẩn khi có ảnh nền.
2. **Lớp 1 — Thẻ Đồng hồ (Top Front Card):**
   - Bo góc lớn (`~28.dp`), có viền mảnh accent (1–1.5dp) và đổ bóng nhẹ tạo chiều sâu xếp lớp trên lớp nền.
   - Hỗ trợ **màu trơn** hoặc **ảnh tải lên** (có scrim mờ nhẹ nếu là ảnh để đảm bảo số đồng hồ luôn rõ nét).
   - **Trạng thái đóng (Collapsed):** Chiếm khoảng ~55–62% chiều cao vùng hiển thị (trên vùng FOD).
     - Dòng đầu nhỏ gọn: `Thứ, Ngày Tháng` (tiếng Việt) + ngày Âm lịch ngắn gọn (bấm mở Day Detail Sheet của hôm nay).
     - Chính giữa: **Đồng hồ 1 dòng ngang `HH:MM` kéo cao phủ kín** giống hệt ảnh mẫu thứ 3 (`12:58`): dùng font condensed cao (*Big Shoulders Display* / *Bebas Neue* nhúng trong `res/font/`) kết hợp đo khung `BoxWithConstraints` + kéo tỷ lệ dọc (`scaleY` hoặc `TextMeasurer` tính kích thước theo khung) để 5 ký tự `HH:MM` phủ ~92% chiều ngang và ~78–82% chiều cao phần thân thẻ. Khi mở rộng sẽ thu gọn mượt sang hàng ngang chuẩn (`scaleY = 1f`, cỡ chữ ~28–32sp).
     - Đáy thẻ: 3 chấm nhỏ `• • •` (dùng màu `clockAccentColor` mờ nhẹ) gợi ý chạm để trượt mở.
   - **Trạng thái mở (Expanded):** Thu gọn chiều cao mượt mà lên trên (~15–18% chiều cao hoặc ~84–96dp), chuyển sang bố cục ngang gọn (`Ngày tháng` + `Giờ:Phút` cỡ vừa + `• • •`). Chạm lại vào thẻ Đồng hồ sẽ đóng mượt về trạng thái ban đầu.
3. **Lớp 2 — Thẻ Lịch tháng đầy đủ (Calendar Card — nằm ngay dưới Thẻ Đồng hồ khi mở):**
   - Ẩn hoàn toàn phía sau/dưới thẻ Đồng hồ khi ở trạng thái đóng (alpha = 0, dịch chuyển trượt xuống từ phía sau thẻ Đồng hồ khi mở).
   - Bo góc `~24.dp`, đổ bóng chiều sâu xếp lớp.
   - Chứa đầy đủ lưới lịch tháng của KLock:
     - Header: `Tháng M, YYYY` + nút đồng bộ `↻` (xoay khi đang sync) + badge trạng thái / số sự kiện hôm nay.
     - Hàng thứ `T2..CN` + lưới ngày Dương, ngày Âm (hiển thị gọn nếu đủ chỗ hoặc trong ô ngày), chấm/chip màu sự kiện Google Calendar.
     - Chạm vào một ngày mở nguyên **Day Detail Sheet** sẵn có của KLock.
   - Màu nền lấy theo tùy chọn `calendarCardColor`, màu chữ & chip tự điều chỉnh tương phản (sáng/tối) dựa trên luminance của màu nền thẻ.
4. **Lớp 3 — Thẻ Tiện ích (Utility Card — nằm dưới cùng, xếp chồng dưới Thẻ Lịch, ngay trên vùng FOD):**
   - Trượt ra trễ nhẹ (staggered ~50–70ms) sau Thẻ Lịch để tạo cảm giác các lớp trượt nối đuôi xếp chồng.
   - Bố cục gọn ~88–104dp gồm 2 phần hài hòa:
     - **Phần Câu nói động lực:** Hiển thị 1 câu nói ngẫu nhiên (tối đa 2 dòng + tên tác giả nhỏ bên dưới) từ `MotivationalQuotes`. Chạm vào vùng câu nói sẽ **đổi ngay sang câu ngẫu nhiên khác** (crossfade mượt). Mỗi lần đánh thức máy (`wakeToken` đổi) cũng tự chọn câu mới.
     - **Hàng Tiện ích nhanh (gồm Thời tiết & Camera):**
       - **Thời tiết live:** Icon thời tiết + `29° · Nắng nhẹ` (tái sử dụng `weather` state từ `LockScreenContent.kt`). Chạm vào mở **Weather Detail Sheet** sẵn có.
       - **Nút Camera:** Icon Camera tròn/pill nổi bật. Chạm vào gọi `MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA_SECURE` (fallback `INTENT_ACTION_STILL_IMAGE_CAMERA` + `onDismissForAction()` nếu máy không mở trực tiếp được).
5. **Vùng FOD (Đáy màn hình):**
   - Giữ nguyên `Spacer/Box` chiều cao `settings.fodHeightDp.dp` với `awaitFirstDown -> onFingerprintHandoff()` giống hệt theme cũ, đảm bảo mở khóa vân tay không bao giờ bị cản.

### 5.2. Cơ chế kích hoạt & Auto-Collapse
- **Chạm để Mở/Đóng:**
  - Khi đang **đóng**: chạm vào **Thẻ Đồng hồ** hoặc **vùng nền trống** (trên vùng FOD) → chuyển sang **mở**.
  - Khi đang **mở**: chạm vào **Thẻ Đồng hồ** (hoặc vùng nền trống ngoài thẻ) → chuyển sang **đóng**.
  - Chạm vào ngày trên Lịch, nút Sync `↻`, câu nói động lực, Thời tiết, hay Camera chỉ thực hiện hành động riêng của thành phần đó (không vô tình đóng deck).
- **Auto-Collapse:**
  - Dùng `LaunchedEffect(wakeToken)` để luôn đặt `isExpanded = false` mỗi khi màn hình khóa được đánh thức lại, đồng thời quay ngẫu nhiên một câu nói mới (không trùng câu vừa hiện).

---

## 6. Dữ liệu, Presets & Lưu trữ

### 6.1. Enum & Cấu hình (`data/StackedDeckConfig.kt`)
- `enum class LockScreenTheme(val key: String)`:
  - `CLASSIC_GLASS("classic_glass")` (mặc định để không làm thay đổi người dùng đang dùng KLock)
  - `STACKED_DECK("stacked_deck")`
- `data class StackedDeckColors`:
  - `baseColor: Long` (ARGB hex)
  - `clockCardColor: Long`
  - `clockAccentColor: Long` (viền thẻ đồng hồ & điểm nhấn)
  - `clockTextColor: Long`
  - `calendarCardColor: Long`
  - `utilityCardColor: Long`
- **5 Bộ phối màu chuẩn (Presets):**
  1. **Kem & Cam Đen** (Ảnh 1): Base `#E9D9BE`, Clock `#0E1113`, Accent `#E07A3F`, ClockText `#F5E6D3`, Calendar `#F6EFE2`, Utility `#171A1D`.
  2. **Bạc & Than** (Ảnh 2 giữa): Base `#E5E7EB`, Clock `#0B0C0E`, Accent `#D1D5DB`, ClockText `#F9FAFB`, Calendar `#FFFFFF`, Utility `#181A1F`.
  3. **Xám Bê Tông** (Ảnh 3): Base `#23262B`, Clock `#0E0F12`, Accent `#4B5563`, ClockText `#D8DEE9`, Calendar `#C8D0D8`, Utility `#17191D`.
  4. **Cam Industrial** (Ảnh 2 phải): Base `#F97316`, Clock `#0D0E10`, Accent `#FB923C`, ClockText `#FFF7ED`, Calendar `#FFFBF5`, Utility `#18181B`.
  5. **Đêm Xanh & Tuyết**: Base `#172554`, Clock `#090E1A`, Accent `#60A5FA`, ClockText `#EFF6FF`, Calendar `#F1F5F9`, Utility `#1E293B`.

### 6.2. Persistence (`SettingsRepository.kt` & `KLockRuntimeCache.kt`)
- Bổ sung các preference keys vào `SettingsRepository`:
  - `lock_screen_theme` (`String`, default `"classic_glass"`)
  - `sd_preset_id` (`String`, default `"cream_amber"`)
  - `sd_base_color`, `sd_clock_card_color`, `sd_clock_accent_color`, `sd_clock_text_color`, `sd_calendar_card_color`, `sd_utility_card_color` (`Long`)
  - `sd_base_image_uri`, `sd_clock_image_uri` (`String?`)
- Trong `KLockRuntimeCache.prewarmAllSlots`: pre-decode thêm `sdBaseImageUri` và `sdClockImageUri` (nếu khác null) vào `wallpaperBitmapMap` (tăng nhẹ giới hạn cache lên 6 ảnh để không bị evict lẫn nhau).

### 6.3. Kho câu nói động lực (`data/MotivationalQuotes.kt`)
- Danh sách tĩnh 90 câu nói truyền động lực nổi tiếng, súc tích (1–2 dòng, hiển thị đẹp trên màn hình khóa): ~65 câu tiếng Việt chọn lọc + ~25 câu tiếng Anh kinh điển, mỗi câu gồm `text: String` và `author: String`.
- Hàm `randomQuote(excludeIndex: Int = -1): Pair<Int, MotivationalQuote>` đảm bảo không lặp lại câu vừa hiển thị.

---

## 7. Giao diện Tùy biến trong App (`ui/StackedDeckCustomizer.kt`)

Đặt trong tab **Hình nền (`AuroraTab.WALLPAPER`)** của `MainAppScreen.kt`:
1. **Bộ chọn Theme màn hình khóa (trên cùng tab Hình nền):**
   - 2 thẻ trực quan cạnh nhau: **Kính Mờ (Mặc định)** vs **Xếp Lớp (Stacked Deck)** kèm mini-preview.
   - Chọn theme nào sẽ hiển thị khối tùy chỉnh tương ứng bên dưới (giữ nguyên toàn bộ phần chỉnh 3 ảnh nền + tỷ lệ khung cho Kính Mờ khi chọn Kính Mờ; hiển thị `StackedDeckCustomizer` khi chọn Xếp Lớp; giữ chung thanh trượt vùng tránh FOD và công tắc hiệu ứng đánh thức).
2. **Khi chọn theme Xếp Lớp (`StackedDeckCustomizer`):**
   - **Chọn nhanh 5 bộ phối màu chuẩn** (hàng ngang các swatch tròn/vuông hiển thị cặp màu Nền + Thẻ đồng hồ).
   - **Tải ảnh nền (2 ô cạnh nhau):**
     - Ảnh cho **Lớp Nền** (nút *Chọn ảnh* + nút *Xóa ảnh / Dùng màu trơn*).
     - Ảnh cho **Thẻ Đồng hồ** (nút *Chọn ảnh* + nút *Xóa ảnh / Dùng màu trơn*).
   - **Tùy chỉnh màu riêng từng lớp:**
     - 6 tab/chip chọn lớp cần chỉnh: `Nền` · `Thẻ đồng hồ` · `Viền nhấn` · `Chữ đồng hồ` · `Thẻ lịch` · `Thẻ tiện ích`.
     - Trong đó `Viền nhấn` (`clockAccentColor`) áp dụng cho: viền thẻ Đồng hồ (1.5dp), 3 chấm `• • •`, vòng đánh dấu ngày hôm nay trên thẻ Lịch, và điểm nhấn nút Camera.
     - **Bảng 18 màu thẩm mỹ chọn nhanh** (hiển thị vòng chọn nổi bật).
     - **Chỉnh sâu (mở rộng/inline):** Thanh kéo **Hue (0–360°)** + **Độ bão hòa / Độ sáng (S/V)** + ô nhập **mã Hex (`#RRGGBB`)** có validate tức thì.
   - **Nút Xem trước màn hình khóa** (dùng lại `LockScreenActivity` với `EXTRA_IS_PREVIEW = true` đã có sẵn trong KLock).

---

## 8. Phần để ngỏ cho bước lập kế hoạch & triển khai (Builder's Calls)

- Lựa chọn file font `.ttf` condensed miễn phí bản quyền (OFL) phù hợp nhất (ưu tiên *Big Shoulders Display Bold* hoặc *Bebas Neue* — tải/nhúng vào `app/src/main/res/font/`).
- Tinh chỉnh thông số `spring` / `tween` duration và stagger delay (gợi ý: 360–420ms easing mượt, stagger 55ms cho thẻ Tiện ích).
- Công thức tính màu chữ tương phản (`Color.luminance() > 0.5f` → chữ tối `#14181A`, ngược lại → chữ sáng `#F5F7FA`) áp dụng cho Thẻ Lịch và Thẻ Tiện ích.
- Cắt tỉa câu nói dài để luôn gọn trong 2 dòng (`maxLines = 2`, `TextOverflow.Ellipsis`).
