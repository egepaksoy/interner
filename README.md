# Staj Defteri

Uçak bakım teknisyenliği stajı için günlük takip uygulaması (Android, Kotlin + Jetpack Compose).

- **Günlük:** Her staj günü için yapılan işler, öğrenilenler, çalışma alanı, uçak tipi (A320, A321, B737) ve ATA bölümü (numara ya da adla aranarak seçilir). Kayıtlar liste, tablo ya da aylık takvim olarak görüntülenebilir; arama, aylara göre gruplama ve gün sayacı vardır.
- **Vardiya takvimi:** Ayrı "Vardiya" sekmesinde takvimden günlere Sabah / Akşam / Gece / İzin girilir (bir güne vardiya seçince seçim sonraki güne geçer, art arda günler hızlı dolar). Bugünkü ve sıradaki vardiya, ayın vardiya sayıları ve yaklaşan vardiyalar görünür; bir güne dokununca o vardiyada yapılan işler listelenir. Günlük kartlarında ve kayıt formunda o günün vardiyası gösterilir. "Vardiya" widget'ı bugünkü ve sıradaki vardiyayı gösterir. Excel çıktısına vardiya eklenmez.
- **Notlar:** Serbest notlar; arama ve başa sabitleme.
- **Özet:** Hedef gün ilerlemesi, alan / uçak tipi / ATA dağılımı. Defteri metin olarak paylaşma, Excel (.xlsx) dosyası olarak kaydetme, JSON yedek alma ve geri yükleme.
- **Widget'lar:** Ana ekrana eklenebilen beş widget: staj ilerlemesi, bugün (tek dokunuşla kayıt ekleme), son kayıt, bu hafta ve vardiya.

Veriler yalnızca cihazda (Room veritabanı) saklanır; uygulama internet izni istemez.

## Derleme

Android SDK (platform 36) ve JDK 17+ gerekir.

```bash
./gradlew assembleDebug
```

APK: `app/build/outputs/apk/debug/app-debug.apk`

```bash
./gradlew testDebugUnitTest
```

Testler uygulamayı Robolectric ile baştan sona çalıştırır ve ekran görüntülerini `app/build/screenshots/` altına yazar.
