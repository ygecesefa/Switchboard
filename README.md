# USB Klavye

Root'lu bir Android telefonu **USB HID klavyeye** (ve isteğe bağlı olarak **Nintendo Switch kumandasına**) çeviren uygulama. Yapıştırdığın metni karşı cihaza satır satır, harf harf, insan gibi yazar.

Yöntem: [kelexine/hid-gadget-module](https://github.com/kelexine/hid-gadget-module) — Linux ConfigFS USB gadget üzerinden `/dev/hidg0`'a 8 baytlık boot-klavye raporu yazmak.

## Gereksinimler
- **Root** (su)
- Çekirdekte ConfigFS USB gadget + `f_hid` desteği (`CONFIG_USB_CONFIGFS_F_HID`)
- Android 5.0+ (API 21)

## Özellikler
- **Metin modu:** metni satır satır yazar; Türkçe Q ve US klavye düzeni (ölü tuşlar dahil).
- **İnsan gibi hız:** varsayılan "Normal insan" profili; hazır profiller (çok yavaş → hızlı) veya elle ayar; tuş arası/basılı tutma rastgele, kelime sonu ve rastgele molalar.
- **Ducky Script:** `STRING`, `STRINGLN`, `DELAY`, `DEFAULTDELAY`, `REPEAT`, tuş kombinasyonları (`CTRL ALT DEL` …) ve kumanda için ek `PAD` komutu. Metni Ducky'ye çevirme.
- **Nintendo Switch modu:** klavye + HORI uyumlu kumanda (VID `0x0f0d` / PID `0x0092`). Switch ekran klavyesinin 32 karakter sınırı için satırları parçalara böler; her girişten sonra `+ +` ile onaylar ve `A` ile klavyeyi tekrar açar (ayarlanabilir şablonlar).
- Kaldığı satırı hatırlar, duraklat/durdur, txt dosyası açma ve paylaşım ile metin alma.
- **HID Kaldır** ile telefonun normal USB moduna (ADB/MTP) döner.

## Kurulum
[Releases](../../releases) sayfasından `UsbKlavye.apk` dosyasını indirip kur. Uygulama debug anahtarıyla imzalıdır.

## Derleme (Gradle'sız)
Android SDK (build-tools 36, platform 36) ve JDK gerekir:
```sh
./build.sh      # çıktı: ../UsbKlavye.apk
```
`build.sh`, `aapt2` → `javac` → `d8` → `zipalign` → `apksigner` adımlarını çalıştırır; `debug.keystore` yoksa oluşturur.

## Uyarı
Uygulama USB gadget yapılandırmasını root ile değiştirir. Kendi cihazlarında ve sorumluluğu sana ait olarak kullan.
