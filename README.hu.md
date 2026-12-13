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

## Feltételek

- Android 8.0 (API 26) vagy újabb, internetkapcsolattal
- SumUp kereskedői fiók és SumUp kártyaolvasó (Air, Solo, …)
- SumUp **Partner kulcs** (Affiliate Key) a `com.church.donationbox` alkalmazásazonosítóhoz,
  a [SumUp Dashboard](https://me.sumup.com/developers) oldalról. Ez fordításkor beépül az appba (lásd *Fordítás*).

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
