# 🕌 Sadaka Takip (Hayrat Alev)

**Sadaka Takip**, Hayrat Yardım'dan gelen bağış bilgilendirme SMS'lerini otomatik olarak algılayıp günlük sadaka serinizi (streak) oyunlaştıran, pil dostu ve hafif bir Android uygulamasıdır.

Arka planda sürekli çalışan ağır servisler yerine yalnızca SMS geldiğinde tetiklenen **BroadcastReceiver** mimarisiyle çalışır ve ana ekran widget'ları üzerinden günlük durumunuzu anlık gösterir.

---

## ✨ Özellikler

- **📩 Otomatik SMS Ayrıştırma:** `HAYRAT YRDM` göndericisinden gelen bağış onay mesajlarını yakalar, bağış kategorisini (*Gazze, Su Kuyusu, Yetim, Eğitim vb.*) ayrıştırır ve günlük seriyi otomatik artırır.
- **🎭 4+1 Dinamik Maskot Durumu:** Gün içindeki bağış durumunuza ve kalan saate göre tepki veren özel chibi maskot görselleri (`Happy`, `Idle`, `Worried`, `Sleepy` ve `Special`).
- **📱 Çift Boyutlu Ana Ekran Widget'ları:**
  - **2x1 Kompakt Widget:** Sol tarafta alt kenara yaslı maskot, sağda alev durumu ve gün sayacı.
  - **Geniş Widget:** Detaylı seri takibi ve görsel durum özeti.
- **❄️ Seri Dondurma (Buz) & Özel Günler:** Seri koruma mekanizması ve Kandil/Ramazan gibi mübarek günler (`HolyDays`) takibi.
- **🔋 Sıfır Arka Plan Yükü:** Sürekli açık kalan foreground servis yok; olay güdümlü (event-driven) yerel mimari.

---

## 🚀 Sürüm Geçmişi (Changelog)

### `v0.4` — Özel Günler & Gelişmiş Alıcı Mimarisi (Güncel)
- `HolyDays.kt` modülü ve özel gün maskotu (`mascot_special.webp`) eklendi.
- `Receivers.kt` ve `Core.kt` genişletilerek bildirim/zamanlayıcı ve seri mantığı güçlendirildi.
- `MainActivity.kt` arayüzü ve istatistik/geçmiş yönetimi kapsamlı şekilde yenilendi.

### `v0.3` — Tam Maskot Seti & Görsel Arayüz
- 4 temel maskot durumu (`mascot_happy`, `mascot_idle`, `mascot_worried`, `mascot_sleepy`), `flame_on/off` ve cami arka plan görselleri (`drawable-nodpi`) entegre edildi.
- İki farklı widget boyutu (`widget_small.xml` ve `widget_large.xml`) kullanıma sunuldu.

### `v0.2` — SadakaTakip Kimliği & Yeni Paket Yapısı
- Proje `com.hayrat.alev` paketinden `com.sadakatakip` yapısına geçirildi.
- Gradle Wrapper ve tam Android Studio proje iskeleti oluşturuldu.

### `v0.1` — HayratAlev (İlk Prototip)
- `com.hayrat.alev` paket adıyla ilk çalışan MVP.
- Temel SMS yakalama (`Receivers.kt`), seri hesaplama (`Core.kt`) ve tekli alev widget'ı (`FlameWidget.kt`).

---

## 🛠️ Kurulum

1. Depoyu klonlayın:
   ```bash
   git clone [https://github.com/KULLANICI_ADIN/SadakaTakip.git](https://github.com/KULLANICI_ADIN/SadakaTakip.git)
