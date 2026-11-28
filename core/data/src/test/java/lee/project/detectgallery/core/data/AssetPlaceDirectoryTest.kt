package lee.project.detectgallery.core.data

import lee.project.detectgallery.core.data.source.PlaceTables
import lee.project.detectgallery.core.data.source.WorldCity
import lee.project.detectgallery.core.data.source.lookup
import lee.project.detectgallery.core.domain.model.GeoPoint
import lee.project.detectgallery.core.domain.model.Place
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** 지명 고르기 순서 (C14): 국내 → 한국 근처(지명 없음) → 해외. 표는 손으로 만든 작은 것. */
class AssetPlaceDirectoryTest {
    private val tables = PlaceTables(
        kr = listOf(
            GeoPoint(37.5729, 126.9793) to Place("서울", "종로구"),
            GeoPoint(37.2336, 126.1231) to Place("인천", "옹진군"),
            GeoPoint(35.1059, 129.0333) to Place("부산", "중구"),   // 후쿠오카·쓰시마 경계 시험용
        ),
        world = listOf(
            WorldCity(GeoPoint(34.694, 135.502), "JP", "오사카"),
            WorldCity(GeoPoint(34.733, 135.733), "JP", null),       // 오사카 옆 이름 없는 도시
            WorldCity(GeoPoint(33.590, 130.402), "JP", "후쿠오카"),
            WorldCity(GeoPoint(43.064, 141.347), "JP", null),       // 한글 이름 없는 도시뿐인 곳
            WorldCity(GeoPoint(22.316, 114.183), "HK", null),       // 도시 이름을 두지 않는 곳(스크립트 NO_CITY)
            WorldCity(GeoPoint(50.088, 14.421), "CZ", "프라하"),
            WorldCity(GeoPoint(50.075, 14.429), "CZ", "노베메스토", small = true),   // 프라하 안의 작은 도시
            WorldCity(GeoPoint(45.408, 11.886), "IT", "파도바"),
            WorldCity(
                GeoPoint(45.438, 12.327),
                "IT",
                "베네치아",
                small = true
            ),     // 큰 도시(파도바)가 약 35km
            WorldCity(
                GeoPoint(34.206, 129.291),
                "JP",
                "쓰시마",
                small = true
            ),     // 부산 중심 약 100km — "한국 근처" 띠 안
            WorldCity(GeoPoint(38.240, 125.100), "KP", "장연", small = true),       // 백령도에서 약 48km
            WorldCity(GeoPoint(22.200, 113.546), "MO", null),                       // 마카오(도시 이름 없음)
            WorldCity(
                GeoPoint(22.191, 113.538),
                "CN",
                "주하이"
            ),                   // 마카오 반도 바로 건너 중국 쪽(시험용으로 더 가깝게)
        ),
    )
    private val names = mapOf("JP" to "일본", "HK" to "홍콩(중국 특별행정구)", "CZ" to "체코", "IT" to "이탈리아", "MO" to "마카오(중국 특별행정구)", "CN" to "중국")   // Android CLDR 이름 모양
    private fun at(lat: Double, lon: Double) = tables.lookup(GeoPoint(lat, lon)) { cc -> names.getValue(cc) }

    @Test fun `국내는 40km 안 시·군·구`() = assertEquals(Place("서울", "종로구"), at(37.5796, 126.9770))

    @Test fun `한국 먼 섬은 지명 없음 - 이웃 나라 도시를 붙이지 않는다`() = assertNull(at(37.967, 124.680))   // 백령도: 옹진 중심 약 151km

    @Test fun `해외는 나라 + 한글 이름 있는 가장 가까운 도시`() {
        assertEquals(Place("일본", "오사카"), at(34.730, 135.720))   // 가장 가까운 건 이름 없는 도시여도 이름은 오사카
        assertEquals(Place("일본", "후쿠오카"), at(33.590, 130.400))  // 부산 중구에서 약 210km — 한국 근처(170km) 밖
    }

    @Test fun `한국 근처라도 해외 도시가 10km 안이면 해외, 도시 국가는 3km 안이면 그 나라`() {
        assertEquals(Place("일본", "쓰시마"), at(34.203, 129.288))   // 부산 중구 약 100km, 쓰시마 0.4km
        assertNull(at(37.967, 124.680))                              // 백령도: 북한 도시 약 48km(10km 밖) → 지명 없음 그대로
        assertEquals(Place("마카오", ""), at(22.190, 113.540))        // 중국 도시가 더 가까워도 마카오 1.2km
    }

    @Test fun `작은 관광 도시는 큰 도시가 10km 안이면 지고, 멀면 이긴다`() {
        assertEquals(Place("체코", "프라하"), at(50.080, 14.428))         // 노베메스토가 더 가까워도 프라하 1km 안
        assertEquals(Place("이탈리아", "베네치아"), at(45.440, 12.330))   // 파도바는 약 35km
    }

    @Test fun `한글 이름이 없으면 나라만, 도시가 멀면 지명 없음`() {
        assertEquals(Place("일본", ""), at(43.060, 141.350))
        assertEquals(Place("홍콩", ""), at(22.300, 114.170))   // 나라 이름의 괄호는 뗀다
        assertNull(at(-25.0, 135.0))   // 50km 안에 도시 없음 (사막)
    }
}