# SumDonate – kártyás persely Androidra

*[English version](README.md)*

A SumDonate egy androidos telefonból vagy tabletből és egy SumUp kártyaolvasóból adománygyűjtő
perselyt csinál, például templomi gyűjtéshez. Az adakozó kiválaszt egy előre beállított összeget
(vagy megad egy sajátot), kártyával vagy telefonnal fizet a SumUp olvasón, és egy köszönő képernyőt lát.

Az app a [SumUp Android Reader SDK](https://developer.sumup.com/terminal-payments/sdks/android-sdk/)-ra
(`com.sumup:merchant-sdk`) épül. A fizetést, a nyugtákat és a kimutatásokat a SumUp kezeli;
az app nem tárol kártyaadatot.

## Funkciók

- **Kiosk képernyő** – teljes képernyő, nagy összeg-gombok, kikapcsolható „Egyéb összeg”
  számbillentyűzet, kikapcsolható fejléc logóval és névvel, kikapcsolható „Válasszon összeget” felirat.
- **Köszönő / sikertelen fizetés képernyő** – nagy szöveg a fő nyelven, alatta kisebben
  tetszőleges számú további nyelven.
- **23 nyelv** – a teljes felület átállítható magyar, angol, német, francia, olasz, spanyol,
  portugál, holland, lengyel, cseh, szlovák, román, horvát, szlovén, bolgár, görög, ukrán, orosz,
  svéd, dán, finn, norvég vagy török nyelvre.
- **Helyi összegformátum** – pl. `1 000 Ft`, `€10`, `10 €`.
- **Felügyelet nélküli működés** – a képernyő ébren marad és tétlenségnél elhalványul, lejárt
  SumUp belépésnél újra bejelentkezést kér, a kártyaolvasót kapcsolatban tartja, és figyelmeztet
  alacsony töltöttségre és hiányzó internetre.
- **Védett beállítások** – igény szerint PIN kóddal vagy a telefon képernyőzárával.

## Mi kell hozzá?

### Beszerzési és regisztrációs lista

| Mi | Hol | Megjegyzés |
|---|---|---|
| Androidos telefon vagy tablet | egy régi is megfelel | Android 8.0 vagy újabb, Bluetooth, Wi-Fi vagy mobilnet |
| Töltő és telefontartó / állvány | bármely boltban | a kiosk ébren tartja a képernyőt, ezért a telefon legyen töltőn |
| SumUp kereskedői fiók | [sumup.com](https://www.sumup.com) | a regisztráció ingyenes; a kifizetés a szervezet bankszámlájára érkezik |
| SumUp kártyaolvasó | SumUp webshop | **SumUp Solo Lite**-tal tesztelve (Bluetooth). Egyszeri vásárlás |
| SumUp Partner kulcs (Affiliate Key) | [SumUp Dashboard → Developers](https://me.sumup.com/developers) | csak ha saját maga fordítja az appot (lásd lent) |

Az appnak nincs havidíja. A SumUp minden kártyás fizetés után díjat számol fel; ezt a SumUp adott országra
vonatkozó díjszabása tartalmazza.

### Lépésről lépésre

1. **SumUp kereskedői fiók regisztrálása.**
   Regisztráljon a SumUp weboldalán a szervezet (gyülekezet, plébánia, egyesület…) nevében.
   A SumUp ellenőrzi a fiókot (a képviselő személyazonossága, a szervezet adatai, a kifizetési bankszámla);
   ez néhány napig is eltarthat. Fizetni csak az ellenőrzött fiókkal lehet.
2. **SumUp kártyaolvasó vásárlása.**
   Az appot **SumUp Solo Lite** olvasóval teszteltük és használjuk. Bluetooth-on kapcsolódik a telefonhoz,
   és elfogad chipes és érintéses kártyát, valamint
   telefonos/órás fizetést. Első használat előtt töltse fel teljesen.
3. **Az app beszerzése.**
   - *Kész APK:* töltse le a tároló **Releases** oldaláról. A Partner kulcs már benne van.
   - *Saját fordítás:* hozzon létre Partner kulcsot a
     [SumUp Dashboard → Developers](https://me.sumup.com/developers) oldalon a `com.church.donationbox`
     alkalmazásazonosítóhoz, majd kövesse a lenti *Fordítás* részt.
4. **Az app telepítése a telefonra.**
   Másolja az APK-t a telefonra, és nyissa meg. Az Android egyszer engedélyt kér az ebből a forrásból
   (pl. fájlkezelő, Drive) történő telepítéshez – engedélyezze.
5. **Első indítás.**
   Engedélyezze a SumUp által kért jogosultságokat (helymeghatározás, Bluetooth / közeli eszközök).
   Ezek nélkül az app nem találja meg a kártyaolvasót.
6. **Bejelentkezés és az olvasó párosítása.**
   A **Beállítások**ban jelentkezzen be a SumUp fiókjával, majd a *Kártyaolvasó beállítások* alatt párosítsa az olvasót.
7. **Beállítás és indítás.** Állítsa be az összegeket, a nyelveket és a kiosk opciókat (lásd *Beállítás*),
   majd koppintson a **Kirakat mód** gombra.

Tippek felügyelet nélküli használathoz:
- Kiosk módban az app ébren tartja a képernyőt. Ha bekapcsolja a *Képernyő kikapcsolása tétlenségnél*
  opciót, utána a telefon saját képernyő-időkorlátja (Android beállítások → Kijelző) dönti el, mikor kapcsol ki.
- Tartsa feltöltve a kártyaolvasót; egy idő után alvó módba megy. Az app rendszeresen újracsatlakoztatja
  (*Kártyaolvasó ébrentartása* a beállításokban).
- Védje a beállításokat PIN kóddal (*Biztonság*), hogy az adakozók ne tudják átírni az összegeket vagy kijelentkezni.

## Beállítás

1. Telepítse az appot, és nyissa meg a **Beállítások**at. Minden változtatás azonnal mentődik.
2. **SumUp fiók** – koppintson a **Bejelentkezés** gombra.
3. **Kártyaolvasó** – a *Kártyaolvasó beállítások* alatt párosítsa a SumUp olvasót.
4. **Adomány összegek** – állítsa be a három összeget és a gombok színét.
5. **Általános** – válassza ki a fő nyelvet és a köszönő képernyő további nyelveit.
6. **Kirakat mód** – fejléc, logó, felirat, „Egyéb összeg” gomb és színe, halványítás, képernyő kikapcsolás, előnézetek.
7. **Biztonság** – védje a beállításokat PIN kóddal vagy a telefon képernyőzárával.
8. Lépjen vissza, és koppintson a **Kirakat mód** gombra.

### Kilépés a kioskból

- Nyomja hosszan a **Vissza** gombot, vagy
- nyomja hosszan a képernyő **alsó szélét** (kézmozdulatos navigációjú telefonokon).

Ha a beállítások védettek, megnyitásukkor az app kéri a PIN kódot vagy a képernyőzárat.
Elfelejtett PIN kódot csak az app adatainak törlésével lehet visszaállítani (Android beállítások).

## Fordítás

Fordítás előtt írja be a Partner kulcsot a projekt gyökerében lévő `local.properties` fájlba.
Ezt a fájlt a git figyelmen kívül hagyja, így a kulcs sosem kerül a tárolóba:

```
sumup.affiliateKey=AZ-ÖN-PARTNER-KULCSA
```

A projekt Gradle-t és Javát használ. JDK 17 ajánlott (újabb JDK-val ez az Android Gradle Plugin
verzió nem működik):

```
set JAVA_HOME=C:\Program Files\Java\jdk-17
gradlew assembleDebug
```

A debug APK az `app/build/outputs/apk/debug/` mappába kerül.
A release build jelenleg a debug kulccsal van aláírva – saját eszközre telepíthető, Google Playre nem.

## Licenc

A SumUp Android SDK mintaappja alapján. Lásd: [LICENSE](LICENSE).
