# BRIDGE CHALLENGE

Tamamen cihaz üzerinde çalışan 3D köprü tasarım ve dayanıklılık simülasyonu (Android, Kotlin + Jetpack Compose + Google Filament + C++/NDK).
Eğlence ve görselleştirme amaçlıdır; sertifikalı mühendislik analiz yazılımı değildir.

## Durum (dürüst rapor)

| Aşama | Durum |
|---|---|
| 1. Proje iskeleti + Filament | GitHub Actions'ta derlendi, birim testleri geçti, debug APK üretildi (≈13 MB). Gerçek cihazda (POCO X6 Pro) test **edilmedi**; ekran görüntüsü/FPS doğrulanmadı. |
| 2–8 | Henüz başlanmadı |

Aşama 1 içeriği: Filament motoru, PBR malzeme (matc ile derlenir), güneş + gölge, FXAA/AO/bloom,
parmakla döndürme / pinch zoom / iki parmak kaydırma, FPS göstergesi, JNI ile yüklenen C++ çekirdek iskeleti.
Ekrandaki sahne **geçici test sahnesidir**; gerçek köprü üretimi Aşama 2'dir.

## APK'yı telefona kurma (bilgisayar gerekmez)

1. GitHub'da bu depoda **Releases → "Debug APK (son derleme)"** sayfasını açın (Actions başarıyla bittiyse oluşur).
2. `BridgeChallenge-debug.apk` dosyasını telefona indirip açın, "bilinmeyen kaynaklardan yüklemeye" izin verin.

## Derleme

GitHub Actions (`.github/workflows/android.yml`): Filament sürümünü doğrular, `matc` ile materyalleri derler,
birim testlerini çalıştırır, debug APK üretir.

Yerelde: JDK 17, Android SDK 36, NDK + CMake 3.22.1, Gradle 8.14+ ve Filament `matc` aracı gerekir
(`app/src/main/materials/*.mat` → `app/src/main/assets/materials/*.filamat`).

`filamentVersion` değeri `gradle.properties` içindedir (hem Maven bağımlılığı hem `matc` aynı sürümü kullanır).
