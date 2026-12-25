# Kaptan Bildirim

Termux ve yerel otomasyon betikleri için sıfır arka plan servisi kullanan Android bildirim yardımcı uygulaması (`minSdk 26`, `targetSdk 36`).

## Desteklenen Stiller (`--es style`)
- `bigtext`: Kapalı önizleme + genişletilebilir çok satırlı metin
- `inbox`: Satır satır liste görünümü
- `messaging`: Mesajlaşma tarzı konuşma kartı (API 28+ `MessagingStyle`, eskisinde `BigTextStyle`)
- `bigtext` + `--ei progress` / `--ei progress_max`: İlerleme çubuğu

## Örnek Broadcast Komutu
```bash
am broadcast \
  -n com.emre.kaptanbildirim/.NotifyReceiver \
  -a com.emre.kaptanbildirim.NOTIFY \
  -f 0x01000000 \
  --es id "ornek_1" \
  --es style "bigtext" \
  --es channel "koc" \
  --es title "Örnek Başlık" \
  --es preview "Kapalı önizleme metni..." \
  --es body "Satır 1\nSatır 2\nSatır 3" \
  --ei snooze_min 15
```

## Desteklenen Buton Aksiyonları
`tel:<num>`, `http(s)://...`, `geo:...`, `snooze:<dk>`, `copy:<metin>`, `cancel`, `termux:<komut>`
