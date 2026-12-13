# SumDonate – card donation box for Android

*[Magyar változat](README.hu.md)*

SumDonate turns an Android phone or tablet and a SumUp card reader into a donation box,
for example for church collections. Donors tap one of a few preset amounts (or enter their own),
pay by card or phone on the SumUp reader, and see a thank-you screen.

The app is built on the [SumUp Android Reader SDK](https://developer.sumup.com/terminal-payments/sdks/android-sdk/)
(`com.sumup:merchant-sdk`). Payments, receipts and reports are handled by SumUp; the app stores no card data.

## Features

- **Kiosk screen** – full screen, large amount buttons, optional "Other amount" keypad,
  optional header with your logo and name, optional "Choose an amount" prompt.
- **Thank-you / payment failed screen** – large text in the main language, the same text
  smaller in any number of additional languages.
- **23 languages** – the whole app can be switched to Hungarian, English, German, French, Italian,
  Spanish, Portuguese, Dutch, Polish, Czech, Slovak, Romanian, Croatian, Slovenian, Bulgarian,
  Greek, Ukrainian, Russian, Swedish, Danish, Finnish, Norwegian or Turkish.
- **Amounts in local format** – e.g. `1 000 Ft`, `€10`, `10 €`.
- **Unattended use** – the screen stays on and dims when idle, the SumUp login is requested
  again when it has expired, the card reader is kept connected, and warnings appear for low
  battery and missing internet.
- **Protected settings** – optionally behind an app PIN code or the phone's screen lock.

## What you need

### Shopping and registration checklist

| What | Where | Notes |
|---|---|---|
| Android phone or tablet | an old one is fine | Android 8.0 or later, Bluetooth, Wi-Fi or mobile data |
| Charger and a stand / holder | any shop | the kiosk keeps the screen on, so keep the phone on the charger |
| SumUp merchant account | [sumup.com](https://www.sumup.com) | free to register; payouts go to your organisation's bank account |
| SumUp card reader | SumUp online shop | tested with **SumUp Solo Lite** (Bluetooth). One-time purchase |
| SumUp Affiliate Key | [SumUp Dashboard → Developers](https://me.sumup.com/developers) | only if you build the app yourself (see below) |

There is no monthly fee for the app. SumUp charges a fee per card payment; see SumUp's pricing for your country.

### Step by step

1. **Register a SumUp merchant account.**
   Sign up on the SumUp website as your organisation (church, parish, association…).
   SumUp verifies the account (identity of the representative, organisation details, bank account for payouts);
   this can take a few days. Payments only work once the account is verified.
2. **Buy a SumUp card reader.**
   The app is tested and used with the **SumUp Solo Lite**. It connects to the phone over Bluetooth and accepts
   chip and contactless cards as well as phone/watch payments.
   Charge it fully before first use.
3. **Get the app.**
   - *Ready-made APK:* download it from this repository's **Releases** page. The Affiliate Key is already built in.
   - *Build it yourself:* create an Affiliate Key in the
     [SumUp Dashboard → Developers](https://me.sumup.com/developers) for the application ID
     `com.church.donationbox`, then follow *Building* below.
4. **Install the app on the phone.**
   Copy the APK to the phone and open it. Android asks once to allow installing apps from this source
   (e.g. the file manager or Drive) – allow it.
5. **First start.**
   Allow the permissions SumUp asks for (location, Bluetooth / nearby devices). Without them the card reader cannot be found.
6. **Log in and pair the reader.**
   In **Settings**, log in with your SumUp account, then open *Card reader settings* and pair the reader.
7. **Configure and start.** Set the amounts, languages and kiosk options (see *Setup*), then tap **Kiosk mode**.

Tips for unattended use:
- The app keeps the screen on in kiosk mode. If you enable *Switch the screen off when idle*, the phone's own
  screen timeout (Android settings → Display) decides how soon it then turns off.
- Keep the card reader charged; it sleeps after a while. The app reconnects it regularly
  (*Keep the card reader awake* in the settings).
- Protect the settings with a PIN code (*Security*), so donors cannot change the amounts or log out.

## Setup

1. Install the app and open **Settings**. Every change is saved immediately.
2. **SumUp account** – tap **Log in**.
3. **Card reader** – open *Card reader settings* and pair your SumUp reader.
4. **Donation amounts** – set the three amounts and their button colours.
5. **General** – choose the main language and any additional languages for the thank-you screen.
6. **Kiosk mode** – header, logo, prompt, "Other amount" button and its colour, dimming, screen off, previews.
7. **Security** – protect the settings with a PIN code or the phone's screen lock.
8. Go back and tap **Kiosk mode**.

### Leaving the kiosk

- Long press the **Back** button, or
- long press the **bottom edge** of the screen (on phones with gesture navigation).

If the settings are protected, the PIN code or screen lock is asked when opening them.
A forgotten PIN code can only be reset by clearing the app's data in the Android settings.

## Building

Before building, add the Affiliate Key to `local.properties` in the project root.
This file is ignored by git, so the key never ends up in the repository:

```
sumup.affiliateKey=YOUR-AFFILIATE-KEY
```

The project uses Gradle and Java. JDK 17 is recommended (newer JDKs do not work with this
Android Gradle Plugin version):

```
set JAVA_HOME=C:\Program Files\Java\jdk-17
gradlew assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/`.
Release builds are currently signed with the debug key – fine for your own devices, not for Google Play.

## Project structure

| File | Purpose |
|---|---|
| `MainActivity` | Start screen: login status, kiosk and settings buttons |
| `KioskActivity` | Donation screen, payment flow, feedback, warnings, dimming |
| `SettingsActivity` | All settings |
| `Languages`, `BaseActivity` | Main / additional languages, applying the app language |
| `AmountFormat` | Local currency formatting |
| `ButtonColors`, `ColorPickerDialog` | Button colours |
| `OtherAmountDialog` | Keypad for a custom amount |
| `Logo` | Storing the header logo |
| `SettingsLock` | PIN code / screen lock protection |
| `res/values-*/strings.xml` | Translations |

## License

Based on the SumUp Android SDK sample app. See [LICENSE](LICENSE).
