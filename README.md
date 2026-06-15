# ⚔️ WildRift Counter

Wild Rift 게임 중 실시간으로 활용할 수 있는 **챔피언 카운터 가이드 앱** — 148챔피언 카운터 정보를 포지션별로 검색하고, 게임 화면 위에 오버레이로 띄워 즉시 확인

## ✨ 주요 기능

### 🔍 챔피언 검색 & 필터
- 이름 검색 — 한글/영문 실시간 검색으로 원하는 챔피언 즉시 탐색
- 포지션 필터 — 탑·정글·미드·원딜·서폿 칩 탭으로 포지션별 목록 분류
- 148챔피언 데이터베이스 — 현 패치 기준 전 챔피언 카운터 정보 내장

### 🃏 카운터 상세 정보
- 상위 카운터 2종 — 해당 챔피언을 가장 잘 잡는 챔피언 2개 표시
- 카운터 이유 설명 — 왜 카운터가 되는지 전략적 근거 제공
- 챔피언 이미지 — Glide 라이브러리로 챔피언 초상화 원형 렌더링

### 🪟 인게임 오버레이
- 플로팅 버튼 — ⚔ 버튼이 화면 위에 항상 떠 있어 게임 중에도 접근 가능
- 드래그 이동 — 플로팅 버튼을 원하는 위치로 자유롭게 이동
- 오버레이 패널 — 버튼 탭 시 반투명 패널이 화면 위에 열려 앱 전환 없이 카운터 확인
- TYPE_APPLICATION_OVERLAY 권한 — Android 시스템 오버레이를 활용한 인게임 표시

## 🛠️ 기술 스택

| 영역 | 기술 |
|------|------|
| 언어 | Kotlin |
| 플랫폼 | Android (minSdk 26 / targetSdk 35) |
| 빌드 | Gradle KTS |
| UI | XML Layout, Material Design Chip |
| 이미지 | Glide 4.x (CircleCrop) |
| 오버레이 | WindowManager + TYPE_APPLICATION_OVERLAY |

## 🚀 설치 및 실행

### 1. 저장소 클론
```bash
git clone https://github.com/goldmireu-source/wildrift-counter.git
```

### 2. Android Studio에서 열기
Android Studio → **Open** → 클론한 폴더 선택

### 3. 빌드 & 실행
```
Run ▶ (연결된 Android 기기 또는 에뮬레이터 필요)
```
> **최소 요구사항**: Android 8.0 (API 26) 이상

### 4. 오버레이 권한 허용
최초 실행 시 **"다른 앱 위에 표시"** 권한 요청 → 허용해야 인게임 오버레이 기능 동작

## ⚙️ 앱 구조

```
wildrift-counter/
├── app/
│   ├── src/main/
│   │   ├── java/com/noirgroove/wildriftcounter/
│   │   │   ├── MainActivity.kt       # 메인 화면 — 검색, 포지션 필터, 카운터 결과 표시
│   │   │   ├── OverlayService.kt     # 인게임 오버레이 서비스 — 플로팅 버튼 & 패널
│   │   │   ├── ChampionData.kt       # 148챔피언 카운터 데이터 정의
│   │   │   └── ChampionImages.kt     # 챔피언별 이미지 URL 매핑
│   │   ├── res/                      # 레이아웃, 드로어블, 컬러 리소스
│   │   └── AndroidManifest.xml       # 권한 선언 (SYSTEM_ALERT_WINDOW 등)
│   └── build.gradle.kts
└── build.gradle.kts
```

## 📋 필수 권한

| 권한 | 용도 |
|------|------|
| `SYSTEM_ALERT_WINDOW` | 인게임 오버레이 패널 표시 |
| `FOREGROUND_SERVICE` | 오버레이 서비스 백그라운드 유지 |
| `INTERNET` | 챔피언 이미지 로드 |

## 📄 라이선스

MIT License — 자세한 내용은 LICENSE 파일을 참조하세요.
