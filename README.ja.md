# Wear Gallery Custom

[繁體中文](README.md) · [简体中文](README.zh-CN.md) · [English](README.en.md) · [日本語](README.ja.md) · [한국어](README.ko.md) · [Tiếng Việt](README.vi.md) · [ภาษาไทย](README.th.md) · [Legacy README](README-LEGACY.md)

Hollen9 による [ichenhe/wear-gallery](https://github.com/ichenhe/wear-gallery) の fork（2026-12-23 修正）。原作者の README は [README-LEGACY.md](README-LEGACY.md) に保存しています。

## Fork の理由

原版は新しい Wear OS で問題が発生します。AOD／ambient モードで背景画像が消え、カスタム文字色が白に強制されます。Android 13（API 33）以降の `READ_MEDIA_IMAGES` 権限変更で背景選択がクラッシュします。Wear OS 5／Android 14（API 34）以降、新規デバイスは Watch Face Format のみ対応で旧式文字盤の互換性が制限されます。本 fork はこれらを修正し、文字盤のカスタマイズ性を大幅に高めます。

## 変更内容

- **AOD 修正**：ambient でも背景画像と要素ごとの色を保持、AOD 背景輝度調整（10%–100%）、焼き付き対策、秒表示は ambient で自動的に非表示。GIF／APNG／アニメーション WebP の動く背景に対応し、AOD で凍結して省電力にする設定も選択可能（デフォルト有効）
- **多要素文字盤エディタ**：複数要素を任意位置にドラッグ配置。時刻（時：分／秒付き）、日付、月／日、曜日、カウントダウン、次のアラーム、バッテリー、天気、心拍数、歩数、complication 情報。各要素の色・フォント・サイズ・位置・ambient 表示を個別設定
- **アナログ文字盤カスタマイズ**：時針／分針／秒針の色・太さ（px 入力）・先端形状（丸／四角／尖形）、秒針と目盛りの表示切替、目盛りの色・スタイル（線／点／数字）・長さ・太さ・数字フォント、情報要素の重ね表示
- **互換性**：メディア権限と背景選択クラッシュの修正、ギャラリー走査、Debug 版 `.custom` パッケージ接尾辞で原版と共存

## 検証済みデバイス

Pixel Watch 2（Android 17／API 37）、Pixel 10（コンパニオンアプリのインストール）。歩数／心拍数／天気は complication データソースに依存します。

## ライセンス

Wear Gallery Public License（AGPL-3.0＋追加条項）。[LICENSE](LICENSE) を参照してください。
