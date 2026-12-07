# 🌙 MediLuna – İlaç Hatırlatıcı

🌙 **Lunarian Studios** tarafından geliştirildi.

Kotlin + Jetpack Compose

Animasyonlu, modern arayüzlü ilaç hatırlatma uygulaması.

## Özellikler
- İlaç ekle / düzenle / sil (ad, doz, not, saat, günler, renk)
- Tam zamanlı bildirim (AlarmManager) – telefon yeniden başlasa da devam eder
- Bildirimden **"Aldım ✓"** ve **"10 dk ertele"** butonları
- Günlük ilerleme halkası, animasyonlu kartlar, açılış ekranı
- Açık/koyu tema (sistemi takip eder)
- Test bildirimi butonu (sağ üst zil)
- Veriler cihazda saklanır, internet gerekmez

## GitHub'dan APK alma
1. Bu klasörün içeriğini yeni bir GitHub deposuna yükle (`main` dalına).
2. Depoda **Actions** sekmesi → **APK Derle** iş akışı otomatik çalışır
   (veya "Run workflow" ile elle başlat).
3. İş bitince çalışmanın sayfasında **Artifacts → MediLuna-APK** indir, zip'ten `app-debug.apk` çıkar.
4. Telefona kopyala, "bilinmeyen kaynaklardan yükleme" izni ver ve kur.

İsteğe bağlı: `git tag v1.0.0 && git push --tags` yaparsan APK, **Releases** bölümüne de eklenir.

## Android Studio ile
Klasörü aç → Run. (Gradle 8.9, JDK 17)

---
© Lunarian Studios
