# Detect Gallery

카메라로 비추거나, 사진 한 장을 넣거나, 낱말을 입력해서 내 갤러리에서 **같은 사람·비슷한 장면·겹치는 사진**을 찾는 Android 앱.
AI 추론은 모두 기기 안에서 하고, 사진은 밖으로 나가지 않는다.

- **카메라**: 얼굴·사람·음식 박스를 누르면 그 대상이 나온 사진을 보여 준다. 셀카 모드, 누른 곳 초점, 두 손가락 확대.
- **사진 한 장**: 인물 / 배경·장면 / 겹치는 사진으로 찾는다. 다른 앱(카톡·브라우저·기본 갤러리)에서 **공유**로 바로 넣을 수도 있다.
- **키워드**: 주제("바다", "노을", "영수증"), 상태("웃는"), 인물 이름("엄마"), 날짜("작년 3월").
- **인물**: 얼굴을 같은 사람끼리 자동으로 묶고 이름을 붙인다.
- **사진 정리**: 겹치는·흔들린·어두운 사진과 스크린샷을 모아 골라 휴지통으로 옮긴다.
- **추억**: 사진을 촬영 시각과 위치로 나들이·하루·여행 단위로 묶어, 지명 제목("제주 제주시", 해외는 "일본 오사카")과 대표 사진을 붙여 보여 준다.
- **앱 정보**: 사진·얼굴·위치를 어떻게 쓰는지, 권한, AI 모델·지명 데이터 출처, 오픈소스 라이선스를 앱 안에서 본다.

```mermaid
flowchart LR
  subgraph IN["입구"]
    CAM["실시간 카메라"]
    IMG["사진 한 장<br/>선택기 · 공유"]
    KW["키워드"]
    CL["사진 정리"]
  end
  CAM --> DET["LiveDetector: 객체 + 얼굴"] --> OV["오버레이 박스"]
  OV -- "박스 탭" --> ENC["VisionEncoder: 장면·얼굴 벡터"]
  CAM -- "1초마다 프레임" --> ENC
  IMG --> ENC
  KW --> QP["QueryParser: 인물·라벨·상태·날짜"]
  ENC --> IDX[("색인 DB + 벡터 캐시")]
  QP --> IDX
  CL --> IDX
  IDX --> RES["결과 격자 → 기본 갤러리 앱"]
  IDX -- "시각 · 위치 · 라벨" --> MOM["추억 탭: 시간·장소로 묶기"]
```

## 특징

- **완전 온디바이스** — 서버·계정 없이 기기 안에서 분석·검색한다. 인터넷 권한도 뺐다.
- **네 입구, 하나의 색인** — 갤러리를 백그라운드에서 미리 벡터·라벨·상태 태그·해시로 색인하고, 쿼리를 같은 방식으로 바꿔 비교한다.
- **실시간과 색인 분리** — 카메라는 경량 검출기, 색인은 정밀 분석.
- **증분 색인** — 새 사진·바뀐 사진만, 최신 사진부터 50장씩. 끊겨도 이어 가고 색인 중에도 검색된다. 앱을 닫아도 알림과 함께 계속된다.
- **키워드 검색** — 인물·날짜는 반드시 만족하는 조건, 라벨·상태는 RRF 순위 병합. 한국어 별칭 사전 900개.
- **모델 교체가 안전** — 벡터에 버전(`INDEX_VERSION`)이 붙어 버전만 올리면 재색인되고 섞이지 않는다.
- **추억은 계산만, 지명은 오프라인** — 묶음을 저장하지 않고 탭을 열 때마다 1초 안팎으로 다시 묶는다. 사진 EXIF 위치를 앱에 넣은 지명 표(국내 시·군·구 229곳, 해외 도시 9,643곳)로 지명으로 바꿔, 좌표가 밖으로 나가지 않는다(위치 태그가 없으면 시간만으로 묶는다). 나라 이름은 Android 에 내장된 이름을 쓴다.
- **지우기는 휴지통으로** — 사진 정리는 시스템 확인 창을 거쳐 휴지통(30일 보관)으로만 옮긴다. 영구 삭제는 하지 않는다.

## 화면 구성

| 화면 | 내용 |
| --- | --- |
| 권한 (첫 실행) | 앱 소개, 기기 안 분석 안내, "사진 접근 허용"(사진 위치 권한도 함께). 거부하면 "설정에서 허용" |
| 현황 줄 (모든 탭 위) | "사진 N장 · 분석 N장", 분석 중 배지·진행 막대. "범위 ›" 를 누르면 사진 범위 메뉴(분석할 앨범 고르기, 부분 접근이면 더 고르기·전체 허용). 오른쪽 ⋮ 는 앨범 고르기·앱 정보 |
| 앱 정보 | ⋮ → "앱 정보·라이선스": 사진과 개인정보, 허용을 묻는 권한, AI 모델·데이터 출처, "오픈소스 라이선스 ›"(라이브러리 목록·전문) |
| 카메라 | 박스 + 라벨 알약, "음식이 보여요" 칩, 하단 비슷한 사진 띠, 박스 탭 → 결과 시트, 전면/후면 전환 |
| 검색 | 검색창(사진으로 찾기·민감도 아이콘), 빠른 키워드 칩. 사진을 고르거나 공유받으면 사진 카드 안에서 인물 / 배경·장면 / 겹치는 사진 기준을 바꾼다 |
| 추억 | 최신순 카드(표지·지명 또는 날짜 제목·날짜·주제·장 수·대표 사진 4장). 누르면 대표 사진 줄 + 전체 격자. 위치 권한이 없거나 위치 태그가 꺼져 있으면 안내 |
| 사진 정리 | 검색 첫 화면의 "사진 정리" → 겹치는 사진·흔들린·어두운·스크린샷 칩, 골라서 휴지통으로. 겹치는 사진은 "남기기 추천" 표시 |
| 인물 | 인물 목록(길게 눌러 합치기), 얼굴 분석 상태·진행 줄, 인물 기능 끄기 |
| 인물 상세 | 대표 얼굴·이름·장 수, 얼굴 격자. 길게 눌러 고른 뒤 "나누기" / "얼굴 아님", 이름 바꾸기 |

하단 탭은 카메라 · 검색 · 추억 · 인물 네 개. 결과 사진은 기본 갤러리 앱으로 연다.
검색 첫 화면에서 뒤로를 누르면 "앱을 닫을까요?" 를 묻는다(닫아도 분석은 계속된다).

## 아키텍처

Kotlin · Jetpack Compose · Clean Architecture(포트·어댑터) + MVI · Hilt · Room · WorkManager

> **코드 지도 (대화형)**: [`visual-explainer/index.html`](visual-explainer/index.html) — 모듈 의존 그래프, 포트와 어댑터, 파일 119개 트리(파일마다 왜 있는지), 주요 흐름 6개(색인·키워드 검색·사진으로 찾기와 공유·실시간 카메라·사진 정리·추억) 시퀀스 다이어그램, 소스 파일 76개의 선언·의존 관계 카드.
> 브라우저로 여는 HTML 파일이다(GitHub·GitLab 화면에서는 렌더링되지 않는다 — 내려받아 열거나 Pages 로 띄운다). 다이어그램은 CDN(Mermaid)을 쓰므로 인터넷이 필요하다.

```mermaid
flowchart LR
  app[":app"] --> fl[":feature:live"]
  app --> fs[":feature:search"]
  app --> fp[":feature:people"]
  app --> fm[":feature:moments"]
  app --> data[":core:data"]
  app --> ml[":core:ml"]
  app --> ui[":core:ui"]
  fl --> ui
  fs --> ui
  fp --> ui
  fm --> ui
  fl --> img[":core:imaging"]
  data --> img
  ml --> img
  fl --> domain[":core:domain"]
  fs --> domain
  fp --> domain
  fm --> domain
  data --> domain
  ml --> domain
  img --> domain
  app --> domain
```

| 모듈 | 역할 |
| --- | --- |
| `:core:domain` | 순수 Kotlin. 모델, 포트(인터페이스), UseCase, 판정·유사도·쿼리 파서·사진 정리 묶기·추억 묶기 |
| `:core:imaging` | `Bitmap ↔ ImageFrame` 변환, 회전·좌우 반전 |
| `:core:data` | Room 색인 DB, MediaStore(EXIF 위치 포함), 설정, 색인 Worker·알림, 시·군·구 지명 표 |
| `:core:ml` | AI 모델로 포트 구현 (색인 인코더, 실시간 검출기) |
| `:core:ui` | 테마, 공용 Compose 컴포넌트 |
| `:feature:live` · `:feature:search` · `:feature:moments` · `:feature:people` | 카메라 · 검색(+사진 정리) · 추억 · 인물 화면 (화면마다 UiState + Intent + ViewModel) |
| `:app` | Hilt 조립, 네비게이션, 권한 화면, 공유 받기 |

feature 와 data·ml 은 서로 모르고 `:core:domain` 의 포트로만 만난다. 모델을 바꿔도 domain·화면 코드는 그대로다.

## 프로젝트 구조

```
core/domain/     model/Models.kt, port/Ports.kt
                 logic/     Thresholds, VectorMath, Fusion(RRF), ImageOps(dHash·hasDetail), PhotoState,
                            Cleanup(겹치는 사진 묶기), Moments(추억 묶기·대표 사진·제목),
                            FaceAnalysisState, AlbumSelection, LiveLogic,
                            QueryParser, Calibration(기준값 보정 도구)
                 usecase/   IndexNewPhotos, AssignPersons, FindSimilarPhotos, SearchFromDetection,
                            SearchPhotosByKeyword, PersonEdit, LoadCleanup, LoadMoments
core/imaging/    ImageFrames.kt
core/data/       db/        Entities, PhotoIndexDao, PersonDao, AppDatabase
                 repo/      RoomPhotoIndexRepository, RoomPersonRepository, PrefsSettingsRepository
                 source/    MediaStorePhotoSource, AssetPlaceDirectory(좌표 → 시·군·구)
                 work/      IndexPhotosWorker, IndexNotifications
                 assets/    label_alias.json (한국어 별칭 사전), places_kr.json (시·군·구 중심점), places_world.json (해외 도시)
core/ml/         MlVisionEncoder, FaceNet, LiveDetectorImpl, clip/ (P3)
core/ui/         PhotoGrid, FaceThumb, theme/, components/
feature/live/    LiveContract, LiveViewModel, LiveScreen, CameraBinding
feature/search/  SearchContract, SearchViewModel, SearchScreen,
                 CleanupContract, CleanupViewModel, CleanupScreen (사진 정리)
feature/moments/ MomentsContract, MomentsViewModel, MomentsScreen (추억)
feature/people/  PeopleViewModel, PeopleScreen, PersonDetailViewModel, PersonDetailScreen
app/             MainActivity, ShareIntake(공유 받기), AppNavHost, GalleryAccessGate,
                 AlbumPickerViewModel, AlbumSheet(앨범 고르기), AboutScreen(앱 정보·라이선스)
tools/           make_places_kr.py, make_places_world.py (지명 표 만들기, 빌드에는 안 들어감)
```

## AI 모델

| 모델 | 역할 |
| --- | --- |
| EfficientDet-Lite0 int8 | 카메라 사람·음식·물체 박스 |
| MediaPipe Image Embedder (MobileNetV3-Small) | 비슷한 배경·장면 |
| ML Kit Image Labeling | 주제 키워드 ("음식", "바다") |
| ML Kit Face Detection | 얼굴 위치·미소 확률·눈 위치(얼굴 정렬) |
| FaceNet-512 (TFLite) | 동일 인물 판정 |

ML Kit 두 개는 Gradle 의존성으로 들어온다. 겹치는 사진(dHash)·어두운·흔들린 판정과 추억 묶기는 새 모델 없이 계산한다(위 결과를 다시 쓴다).
추억의 지명은 모델이 아니라 표로 찾는다: 국내는 `places_kr.json`(GeoNames 한국 데이터의 시·군·구 229곳), 해외는 `places_world.json`(GeoNames `cities15000` 의 인구 10만 이상 도시 + 한글 이름이 있는 관광지, 9,643곳, 압축 약 111KB). 둘 다 GeoNames(CC BY 4.0)를 고쳐 만들었고, 다시 만드는 스크립트는 설계서 13절 «지명 표 만들기 — 추억»에 있다(출처는 앱 정보 화면에 표시).

오픈소스 라이선스 목록은 빌드할 때 AboutLibraries 플러그인이 의존성에서 만든다(앱은 인터넷 없이 그 목록만 읽는다).

### 모델 설치 (Gradle)

`.tflite` 파일은 git 에 올리지 않는다(`.gitignore`). `core/ml/build.gradle.kts` 의 `downloadModels` 작업이 `preBuild` 전에 돌아 `core/ml/src/main/assets/` 에 없는 모델만 내려받는다.

```kotlin
val downloadModels by tasks.registering {
    val modelsDir = layout.projectDirectory.dir("src/main/assets").asFile
    val lockFile = layout.projectDirectory.file("models.lock").asFile
    val models: Map<String, Pair<String, String?>> = mapOf(   // 파일명 → (주소, 고정 SHA-256 또는 null)
        "efficientdet_lite0.tflite" to ("https://storage.googleapis.com/mediapipe-models/object_detector/efficientdet_lite0/int8/latest/efficientdet_lite0.tflite" to null),
        "mobilenet_v3_small.tflite" to ("https://storage.googleapis.com/mediapipe-models/image_embedder/mobilenet_v3_small/float32/latest/mobilenet_v3_small.tflite" to null),
        // FaceNet-512 변환본: 공식 배포처가 없어 공개 저장소 파일을 커밋 번호로 고정
        "facenet.tflite" to ("https://raw.githubusercontent.com/shubham0204/FaceRecognition_With_FaceNet_Android/48493131e12c4c171c7ea531da476428ba5959c8/app/src/main/assets/facenet_512.tflite" to null),
    )
    doLast { /* 받기 → .part 로 SHA-256 확인 → assets 로 이동 → models.lock 에 "해시 주소" 기록 */ }
}
tasks.named("preBuild") { dependsOn(downloadModels) }
```

- **처음 빌드할 때만 인터넷이 필요하다**(세 모델 약 30MB). 그 뒤로는 파일과 주소가 그대로면 건너뛴다.
- **`core/ml/models.lock`** — 처음 받은 파일의 SHA-256 과 주소를 기록한다. 커밋해 두면 다른 PC 에서 다른 파일이 받아질 때 빌드가 멈춘다.
- **모델 교체** — 주소를 고치면 다음 빌드가 옛 파일과 기록을 버리고 새로 받는다. 차원이 다른 모델이면 `INDEX_VERSION` 을 올려 재색인한다.
- **FaceNet 없이 빌드** — 목록에서 FaceNet 줄을 빼면 인물 기능 없이 빌드된다(장면·라벨 검색은 그대로).
- FaceNet-512 가중치는 라이선스가 명시돼 있지 않다. 앱을 공개 배포하기 전에 원 출처를 확인한다.

## 문서

| 문서 | 내용 |
| --- | --- |
| `GalleryLens_설계서.html` | 설계와 전체 코드의 기준(종합본). 결정 이유·테스트·실기기 확인·알려진 한계 |
| [`visual-explainer/index.html`](visual-explainer/index.html) | 위 설계서의 코드로 만든 대화형 코드 지도 |
| `작업서/` | 이전 코드에서 설계서까지 옮기는 단계별 작업서(오류·기능 개선, 셀카 모드, 검색 UX, 공유·정리, 종료 확인) |
| `GalleryLens_추억_설계서.html` | 추억(C12) 설계와 이전 코드에서 옮기는 diff, 리뷰 반영 기록(본 설계서에 합침) |
| `GalleryLens_해외지명_설계서.html` | 추억의 해외 지명(C14) — 해외 도시 표, 지명 찾기 순서, 리뷰 반영 기록(본 설계서에 합침) |
| `GalleryLens_앱정보_설계서.html` | 앱 정보·라이선스(C13) — ⋮ 메뉴, 고지 문구와 근거, AboutLibraries, 리뷰 반영 기록(본 설계서에 합침) |
