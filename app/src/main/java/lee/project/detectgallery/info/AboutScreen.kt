package lee.project.detectgallery.info

import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.mikepenz.aboutlibraries.ui.compose.m3.LibrariesContainer

private class InfoRow(val title: String, val body: String)
private class InfoSection(val title: String, val rows: List<InfoRow>)

// 배포 전에 가중치 라이선스와 학습 데이터셋 조건을 확인해 바꾼다(설계서 «한계»). 그 전에는 출처만 적는다
private const val FACENET_LICENSE =
    "같은 사람 찾기 · 변환본: github.com/shubham0204/FaceRecognition_With_FaceNet_Android · 원 출처: deepface Facenet512 ← FaceNet(David Sandberg)"
// places_kr.json(국내, 설계서 13절)·places_world.json(해외, C14)을 만든 출처와 같게. 둘 다 GeoNames 를 고쳐 썼다(이름 정리·거르기)
// — CC BY 4.0 은 수정했으면 그 사실을 적으라고 한다. 라이선스 주소는 글자로만(인터넷 권한 없음, 링크 없음)
private const val PLACES_SOURCE = "GeoNames (geonames.org) 데이터를 고쳐 씀 · CC BY 4.0 (creativecommons.org/licenses/by/4.0) · 나라 이름은 Android 내장"

/**
 * 앱 정보 화면의 문구 (C13). 앱 동작과 같아야 한다 — 권한·저장·전송 동작을 바꾸면 여기도 함께 고친다.
 * 스토어 등록에 필요한 개인정보처리방침(웹 주소)도 이 내용으로 쓴다.
 */
private val ABOUT_SECTIONS = listOf(
    InfoSection("사진과 개인정보", listOf(
        InfoRow("기기 안에서만", "사진 분석·검색·추억 묶기를 모두 이 기기에서 해요. 앱에 인터넷 권한이 없어 사진·위치·얼굴 정보가 밖으로 나가지 않아요."),
        InfoRow("저장하는 것", "분석 결과(장면 특징값·라벨·상태 태그·얼굴 위치와 특징값·인물 이름·사진 위치)와 촬영 시각·겹치는 사진 판별값, 앱 설정을 앱 안에 저장해요. 갤러리 사진은 복사하지 않아요. 분석 결과는 기기 백업에서도 빠져요."),
        InfoRow("얼굴 정보", "인물 기능은 기본으로 꺼져 있고, 켤 때만 같은 사람을 묶으려고 얼굴 특징값을 만들어요. 인물 기능을 끄면 얼굴 특징값과 인물 이름을 모두 지워요."),
        InfoRow("공유받은 사진", "다른 앱에서 공유한 사진만 찾는 동안 앱 임시 저장소에 복사해 두고, 다음 공유 때 지워요."),
        InfoRow("사진 지우기", "사진 정리는 시스템 확인 창을 거쳐 휴지통으로만 옮겨요. 앱이 사진을 바로 지우지 않아요."),
        InfoRow("모두 지우기", "앱을 지우거나 앱 설정의 저장공간에서 데이터를 삭제하면 분석 결과와 설정이 모두 지워져요. 갤러리 사진은 그대로예요."),
    )),
    InfoSection("허용을 묻는 권한", listOf(
        InfoRow("사진 및 동영상", "갤러리 사진을 분석하고 찾아요. \"선택한 사진만 허용\" 이면 고른 사진만 다뤄요."),
        InfoRow("사진 위치", "사진에 기록된 촬영 위치로 추억을 장소별로 묶고 지명을 붙여요. 지금 내 위치는 쓰지 않아요."),
        InfoRow("카메라", "카메라 탭에서 비춘 대상을 찾아요. 화면은 저장하지 않아요."),
        InfoRow("알림", "사진 분석 진행과 완료를 알려요. 꺼도 분석은 돼요."),
        InfoRow("그 밖에", "백그라운드 분석용(포그라운드 서비스, 화면이 꺼져도·재부팅 뒤에도 이어 하기). 따로 묻지 않아요."),
    )),
    InfoSection("AI 모델", listOf(
        InfoRow("EfficientDet-Lite0 (MediaPipe)", "카메라의 사람·음식·물체 박스 · Apache License 2.0"),
        InfoRow("MobileNetV3-Small 이미지 임베더 (MediaPipe)", "비슷한 장면 찾기 · Apache License 2.0"),
        InfoRow("ML Kit 이미지 라벨링·얼굴 검출 (Google)", "주제 라벨, 얼굴 위치·미소 · ML Kit 이용약관"),
        InfoRow("FaceNet-512 (TFLite 변환본)", FACENET_LICENSE),
    )),
    InfoSection("데이터 출처", listOf(
        InfoRow("지명 (추억 — 국내 시·군·구·해외 도시)", PLACES_SOURCE),
    )),
)

/** 앱 정보 (C13). 현황 줄 ⋮ → "앱 정보·라이선스". 개인정보·사진 사용, 권한, AI 모델·데이터 출처. 오픈소스 라이선스는 다음 화면. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutScreen(onBack: () -> Unit, onOpenLicenses: () -> Unit) {
    val context = LocalContext.current
    val version = remember { versionName(context) }
    val colors = MaterialTheme.colorScheme
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("앱 정보") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "뒤로") } },
            )
        },
    ) { padding ->
        LazyColumn(
            Modifier.padding(padding).fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
        ) {
            item {
                Text("Detect Gallery", style = MaterialTheme.typography.titleLarge)
                Text("버전 $version · 기기 안에서 하는 AI 갤러리 검색", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
            }
            ABOUT_SECTIONS.forEach { section ->
                item {
                    Text(
                        section.title,
                        Modifier.padding(top = 24.dp, bottom = 4.dp).semantics { heading() },   // TalkBack 제목 단위로 건너뛰기
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.primary,
                    )
                }
                items(section.rows) { row ->
                    Column(Modifier.padding(vertical = 6.dp).semantics(mergeDescendants = true) {}) {   // 제목·설명을 한 번에 읽는다
                        Text(row.title, style = MaterialTheme.typography.bodyMedium)
                        Text(row.body, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                    }
                }
            }
            item {
                Row(
                    Modifier
                        .padding(top = 20.dp)
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .clickable(role = Role.Button, onClick = onOpenLicenses),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("오픈소스 라이선스", style = MaterialTheme.typography.bodyLarge)
                        Text("앱에 들어간 라이브러리와 라이선스 전문", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                    }
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
                }
            }
        }
    }
}

/**
 * 오픈소스 라이선스 (C13). 목록은 빌드할 때 AboutLibraries 플러그인이 Gradle 의존성(POM)에서 만들어
 * res/raw/aboutlibraries.json 으로 넣는다 — 앱은 인터넷 없이 그 파일만 읽는다. 항목을 누르면 라이선스 전문.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LicensesScreen(onBack: () -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("오픈소스 라이선스") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "뒤로") } },
            )
        },
    ) { padding ->
        LibrariesContainer(Modifier.padding(padding).fillMaxSize())
    }
}

@Suppress("DEPRECATION")   // getPackageInfo(String, Int): Android 13+ 의 Flags 판과 둘로 나눌 만큼의 차이가 없다
private fun versionName(context: Context): String =
    runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() ?: "?"