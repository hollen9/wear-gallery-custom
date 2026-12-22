# Wear Gallery Custom

[繁體中文](README.md) · [简体中文](README.zh-CN.md) · [English](README.en.md) · [日本語](README.ja.md) · [한국어](README.ko.md) · [Tiếng Việt](README.vi.md) · [ภาษาไทย](README.th.md) · [Legacy README](README-LEGACY.md)

Bản fork của Hollen9 từ [ichenhe/wear-gallery](https://github.com/ichenhe/wear-gallery), sửa đổi ngày 2026-12-23. README gốc được giữ trong [README-LEGACY.md](README-LEGACY.md).

## Lý do fork

Bản gốc gặp lỗi trên Wear OS mới: hình nền biến mất và màu chữ tùy chỉnh bị ép thành trắng ở chế độ AOD/ambient; từ Android 13 (API 33), thay đổi quyền `READ_MEDIA_IMAGES` khiến việc chọn hình nền bị crash; từ Wear OS 5 / Android 14 (API 34), thiết bị mới chỉ hỗ trợ mặt đồng hồ Watch Face Format. Bản fork này sửa các lỗi trên và tăng mạnh khả năng tùy chỉnh mặt đồng hồ.

## Thay đổi

- **Sửa AOD**: giữ hình nền và màu từng phần tử ở ambient; độ sáng nền AOD chỉnh được (10%–100%); chống lưu ảnh; giây tự ẩn ở ambient; hỗ trợ nền động GIF/APNG/WebP, tùy chọn đóng băng ở AOD để tiết kiệm pin (mặc định bật)
- **Trình chỉnh sửa đa phần tử**: kéo nhiều phần tử đến vị trí bất kỳ; giờ (giờ:phút / kèm giây), ngày, tháng/ngày, thứ, đếm ngược, báo thức tiếp theo, pin, thời tiết, nhịp tim, bước chân, thông tin complication; màu, font, kích thước, vị trí, hiển thị ambient cho từng phần tử
- **Tùy chỉnh analog**: màu, độ dày (nhập px), hình đầu kim giờ/phút/giây (tròn/vuông/nhọn); bật tắt kim giây và vạch chia; màu, kiểu vạch (đường/chấm/số), độ dài/dày, font số; chồng phần tử thông tin lên mặt analog
- **Tương thích**: sửa quyền media và crash chọn hình nền; quét thư viện Pictures/WearGallery; bản debug dùng hậu tố `.custom` để cùng tồn tại với bản gốc

## Thiết bị đã kiểm chứng

Pixel Watch 2 (Android 17 / API 37), Pixel 10 (cài ứng dụng đi kèm). Bước chân/nhịp tim/thời tiết phụ thuộc nguồn dữ liệu complication.

## Giấy phép

Wear Gallery Public License (AGPL-3.0 kèm điều khoản bổ sung), xem [LICENSE](LICENSE).
