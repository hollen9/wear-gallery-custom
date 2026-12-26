# Wear Gallery Custom

[Installation and setup guide](docs/INSTALL.md)

[繁體中文](README.md) · [简体中文](README.zh-CN.md) · [English](README.en.md) · [日本語](README.ja.md) · [한국어](README.ko.md) · [Tiếng Việt](README.vi.md) · [ภาษาไทย](README.th.md) · [Legacy README](README-LEGACY.md)

A fork by Hollen9 of [ichenhe/wear-gallery](https://github.com/ichenhe/wear-gallery), modified 2026-12-23. The original README is kept in [README-LEGACY.md](README-LEGACY.md).

## Why this fork

The original app breaks on newer Wear OS: the background image disappears and custom text color is forced to white in AOD/ambient mode; since Android 13 (API 33) the `READ_MEDIA_IMAGES` permission change makes picking a background crash; since Wear OS 5 / Android 14 (API 34) new watches only support Watch Face Format faces, limiting legacy faces. This fork fixes those issues and adds much deeper watch-face customization.

## Changes

- **AOD fixes**: background image and per-element colors are kept in ambient mode; adjustable AOD background brightness (10%–100%); burn-in care (alpha cap, per-minute pixel shift); seconds are hidden in ambient so they do not freeze; animated GIF/APNG/WebP watch-face backgrounds with optional AOD freeze to save power (on by default)
- **Multi-element face editor**: drag multiple elements anywhere; time (HH:mm / with seconds), date, month/day, weekday, countdown, next alarm, battery, weather, heart rate, steps, complication info; per-element color, font, size, position, ambient visibility
- **Analog customization**: per-hand color, width (px input), cap shape (round/square/pointed); second-hand and tick toggles; tick color, style (line/dot/numbers 1–12), length/width, dot size, number size and font; info elements overlay on analog faces
- **Compatibility**: media-permission and background-pick crash fixes; gallery scans Pictures/WearGallery and the app-specific folder; debug builds use a `.custom` application id suffix to coexist with the original

## Verified devices

Pixel Watch 2 (Android 17 / API 37); Pixel 10 (companion app install). Steps/heart rate/weather depend on the complication data source.

## License

Wear Gallery Public License (AGPL-3.0 with additional terms), see [LICENSE](LICENSE).
