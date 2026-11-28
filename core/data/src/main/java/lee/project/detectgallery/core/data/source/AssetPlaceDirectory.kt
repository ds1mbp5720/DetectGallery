package lee.project.detectgallery.core.data.source

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import lee.project.detectgallery.core.domain.logic.distanceKm
import lee.project.detectgallery.core.domain.model.GeoPoint
import lee.project.detectgallery.core.domain.model.Place
import lee.project.detectgallery.core.domain.port.PlaceDirectory
import org.json.JSONArray
import javax.inject.Inject
import javax.inject.Singleton
import java.util.Locale
import org.json.JSONObject
import kotlin.math.abs

/**
 * 좌표 → 지명. 국내는 시·군·구 중심 표(assets/places_kr.json, C12), 해외는 도시 표(assets/places_world.json, C14).
 * 네트워크를 쓰지 않는다: Android Geocoder 는 좌표를 Google 서버로 보낸다 — "사진·정보가 기기 밖으로 안 나감" 과 맞지 않는다.
 * 나라 이름은 Android 에 내장된 지역 이름(Locale, CLDR)으로 한국어로 만든다 — 표에는 나라 코드만 둔다.
 * 국내 229곳 + 해외 9,643곳을 전부 비교한다(부르는 쪽이 약 1km 칸마다 한 번만 부른다). 처음 부를 때 한 번 읽는다.
 */
@Singleton
class AssetPlaceDirectory @Inject constructor(@ApplicationContext private val context: Context) :
    PlaceDirectory {
    private val lock = Mutex()
    private var tables: PlaceTables? = null

    override suspend fun nearest(p: GeoPoint): Place? {
        val t = lock.withLock { tables ?: load().also { tables = it } }
        return t.lookup(p) { cc ->
            Locale.Builder().setRegion(cc).build().getDisplayCountry(Locale.KOREAN)
        }   // Locale(String, String) 생성자는 새 SDK 에서 deprecated
    }

    private suspend fun load() = withContext(Dispatchers.IO) {
        PlaceTables(
            kr = readArray("places_kr.json") { o ->
                GeoPoint(o.getDouble("lat"), o.getDouble("lon")) to Place(
                    o.getString("sido"),
                    o.getString("sigungu")
                )
            },
            // name 이 없는 도시는 키 자체가 없다(Android org.json 의 optString 은 JSON null 을 "null" 글자로 돌려준다)
            world = readArray("places_world.json") { o ->
                WorldCity(
                    GeoPoint(o.getDouble("lat"), o.getDouble("lon")), o.getString("cc"),
                    name = if (o.has("name")) o.getString("name") else null,
                    small = o.has("s"),
                )
            },
        )
    }

    private fun <T> readArray(name: String, item: (JSONObject) -> T): List<T> {
        val arr = JSONArray(context.assets.open(name).bufferedReader().use { it.readText() })
        return List(arr.length()) { item(arr.getJSONObject(it)) }
    }
}

/**
 * 해외 도시 하나 (C14). name = 한글 이름, GeoNames 별칭에 한글이 없으면 null(나라를 정하는 데만 쓴다).
 * small = 인구 10만 미만(한글 이름이 있어 넣은 관광지 — 푸껫·호이안·베네치아 등).
 */
internal class WorldCity(
    val at: GeoPoint,
    val cc: String,
    val name: String?,
    val small: Boolean = false
)

internal class PlaceTables(val kr: List<Pair<GeoPoint, Place>>, val world: List<WorldCity>)

internal const val KR_MAX_KM = 40.0      // 시·군·구 중심이 이 안이면 그 지명 (C12)
internal const val KR_NEAR_KM =
    170.0    // 더 멀어도 이 안이면 한국 바다·먼 섬(백령도 약 151km) — 이웃 나라 도시 이름을 붙이지 않는다. 후쿠오카(약 206km)는 밖
internal const val ABROAD_NEAR_KM =
    10.0 // 단 그 띠 안이라도 해외 도시가 이 안이면 해외(쓰시마 이즈하라 — 한국 중심에서 86km, 쓰시마 0.4km). 백령도는 북한 도시가 48km
internal const val WORLD_MAX_KM = 50.0   // 해외: 표의 도시가 이 안에 없으면(시골·바다·사막) 지명 없음
internal const val BIG_CITY_KM =
    10.0    // 큰 도시(10만 이상)가 이 안이면 더 가까운 작은 도시·구역보다 큰 도시 이름 — 프라하 안의 '노베메스토' 가 '프라하' 를 가리지 않게
internal const val CITY_STATE_KM =
    3.0   // 도시 국가·특별행정구 도시가 이 안이면 그 나라 — 마카오 반도에서 중국 도시와 거리가 같아도 "마카오"
private const val LAT_SKIP_DEG = 0.5     // 위도 차가 이보다 크면(약 55km > 50km) 거리를 계산하지 않고 건너뛴다
private val CITY_STATES = setOf("SG", "HK", "MO")

/**
 * 국내 → 한국 근처 → 해외 순으로 고른다 (C14). 해외는 50km 안 가장 가까운 도시로 나라를 정하고(도시 국가 3km 안이면 그 나라),
 * 도시 이름은 같은 나라 50km 안에서 한글 이름이 있는 가장 가까운 도시 — 단 큰 도시가 10km 안이거나 작은 도시보다 가까우면 큰 도시.
 * 없으면 도시 = "" → 제목은 나라만(placeText).
 * 해외 표가 9천여 곳이라 위도로 먼저 거르고(대부분 여기서 빠진다) 50km 안 후보만 목록에 담는다 — 칸마다 9천 개를 할당하지 않게.
 */
internal fun PlaceTables.lookup(p: GeoPoint, countryName: (String) -> String): Place? {
    var home: Place? = null
    var homeKm = Double.MAX_VALUE
    for ((at, place) in kr) {
        val d = distanceKm(at, p)
        if (d < homeKm) {
            homeKm = d; home = place
        }
    }
    if (homeKm <= KR_MAX_KM) return home
    val near = ArrayList<Pair<WorldCity, Double>>()
    for (c in world) {
        if (abs(c.at.lat - p.lat) > LAT_SKIP_DEG) continue
        val d = distanceKm(c.at, p)
        if (d <= WORLD_MAX_KM) near += c to d
    }
    if (homeKm <= KR_NEAR_KM && near.none { it.second <= ABROAD_NEAR_KM }) return null
    val nearest = (near.filter { it.first.cc in CITY_STATES && it.second <= CITY_STATE_KM }
        .minByOrNull { it.second }
        ?: near.minByOrNull { it.second })?.first ?: return null
    val named = near.filter { it.first.cc == nearest.cc && it.first.name != null }
    val big = named.filter { !it.first.small }.minByOrNull { it.second }
    val small = named.filter { it.first.small }.minByOrNull { it.second }
    val city =
        if (big != null && (small == null || big.second <= BIG_CITY_KM || big.second <= small.second)) big else small
    // CLDR 의 한국어 이름 중 "홍콩(중국 특별행정구)" 처럼 괄호가 붙은 것은 앞부분만
    return Place(countryName(nearest.cc).substringBefore('(').trim(), city?.first?.name ?: "")
}
// ponytail: 경계가 아니라 중심점까지 거리로 고른다. 국경·시·군 경계 근처에는 옆 지명이 붙을 수 있다 — 틀리면 경계 다각형으로.