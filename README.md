# KedyPlugin (Spigot 1.21.11)

`/kedy` komutunu kullandığında **sarı renk geçişli** bloklardan (`BlockDisplay`) oluşan, **oyuncudan 4 kat büyük** (~7.2 blok boyunda) ve etrafında **cilveli hareketler** yapan bir dev kedi çağırır.

## GitHub ile Otomatik `.jar` Derleme
Bilgisayarına Java veya Maven kurmana gerek yok:
1. GitHub'da yeni bir repo oluştur ve bu klasörün içindeki tüm dosyaları (`.github` klasörü dahil) yükle.
2. Repo sayfasında üstteki **Actions** sekmesine gir.
3. **Build KedyPlugin** işleminin yeşil tik olmasını bekle, üzerine tıkla ve alttaki **Artifacts** kısmından `KedyPlugin-1.21.11` dosyasını indir.
4. İçinden çıkan `KedyPlugin-1.0.0.jar` dosyasını sunucunun `plugins/` klasörüne at ve sunucuyu yeniden başlat.

*(İstersen `v1.0.0` gibi bir tag push ettiğinde GitHub otomatik olarak **Releases** kısmına da `.jar` ekler.)*

## Komutlar
- `/kedy` — Kediyi açar / kapatır (çağırır veya gönderir).
- `/kedy gel` — Kediyi çağırır.
- `/kedy git` — Kediyi gönderir.
- `/kedy reload` — `config.yml` ayarlarını yeniler (`kedy.reload`).

## Yerel Derleme (İsteğe Bağlı)
Bilgisayarında **Java 21** ve **Maven** kuruluysa:
```bash
mvn clean package
```
Çıktı: `target/KedyPlugin-1.0.0.jar`
