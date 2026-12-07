# Çekici Asistan — Tasarım Belgesi

Tarih: 2026-12-07
Durum: Onaylandı (2026-12-08)

## 1. Amaç ve neden

Ali tek başına motosiklet taşıma (çekici) işi yapıyor. Müşteriler telefonla arıyor. Aramaları yönetmek, numaraları takip etmek ve her müşteriye aynı bilgi isteme mesajını elle yazmak yorucu ve kafa karıştırıcı.

Çekici Asistan, Ali'nin Samsung Galaxy S25 Ultra telefonuna kurulan küçük bir Android uygulaması. Bir iş araması bittiğinde ekrana küçük bir pencere (popup) çıkarıyor. Ali tek tuşa basınca WhatsApp o müşterinin sohbetinde açılıyor ve "konumunuzu atar mısınız" gibi bir mesaj hazır yazılmış oluyor. Ali sadece WhatsApp'taki **Gönder**'e basıyor.

Arkadaş ve aile aramaları hiç etkilenmemeli. Bu yüzden popup sadece rehberde kayıtlı olmayan numaralar için çıkıyor ve mesaj ancak Ali'nin kendi onayıyla gidiyor.

Uygulama Play Store'a girmeyecek. GitHub üzerinden dağıtılacak ve kendi kendini güncelleyebilecek: yeni sürüm yayınlanınca telefona bildirim gelecek, Ali tek onayla güncelleyecek.

## 2. Hedefler

1. **Arama sonrası popup.** Gelen bir arama (cevaplanan, cevapsız ya da reddedilen) bittiğinde, numara rehberde kayıtlı değilse ve gizli numara değilse ekrana popup çıkar. Telefon o an kilitliyse arama bekleyenler listesine girer, bildirimde durur ve kilit açılınca popup'ta listelenir (bkz. 6.2).
2. **Tek tuşla WhatsApp.** Popup'taki mesaj tuşuna basınca WhatsApp o numaranın sohbetinde, seçilen mesaj metni hazır yazılmış halde açılır. Gönderme işini Ali yapar.
3. **Düzenlenebilir mesajlar.** Mesaj metinleri uygulamanın içinden eklenir, düzenlenir, silinir. Popup her mesaj şablonu için bir tuş gösterir. Varsayılan olarak iki şablon gelir (bkz. 6.5).
4. **"Bir daha sorma" listesi.** Popup'ta "Bu numarayı bir daha sorma" seçeneği olur. İşaretlenen numaralar için popup bir daha çıkmaz (örneğin kargo, banka, reklam aramaları). Bu liste uygulamanın ayarlarından görülüp temizlenebilir.
5. **GitHub'dan otomatik güncelleme.** Uygulama yeni sürüm olup olmadığını kendisi kontrol eder, varsa bildirim gösterir ve tek onayla güncellenir.
6. **Kolay ilk kurulum.** Uygulama ilk açıldığında gereken izinleri sırayla, Türkçe ve sade açıklamalarla ister. Samsung'un pil tasarrufunun uygulamayı uyutmaması için ne yapılacağını adım adım gösterir.

## 3. Hedef olmayanlar (bu sürümde yok)

- Müşteri ya da iş kaydı tutan bir defter veya veritabanı. Ali'nin not alma ihtiyacı henüz netleşmedi. Sonraki bir sürümde ayrı olarak ele alınacak.
- WhatsApp mesajının Ali'nin onayı olmadan, tamamen kendiliğinden gönderilmesi (erişilebilirlik hilesi veya ücretli WhatsApp Business API yok).
- SMS gönderme.
- Giden aramalar (Ali'nin kendisinin aradığı numaralar) için popup.
- Arama kaydetme, arayan kimliği / spam tespiti.
- Play Store'da yayınlama.
- Birden fazla telefon veya kullanıcı desteği.

## 4. Kaçınılması gerekenler (çalışsa bile başarısızlık sayılır)

- Rehberdeki bir arkadaş aradığında popup çıkması.
- Popup'ın **arama sürerken** çıkıp telefonun arama ekranını kapatması veya aramayı engellemesi.
- Müşteriye Ali'nin haberi olmadan mesaj gitmesi.
- Uygulamanın Samsung pil yönetimi yüzünden sessizce durması ve Ali'nin bunu fark etmemesi. Uygulamanın ana ekranı, sistemin çalışır durumda olup olmadığını (izinler tam mı, pil kısıtı var mı) açıkça göstermeli.
- Güncellemenin, eski uygulamanın ayarlarını ve mesaj şablonlarını silmesi.
- GitHub hesabına erişim sağlayan bir şifre veya anahtarın uygulamanın içine ya da açık depoya konması.

## 5. Kısıtlar

- **Cihaz:** Samsung Galaxy S25 Ultra (One UI, Android 16 / API 36 civarı). Uygulama sadece bu telefon için. Bilgisayarda Android SDK platform 36 ve build-tools 36.0.0 kurulu.
- **Dağıtım:** APK dosyası olarak elle kurulum (Play Store dışı). Android 13 ve sonrasında Play dışından kurulan uygulamalarda bazı izinler "kısıtlı ayar" olarak kilitli gelebilir. Kurulum rehberi bu durumda Uygulama bilgisi → ⋮ → **Kısıtlı ayarlara izin ver** adımını anlatmalı.
- **WhatsApp:** Normal bir uygulama WhatsApp mesajını kendiliğinden gönderemez. Yapılabilen: sohbeti, metni hazır yazılmış halde açmak (`https://wa.me/<numara>?text=<metin>` veya eşdeğeri bir intent). Gönder tuşuna Ali basar.
- **Güncelleme:** Android, Play dışından kurulan bir uygulamanın güncellemesi için her seferinde kullanıcıdan bir kurulum onayı ister. Bu onay atlanamaz. Ayrıca uygulamanın kendini güncelleyebilmesi için Ali'nin bir kez "Bu kaynaktan yüklemeye izin ver" demesi gerekir.
- **İmza anahtarı:** Her sürüm aynı imza anahtarıyla imzalanmalı, yoksa güncelleme eski uygulamanın üzerine kurulmaz. Anahtar kaybolursa uygulama silinip yeniden kurulmak zorunda kalır (ayarlar kaybolur).
- **Bilgisayardaki Java:** Sadece Java 8 var. Modern Android derlemesi Java 17 ister. Yayınlanan sürümler GitHub Actions üzerinde derlenir. Geliştirme sırasında hızlı deneme için bilgisayara ayrıca taşınabilir bir JDK 17 kurulur (mevcut Java 8'e dokunmadan, sistem ayarlarını değiştirmeden). İndirme öncesi Ali'den onay alınır.
- **Deneme:** Ali, S25 Ultra'yı USB veya kablosuz hata ayıklama ile bu bilgisayara bağlayacak. Geliştirici uygulamayı `adb` ile doğrudan yükleyip deneyebilir. Gerçek arama denemelerini (telefonu arama, cevaplama/reddetme) Ali yapar; test modu anahtarı sayesinde rehberdeki bir yakını aratması yeterli.
- **Gizlilik:** Depo herkese açık. Koda kişisel veya gizli bilgi girmez. Mesaj metinleri, "bir daha sorma" listesi ve ayarlar sadece telefonda saklanır.

## 6. Ali'nin kararları ve belirlenen davranış

### 6.1 Popup ne zaman çıkar

Popup **arama bittikten sonra** çıkar, çünkü telefon çalarken aramanın iş mi yoksa özel mi olduğu henüz bilinmiyor.

Popup çıkma koşulları (hepsi sağlanmalı):

- Arama türü: sadece **cevaplanan** gelen arama (Ali müşteriyle konuşmuş). Cevapsız ve reddedilen aramalarda, giden aramalarda ve Samsung'un spam filtresinin engellediği aramalarda çıkmaz. (Ali'nin kararı, 2026-12-08: herkes çekici için aramıyor; ilk tasarımda cevapsız ve reddedilen aramalar da vardı.)
- Numara gizli/bilinmeyen değil.
- Numara bir **Türkiye cep numarası** (05xx). Sabit hatlar (0212, 0312…), kurumsal numaralar (0850, 0800, 0900, 444…) ve yabancı numaralar hiç tepki almaz: ne popup ne bildirim. (Ali'nin kararı, 2026-12-08: bankalar, kargo ve çağrı merkezleri bu numaralardan arar; sabit hatlara WhatsApp'tan mesaj da genelde gitmez.)
- Numara rehberde kayıtlı değil.
- Numara "bir daha sorma" listesinde değil.
- Son **3 gün** içinde o numara için popup'tan bir mesaj tuşuna basılmamış. (Müşteri iş sırasında tekrar tekrar ararsa popup her seferinde çıkmasın diye. 3 gün geçince yine çıkar. Bunun için uygulama her numara için sadece "son mesaj tuşuna basılma zamanı"nı tutar; bu bir müşteri kaydı değildir.)
- Uygulamanın ayarlarındaki ana anahtar açık. (Ali isterse popup'ı tamamen kapatabilir.)

Telefonda tek hat var. İş ve özel aramalar aynı hattan geliyor, bu yüzden ayrım rehber kontrolüyle yapılır. Hat (SIM) bazlı filtre yoktur.

### 6.2 Telefon kilitliyken ve bekleyen aramalar

Ali yoldayken telefon genelde kilitli olur ve birden fazla bilinmeyen numara arayabilir. Bu yüzden:

- Koşulları sağlayan her arama **bekleyenler listesine** eklenir (numara, arama türü, saat).
- **Ekran açık ve kilit açıksa** popup hemen çıkar.
- **Telefon kilitliyse veya ekran kapalıysa** popup çıkmaz. Onun yerine bildirim çubuğunda bir bildirim durur: tek arama varsa numara ve mesaj tuşlarıyla, birden fazlaysa "3 bekleyen arama" gibi özetle.
- **Kilit açılınca** bekleyen aramalar tek bir popup'ta liste halinde çıkar (bkz. 6.3).
- Bir numaraya mesaj tuşuyla işlem yapılınca, "bir daha sorma" denince ya da Kapat ile tek tek kapatılınca o numara listeden düşer.
- **24 saatten eski** bekleyen aramalar listeden kendiliğinden düşer.
- Bekleyen liste uygulama yeniden başlasa da (telefon kapanıp açılsa da) korunur.

Bunun için uygulama arka planda sürekli çalışan bir servis kullanır. Bildirim çubuğunda küçük, sessiz, kalıcı bir simgesi olur ("Çekici Asistan çalışıyor"). Ali bunu kabul etti.

### 6.3 Popup içeriği

Kabaca şöyle görünür:

```
┌─────────────────────────────────┐
│  Çekici işi miydi?              │
│  0532 123 45 67 · Cevapsız      │
│                                 │
│  [ 📍 Konum iste             ]  │
│  [ ℹ️ Bilgi iste             ]  │
│                                 │
│  ☐ Bu numarayı bir daha sorma   │
│                      [ Kapat ]  │
└─────────────────────────────────┘
```

- Numara okunaklı biçimde ve arama türüyle (Cevaplandı / Cevapsız / Reddedildi) gösterilir.
- Her mesaj şablonu için bir tuş vardır. Tuşa basınca WhatsApp açılır, popup kapanır.
- "Bir daha sorma" işaretliyken **Kapat**'a ya da bir mesaj tuşuna basılırsa numara listeye eklenir.
- Popup ekranın dışına dokununca veya geri tuşuyla da kapanır. Bu durumda bekleyen aramalar listede kalır (bildirim durur).

Birden fazla bekleyen arama varsa popup bunları liste halinde gösterir. Kabaca:

```
┌─────────────────────────────────┐
│  Bekleyen aramalar (3)          │
│                                 │
│  0532 123 45 67 · Cevapsız 14:05│
│  [📍 Konum] [ℹ️ Bilgi] [✕] [🚫] │
│  ─────────────────────────────  │
│  0544 987 65 43 · Reddedildi    │
│  [📍 Konum] [ℹ️ Bilgi] [✕] [🚫] │
│  ─────────────────────────────  │
│  0505 111 22 33 · Cevaplandı    │
│  [📍 Konum] [ℹ️ Bilgi] [✕] [🚫] │
│                                 │
│                 [ Hepsini kapat ]│
└─────────────────────────────────┘
✕ = bu numarayı listeden kaldır   🚫 = bir daha sorma
```

Bir satırdan mesaj tuşuna basılınca WhatsApp açılır. Ali WhatsApp'tan geri dönünce, liste boş değilse popup kalan numaralarla tekrar gösterilir. Tek tek ilerleyerek hepsini bitirebilir.

### 6.4 WhatsApp

- Mesaj, WhatsApp'ta o numaranın sohbetinde hazır yazılmış halde açılır. Ali **Gönder**'e basar.
- Telefonda hem WhatsApp hem WhatsApp Business kurulu olabilir. Uygulama hangilerinin kurulu olduğunu algılar. İkisi de kuruluysa ayarlardan hangisinin kullanılacağı seçilir.
- Türkiye numaraları WhatsApp'ın beklediği uluslararası biçime çevrilir: `0532…` → `90532…`, `+90532…` → `90532…`. Yabancı numaralar `+` ve ülke koduyla gelirse olduğu gibi (sadece rakamlar) kullanılır (popup kuralı gereği şu an yabancı numaralarda popup çıkmaz, bkz. 6.1).

### 6.5 Varsayılan mesaj şablonları

Uygulama ilk kurulduğunda iki şablonla gelir. Ali ikisini de değiştirebilir veya silebilir:

1. **Konum iste:** "Merhaba, motor taşıma için aradığınız için teşekkürler. Motorun bulunduğu konumu buradan WhatsApp ile paylaşabilir misiniz? (📎 → Konum → Mevcut konumu gönder)"
2. **Bilgi iste:** "Merhaba, motorunuzun marka/modelini ve nereye götürüleceğini yazabilir misiniz? Size hemen fiyat bilgisi vereyim."

### 6.6 Güncelleme sistemi

- **Depo:** Herkese açık GitHub deposu `alikose35/cekici-asistan`. Kod ve yayınlanan APK'lar burada durur.
- **Yayınlama:** `v1.2.0` gibi bir sürüm etiketi gönderildiğinde GitHub Actions uygulamayı derler, imzalar ve APK'yı o etikete ait GitHub Release'e ekler. Sürüm adı etiketten gelir. Sürüm numarası (versionCode) her yeni sürümde artmalı.
- **Kontrol:** Uygulama, açıldığında ve arka planda günde bir kez GitHub'daki en son sürümü kontrol eder (`api.github.com/repos/alikose35/cekici-asistan/releases/latest`). Şifre veya token kullanılmaz.
- **Bildirim:** Daha yeni bir sürüm varsa bildirim gösterir: "Yeni sürüm var (v1.2.0) — Güncellemek için dokun". Uygulamanın içinde de "Güncellemeleri kontrol et" tuşu ve mevcut sürüm bilgisi bulunur.
- **Kurulum:** Bildirime dokununca APK indirilir ve Android'in kurulum ekranı açılır. Ali onaylar. Ayarlar ve şablonlar korunur.
- **İmza anahtarı:** Bir kez oluşturulur. GitHub deposunun gizli değişkenlerinde (Secrets) saklanır. Ayrıca bir yedeği bilgisayarda, depo klasörünün **dışında** tutulur. Anahtar ve şifreleri asla depoya girmez.

### 6.7 Ana ekran (uygulama açılınca)

- Durum kartı: "Çalışıyor ✅" veya neyin eksik olduğu (hangi izin, pil kısıtı) ve düzeltmek için tuş.
- Popup ana anahtarı (açık/kapalı).
- Mesaj şablonları: listele, ekle, düzenle, sil, sırala.
- "Bir daha sorma" listesi: görüntüle, tek tek veya tümünü kaldır.
- WhatsApp seçimi (ikisi de kuruluysa).
- Sürüm bilgisi ve "Güncellemeleri kontrol et".
- "Popup'ı dene" tuşu: sahte bir numarayla popup'ı gösterir, böylece Ali kurulumdan sonra görünüşü ve WhatsApp açılışını test edebilir.
- Test modu anahtarı: açıkken popup rehberdeki numaralar için de çıkar. Böylece gerçek arama algılaması, rehberde kayıtlı bir yakınla aranarak denenebilir. Varsayılan kapalı. Açık kaldığı sürece durum kartında uyarı görünür.

Tüm arayüz Türkçe.

## 7. Değerlendirilen yaklaşımlar

### 7.1 Popup zamanlaması

| Yaklaşım | Artı | Eksi |
|---|---|---|
| **Arama bittikten sonra (seçildi)** | Ali aramanın iş olup olmadığını konuşunca biliyor. Arama ekranına karışmıyor. | Mesaj, arama bitince gidiyor, konuşma sırasında değil. |
| Telefon çalarken | Müşteri daha telefondayken mesaj atılabilir. | Henüz ne arama olduğu bilinmiyor. Arama ekranının üstüne çıkmak dikkat dağıtır ve kırılgan. |

### 7.2 Mesajın gönderilmesi

| Yaklaşım | Artı | Eksi |
|---|---|---|
| **WhatsApp'ı hazır metinle açmak, Gönder'e Ali basar (seçildi)** | Resmi, güvenilir, ücretsiz. Ali her mesajı görür. | Bir dokunuş fazladan. |
| Erişilebilirlik servisiyle Gönder'e otomatik basmak | Tam otomatik. | Kırılgan (WhatsApp her güncellemede bozabilir), güvenlik uyarıları, WhatsApp kurallarına aykırı. |
| WhatsApp Business API | Resmi ve tam otomatik. | Ücretli, Meta işletme hesabı, onaylı şablonlar gerekir. Tek kişilik iş için ağır. |
| SMS | Tam otomatik gönderilebilir. | Müşterinin konum atması WhatsApp'taki kadar kolay değil. Ali WhatsApp istiyor. |

### 7.3 Güncelleme sunucusu

| Yaklaşım | Artı | Eksi |
|---|---|---|
| **Açık GitHub deposu + GitHub Releases (seçildi)** | En basit, ücretsiz, şifre/token yok, süresi dolacak anahtar yok. | Kod herkese açık (içinde gizli bilgi olmadığı için sorun değil). |
| Gizli kod deposu + ayrı açık sürüm deposu | Kaynak kod görünmez. | İki depo ve yenilenmesi gereken bir erişim anahtarı. APK zaten açık olduğu için tam gizlilik sağlamaz. |
| Gizli depo + uygulamaya gömülü token | Tek gizli depo. | Token APK'dan çıkarılabilir ve GitHub hesabı tehlikeye girer. Reddedildi. |

## 8. Teknik notlar (yol gösterici, bağlayıcı değil)

- **Dil ve araçlar:** Kotlin, Gradle (Kotlin DSL), Jetpack Compose. `targetSdk` 36. `minSdk` geliştirici kararı (tek cihaz olduğu için yüksek tutulabilir).
- **Paket adı:** `io.github.alikose35.cekiciasistan`. Uygulama adı: **Çekici Asistan**.
- **Arama sonu tespiti:** Kilit açılmasını yakalamak ve bekleyen listeyi yönetmek için zaten sürekli çalışan bir ön plan servisi gerekiyor (6.2). Arama durumu değişimini (çalıyor → konuşuyor → boşta) bu servis içinde dinle; telefon açılışında (`BOOT_COMPLETED`) ve uygulama güncellendiğinde servis kendiliğinden başlasın. Boşta durumuna geçince arama kaydından (`CallLog`) en son kaydı oku: numara ve tür (gelen/cevapsız/giden). Rehber kontrolü `ContactsContract.PhoneLookup` ile. Tahmini izinler: `READ_PHONE_STATE`, `READ_CALL_LOG`, `READ_CONTACTS`.
  - Arama kaydı, arama bittikten hemen sonra güncellenmeyebilir. Kısa bir gecikmeyle veya kayıt değişimini izleyerek okunmalı.
  - Kilit açılması `ACTION_USER_PRESENT` ile, servis içinde dinamik kayıtla yakalanır. Ekran durumu `KeyguardManager` / `PowerManager` ile kontrol edilir.
  - Reddedilen arama ve spam engeli `CallLog` türlerinden ayırt edilir (`REJECTED_TYPE`, `BLOCKED_TYPE`). Samsung'un bu türleri doğru yazdığı cihazda doğrulanmalı.
- **Popup gösterme:** Arka plandan ekrana çıkabilmek için "Diğer uygulamaların üzerinde göster" (`SYSTEM_ALERT_WINDOW`) izni. Popup, diyalog görünümlü bir Activity veya overlay penceresi olabilir. Popup gösterilemezse yedek olarak aynı tuşlara sahip bir bildirim düşülmeli.
- **Pil:** Samsung'da uygulamanın "Hiç uyumayan uygulamalar" listesine alınması ve pil optimizasyonundan muaf tutulması için kullanıcı yönlendirilmeli.
- **Güncelleme indirme/kurma:** `REQUEST_INSTALL_PACKAGES` izni. APK uygulamanın kendi klasörüne indirilip `FileProvider` veya `PackageInstaller` ile kurulum ekranı açılır.
- **Saklama:** Ayarlar, şablonlar ve "bir daha sorma" listesi cihazda (DataStore veya Room). İnternete veri gönderilmez. Tek ağ isteği güncelleme kontrolü ve APK indirmedir.
- **Testler:** Numara biçimlendirme, sürüm karşılaştırma, popup çıkma koşulları ve WhatsApp bağlantısı üretme birim testleriyle doğrulanmalı. Arama algılama ve popup gerçek telefonda denenmeli.

## 9. Geliştiriciye bırakılanlar

- Ön plan servisinin ayrıntıları (bildirim kanalı, servis türü, yeniden başlatma), cihazda doğrulanarak.
- Popup'ın Activity mi overlay mi olacağı ve görsel detayları (yukarıdaki taslağa sadık kalarak).
- Kütüphane seçimleri, `minSdk`, veri saklama yöntemi.
- GitHub Actions iş akışının ayrıntıları ve versionCode'un nasıl üretileceği.
- İlk kurulum ekranlarının akışı.

## 10. Benim (Claude) verdiğim kararlar — Ali'nin kontrolü için

- Cevapsız ve reddedilen aramalarda da popup çıkıyor. Giden aramalarda ve spam filtresinin engellediği aramalarda çıkmıyor.
- Test modu anahtarı (rehberdekiler için de popup), deneme kolaylığı için.
- Birden fazla mesaj şablonu ve iki varsayılan şablon.
- "Bu numarayı bir daha sorma" listesi.
- Popup'ı kapatan ana anahtar ve "Popup'ı dene" tuşu.
- Depo adı `cekici-asistan`, uygulama adı "Çekici Asistan".
- Yeni sürüm kontrolü: açılışta ve günde bir kez.
- Ön plan servisi ve kalıcı bildirim, kilit açılınca bekleyen listeyi gösterebilmek için. (Kilitliyken davranışı Ali seçti; servis bunun gereği.)
- Bekleyen aramalar 24 saat sonra düşüyor.
- **Geri alınması zor iki karar:** paket adı `io.github.alikose35.cekiciasistan` ve depo yolu `alikose35/cekici-asistan`. İlk sürüm yayınlandıktan sonra değiştirilirse telefondaki uygulama güncellenemez, silinip yeniden kurulması gerekir.
