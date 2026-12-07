# Çekici Asistan Uygulama Planı

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Ali'nin S25 Ultra'sı için, rehberde olmayan numaralardan gelen aramalar bitince popup gösterip tek tuşla WhatsApp'ta hazır mesaj açan ve GitHub Releases üzerinden kendini güncelleyen bir Android uygulaması.

**Architecture:** Tek modüllü Kotlin/Compose uygulaması. Sürekli çalışan bir ön plan servisi arama kaydını (`CallLog`) izler, kuralları saf (Android'siz, birim testli) `core` fonksiyonları uygular, tüm durum tek bir `AppState` JSON'u olarak DataStore'da tutulur. Popup bir diyalog Activity'si, kilitliyken bildirim. Yayınlar GitHub Actions'ta imzalanıp Release'e eklenir; uygulama GitHub API'den en son sürümü okuyup `PackageInstaller` ile kurar.

**Tech Stack:** Kotlin 2.x, Android Gradle Plugin (compileSdk 36'yı destekleyen en güncel kararlı sürüm), Jetpack Compose + Material3, DataStore, kotlinx.serialization, WorkManager, JUnit4, GitHub Actions.

**Spec:** `docs/superpowers/specs/2026-12-07-cekici-asistan-design.md`

## Global Constraints

- Paket adı / applicationId: `io.github.alikose35.cekiciasistan`. Uygulama adı: **Çekici Asistan**.
- GitHub deposu: `alikose35/cekici-asistan`, herkese açık.
- `compileSdk` 36, `targetSdk` 36, `minSdk` 33 (Claude kararı: tek cihaz, `POST_NOTIFICATIONS` ve `TelephonyCallback` dalsız kullanılabilsin).
- Java toolchain 17.
- Tüm kullanıcıya görünen metinler Türkçe.
- Tek ağ trafiği: `https://api.github.com/repos/alikose35/cekici-asistan/releases/latest` ve oradan gelen APK indirme bağlantısı. Token/şifre yok.
- Depoya asla girmeyecekler: `*.jks`, `signing.properties`, `local.properties`, şifreler. `.gitignore` bunları kapsar.
- Tekrar sormama süresi **3 gün** (`REPEAT_SUPPRESS_MS`), bekleyen arama ömrü **24 saat** (`PENDING_TTL_MS`).
- Popup koşulları spec 6.1'deki gibi: gelen/cevapsız/reddedilen; giden ve spam engelli hariç; gizli numara hariç; rehberdekiler hariç (test modu hariç); "bir daha sorma" listesindekiler hariç; son 3 günde mesaj atılanlar hariç; ana anahtar kapalıysa hiçbiri.
- Popup bir arama sürerken asla gösterilmez.
- Varsayılan şablonlar (birebir):
  - id `konum`, başlık `Konum iste`, metin: `Merhaba, motor taşıma için aradığınız için teşekkürler. Motorun bulunduğu konumu buradan WhatsApp ile paylaşabilir misiniz? (📎 → Konum → Mevcut konumu gönder)`
  - id `bilgi`, başlık `Bilgi iste`, metin: `Merhaba, motorunuzun marka/modelini ve nereye götürüleceğini yazabilir misiniz? Size hemen fiyat bilgisi vereyim.`
- Sürüm etiketi biçimi `vMAJOR.MINOR.PATCH`. `versionCode = MAJOR*10000 + MINOR*100 + PATCH` (MINOR, PATCH < 100). Yerel derlemelerde varsayılan `appVersion` `0.0.1`.
- Tüm sürümler aynı imza anahtarıyla imzalanır. Anahtar: `C:\Users\devel\cekici-asistan-imza\cekici-asistan.jks`, alias `cekici`.
- Araçlar OneDrive dışında: JDK 17 `C:\Users\devel\tools\jdk17`, Gradle (sadece wrapper üretmek için) `C:\Users\devel\tools\gradle`. Sistem `JAVA_HOME`/`PATH` değiştirilmez.
- Gradle komutları (Bash aracı, git bash): `export JAVA_HOME="C:/Users/devel/tools/jdk17"; ./gradlew <görev>`. ADB: `C:/Users/devel/AppData/Local/Android/Sdk/platform-tools/adb.exe` (aşağıda `adb`).
- Herhangi bir dosya indirmeden önce Ali'den onay alınır (dosya adı, kaynak, boyut). Gradle'ın kütüphaneleri Google Maven / Maven Central'dan çekmesi bu onaya dahildir.
- Commit'ler depo içi noreply kimliğiyle (zaten ayarlı), mesaj sonu: `Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>`. Task 2'den itibaren her commit adımından sonra `git push`.
- Kaynak yolu kısaltması: `<pkg>` = `app/src/main/java/io/github/alikose35/cekiciasistan`, `<test>` = `app/src/test/java/io/github/alikose35/cekiciasistan`.

## Review Focus

1. **Çağrı bekletme:** Ali bir aramadayken ikinci bir bilinmeyen numara cevapsız kalırsa popup o an çıkmamalı, ilk arama bitince çıkmalı. → Task 4 `canShowPopupNow` testi, Task 6 servis IDLE'da yeniden değerlendirir.
2. **Rehber izni yok / geri alınmış:** Rehber okunamıyorsa numara "kişi" sayılmalı, arkadaşlara popup çıkmamalı; durum kartı kırmızı olmalı. → Task 4 `isContact = null` testleri.
3. **İlk kurulum veya veri sıfırlanması:** Arama kaydındaki eski aramalar için popup yağmuru olmamalı; servis uzun süre ölü kaldıysa 24 saatten eski aramalar eklenmemeli. → Task 4 `selectNewEntries(-1, …)` ve "24 saatten eski" testleri.
4. **Aynı numara kilitliyken defalarca ararsa:** Listede tek satır, en son arama türü ve saatiyle. → Task 4 `addPending` tekilleştirme testi.
5. **Samsung arama kaydındaki numara biçimleri ve gizli numaralar:** Boşluklu, `+90`'lı, `00`'lı, ulusal biçim; `""`, `-1`, `-2`, `PRIVATE`; kısa servis numaraları (444…). → Task 3 `normalize` testleri, Task 4 `numberAllowed = false` testi.

---

### Task 1: Araçlar, iskelet proje ve imza anahtarı

**Files:**
- Create: `settings.gradle.kts`, `build.gradle.kts`, `gradle.properties`, `gradle/libs.versions.toml`, `gradlew`, `gradlew.bat`, `gradle/wrapper/*`, `.gitignore`, `local.properties` (gitignore'da), `signing.properties` (gitignore'da)
- Create: `app/build.gradle.kts`, `app/src/main/AndroidManifest.xml`, `<pkg>/ui/MainActivity.kt`, `<pkg>/ui/theme/Theme.kt`, `app/src/main/res/values/strings.xml` (`app_name` = `Çekici Asistan`), launcher ikonu (basit vektör)
- Create (depo dışı): `C:\Users\devel\cekici-asistan-imza\cekici-asistan.jks`, `C:\Users\devel\cekici-asistan-imza\sifreler.txt`

**Interfaces:**
- Produces: derlenebilir `:app` modülü; Gradle özelliği `appVersion`; `BuildConfig.VERSION_NAME`, `BuildConfig.DEBUG` (buildConfig açık); `signing.properties` anahtarları `storeFile`, `storePassword`, `keyAlias`, `keyPassword`; CI ortam değişkenleri `CA_KEYSTORE_PATH`, `CA_KEYSTORE_PASSWORD`, `CA_KEY_ALIAS`, `CA_KEY_PASSWORD`.
- Produces (bağımlılıklar, version catalog'da): Compose BOM + material3 + activity-compose, lifecycle-runtime-compose, `androidx.datastore:datastore`, `kotlinx-serialization-json` (+ serialization plugin), `androidx.work:work-runtime-ktx`, `kotlinx-coroutines-android`, test: `junit:junit:4.13.2`, `kotlinx-coroutines-test`.

- [ ] **Step 1: Ali'den indirme onayı al** — Eclipse Temurin JDK 17 Windows x64 zip (~190 MB, adoptium.net) ve Gradle 8.x/9.x "bin" zip (~135 MB, services.gradle.org). Onay gelmeden indirme yok.
- [ ] **Step 2: JDK'yı `C:\Users\devel\tools\jdk17`, Gradle'ı `C:\Users\devel\tools\gradle` altına aç.** Doğrula: `C:/Users/devel/tools/jdk17/bin/java -version` → `17.`
- [ ] **Step 3: Proje dosyalarını oluştur.** `rootProject.name = "cekici-asistan"`. `app/build.gradle.kts`'te:
  - `appVersion = findProperty("appVersion") ?: "0.0.1"`; `versionName = appVersion`; `versionCode` Global Constraints formülüyle; MINOR veya PATCH ≥ 100 ise `require` ile derleme hatası.
  - `signingConfigs.release`: önce `signing.properties` (varsa), yoksa `CA_*` ortam değişkenleri; ikisi de yoksa release imzasız kalır.
  - `buildTypes.release`: `isMinifyEnabled = false`, imza `release`. `buildTypes.debug`: imza varsa `release` imzası (cihazda debug/release aynı imzayla birbirinin üstüne kurulabilsin).
  - `.gitignore`: `build/`, `.gradle/`, `local.properties`, `signing.properties`, `*.jks`, `*.keystore`, `.idea/`, `*.iml`.
  - `local.properties`: `sdk.dir=C\:\\Users\\devel\\AppData\\Local\\Android\\Sdk`.
  - `MainActivity`: Compose ile ortada "Çekici Asistan" yazan boş ekran.
- [ ] **Step 4: Wrapper üret:** `C:/Users/devel/tools/gradle/bin/gradle wrapper` (JAVA_HOME jdk17). Sonra `git update-index --chmod=+x gradlew` (Linux CI için).
- [ ] **Step 5: İmza anahtarını oluştur.** Rastgele 24 karakterlik bir şifre üret (`python -c "import secrets;print(secrets.token_urlsafe(18))"`), `sifreler.txt`'ye yaz. `keytool -genkeypair -keystore C:/Users/devel/cekici-asistan-imza/cekici-asistan.jks -storetype PKCS12 -alias cekici -keyalg RSA -keysize 4096 -validity 10000 -dname "CN=Cekici Asistan"` (store ve key şifresi aynı). `signing.properties`'i bu dosyaya işaret edecek şekilde yaz. Şifreyi sohbete yazma.
- [ ] **Step 6: Derle.** Run: `./gradlew test assembleDebug assembleRelease` → `BUILD SUCCESSFUL`.
  - OneDrive dosya kilidi yüzünden derleme hata verirse, sebebi Ali'ye söyle ve projeyi OneDrive dışına taşımayı öner; kendin taşıma.
- [ ] **Step 7: Doğrula.** `C:/Users/devel/AppData/Local/Android/Sdk/build-tools/36.0.0/aapt2 dump badging app/build/outputs/apk/release/app-release.apk` → `package: name='io.github.alikose35.cekiciasistan' versionCode='1' versionName='0.0.1'`. `apksigner verify --print-certs` → `CN=Cekici Asistan`.
- [ ] **Step 8: Telefonu bağla (Ali yapar).** Ali'ye adımları ver: Ayarlar → Telefon hakkında → Yazılım bilgileri → Yapım numarası'na 7 kez dokun → Geliştirici seçenekleri → USB hata ayıklama açık → kabloyla bağla → telefondaki izin sorusuna "İzin ver". Doğrula: `adb devices` → bir cihaz `device` durumunda.
- [ ] **Step 9: Kur ve aç.** `adb install -r -d app/build/outputs/apk/debug/app-debug.apk`, `adb shell am start -n io.github.alikose35.cekiciasistan/.ui.MainActivity` → Ali ekranda "Çekici Asistan" yazısını görür.
- [ ] **Step 10: Ali'ye yedek uyarısı.** `C:\Users\devel\cekici-asistan-imza\` klasörünü bir USB belleğe de kopyalamasını söyle (kaybolursa güncelleme yapılamaz).
- [ ] **Step 11: Commit** — `git status` ile `signing.properties`, `local.properties`, `*.jks` dosyalarının listede olmadığını doğrula. Mesaj: `İskelet Android projesi ve imza yapılandırması`.

### Task 2: GitHub deposu ve test CI'ı

**Files:**
- Create: `.github/workflows/ci.yml`

**Interfaces:**
- Consumes: Task 1'in `./gradlew test` görevi.
- Produces: `origin` uzak deposu `https://github.com/alikose35/cekici-asistan`; her `main` push'unda testler.

- [ ] **Step 1: Gizli dosya kontrolü.** `git ls-files | grep -E "\.jks|signing\.properties|local\.properties"` → boş çıktı.
- [ ] **Step 2: `ci.yml` yaz.** Tetik: `push` (main) ve `pull_request`. `ubuntu-latest`, `actions/checkout`, `actions/setup-java` (temurin 17), `gradle/actions/setup-gradle` (güncel ana sürümler), `./gradlew test`.
- [ ] **Step 3: Commit:** `Test CI iş akışı`.
- [ ] **Step 4: Depoyu oluştur ve gönder.** `gh repo create alikose35/cekici-asistan --public --source . --remote origin --push --description "Motor taşıma işi için arama sonrası WhatsApp popup'ı"`.
- [ ] **Step 5: Doğrula.** `gh run list --limit 1` en son çalışmayı göster. Bitince `gh run view <id>` → `completed success`.

### Task 3: Numara, WhatsApp bağlantısı ve sürüm yardımcıları

**Files:**
- Create: `<pkg>/core/PhoneNumbers.kt`, `<pkg>/core/WhatsApp.kt`, `<pkg>/core/Versions.kt`
- Test: `<test>/core/PhoneNumbersTest.kt`, `<test>/core/WhatsAppTest.kt`, `<test>/core/VersionsTest.kt`

**Interfaces:**
- Produces:
  - `object PhoneNumbers { fun normalize(raw: String?): String?; fun display(normalized: String): String }`
  - `object WhatsApp { const val PKG_PERSONAL = "com.whatsapp"; const val PKG_BUSINESS = "com.whatsapp.w4b"; fun buildSendUrl(normalized: String, text: String): String; fun choosePackage(installed: Set<String>, preferred: String?): String? }`
  - `object Versions { fun parse(tag: String): List<Int>?; fun isNewer(remoteTag: String, currentVersionName: String): Boolean }`

- [ ] **Step 1: Başarısız testleri yaz.**

```kotlin
// PhoneNumbersTest
@Test fun trMobileWithZero() = assertEquals("905321234567", PhoneNumbers.normalize("0532 123 45 67"))
@Test fun trWithPlus() = assertEquals("905321234567", PhoneNumbers.normalize("+90 532 123 45 67"))
@Test fun trWith00() = assertEquals("905321234567", PhoneNumbers.normalize("00905321234567"))
@Test fun trAlreadyIntl() = assertEquals("905321234567", PhoneNumbers.normalize("905321234567"))
@Test fun trTenDigits() = assertEquals("905321234567", PhoneNumbers.normalize("5321234567"))
@Test fun trLandline() = assertEquals("902125551234", PhoneNumbers.normalize("(0212) 555-12-34"))
@Test fun foreign() = assertEquals("4915123456789", PhoneNumbers.normalize("+49 151 2345 6789"))
@Test fun hiddenOrJunk() = listOf(null, "", "-1", "-2", "PRIVATE", "4441234").forEach { assertNull(it, PhoneNumbers.normalize(it)) }
@Test fun displayTr() = assertEquals("0532 123 45 67", PhoneNumbers.display("905321234567"))
@Test fun displayForeign() = assertEquals("+4915123456789", PhoneNumbers.display("4915123456789"))

// WhatsAppTest
@Test fun url() = assertEquals("https://api.whatsapp.com/send?phone=905321234567&text=Merhaba%2C%20konum%3F",
    WhatsApp.buildSendUrl("905321234567", "Merhaba, konum?"))
@Test fun urlUtf8AndNewline() = assertEquals("https://api.whatsapp.com/send?phone=905321234567&text=%C5%9F%0A%2B",
    WhatsApp.buildSendUrl("905321234567", "ş\n+"))
@Test fun preferredInstalled() = assertEquals(WhatsApp.PKG_PERSONAL, WhatsApp.choosePackage(setOf(WhatsApp.PKG_PERSONAL, WhatsApp.PKG_BUSINESS), WhatsApp.PKG_PERSONAL))
@Test fun bothNoPreferenceBusiness() = assertEquals(WhatsApp.PKG_BUSINESS, WhatsApp.choosePackage(setOf(WhatsApp.PKG_PERSONAL, WhatsApp.PKG_BUSINESS), null))
@Test fun preferredMissingFallsBack() = assertEquals(WhatsApp.PKG_PERSONAL, WhatsApp.choosePackage(setOf(WhatsApp.PKG_PERSONAL), WhatsApp.PKG_BUSINESS))
@Test fun noneInstalled() = assertNull(WhatsApp.choosePackage(emptySet(), null))

// VersionsTest
@Test fun parse() { assertEquals(listOf(1, 2, 0), Versions.parse("v1.2.0")); assertEquals(listOf(1, 2), Versions.parse("1.2")); assertNull(Versions.parse("beta")) }
@Test fun newer() { assertTrue(Versions.isNewer("v1.2.0", "1.1.9")); assertTrue(Versions.isNewer("v1.10.0", "1.9.0")) }
@Test fun notNewer() { assertFalse(Versions.isNewer("v1.2.0", "1.2.0")); assertFalse(Versions.isNewer("v1.2", "1.2.0")); assertFalse(Versions.isNewer("v1.0.0", "1.0.1")); assertFalse(Versions.isNewer("garbage", "1.0.0")) }
```

- [ ] **Step 2: Çalıştır, başarısız olduğunu gör.** Run: `./gradlew :app:testDebugUnitTest` → FAIL (çözülemeyen referanslar).
- [ ] **Step 3: Uygula.**
  - `normalize` algoritması (sonuçları belirler):
    1. `raw` null ise null. `hasPlus` = kırpılmış metin `+` ile başlıyor mu. `digits` = sadece 0-9.
    2. `hasPlus` → `n = digits`; değilse `digits` `00` ile başlıyorsa → baştaki `00` atılır; değilse 11 hane ve `0` ile başlıyorsa → `"90" + digits.drop(1)`; değilse 10 hane ise → `"90" + digits`; değilse `n = digits`.
    3. `n.length < 10` ise null, değilse `n`.
  - `display`: `90` + 10 hane → `0XXX XXX XX XX`; diğerleri `+` + rakamlar.
  - `buildSendUrl`: `URLEncoder.encode(text, "UTF-8").replace("+", "%20")`, Android `Uri` kullanma (JVM testi).
  - `choosePackage`: tercih kuruluysa tercih; değilse Business kuruluysa Business; değilse kişisel kuruluysa kişisel; değilse null.
  - `parse`: baştaki `v` atılır, `.` ile bölünür, her parça Int olmalı, yoksa null. `isNewer`: eksik parçalar 0 sayılarak soldan karşılaştırma; parse edilemeyen null → false.
- [ ] **Step 4: Testleri çalıştır.** Run: `./gradlew :app:testDebugUnitTest` → PASS.
- [ ] **Step 5: Commit:** `Numara biçimlendirme, WhatsApp bağlantısı ve sürüm karşılaştırma`.

### Task 4: Durum modeli, popup kuralları ve kalıcı saklama biçimi

**Files:**
- Create: `<pkg>/core/AppState.kt`, `<pkg>/core/StateOps.kt`, `<pkg>/core/CallRules.kt`, `<pkg>/data/AppStateSerializer.kt`
- Test: `<test>/core/CallRulesTest.kt`, `<test>/core/StateOpsTest.kt`, `<test>/data/AppStateSerializerTest.kt`, `<test>/Fixtures.kt`

**Interfaces:**
- Consumes: `PhoneNumbers.normalize` (Task 3).
- Produces:

```kotlin
// AppState.kt
const val REPEAT_SUPPRESS_MS = 3L * 24 * 60 * 60 * 1000
const val PENDING_TTL_MS = 24L * 60 * 60 * 1000
@Serializable enum class CallKind { ANSWERED, MISSED, REJECTED }
@Serializable data class PendingCall(val number: String /* normalize edilmiş */, val kind: CallKind, val timeMs: Long)
@Serializable data class MessageTemplate(val id: String, val title: String, val body: String)
val DEFAULT_TEMPLATES: List<MessageTemplate>   // Global Constraints'teki iki şablon
@Serializable data class AppState(
    val popupEnabled: Boolean = true,
    val testMode: Boolean = false,
    val templates: List<MessageTemplate> = DEFAULT_TEMPLATES,
    val ignored: Set<String> = emptySet(),
    val lastMessagedAt: Map<String, Long> = emptyMap(),
    val pending: List<PendingCall> = emptyList(),
    val whatsappPackage: String? = null,
    val lastHandledCallId: Long = -1L,
)

// CallRules.kt
enum class LogType { INCOMING, MISSED, REJECTED, OUTGOING, BLOCKED, OTHER }
data class CallLogEntry(val id: Long, val rawNumber: String?, val type: LogType, val timeMs: Long, val numberAllowed: Boolean)
fun mapCallLogType(type: Int): LogType          // 1→INCOMING 2→OUTGOING 3→MISSED 5→REJECTED 6→BLOCKED, diğer→OTHER
fun decidePopup(entry: CallLogEntry, isContact: Boolean?, state: AppState, nowMs: Long): PendingCall?
fun selectNewEntries(lastHandledId: Long, entries: List<CallLogEntry>): Pair<List<CallLogEntry>, Long>
fun canShowPopupNow(callIdle: Boolean, keyguardLocked: Boolean, screenOn: Boolean, hasPending: Boolean): Boolean

// StateOps.kt (saf uzantılar)
fun AppState.addPending(call: PendingCall): AppState      // numaraya göre tekil, en yeni üstte
fun AppState.removePending(number: String): AppState
fun AppState.clearPending(): AppState
fun AppState.expirePending(nowMs: Long): AppState
fun AppState.markMessaged(number: String, nowMs: Long): AppState  // lastMessagedAt yazar, bekleyenden çıkarır, 3 günden eski lastMessagedAt kayıtlarını siler
fun AppState.ignoreNumber(number: String): AppState       // ignored'a ekler, bekleyenden çıkarır
fun AppState.unignore(number: String): AppState
fun AppState.upsertTemplate(t: MessageTemplate): AppState // id varsa değiştirir, yoksa sona ekler
fun AppState.removeTemplate(id: String): AppState         // son şablonu silmez (no-op)
fun AppState.moveTemplate(id: String, delta: Int): AppState // -1 yukarı, +1 aşağı, sınırlarda kırpılır

// AppStateSerializer.kt
object AppStateSerializer : androidx.datastore.core.Serializer<AppState>
// Json { ignoreUnknownKeys = true; encodeDefaults = true }, bozuk girdi → AppState()
```

- [ ] **Step 1: Başarısız testleri yaz.** Ortak (`<test>/Fixtures.kt` içinde, üst seviye): `A = "905321234567"`, `B = "905441234567"`, `C = "905051234567"`, `NOW = 1_800_000_000_000L`, `H = 3_600_000L`, `fun e(id: Long = 1, type: LogType = LogType.MISSED, number: String? = "05321234567", allowed: Boolean = true, time: Long = NOW) = CallLogEntry(id, number, type, time, allowed)`, `N = "905321234567"`.

```kotlin
// CallRulesTest — decidePopup
@Test fun missedUnknown() = assertEquals(PendingCall(N, CallKind.MISSED, NOW), decidePopup(e(), false, AppState(), NOW))
@Test fun incomingIsAnswered() = assertEquals(CallKind.ANSWERED, decidePopup(e(type = LogType.INCOMING), false, AppState(), NOW)?.kind)
@Test fun rejected() = assertEquals(CallKind.REJECTED, decidePopup(e(type = LogType.REJECTED), false, AppState(), NOW)?.kind)
@Test fun outgoingBlockedOtherSkipped() = listOf(LogType.OUTGOING, LogType.BLOCKED, LogType.OTHER).forEach { assertNull(decidePopup(e(type = it), false, AppState(), NOW)) }
@Test fun hiddenNumberSkipped() = assertNull(decidePopup(e(allowed = false), false, AppState(), NOW))
@Test fun contactSkipped() = assertNull(decidePopup(e(), true, AppState(), NOW))
@Test fun contactUnknownTreatedAsContact() = assertNull(decidePopup(e(), null, AppState(), NOW))
@Test fun testModeShowsContacts() { assertNotNull(decidePopup(e(), true, AppState(testMode = true), NOW)); assertNotNull(decidePopup(e(), null, AppState(testMode = true), NOW)) }
@Test fun ignoredSkipped() = assertNull(decidePopup(e(), false, AppState(ignored = setOf(N)), NOW))
@Test fun messagedRecentlySkipped() = assertNull(decidePopup(e(), false, AppState(lastMessagedAt = mapOf(N to NOW - 48 * H)), NOW))
@Test fun messagedLongAgoShown() = assertNotNull(decidePopup(e(), false, AppState(lastMessagedAt = mapOf(N to NOW - 96 * H)), NOW))
@Test fun disabledSkipped() = assertNull(decidePopup(e(), false, AppState(popupEnabled = false), NOW))
@Test fun olderThan24hSkipped() = assertNull(decidePopup(e(time = NOW - 25 * H), false, AppState(), NOW))

// CallRulesTest — selectNewEntries / canShowPopupNow / mapCallLogType
@Test fun firstRunSkipsHistory() = assertEquals(Pair(emptyList<CallLogEntry>(), 7L), selectNewEntries(-1, listOf(e(5), e(7))))
@Test fun firstRunEmptyLog() = assertEquals(Pair(emptyList<CallLogEntry>(), 0L), selectNewEntries(-1, emptyList()))
@Test fun newOnesAscending() = assertEquals(Pair(listOf(e(6), e(7)), 7L), selectNewEntries(5, listOf(e(7), e(5), e(6))))
@Test fun nothingNew() = assertEquals(Pair(emptyList<CallLogEntry>(), 7L), selectNewEntries(7, listOf(e(7))))
@Test fun showOnlyWhenIdleUnlockedOn() {
    assertTrue(canShowPopupNow(callIdle = true, keyguardLocked = false, screenOn = true, hasPending = true))
    assertFalse(canShowPopupNow(false, false, true, true)); assertFalse(canShowPopupNow(true, true, true, true))
    assertFalse(canShowPopupNow(true, false, false, true)); assertFalse(canShowPopupNow(true, false, true, false))
}
@Test fun typeMapping() = assertEquals(
    listOf(LogType.INCOMING, LogType.OUTGOING, LogType.MISSED, LogType.OTHER, LogType.REJECTED, LogType.BLOCKED, LogType.OTHER, LogType.OTHER),
    listOf(1, 2, 3, 4, 5, 6, 7, 99).map(::mapCallLogType))

// StateOpsTest
@Test fun addPendingDedupesKeepsNewest() = assertEquals(listOf(PendingCall(A, CallKind.REJECTED, NOW)),
    AppState(pending = listOf(PendingCall(A, CallKind.MISSED, NOW - H))).addPending(PendingCall(A, CallKind.REJECTED, NOW)).pending)
@Test fun addPendingNewestFirst() = assertEquals(listOf(B, A),
    AppState().addPending(PendingCall(A, CallKind.MISSED, NOW - H)).addPending(PendingCall(B, CallKind.MISSED, NOW)).pending.map { it.number })
@Test fun expire() = assertEquals(listOf(B),
    AppState(pending = listOf(PendingCall(A, CallKind.MISSED, NOW - 25 * H), PendingCall(B, CallKind.MISSED, NOW - H))).expirePending(NOW).pending.map { it.number })
@Test fun markMessaged() { val s = AppState(pending = listOf(PendingCall(A, CallKind.MISSED, NOW)), lastMessagedAt = mapOf(C to NOW - 96 * H)).markMessaged(A, NOW)
    assertTrue(s.pending.isEmpty()); assertEquals(mapOf(A to NOW), s.lastMessagedAt) }
@Test fun ignore() { val s = AppState(pending = listOf(PendingCall(A, CallKind.MISSED, NOW))).ignoreNumber(A)
    assertEquals(setOf(A), s.ignored); assertTrue(s.pending.isEmpty()); assertTrue(s.unignore(A).ignored.isEmpty()) }
@Test fun cannotRemoveLastTemplate() { val one = AppState(templates = listOf(DEFAULT_TEMPLATES[0])); assertEquals(one, one.removeTemplate("konum")) }
@Test fun removeTemplate() = assertEquals(listOf("bilgi"), AppState().removeTemplate("konum").templates.map { it.id })
@Test fun moveTemplate() { assertEquals(listOf("bilgi", "konum"), AppState().moveTemplate("bilgi", -1).templates.map { it.id })
    assertEquals(listOf("konum", "bilgi"), AppState().moveTemplate("konum", -1).templates.map { it.id }) }
@Test fun upsertTemplate() { val t = MessageTemplate("konum", "X", "Y"); assertEquals(t, AppState().upsertTemplate(t).templates[0])
    assertEquals(3, AppState().upsertTemplate(MessageTemplate("yeni", "Z", "W")).templates.size) }

// AppStateSerializerTest
private fun read(s: String) = runBlocking { AppStateSerializer.readFrom(s.byteInputStream()) }
@Test fun roundTrip() { val st = AppState(popupEnabled = false, testMode = true, ignored = setOf(A), lastMessagedAt = mapOf(B to NOW),
        pending = listOf(PendingCall(C, CallKind.REJECTED, NOW)), whatsappPackage = "com.whatsapp", lastHandledCallId = 42)
    val out = java.io.ByteArrayOutputStream(); runBlocking { AppStateSerializer.writeTo(st, out) }
    assertEquals(st, read(out.toString(Charsets.UTF_8))) }
@Test fun missingFieldsUseDefaults() = assertEquals(AppState(testMode = true), read("""{"testMode":true}"""))
@Test fun unknownKeysIgnored() = assertEquals(AppState(popupEnabled = false), read("""{"popupEnabled":false,"futureField":1}"""))
@Test fun corruptGivesDefault() = assertEquals(AppState(), read("not json"))
@Test fun defaultTemplateCopyKonum() = assertEquals("Merhaba, motor taşıma için aradığınız için teşekkürler. Motorun bulunduğu konumu buradan WhatsApp ile paylaşabilir misiniz? (📎 → Konum → Mevcut konumu gönder)", DEFAULT_TEMPLATES[0].body)
@Test fun defaultTemplateCopyBilgi() = assertEquals("Merhaba, motorunuzun marka/modelini ve nereye götürüleceğini yazabilir misiniz? Size hemen fiyat bilgisi vereyim.", DEFAULT_TEMPLATES[1].body)
```

- [ ] **Step 2: Çalıştır, başarısız olduğunu gör.** Run: `./gradlew :app:testDebugUnitTest` → FAIL.
- [ ] **Step 3: Uygula.** `decidePopup` sırası: `popupEnabled` → tür eşlemesi (INCOMING→ANSWERED, MISSED→MISSED, REJECTED→REJECTED, diğerleri null) → `numberAllowed` ve `normalize` → `nowMs - timeMs > PENDING_TTL_MS` ise null → kişi kontrolü (`isContact != false && !testMode` ise null) → `ignored` → `lastMessagedAt` + `REPEAT_SUPPRESS_MS`. `selectNewEntries`: `lastHandledId < 0` ise `(boş, maxId ?: 0)`; değilse `id > lastHandledId` olanlar id'ye göre artan, imleç `max(lastHandledId, maxId)`. `addPending`: aynı numaralı eskiyi çıkar, ekle, `timeMs`'e göre azalan sırala.
- [ ] **Step 4: Testleri çalıştır.** Run: `./gradlew :app:testDebugUnitTest` → PASS.
- [ ] **Step 5: Commit:** `Durum modeli, popup kuralları ve saklama biçimi`.

### Task 5: Saklama bağlantısı ve ana ekran

**Files:**
- Create: `<pkg>/App.kt`, `<pkg>/data/Store.kt`, `<pkg>/notify/Channels.kt`, `<pkg>/call/ServiceStatus.kt`, `<pkg>/ui/SetupChecks.kt`, `<pkg>/ui/HomeScreen.kt`, `<pkg>/ui/TemplatesScreen.kt`, `<pkg>/ui/IgnoredScreen.kt`
- Modify: `<pkg>/ui/MainActivity.kt`, `app/src/main/AndroidManifest.xml`
- Test: `<test>/ui/SetupChecksTest.kt`

**Interfaces:**
- Consumes: `AppState`, `StateOps`, `AppStateSerializer` (Task 4); `PhoneNumbers.display`, `WhatsApp.choosePackage` (Task 3).
- Produces:

```kotlin
val Context.appStore: DataStore<AppState>        // dosya "app_state.json"; tek örnek (by dataStore delegesi)
suspend fun DataStore<AppState>.edit(f: (AppState) -> AppState): AppState = updateData(f)
object Channels { const val SERVICE = "service"; const val PENDING = "pending"; const val UPDATE = "update"; fun createAll(context: Context) }
object ServiceStatus { val running: MutableStateFlow<Boolean> }   // Task 6 servisi set eder
enum class CheckId { PHONE_PERMS, CONTACTS, NOTIFICATIONS, OVERLAY, BATTERY, WHATSAPP, SERVICE, INSTALL_SOURCES }
data class SetupCheck(val id: CheckId, val ok: Boolean, val blocking: Boolean)
object SetupChecks { fun evaluate(context: Context, state: AppState): List<SetupCheck>; fun overallOk(checks: List<SetupCheck>): Boolean; fun installedWhatsApps(context: Context): Set<String> }
```

- Manifest izinleri (bu görevde hepsi eklenir): `READ_PHONE_STATE`, `READ_CALL_LOG`, `READ_CONTACTS`, `POST_NOTIFICATIONS`, `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SPECIAL_USE`, `RECEIVE_BOOT_COMPLETED`, `SYSTEM_ALERT_WINDOW`, `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`, `INTERNET`, `REQUEST_INSTALL_PACKAGES`; `<queries>` içinde `com.whatsapp` ve `com.whatsapp.w4b`. `App` sınıfı `android:name` olarak.

- [ ] **Step 1: Başarısız testi yaz.**

```kotlin
@Test fun okWhenAllBlockingOk() = assertTrue(SetupChecks.overallOk(listOf(SetupCheck(CheckId.OVERLAY, true, true), SetupCheck(CheckId.INSTALL_SOURCES, false, false))))
@Test fun notOkWhenABlockingFails() = assertFalse(SetupChecks.overallOk(listOf(SetupCheck(CheckId.CONTACTS, false, true))))
```

- [ ] **Step 2: Çalıştır, başarısız olduğunu gör.** Run: `./gradlew :app:testDebugUnitTest --tests "*SetupChecksTest"` → FAIL.
- [ ] **Step 3: Saklama ve kontrolleri uygula.** `blocking = false` sadece `INSTALL_SOURCES`. Kontroller: PHONE_PERMS = `READ_PHONE_STATE` + `READ_CALL_LOG` verilmiş; CONTACTS = `READ_CONTACTS`; NOTIFICATIONS = `POST_NOTIFICATIONS`; OVERLAY = `Settings.canDrawOverlays`; BATTERY = `PowerManager.isIgnoringBatteryOptimizations`; WHATSAPP = `installedWhatsApps` boş değil; SERVICE = `ServiceStatus.running.value`; INSTALL_SOURCES = `canRequestPackageInstalls()`.
- [ ] **Step 4: Testi çalıştır.** → PASS.
- [ ] **Step 5: Ana ekranı yaz** (spec 6.7, tek Activity, ekranlar arası basit durum değişkeniyle geçiş):
  - **Durum kartı:** `overallOk` ise "Çalışıyor ✅", değilse eksik her kontrol için Türkçe başlık + "Düzelt" tuşu. Başlıklar: "Arama kaydı izni", "Rehber izni", "Bildirim izni", "Diğer uygulamaların üzerinde gösterme", "Pil kısıtlaması kapalı", "WhatsApp", "Arka plan servisi", "Güncelleme kurma izni".
  - Düzelt eylemleri: izinler için çalışma anı izin isteği. Kalıcı reddedilmişse `ACTION_APPLICATION_DETAILS_SETTINGS` + açıklama: "Ayarlar'da sağ üstteki ⋮ → Kısıtlı ayarlara izin ver, sonra İzinler'den açın." OVERLAY → `ACTION_MANAGE_OVERLAY_PERMISSION`. BATTERY → `ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` + açıklama: "Ayrıca: Ayarlar → Pil → Arka plan kullanım sınırları → Hiç uyumayan uygulamalar → Çekici Asistan'ı ekleyin." INSTALL_SOURCES → `ACTION_MANAGE_UNKNOWN_APP_SOURCES`. SERVICE → bu görevde sadece yazı. Başlatma Task 6'da bağlanır.
  - `testMode` açıkken kartta uyarı: "Test modu açık: rehberdeki numaralarda da popup çıkar." `popupEnabled` kapalıyken: "Popup kapalı."
  - Anahtarlar: "Popup açık", "Test modu".
  - "Mesaj şablonları" → TemplatesScreen: listele, ekle, düzenle (başlık + metin; ikisi de boş olamaz), sil (tek şablon kaldıysa sil tuşu pasif), yukarı/aşağı. Yeni şablon id'si `UUID`.
  - "Bir daha sorma listesi (N)" → IgnoredScreen: `PhoneNumbers.display` ile numaralar, tek tek kaldır, "Tümünü kaldır".
  - WhatsApp seçimi: sadece ikisi de kuruluysa görünür ("WhatsApp" / "WhatsApp Business"). Seçim `whatsappPackage`'e yazılır.
  - Alt kısımda "Sürüm `BuildConfig.VERSION_NAME`".
  - Kontroller `onResume`'da yeniden değerlendirilir (ayarlardan dönünce güncellensin).
- [ ] **Step 6: Cihazda doğrula.** `./gradlew assembleDebug`, `adb install -r -d …app-debug.apk`. Ali ile: her "Düzelt" tuşu doğru ayar ekranını açıyor mu, izin verilince satır yeşile dönüyor mu? "Kısıtlı ayar" engeli çıkarsa açıklama yeterli mi? Şablon ekle/düzenle/sil/sırala. Uygulamayı kapat-aç: değişiklikler duruyor mu?
- [ ] **Step 7: Commit:** `Ana ekran, kurulum kontrolleri ve şablon yönetimi`.

### Task 6: Arama izleme servisi

**Files:**
- Create: `<pkg>/call/CallLogReader.kt`, `<pkg>/call/ContactsChecker.kt`, `<pkg>/call/CallWatcherService.kt`, `<pkg>/call/BootReceiver.kt`, `<pkg>/popup/PopupLauncher.kt` (bu görevde sadece imza + log; içi Task 7'de)
- Modify: `AndroidManifest.xml` (servis `foregroundServiceType="specialUse"` + `PROPERTY_SPECIAL_USE_FGS_SUBTYPE` = "Arama sonrası iş popup'ı", BootReceiver: `BOOT_COMPLETED`, `MY_PACKAGE_REPLACED`), `<pkg>/ui/MainActivity.kt` (açılışta servisi başlat), `<pkg>/ui/HomeScreen.kt` (SERVICE "Düzelt" → başlat)

**Interfaces:**
- Consumes: `CallLogEntry`, `mapCallLogType`, `decidePopup`, `selectNewEntries`, `addPending`, `expirePending` (Task 4); `appStore`, `edit`, `Channels`, `ServiceStatus` (Task 5).
- Produces:

```kotlin
object CallLogReader { fun readRecent(context: Context, limit: Int = 20): List<CallLogEntry> }  // _ID, NUMBER, TYPE, DATE, NUMBER_PRESENTATION; DATE DESC
object ContactsChecker { fun isContact(context: Context, rawNumber: String): Boolean? }        // izin yoksa veya hata → null
class CallWatcherService : Service() { companion object { fun start(context: Context) } }
object PopupLauncher { fun refresh(context: Context, state: AppState, callIdle: Boolean) }    // Task 7 doldurur
```

- [ ] **Step 1: Okuyucuları yaz.** `numberAllowed = NUMBER_PRESENTATION == PRESENTATION_ALLOWED`. `ContactsChecker`: `PhoneLookup.CONTENT_FILTER_URI` + `Uri.encode(rawNumber)`, sonuç var mı.
- [ ] **Step 2: Servisi yaz.**
  - `onCreate`: `Channels.SERVICE` kanalında sessiz, kalıcı bildirim "Çekici Asistan çalışıyor" ile `startForeground` (tür `FOREGROUND_SERVICE_TYPE_SPECIAL_USE`), `ServiceStatus.running = true`.
  - `CallLog.Calls.CONTENT_URI` için `ContentObserver` → `processCallLog()`.
  - `TelephonyCallback.CallStateListener` → durum IDLE olunca `refresh()`.
  - Dinamik alıcı: `ACTION_USER_PRESENT` ve `ACTION_SCREEN_ON` → `refresh()`.
  - `processCallLog()` (seri çalışır, `Mutex` ile): `readRecent` → `selectNewEntries(state.lastHandledCallId, …)` → her yeni kayıt için `decidePopup(entry, ContactsChecker.isContact(…), state, now)` → null değilse `addPending`. Sonra `lastHandledCallId` güncellenir, `expirePending` uygulanır, tek bir `edit` ile yazılır. Her kayıt için `Log.i("CekiciAsistan", "id=… type=… karar=…")`. Ham numarayı loglama, sadece son 2 hanesini yaz.
  - `refresh()`: `expirePending(now)` yaz → `PopupLauncher.refresh(context, state, callIdle = telephonyManager.callState == CALL_STATE_IDLE)`.
  - `onStartCommand` → `START_STICKY`. `onDestroy` → `ServiceStatus.running = false`.
  - İzinler eksikse servis çökmemeli: eksik izinle gözlemci/geri çağrı kaydını atla, logla.
- [ ] **Step 3: BootReceiver ve başlatma.** `BOOT_COMPLETED` / `MY_PACKAGE_REPLACED` → `CallWatcherService.start` (`ContextCompat.startForegroundService`). `MainActivity.onCreate` → `start`.
- [ ] **Step 4: Derle ve testleri çalıştır.** Run: `./gradlew test assembleDebug` → PASS / BUILD SUCCESSFUL.
- [ ] **Step 5: Cihazda doğrula (Ali ile).** Kur, uygulamayı aç, Test modu'nu aç. `adb logcat -s CekiciAsistan` açıkken Ali'den bir yakınına sırayla aratmasını iste: (a) cevaplasın, (b) cevaplamasın, (c) reddetsin. Beklenen loglar: üç kayıt, türler ANSWERED/MISSED/REJECTED, karar "eklendi". Ali'nin kendi yaptığı bir giden arama → "atlandı". İlk açılışta eski kayıtlar için "eklendi" logu **yok**.
  - Samsung reddedilen aramayı 5 dışında bir türle yazıyorsa logdan türü al, `mapCallLogType`'a ekle, testi güncelle.
- [ ] **Step 6: Yeniden başlatma testi.** `adb reboot` → açılıştan sonra kalıcı bildirim görünür ve logda servis başlangıcı var.
- [ ] **Step 7: Commit:** `Arama kaydı izleme servisi`.

### Task 7: Popup, bekleyen arama bildirimi ve WhatsApp açma

**Files:**
- Create: `<pkg>/popup/PopupActivity.kt`, `<pkg>/popup/PendingNotifier.kt`, `<pkg>/popup/DismissReceiver.kt`, `<pkg>/popup/WhatsAppLauncher.kt`
- Modify: `<pkg>/popup/PopupLauncher.kt`, `AndroidManifest.xml` (PopupActivity: diyalog/şeffaf tema, `excludeFromRecents`, `taskAffinity=""`, `launchMode="singleTask"`; DismissReceiver `exported=false`), `<pkg>/ui/HomeScreen.kt` ("Popup'ı dene" + sadece `BuildConfig.DEBUG`'da deneme tuşları)

**Interfaces:**
- Consumes: `canShowPopupNow`, `markMessaged`, `ignoreNumber`, `removePending`, `clearPending`, `expirePending` (Task 4); `WhatsApp.buildSendUrl`, `WhatsApp.choosePackage`, `PhoneNumbers.display` (Task 3); `appStore`, `Channels.PENDING`, `SetupChecks.installedWhatsApps` (Task 5); `PopupLauncher.refresh` imzası (Task 6).
- Produces:

```kotlin
object WhatsAppLauncher { fun open(context: Context, number: String, text: String, preferred: String?): Boolean }
object PendingNotifier { const val NOTIFICATION_ID = 1001; fun update(context: Context, state: AppState) }
class PopupActivity { companion object {
    const val EXTRA_NUMBER = "number"; const val EXTRA_TEMPLATE_ID = "templateId"; const val EXTRA_DEMO = "demo"
    fun intent(context: Context): Intent } }
class DismissReceiver { companion object { const val EXTRA_NUMBER = "number" } }
```

- [ ] **Step 1: `WhatsAppLauncher`.** `ACTION_VIEW` + `buildSendUrl` + `setPackage(choosePackage(installed, preferred))` + `FLAG_ACTIVITY_NEW_TASK`. Kurulu WhatsApp yoksa Toast "WhatsApp bulunamadı" ve `false`.
- [ ] **Step 2: `PendingNotifier`.** Kanal `PENDING`. 0 bekleyen → bildirimi kaldır. 1 bekleyen → başlık "Çekici işi miydi? 0532 123 45 67", metin "Cevapsız · 14:05". Eylemler: ilk 2 şablon (her biri `PopupActivity`'ye `EXTRA_NUMBER` + `EXTRA_TEMPLATE_ID` ile giden `PendingIntent.getActivity`) + "Kapat" (`DismissReceiver`). >1 → "N bekleyen arama". Gövdeye dokunma → `PopupActivity`. Türler: "Cevaplandı" / "Cevapsız" / "Reddedildi".
- [ ] **Step 3: `PopupLauncher.refresh`.** Önce her zaman `PendingNotifier.update`. Sonra `canShowPopupNow(callIdle, keyguard.isKeyguardLocked, power.isInteractive, state.pending.isNotEmpty())` ise `startActivity(PopupActivity.intent(context))`. `startActivity` istisnası → yakala, logla (bildirim zaten duruyor).
- [ ] **Step 4: `PopupActivity`** (spec 6.3 taslakları):
  - `EXTRA_TEMPLATE_ID` geldiyse UI göstermeden: `markMessaged` yaz → WhatsApp aç → `finish()`.
  - Değilse `appStore.data`'yı izle, `expirePending(now)` uygulanmış listeyi göster.
  - **1 bekleyen:**
    - Başlık "Çekici işi miydi?", numara · tür · saat.
    - Her şablon için bir tuş. "☐ Bu numarayı bir daha sorma" ve "Kapat".
    - Şablon tuşu: `markMessaged` (+ kutu işaretliyse `ignoreNumber`) → WhatsApp → `finish()`.
    - Kapat: `removePending` (+ kutu işaretliyse `ignoreNumber`) → `finish()`.
  - **>1 bekleyen:**
    - Başlık "Bekleyen aramalar (N)". Her satırda numara · tür · saat, ardından şablon tuşları, ✕ (`removePending`) ve 🚫 (`ignoreNumber`).
    - En altta "Hepsini kapat" (`clearPending`).
    - Şablon tuşu sonrası liste boşaldıysa `finish()`, boşalmadıysa açık kalır.
  - Liste boşalınca `finish()`. Dışarı dokunma veya geri tuşu durumu değiştirmeden kapatır.
  - `EXTRA_DEMO`: durumu değiştirmeden tek sahte satır "0532 000 00 00 · Cevapsız". Şablon tuşu WhatsApp'ı `905320000000` ile açar.
- [ ] **Step 5: `DismissReceiver`.** `removePending(EXTRA_NUMBER)` yaz, ardından `PendingNotifier.update`.
- [ ] **Step 6: Ana ekran tuşları.**
  - "Popup'ı dene": `EXTRA_DEMO` ile aç. Yanında not: "WhatsApp bu sahte numara için 'kayıtlı değil' diyebilir, bu normal."
  - Sadece `BuildConfig.DEBUG`'da iki tuş:
    - "3 sahte bekleyen arama ekle": 3 farklı sahte numarayı `addPending` ile ekler, sonra `PopupLauncher.refresh(context, state, callIdle = true)` çağırır.
    - "Son mesaj kayıtlarını temizle": `state.copy(lastMessagedAt = emptyMap())` yazar (aynı yakınla tekrar deneme yapabilmek için).
- [ ] **Step 7: Derle ve testleri çalıştır.** Run: `./gradlew test assembleDebug` → PASS / BUILD SUCCESSFUL.
- [ ] **Step 8: Cihazda doğrula (Ali ile, Test modu açık).**
  1. Kilit açıkken bir yakını arasın, cevapsız kalsın → arama ekranı kapanınca popup çıkar. "Konum iste" → WhatsApp o numarayla, metin hazır açılır. Ali **göndermesin**.
  2. Aynı numara hemen tekrar arasın → popup **çıkmaz** (3 gün kuralı).
  3. Debug "Son mesaj kayıtlarını temizle" tuşuna bas (sonraki denemeler için).
  4. Ekran kilitliyken arasın → bildirim gelir, popup gelmez. Kilidi aç → popup çıkar.
  5. Debug tuşuyla 3 sahte bekleyen ekle → liste görünümü. Bir satırdan şablon → WhatsApp → geri dön → popup kalan 2 satırla duruyor. ✕ ve 🚫 çalışıyor. 🚫 sonrası numara "Bir daha sorma listesi"nde görünüyor.
  6. Bildirimdeki şablon eylemi kilit ekranından → kilit açılınca WhatsApp açılır.
  - Arka plandan `startActivity` engelleniyorsa (adım 1'de popup gelmez ama bildirim gelirse): popup'ı `TYPE_APPLICATION_OVERLAY` penceresinde (ComposeView + lifecycle/saved-state sahipleri) gösterecek şekilde `PopupLauncher`'ı değiştir, adımları tekrarla.
- [ ] **Step 9: Test modunu kapat**, rehberdeki biri arasın → popup ve bildirim **yok**.
- [ ] **Step 10: Commit:** `Popup, bekleyen arama bildirimi ve WhatsApp açma`.

### Task 8: Güncelleme sistemi, yayın iş akışı ve ilk sürüm

**Files:**
- Create: `<pkg>/update/ReleaseParser.kt`, `<pkg>/update/UpdateChecker.kt`, `<pkg>/update/UpdateWorker.kt`, `<pkg>/update/UpdateInstaller.kt`, `<pkg>/update/InstallResultReceiver.kt`, `.github/workflows/release.yml`, `README.md`
- Modify: `<pkg>/App.kt` (worker planla), `<pkg>/ui/HomeScreen.kt`, `<pkg>/ui/MainActivity.kt`, `AndroidManifest.xml` (InstallResultReceiver `exported=false`)
- Test: `<test>/update/ReleaseParserTest.kt`

**Interfaces:**
- Consumes: `Versions.isNewer` (Task 3); `Channels.UPDATE` (Task 5); `CallWatcherService.start` (Task 6).
- Produces:

```kotlin
data class ReleaseInfo(val tag: String, val apkUrl: String, val notes: String)
fun parseLatestRelease(json: String): ReleaseInfo?          // ilk ".apk" uzantılı asset'in browser_download_url'i; yoksa/bozuksa null
object UpdateChecker { const val REPO = "alikose35/cekici-asistan"
    suspend fun fetchLatest(): ReleaseInfo?                  // her hata → null
    suspend fun checkForUpdate(currentVersion: String): ReleaseInfo? }
class UpdateWorker : CoroutineWorker { companion object { fun schedule(context: Context) } }
object UpdateInstaller { suspend fun download(context: Context, url: String): File?; fun install(context: Context, apk: File) }
const val EXTRA_START_UPDATE = "startUpdate"                 // MainActivity intent extra'sı
```

- [ ] **Step 1: Başarısız testi yaz.**

```kotlin
@Test fun picksApkAsset() = assertEquals(
    ReleaseInfo("v1.2.0", "https://github.com/alikose35/cekici-asistan/releases/download/v1.2.0/cekici-asistan-v1.2.0.apk", "notlar"),
    parseLatestRelease("""{"tag_name":"v1.2.0","body":"notlar","assets":[{"name":"x.txt","browser_download_url":"u1"},
      {"name":"cekici-asistan-v1.2.0.apk","browser_download_url":"https://github.com/alikose35/cekici-asistan/releases/download/v1.2.0/cekici-asistan-v1.2.0.apk"}],"extra":1}"""))
@Test fun noApkAsset() = assertNull(parseLatestRelease("""{"tag_name":"v1.2.0","assets":[]}"""))
@Test fun nullBody() = assertEquals("", parseLatestRelease("""{"tag_name":"v1","body":null,"assets":[{"name":"a.apk","browser_download_url":"u"}]}""")?.notes)
@Test fun garbage() = assertNull(parseLatestRelease("rate limit"))
```

- [ ] **Step 2: Çalıştır, başarısız olduğunu gör.** → FAIL.
- [ ] **Step 3: Uygula.**
  - `fetchLatest`: `HttpURLConnection`, başlıklar `Accept: application/vnd.github+json`, `User-Agent: cekici-asistan`, 15 sn zaman aşımı, 200 dışı → null, `Dispatchers.IO`.
  - `UpdateWorker.schedule`: `enqueueUniquePeriodicWork("update-check", KEEP, 24 saat, ağ gerekli)`. Yeni sürüm varsa `Channels.UPDATE` kanalında bildirim (id 2001): "Yeni sürüm var (v1.2.0) — Güncellemek için dokun". Dokununca `MainActivity` + `EXTRA_START_UPDATE`.
  - `download`: `cacheDir/updates/cekici-asistan.apk` dosyasına yazar (yönlendirmeleri izle), hata → null.
  - `install`: `canRequestPackageInstalls()` false ise `ACTION_MANAGE_UNKNOWN_APP_SOURCES` aç ve dön. Değilse `PackageInstaller` oturumu, `commit` → `InstallResultReceiver`. `STATUS_PENDING_USER_ACTION` → `EXTRA_INTENT`'i `FLAG_ACTIVITY_NEW_TASK` ile başlat. Hata → Toast "Güncelleme kurulamadı".
  - Ana ekran:
    - Açılışta `checkForUpdate`, yeni sürüm varsa üstte "Yeni sürüm var (vX) [Güncelle]" bandı.
    - "Güncellemeleri kontrol et" tuşu. Sonuç Toast'ları: "Güncelsin (v…)" veya "Kontrol edilemedi, internet bağlantısını kontrol edin".
    - İndirme sürerken "İndiriliyor…". `EXTRA_START_UPDATE` ile açıldıysa doğrudan indir+kur.
  - `App.onCreate`: (Task 5'teki `Channels.createAll`'a ek olarak) `UpdateWorker.schedule`.
- [ ] **Step 4: Testleri çalıştır.** Run: `./gradlew test assembleDebug` → PASS.
- [ ] **Step 5: `release.yml` yaz.**
  - Tetik: `push` → `tags: ['v*.*.*']`. `permissions: contents: write`. `ubuntu-latest`.
  - Adımlar: checkout, setup-java temurin 17, setup-gradle.
  - Keystore: `echo "${{ secrets.KEYSTORE_BASE64 }}" | base64 -d > "$RUNNER_TEMP/release.jks"`.
  - Ortam: `CA_KEYSTORE_PATH=$RUNNER_TEMP/release.jks`, `CA_KEYSTORE_PASSWORD`, `CA_KEY_ALIAS`, `CA_KEY_PASSWORD` (secrets'tan).
  - `./gradlew test assembleRelease -PappVersion=${GITHUB_REF_NAME#v}`.
  - `cp app/build/outputs/apk/release/app-release.apk cekici-asistan-$GITHUB_REF_NAME.apk`.
  - `gh release create "$GITHUB_REF_NAME" cekici-asistan-$GITHUB_REF_NAME.apk --title "$GITHUB_REF_NAME" --generate-notes` (`GH_TOKEN: ${{ github.token }}`).
- [ ] **Step 6: GitHub Secrets'ı ayarla** (değerler sohbete veya loga yazılmadan, dosyadan/pipe ile): `KEYSTORE_BASE64` (`base64 -w0 cekici-asistan.jks | gh secret set KEYSTORE_BASE64`), `KEYSTORE_PASSWORD`, `KEY_PASSWORD` (aynı şifre), `KEY_ALIAS` = `cekici`. Doğrula: `gh secret list` → 4 isim.
- [ ] **Step 7: `README.md` (Türkçe).**
  - **Kurulum:** Telefonda Releases sayfasından en son `.apk` indirilir, "bilinmeyen uygulamaları yükle" izni verilir. Kısıtlı ayarlar için ⋮ → Kısıtlı ayarlara izin ver. İzinler açılır, Samsung "Hiç uyumayan uygulamalar" ayarı yapılır.
  - **Kullanım** ve **Güncelleme:** uygulama nasıl kullanılır, güncelleme bildirimi nasıl çalışır.
  - **Yeni sürüm çıkarma:** `git tag v1.2.0 && git push origin v1.2.0`.
  - **İmza anahtarı:** yedeğin yeri (`C:\Users\devel\cekici-asistan-imza\`), şifre içermeden.
- [ ] **Step 8: Commit ve push:** `Güncelleme sistemi ve yayın iş akışı`, `git push`.
- [ ] **Step 9: İlk sürüm.** `git tag v1.0.0 && git push origin v1.0.0`. İş akışı bitince doğrula: `gh release view v1.0.0` → asset `cekici-asistan-v1.0.0.apk`. `aapt2 dump badging` → `versionCode='10000' versionName='1.0.0'`.
- [ ] **Step 10: Sürümü telefona kur.** `gh release download v1.0.0 -p "*.apk"` → `adb install -r` (geliştirme sürümünün üstüne, imza aynı). Ali bir şablonu değiştirsin (ayar korunma testi için).
- [ ] **Step 11: Güncelleme testi.** Küçük bir değişiklik (ör. README) commit + push, `git tag v1.0.1 && git push origin v1.0.1`. Release çıkınca Ali uygulamada "Güncellemeleri kontrol et" → "Yeni sürüm var (v1.0.1)" → Güncelle → Android kurulum ekranı → onay. Kontrol:
  - Ana ekranda "Sürüm 1.0.1".
  - Ali'nin değiştirdiği şablon duruyor.
  - Kalıcı servis bildirimi tekrar görünüyor (`MY_PACKAGE_REPLACED`).
  - `adb shell dumpsys jobscheduler | grep -i cekici` → periyodik iş kayıtlı.
- [ ] **Step 12: Commit** (varsa son düzeltmeler) ve push.
