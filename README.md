# PVK Readest Premium Patches

Patch bundle dùng với **Morphe** (tương thích Morphe Patcher 2.9 / Manager hiện tại).

Patch Morphe cho **Readest 0.12.26 arm64** (`com.bilingify.readest`, versionCode 12026).

Thêm nguồn vào Morphe Manager:

```
https://morphe.software/add-source?github=pvk689/readest-premium-patches
```

hoặc dán URL repo `https://github.com/pvk689/readest-premium-patches` vào **Sources → + → Remote**.

## Patch

**Readest Premium** thực hiện trên APK gốc:
- Mở các cổng Premium phía client bằng cách bật nhánh `selfHosted` (Custom TTS, dịch vụ dịch tùy chỉnh, cloud sync bên thứ ba, tải/lưu cache audio TTS, Anki, Nearby pairing...).
- Đổi tên ứng dụng hiển thị (mặc định `Readest Premium`; có tùy chọn `appName`).
- Tắt kiểm tra cập nhật trong ứng dụng (`hasUpdater = false`) để Readest không hiện thông báo bản mới.

Không đổi package name, nên dữ liệu sách/cài đặt được giữ nếu cài đè bằng cùng khóa ký; khóa ký khác thì cần gỡ bản cũ trước.

## Yêu cầu

- APK gốc **Readest_0.12.26_arm64.apk** (GitHub release, SHA-256 `0f96183468d4704b4598e71e1d51944c6baf027b822669da89b38f7f788dc458`).
- Patch kiểm tra SHA-256 của `lib/arm64-v8a/libreadestlib.so` gốc (`f3504a83edddc88d5809117daf4771dc80be221140e64615af45ef152e64816d`) và báo lỗi nếu APK không đúng bản/kiến trúc. Không hỗ trợ armv7/legacy/x86_64.

## Cách dùng

Tải bundle từ release: `https://github.com/pvk689/readest-premium-patches/releases/download/v1.0.0/patches-1.0.0.mpp`

Hoặc build từ source:

```sh
./gradlew buildAndroid
# -> patches/build/libs/patches-1.0.0.mpp
```

Áp patch bằng Morphe Desktop CLI:

```sh
java -jar morphe-desktop-all.jar patch \
  --patches patches-1.0.0.mpp \
  --out Readest_Premium_arm64.apk \
  Readest_0.12.26_arm64.apk
```

Có thể đổi tên hiển thị bằng `-e 'Readest Premium' -O appName='Tên khác'` (tùy chọn `App name`). Morphe Manager có thể dùng file `.mpp` này hoặc add source GitHub ở trên.

## Cấu trúc

- `patches/src/main/kotlin/app/vieboox/readest/patches/ReadestPremiumPatch.kt`: logic patch (resource đổi tên, kiểm tra SHA lib, áp byte patch).
- `patches/src/main/resources/readest_premium_patch.bin`: dữ liệu thay thế 4 asset JS đã nén Brotli trong `libreadestlib.so` (bật self-hosted ở 2 chunk access, tắt updater ở 2 chunk NativeAppService) cùng độ dài mới của fat pointer trong `.data.rel.ro`. Lib giữ nguyên kích thước/ELF layout.
- `patches-1.0.0.mpp`: patch bundle dùng cho release `v1.0.0`.
- `patches-bundle.json`: metadata để Morphe Manager tự cập nhật từ repo.

## Kiểm tra trên OPPO CPH2791

Đã cài đè APK Morphe lên bản Premium cũ (cùng khoá ký, `versionCode 12026`), giữ nguyên sách, dịch vụ **VieBoox** (`http://127.0.0.1:7880/v1`, model `vieboox-q8`) và phát thử thành công qua máy chủ VieBoox Q8. Mục **Dịch vụ TTS tùy chỉnh** mở trực tiếp không còn badge Premium; mục **Hàng vi → Kiểm tra cập nhật khi khởi động** đã biến mất; app chạy ổn định, không có thông báo bản mới.

Readest là phần mềm mã nguồn mở (AGPL-3.0): https://github.com/readest/readest. Patch chỉ nhắm bản phát hành chính thức 0.12.26 arm64. Giấy phép project theo template Morphe: GPLv3 (xem `LICENSE`, `NOTICE`).
