# ⌨️ USB Klavye

**Telefonunu kabloyla taktığın her cihaz için sanal bir USB klavyeye — ve gerektiğinde Nintendo Switch kumandasına — dönüştüren Android uygulaması.**

Metni telefona yapıştır, ▶ OYNAT'a bas; karşı cihaz bunu gerçek bir USB klavyeden geliyor sanır ve metin satır satır, harf harf, insan gibi yazılır.

> 🎮 **Nintendo Switch 2 odaklı geliştirildi.** Uygulamanın Nintendo modu; Switch'in ekran klavyesinin 32 karakter sınırı, `+ +` ile onaylama ve klavyeyi kumandayla yeniden açma gibi akışlar düşünülerek tasarlandı. Switch 1, PC ve diğer USB cihazlarda da çalışır.

> ⚠️ **Root gerekir.** Uygulama, telefonun USB gadget ayarlarını (ConfigFS) root ile değiştirir.

---

## 🎯 Nerede kullanılır?

| Hedef cihaz | Nasıl görünür |
| --- | --- |
| **Nintendo Switch 2** ⭐ | USB klavye + HORI uyumlu kablolu kumanda |
| **Nintendo Switch 1** | USB klavye + HORI uyumlu kablolu kumanda |
| **PC** (Windows / Linux / macOS) | Standart USB klavye |
| **Diğer cihazlar** (TV kutusu, konsol, tablet, Raspberry Pi…) | Standart USB klavye (boot klavye) |

Sürücü gerekmez: telefon, her işletim sisteminin tanıdığı standart bir **USB HID boot klavye** olarak görünür.

---

## ✨ Özellikler

### 1. Sade ana ekran
- Büyük metin alanı, **▶ Oynat · ⏸ Duraklat · ■ Durdur** tek ekranda.
- **Metin** ve **Ducky** modları arasında tek dokunuşla geçiş.
- **Yapıştır · Sil · Dosya · → Ducky** hızlı düğmeleri.
- HID durumu çipi: kurulu değilse dokun, kurulsun.
- O an yazılan satır ve karakter canlı olarak görünür.
- **Kaldığı yerden devam:** durdurursan uygulama kaldığı satırı hatırlar; “↺ baştan al” ile sıfırlanır.
- Yazarken ekran açık kalır.
- Tüm ayarlar ⚙ dişli simgesinin arkasında; ana ekran kalabalık değil.

### 2. Metin alma
- **txt / lua dosyasını doğrudan aç** (Dosya düğmesi, “Birlikte aç” veya “Paylaş → USB Klavye”).
- Başka uygulamalardan **metin paylaşımı** kabul eder.
- Yükleme sonrası otomatik kontrol: **satır sayısı, toplam karakter, en uzun satır**; 32 karakteri aşan satır veya gizli/garip karakter varsa ⚠ ile ilk hatalı satırı gösterir.
- Görünmez karakterler (BOM, sıfır genişlikli boşluk), Windows satır sonları, akıllı tırnaklar ve uzun tireler otomatik düzeltilir.
- **⏎ Temizle:** 32'lik parçalara bölünmüş satırları birleştirir, boş satırları atar.

### 3. İnsan gibi yazma
- Hazır hız profilleri: **Normal insan (varsayılan)**, Çok yavaş, Yavaş, Hızlı yazan, Switch (32 ms), Özel.
- 9 ayrı ayar: tuş arası en az/en çok, basılı tutma en az/en çok, kelime sonu ek bekleme, satır sonu bekleme, rastgele mola olasılığı ve süresi.
- Her tuş gerçek klavye gibi: önce Shift/AltGr, sonra tuş, rastgele süre basılı tut, bırak.
- Başlamadan önce geri sayım (varsayılan 5 sn).

### 4. Klavye düzenleri
- **Türkçe Q** (ğ, ü, ş, ı, ö, ç, AltGr karakterleri ve ^ ~ ` ´ ¨ ölü tuşları dahil).
- **İngilizce (US).**
- İsteğe bağlı Türkçe harf sadeleştirme (ş→s, ı→i …).

### 5. Metin modu seçenekleri
- Her satırdan sonra Enter.
- Satır başındaki girintiyi atlama.
- **Satır uzunluğu sınırı:** uzun satırlar kelime ve "metin" bölünmeden, kod için güvenli yerlerden bölünür.
- Başlangıç satırı seçimi.
- Bitince otomatik tuş: Enter, Numpad Enter, Ctrl+Enter veya Tab + Enter.

### 6. Ducky Script
- `REM`, `STRING`, `STRINGLN`, `DELAY`, `DEFAULTDELAY`, `REPEAT` ve tuş kombinasyonları (`CTRL ALT DELETE`, `GUI r`, `ALTGR q` …).
- F1–F12, ok tuşları, Tab, Esc, Backspace, Numpad Enter vb.
- Ek **`PAD`** komutu ile kumanda tuşları: `PAD A`, `PAD PLUS`, `PAD DOWN 200` (tuş + basılı tutma süresi).
- **Metni Ducky'ye çevir** düğmesi.
- Hatalar satır numarasıyla gösterilir.

### 7. 🎮 Nintendo Switch modu (Switch 2 odaklı)
- Telefon aynı anda **klavye + HORI uyumlu kablolu kumanda** olur (VID `0x0f0d` / PID `0x0092`, değiştirilebilir).
- Switch'in kafası karışmasın diye ADB/MTP gibi diğer USB işlevlerini geçici kapatabilir.
- **32 karakter sınırı:** Switch ekran klavyesine sığmayan satırlar otomatik parçalara bölünür.
- **Otomatik akış:** klavyeyi `A` ile aç → satırı yaz → `+ +` ile onayla → bekle → sonraki satır. Elle müdahale gerekmez.
- **Satır arası bekleme** ve **kumanda tuşu basılı tutma** süreleri ayarlanabilir.
- Onaylama, klavyeyi açma ve alt satıra inme adımları düzenlenebilir **şablonlar**; her biri tek tuşla test edilir.
- **Öğretme modu:** ayarlardaki kumanda tuşlarına basınca hem konsola gönderilir hem de şablona kaydedilir.
- Elle modda her adımda **bip + titreşim** ile “sıra sende” uyarısı.
- Kumanda test düğmeleri: A B X Y + − ↑ ↓ ← → L R ⌂.

### 8. Bağlantı ve test
- **HID Kur:** klavye (ve Nintendo modunda kumanda) gadget'ını kurar. ▶ OYNAT kurulu değilse bunu kendiliğinden yapar.
- **HID Kaldır:** telefonun orijinal USB ayarlarını (ADB/MTP, VID/PID) geri yükler.
- **Tek tuş testi:** Enter, Numpad Enter, Ctrl+Enter, Shift+Enter, Tab, Esc, oklar, Backspace, F1.

---

## 📲 Kurulum

1. [Releases](../../releases) sayfasından en son `UsbKlavye.apk` dosyasını indir ve kur.
2. Uygulamayı aç ve root iznini ver.
3. Telefonu hedef cihaza USB kablosuyla tak.
4. Ayarlar ⚙ → **HID Kur** (ya da doğrudan ▶ OYNAT).

**Switch 2 / Switch 1 için:** Ayarlar ⚙ → 🎮 Nintendo → **Nintendo modu**'nu aç → **HID Kur**. Switch'te yazı yazılacak yere gel, seçimi klavyeyi açan düğmenin üstünde bırak ve ▶ OYNAT'a bas.

APK debug anahtarıyla imzalıdır.

## ✅ Gereksinimler
- **Root** (su).
- Çekirdekte ConfigFS USB gadget ve HID işlevi (`CONFIG_USB_CONFIGFS_F_HID`). Çoğu modern root'lu çekirdekte bulunur.
- Android 5.0+ (API 21).
- Telefonla hedef cihaz arasında veri taşıyan bir USB kablosu (gerekirse OTG/C-C).

## 🛠️ Derleme (Gradle'sız)
Android SDK (build-tools 36, platform 36) ve JDK gerekir:
```sh
./build.sh      # çıktı: ../UsbKlavye.apk
```
`build.sh` sırasıyla `aapt2` → `javac` → `d8` → `zipalign` → `apksigner` çalıştırır; `debug.keystore` yoksa oluşturur.

## 🙏 Teşekkür
USB HID gadget yöntemi: [kelexine/hid-gadget-module](https://github.com/kelexine/hid-gadget-module).

## ⚠️ Uyarı
Uygulama USB gadget yapılandırmasını root ile değiştirir. Yalnızca kendi cihazlarında, sorumluluğu sana ait olarak kullan. Bir sorun olursa **HID Kaldır** telefonu normal USB moduna döndürür.
