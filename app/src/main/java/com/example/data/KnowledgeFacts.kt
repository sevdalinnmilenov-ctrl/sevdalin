package com.example.data

import com.example.model.BadgeItem
import com.example.model.FactCard
import com.example.model.UserStats
import java.util.Calendar

object KnowledgeFacts {

    val allFacts: List<FactCard> = listOf(
        FactCard(
            id = "fact_history_1",
            categoryId = "history",
            title = "Göbeklitepe'nin Şaşırtıcı Yaşı",
            shortSummary = "Şanlıurfa'daki T biçimli sütunlar, Mısır piramitlerinden yaklaşık 7.000 yıl önce inşa edildi.",
            fullStory = "Göbeklitepe, MÖ 9600 yılına tarihlenen ve avcı-toplayıcı toplulukların bir araya gelerek inşa ettiği bilinen en eski anıtsal yapı topluluğudur. Önceden tarım ve yerleşik hayatın anıtsal mimariyi doğurduğu düşünülürken, Göbeklitepe inanç ve toplanma ihtiyacının yerleşik yaşama geçişte öncü rol oynamış olabileceğini göstermiştir.",
            readTimeLabel = "1 dk okuma",
        ),
        FactCard(
            id = "fact_science_1",
            categoryId = "science",
            title = "Bal Hiç Bozulmaz",
            shortSummary = "Antik Mısır mezarlarında bulunan 3.000 yıllık bal hâlâ yenilebilir durumdadır.",
            fullStory = "Balın doğal asidik yapısı, çok düşük su oranı ve arıların eklediği hidrojen peroksit üreten enzimler sayesinde bakteri ve mantarlar içinde yaşayamaz. Hava almayan bir kapta saklandığında bal binlerce yıl boyunca bozulmadan kalabilir.",
            readTimeLabel = "1 dk okuma",
        ),
        FactCard(
            id = "fact_geography_1",
            categoryId = "geography",
            title = "Fransa'nın 12 Zaman Dilimi",
            shortSummary = "En fazla zaman dilimini kapsayan ülke Rusya değil, Fransa'dır.",
            fullStory = "Rusya tek parça kara kütlesinde 11 zaman dilimine yayılmış olsa da Fransa; Fransız Guyanası, Polinezya, Réunion ve Yeni Kaledonya gibi denizaşırı toprakları sayesinde toplam 12 farklı zaman diliminde güneşin doğuşuna tanıklık eder.",
            readTimeLabel = "1 dk okuma",
        ),
        FactCard(
            id = "fact_art_1",
            categoryId = "art",
            title = "Ayasofya'nın Akustik Mühendisliği",
            shortSummary = "Büyük kubbe altındaki mimari tasarım, tek bir fısıltıyı bile metrelerce öteye taşır.",
            fullStory = "537 yılında tamamlanan Ayasofya, pandantif kubbe sisteminin en görkemli örneklerinden biridir. İç mekândaki geniş mermer yüzeyler ve kavisli kubbe geometrisi doğal bir yankı dengesi oluşturarak akustik açıdan dönemin ötesinde bir başarı sergiler.",
            readTimeLabel = "2 dk okuma",
        ),
        FactCard(
            id = "fact_science_2",
            categoryId = "science",
            title = "Ağaçların Yeraltı İletişimi",
            shortSummary = "Ormanlardaki ağaçlar kökleri ve mantar ağları üzerinden besin ve sinyal paylaşır.",
            fullStory = "Mikorizal mantar ağları, ağaç köklerini birbirine bağlayan doğal bir iletişim hattı gibi çalışır. 'Wood Wide Web' olarak da adlandırılan bu ekosistemde yaşlı ağaçlar genç fidanlara karbon aktarabilir ve zararlı saldırılarına karşı kimyasal uyarılar iletebilir.",
            readTimeLabel = "2 dk okuma",
        ),
        FactCard(
            id = "fact_tech_1",
            categoryId = "tech",
            title = "İlk 'Bug' Gerçek Bir Böcekti",
            shortSummary = "Yazılım hatası anlamına gelen 'bug' terimi, bir rölede sıkışan güveyle ünlendi.",
            fullStory = "1947 yılında Harvard Mark II bilgisayarında yaşanan bir arıza incelendiğinde, mühendisler röle kontaklarının arasına sıkışmış gerçek bir güve buldu. Grace Hopper'ın ekibi böceği seyir defterine yapıştırıp 'İlk gerçek hata vakası' notunu düşerek bu terimi popülerleştirdi.",
            readTimeLabel = "1 dk okuma",
        ),
        FactCard(
            id = "fact_sports_1",
            categoryId = "sports",
            title = "Maraton Mesafesinin Kökeni",
            shortSummary = "42,195 km'lik standart mesafe, 1908 Londra Olimpiyatları'nın kraliyet rotasından gelir.",
            fullStory = "Antik Yunan'daki Maraton efsanesine dayanan yarış, ilk modern Olimpiyatlar'da yaklaşık 40 km koşuluyordu. 1908 Londra Oyunları'nda kraliyet ailesinin yarışı saray balkonundan izleyebilmesi için başlangıç noktası Windsor Kalesi'ne taşınınca mesafe 42,195 km oldu ve 1921'de kalıcı standart olarak kabul edildi.",
            readTimeLabel = "1 dk okuma",
        ),
        FactCard(
            id = "fact_history_2",
            categoryId = "history",
            title = "Piri Reis Haritasının Gizemi",
            shortSummary = "1513 tarihli bu ceylan derisi harita, Amerika kıtasını şaşırtıcı doğrulukla çizer.",
            fullStory = "Osmanlı denizcisi ve haritacısı Piri Reis, kendi çağındaki 20'ye yakın eski harita ve denizci anlatısını bir araya getirerek 1513'te meşhur dünya haritasını tamamladı. Bugün Topkapı Sarayı'nda korunan parça, erken dönem okyanus kartografyasının başyapıtıdır.",
            readTimeLabel = "2 dk okuma",
        ),
        FactCard(
            id = "fact_geography_2",
            categoryId = "geography",
            title = "İzlanda'da Neden Sivrisinek Yok?",
            shortSummary = "İzlanda'nın değişken donma-çözülme döngüsü sivrisinek larvalarının yaşamasına izin vermez.",
            fullStory = "Komşu İskandinav ülkelerinde ve Grönland'da sivrisinekler görülse de İzlanda'nın ani sıcaklık dalgalanmaları, ilkbahar ve sonbaharda göletlerin birden çok kez donup çözülmesine yol açar. Bu koşullar sivrisinek yaşam döngüsünü tamamen kırar.",
            readTimeLabel = "1 dk okuma",
        ),
        FactCard(
            id = "fact_art_2",
            categoryId = "art",
            title = "Mona Lisa'nın Kaşları",
            shortSummary = "Yüksek çözünürlüklü taramalar, Mona Lisa'nın orijinalinde kaş ve kirpiklerinin olduğunu kanıtladı.",
            fullStory = "Yüzyıllar içinde yapılan temizlik işlemleri ve boyanın doğal solması nedeniyle günümüzde kaşsız görünen Mona Lisa'nın yüzünde, 2007'deki multispektral taramalarda Leonardo da Vinci'nin ince fırça darbeleriyle eklediği kaş izleri tespit edildi.",
            readTimeLabel = "1 dk okuma",
        ),
        FactCard(
            id = "fact_tech_2",
            categoryId = "tech",
            title = "Ay'a Giden Bilgisayar ve Telefonun",
            shortSummary = "Apollo 11 rehberlik bilgisayarı, modern bir şarj adaptöründen daha az işlem gücüne sahipti.",
            fullStory = "1969'da astronotları Ay'a indiren Apollo Guidance Computer yalnızca yaklaşık 72 KB bellek ve 2 MHz işlem hızıyla çalışıyordu. Mühendislerin olağanüstü yazılım disiplini sayesinde bu mütevazı donanım tarihin en cesur yolculuğunu kusursuz yönetti.",
            readTimeLabel = "2 dk okuma",
        ),
        FactCard(
            id = "fact_science_3",
            categoryId = "science",
            title = "Dünya'nın En Büyük Canlısı",
            shortSummary = "En büyük canlı bir mavi balina değil, Oregon'daki dev bir bal mantarıdır.",
            fullStory = "ABD'nin Oregon eyaletindeki Malheur Ulusal Ormanı'nın toprak altında yayılan Armillaria ostoyae mantarı yaklaşık 9 kilometrekarelik bir alanı kaplar ve binlerce yaşında olduğu tahmin edilir.",
            readTimeLabel = "1 dk okuma",
        ),
        FactCard(
            id = "fact_sports_2",
            categoryId = "sports",
            title = "Olimpiyat Madalyaları Gümüştür",
            shortSummary = "1912'den beri dağıtılan altın madalyalar aslında %92,5 gümüşten üretilir.",
            fullStory = "Olimpiyat kurallarına göre 'altın' madalyanın saf gümüşten yapılması ve en az 6 gram saf altınla kaplanması gerekir. Saf altından yapılan son Olimpiyat madalyaları 1912 Stockholm Oyunları'nda verilmiştir.",
            readTimeLabel = "1 dk okuma",
        ),
        FactCard(
            id = "fact_history_3",
            categoryId = "history",
            title = "Kütüphane Kültürünün İlk Örneği",
            shortSummary = "Asur Kralı Asurbanipal, kil tabletleri konularına göre sınıflandıran ilk büyük kütüphaneyi kurdu.",
            fullStory = "MÖ 7. yüzyılda Ninova'da kurulan Asurbanipal Kütüphanesi'nde astronomiden edebiyata, hukuktan tıbba kadar on binlerce çivi yazılı kil tablet özenle kataloglanmıştı. Gılgamış Destanı'nın en kapsamlı versiyonu da burada bulundu.",
            readTimeLabel = "2 dk okuma",
        ),
        FactCard(
            id = "fact_geography_3",
            categoryId = "geography",
            title = "Kutup Çölü: Antarktika",
            shortSummary = "Dünyanın en büyük çölü Sahra değil, buzullarla kaplı Antarktika'dır.",
            fullStory = "Çöl tanımı sıcaklıkla değil, yıllık yağış miktarıyla yapılır. Antarktika kıtası yılda ortalama 200 mm'nin altında yağış aldığı için bilimsel olarak dünyanın en büyük ve en kurak çölü kabul edilir.",
            readTimeLabel = "1 dk okuma",
        ),
        FactCard(
            id = "fact_art_3",
            categoryId = "art",
            title = "Orkestraların 'La' Notalı Uyumu",
            shortSummary = "Senfoni orkestraları konsere başlamadan önce obuanın çaldığı 'La' notasına göre akort olur.",
            fullStory = "Obua, sıcaklık değişimlerinden en az etkilenen ve berrak, keskin tonuyla büyük salonun her yerinden rahatça duyulabilen üflemeli çalgıdır. Bu nedenle yüzlerce yıldır orkestraların ortak akort referansını verir.",
            readTimeLabel = "1 dk okuma",
        ),
        FactCard(
            id = "fact_tech_3",
            categoryId = "tech",
            title = "QWERTY Klavyenin Doğuşu",
            shortSummary = "Yaygın klavye dizilimi hız için değil, mekanik daktilo kollarının takılmasını önlemek için tasarlandı.",
            fullStory = "1870'lerde Christopher Latham Sholes, daktiloda sık yan yana gelen harflerin metal kollarını birbirinden uzaklaştırarak sıkışmayı azalttı. Dijital ekranlara geçmemize rağmen alışkanlık gücü sayesinde bu dizilim hâlâ standarttır.",
            readTimeLabel = "1 dk okuma",
        ),
        FactCard(
            id = "fact_sports_3",
            categoryId = "sports",
            title = "Satrançta Olasılık Evreni",
            shortSummary = "Standart bir satranç oyunundaki olası hamle sayısı gözlemlenebilir evrendeki atomlardan fazladır.",
            fullStory = "Matematikçi Claude Shannon'ın hesaplamasına göre ortalama bir satranç oyununda yaklaşık 10^120 farklı olasılık vardır. Bu sayı gözlemlenebilir evrendeki tahmini atom sayısı olan 10^80'den katbekat büyüktür.",
            readTimeLabel = "1 dk okuma",
        ),
    )

    fun factOfTheDay(): FactCard {
        val dayOfYear = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
        return allFacts[dayOfYear % allFacts.size]
    }

    fun computeBadges(stats: UserStats, bookmarkCount: Int): List<BadgeItem> = listOf(
        BadgeItem(
            id = "first_quiz",
            title = "İlk Adım",
            description = "İlk genel kültür testini tamamla.",
            unlocked = stats.totalQuizzes >= 1L,
        ),
        BadgeItem(
            id = "streak_3",
            title = "Üç Gün Seri",
            description = "Üst üste 3 gün bilgi keşfet.",
            unlocked = stats.streakDays >= 3L,
        ),
        BadgeItem(
            id = "xp_500",
            title = "Bilgi Kâşifi",
            description = "Toplam 500 XP'ye ulaş.",
            unlocked = stats.totalXp >= 500L,
        ),
        BadgeItem(
            id = "collector",
            title = "Koleksiyoncu",
            description = "En az 3 bilgi kartı kaydet.",
            unlocked = bookmarkCount >= 3,
        ),
        BadgeItem(
            id = "sharp_mind",
            title = "Keskin Zihin",
            description = "En az 20 soruda %80 başarı yakala.",
            unlocked = stats.totalAnswered >= 20L && stats.accuracyPercent >= 80,
        ),
        BadgeItem(
            id = "all_rounder",
            title = "Çok Yönlü",
            description = "En az 4 farklı kategoriden soru çöz.",
            unlocked = stats.categoryAnswered.count { it.value > 0L } >= 4,
        ),
    )
}
