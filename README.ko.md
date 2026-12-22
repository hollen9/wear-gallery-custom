# Wear Gallery Custom

[繁體中文](README.md) · [简体中文](README.zh-CN.md) · [English](README.en.md) · [日本語](README.ja.md) · [한국어](README.ko.md) · [Tiếng Việt](README.vi.md) · [ภาษาไทย](README.th.md) · [Legacy README](README-LEGACY.md)

Hollen9가 [ichenhe/wear-gallery](https://github.com/ichenhe/wear-gallery)를 수정한 fork입니다(2026-12-23). 원작자 README는 [README-LEGACY.md](README-LEGACY.md)에 보관되어 있습니다.

## Fork 이유

원본은 최신 Wear OS에서 문제가 발생합니다. AOD/ambient 모드에서 배경 이미지가 사라지고 사용자 지정 글자 색상이 흰색으로 강제됩니다. Android 13(API 33)부터 `READ_MEDIA_IMAGES` 권한 변경으로 배경 선택 시 충돌합니다. Wear OS 5/Android 14(API 34)부터 새 기기는 Watch Face Format만 지원해 구형 워치페이스의 호환성이 제한됩니다. 이 fork는 이를 수정하고 워치페이스 사용자 지정을 크게 확장합니다.

## 변경 사항

- **AOD 수정**: ambient에서도 배경 이미지와 요소별 색상 유지, AOD 배경 밝기 조절(10%–100%), 번인 방지, 초 표시는 ambient에서 자동 숨김. GIF/APNG/애니메이션 WebP 배경 재생 지원, AOD 동결 절전 선택 가능(기본 켜짐)
- **다중 요소 워치페이스 편집기**: 여러 요소를 원하는 위치에 드래그 배치. 시간(시:분/초 포함), 날짜, 월/일, 요일, 카운트다운, 다음 알람, 배터리, 날씨, 심박수, 걸음 수, complication 정보. 요소별 색상·글꼴·크기·위치·ambient 표시 설정
- **아날로그 사용자 지정**: 시침/분침/초침 색상·굵기(px 입력)·끝 모양(둥근/사각/뾰족), 초침과 눈금 표시 전환, 눈금 색상·스타일(선/점/숫자)·길이·굵기·숫자 글꼴, 정보 요소 겹쳐 표시
- **호환성**: 미디어 권한 및 배경 선택 충돌 수정, 갤러리 스캔, Debug 빌드 `.custom` 패키지 접미사로 원본과 공존

## 검증된 기기

Pixel Watch 2(Android 17/API 37), Pixel 10(동반 앱 설치). 걸음 수/심박수/날씨는 complication 데이터 소스에 따라 다릅니다.

## 라이선스

Wear Gallery Public License(AGPL-3.0 + 추가 조항), [LICENSE](LICENSE) 참조.
