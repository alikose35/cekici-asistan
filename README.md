# Çekici Asistan

Motosiklet taşıma işi için küçük bir Android uygulaması. Rehberde kayıtlı olmayan bir cep numarasıyla konuştuğunuz (cevapladığınız) arama bitince ekrana bir popup çıkar. Cevapsız ve reddedilen aramalarda çıkmaz. Tek tuşla WhatsApp o müşterinin sohbetinde, "konumunuzu atar mısınız" gibi bir mesaj hazır yazılmış halde açılır. Gönder tuşuna siz basarsınız.

- Rehberdeki numaralarda (arkadaşlar, aile) popup çıkmaz.
- Sadece cep numaralarında (05xx) çıkar. Sabit hatlar, 0850/0800/0900/444 gibi kurumsal numaralar ve yabancı numaralar hiç tepki almaz.
- Aramayı kilit ekranından cevapladıysanız popup bildirimde bekler, kilidi açınca listelenir.
- Bir numaraya mesaj attıktan sonra 3 gün boyunca o numara için popup tekrar çıkmaz.
- Mesaj metinleri uygulamanın içinden değiştirilebilir.

## Kurulum (telefonda)

0. Samsung **Otomatik Engelleyici** açıksa Play Store dışından uygulama kurulamaz (USB ile kurulum ve uygulamanın kendini güncellemesi de engellenir): **Ayarlar → Güvenlik ve gizlilik → Otomatik Engelleyici** → kapalı.
1. Telefonun tarayıcısında bu sayfanın **Releases** bölümünü açın: <https://github.com/alikose35/cekici-asistan/releases/latest>
2. `cekici-asistan-vX.Y.Z.apk` dosyasını indirin ve açın.
3. "Bilinmeyen uygulamaları yükle" izni istenirse tarayıcıya (veya Dosyalarım'a) izin verin, sonra **Yükle**'ye basın.
4. Çekici Asistan'ı açın. Durum kartındaki her eksik ayar için **Düzelt**'e basın:
   - **Arama kaydı izni**, **Rehber izni**, **Bildirim izni**: İzin ver.
   - İzin gri/kilitli görünüyorsa: Ayarlar → Uygulamalar → Çekici Asistan → sağ üstteki **⋮** → **Kısıtlı ayarlara izin ver**, sonra izni açın.
   - **Diğer uygulamaların üzerinde gösterme**: Çekici Asistan'ı açık konuma getirin.
   - **Pil kısıtlaması kapalı**: İzin ver.
5. Samsung pil ayarı (önemli): **Ayarlar → Pil → Arka plan kullanım sınırları → Hiç uyumayan uygulamalar → + → Çekici Asistan**. Yapılmazsa telefon uygulamayı uyutabilir. Ana ekrandaki durum kartı servisin kaç saattir kesintisiz çalıştığını yazar; telefonu yeniden başlatmadığınız halde bu süre hep kısaysa Samsung uygulamayı uyutuyor demektir.
6. Durum kartında **Çalışıyor ✅** yazınca hazırsınız. **Popup'ı dene** tuşuyla görünüşü deneyebilirsiniz.

## Güncelleme

Yeni sürüm çıkınca telefona "Yeni sürüm var" bildirimi gelir (uygulama günde bir kez kontrol eder). Bildirime dokunun, indirme biter bitmez Android'in kurulum ekranı açılır, **Güncelle**'ye basın. Ayarlarınız ve mesaj şablonlarınız korunur.

İlk güncellemede Android "Bu kaynaktan yüklemeye izin ver" isteyebilir; Çekici Asistan için açın.

Uygulamanın ana ekranındaki **Güncellemeleri kontrol et** ile elle de bakabilirsiniz.

Güncelleme "engellendi" derse Otomatik Engelleyici tekrar açılmış olabilir (Kurulum, adım 0).

Ayarlar, şablonlar ve "bir daha sorma" listesi sadece bu telefonda durur, buluta yedeklenmez. Telefon değişirse şablonları yeniden yazmanız gerekir.

## Geliştirici notları

- Derleme: JDK 17 ile `./gradlew test assembleDebug`.
- Yeni sürüm çıkarmak: sürüm numarasını etiket olarak gönderin. GitHub Actions uygulamayı derler, imzalar ve Release'e ekler.

  ```
  git tag v1.2.0
  git push origin v1.2.0
  ```

  Sürüm biçimi `vMAJOR.MINOR.PATCH` (MINOR ve PATCH 100'den küçük). Her yeni sürüm öncekinden büyük olmalı.
- İmza anahtarı depoda **yok**. GitHub Secrets'ta (`KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`) ve bilgisayarda depo dışındaki `C:\Users\devel\cekici-asistan-imza\` klasöründe durur. Bu klasör kaybolursa uygulama güncellenemez, silinip yeniden kurulması gerekir; yedeğini saklayın.
- Yerel imzalı derleme için depo kökünde `signing.properties` (git'e girmez): `storeFile`, `storePassword`, `keyAlias`, `keyPassword`.
