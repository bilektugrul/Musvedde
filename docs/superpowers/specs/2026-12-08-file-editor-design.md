# Dosya düzenleyici — tasarım

Tarih: 2026-12-08 · Durum: onay bekliyor

## Amaç

Müsvedde, `.txt`, `.json`, `.js`, `.ts` gibi düz metin dosyalarını açıp düzenleyebilsin ve değişiklikleri dosyanın kendisine kaydedebilsin. İstenirse içerik not olarak da saklanabilsin.

Kullanım amacı: config dosyalarını telefonda hızlıca incelemek ve düzeltmek. Sade düzenleme yeterli.

Müsvedde bu dosyalar için sistemde "Birlikte aç" ve "Düzenle" listelerinde görünmeli.

**Hedef dışı:**
- satır numarası
- sözdizimi renklendirme
- dosya içinde arama
- son açılan dosyalar listesi
- ikili (binary) dosyalar

**Başarısızlık sayılır:**
- yarım kalmış bir düzenlemenin kendiliğinden dosyaya yazılması
- dosyanın satır sonlarının ya da kodlamasının fark edilmeden bozulması
- açılan dosyaların notların arasına kendiliğinden karışması

## Yaklaşımlar

- **A) Ayrı, hafif dosya düzenleyici ekranı (seçilen).** Kendi ekranı, tek metin alanı, açık Kaydet. Not editörüne dokunmaz.
- **B) Not editörünü dosya moduyla kullanmak.** Görünüm aynı kalırdı. Ama o editör yazdıkça veritabanına kaydediyor, geçmiş, etiket, renk ve kilitle iç içe. Her yere koşul girer ve notları bozma riski doğar.
- **C) Dosyayı nota çevirip açmak.** Her açılan dosya notlara karışırdı. "Hızlıca bakıp düzeltmek" amacına ters.

## Tasarım

### Sisteme kayıt

Yeni bir `FileEditorActivity` dışarıya açık olacak:
- Eylemler: `ACTION_VIEW` ve `ACTION_EDIT`.
- Şema: sadece `content://`. Modern Android `file://` paylaşımını zaten engelliyor.
- Türler: `text/*`, `application/json`, `application/javascript`, `application/x-javascript`, `application/typescript`, `application/x-typescript`, `application/xml`, `application/yaml`, `application/x-yaml`, `application/toml`, `application/x-sh`.

Ayrı activity olduğu için dosya yöneticisinden açılan dosya kendi görevinde (task) açılır ve geri tuşu dosya yöneticisine döner. *(Benim kararım.)*

Android `.ts` uzantısını çoğunlukla video (`video/mp2t`) olarak bildiriyor. Bu yüzden Müsvedde o türe kaydedilmeyecek, yoksa her videoda listede çıkar. `.ts` ve türü belirsiz diğer dosyalar iki yoldan açılabilir:
- uygulama içindeki **Dosya aç** ile (çekmecede yeni bir öğe, sistem dosya seçicisini açar)
- dosya yöneticisinin "Birlikte aç › Diğer" yolu

### Ekran

- **Üst çubuk:** geri, dosya adı, kaydedilmemiş değişiklik göstergesi (dosya adının yanında nokta).
- **Üst çubuk eylemleri:** Geri al / Yinele *(benim kararım: config düzeltirken işe yarar ve metin alanı bunu zaten destekliyor)*, Kaydet.
- **Menü:** Farklı kaydet, Notlara kaydet, Paylaş, Eşit genişlikli yazı tipi (aç/kapa).
- **Gövde:** tek, düz bir metin alanı. Yazı boyutu ve satır aralığı not editörünün ayarlarından gelir.

Eşit genişlikli yazı tipi `.txt` dışındaki dosyalarda varsayılan olarak açık başlar. Seçim sadece o oturum için geçerli. *(Benim kararım.)*

```
┌──────────────────────────────────┐
│ ←  config.json •      ↶ ↷  💾  ⋮ │
├──────────────────────────────────┤
│ {                                │
│   "port": 8080,                  │
│   "debug": false                 │
│ }                                │
└──────────────────────────────────┘
```

### Kaydetme

- **Kaydet:** Sadece Kaydet'e basınca dosyaya yazılır. Yazarken otomatik kayıt yok.
- **Geri çıkış:** Kaydedilmemiş değişiklik varken çıkılırsa "Değişiklikler kaydedilsin mi?" sorulur. Seçenekler: Kaydet, Kaydetme, Vazgeç.
- **Yazma izni yoksa:**
  - Durum: dosyayı açan uygulama sadece okuma izni verdi ya da yazma başarısız oldu.
  - Kaydet **Farklı kaydet**'e döner: sistem "dosya oluştur" seçicisi açılır, önerilen ad aynı dosya adıdır.
  - Ekranda kısa bir not çıkar: "Bu dosyaya yazma izni yok."
- **Notlara kaydet:**
  - Yeni bir not oluşturur. Başlık dosya adı, gövde o anki metindir.
  - "Not olarak kaydedildi" mesajında "Aç" eylemi bulunur.
  - Dosyanın kendisine dokunmaz.
- **Paylaş:** Metni düz metin olarak paylaşır.

### Okuma ve yazma kuralları

- **Kodlama:** UTF-8. Dosyada BOM varsa korunur.
- **Geçersiz içerik:** Dosya geçerli UTF-8 değilse (ikili dosya ya da başka kodlama) açılmaz. "Bu dosya düz metin olarak açılamıyor" mesajı gösterilir.
- **Satır sonları:** Dosyada CRLF varsa düzenleme LF ile yapılır, kaydederken CRLF'e geri çevrilir. Dosyanın sonunda satır sonu olup olmadığı korunur.
- **Boyut sınırı:** 2 MB *(benim kararım: üstünde metin alanı yavaşlar)*. Büyük dosyalarda "Dosya çok büyük" mesajı gösterilir.
- **Yazma yöntemi:** `openOutputStream(uri, "wt")` ile dosyanın üzerine yazılır. Hata olursa dosyanın eski hâli bozulmadan kalacak şekilde hata gösterilir.

### Sınama

- **Robolectric testleri, okuma/yazma katmanı için:**
  - UTF-8 ve BOM
  - CRLF'in korunması
  - sondaki satır sonunun korunması
  - geçersiz UTF-8'in reddedilmesi
  - boyut sınırı
- **ViewModel testleri:**
  - kaydedilmemiş değişiklik durumu
  - izin yokken Farklı kaydet'e dönülmesi
  - Notlara kaydet'in doğru notu oluşturması
- **Telefonda elle doğrulama (cihaz bağlı):**
  - dosya yöneticisinden `.txt` ve `.json` açma ve kaydetme
  - Dosya aç ile `.ts` açma
  - izin olmayan bir dosyada Farklı kaydet

## Uygulayıcıya kalanlar

- Dosya okuma/yazma katmanının sınıf adları ve dosya yerleşimi.
- Mevcut çeviri dosyalarına eklenecek TR/EN metinlerin tam ifadeleri.
