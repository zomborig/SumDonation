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

## Requirements

- Android 8.0 (API 26) or later, with internet access
- A SumUp merchant account and a SumUp card reader (Air, Solo, …)
- A SumUp **Affiliate Key** for the application ID `com.church.donationbox`,
  from the [SumUp Dashboard](https://me.sumup.com/developers). It is built into the app (see *Building*).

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
