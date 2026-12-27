# Easy Phone

An Android home screen for grandparents. It shows only what they use, in big pictures.

| Page | What is on it |
|---|---|
| **Call** | Phone, WhatsApp, Messenger and Contacts in a 2×2 grid. The first three open big photos of people. The lower two can be swapped for any app in Family settings. |
| **Videos** | Only the YouTube links you add, six to a page. |
| **Settings** | Brightness, sound, Wi-Fi, flashlight, "Ring loudly" and a Help button that calls one chosen person. |

Swiping up on the Call page, or from the tabs on the others, opens all apps.

It is an ordinary app that acts as the home screen. The original one stays installed. Needs Android 8 or newer.

## Set up the phone

1. Install the APK and open **Easy Phone**.
2. Go to **Settings → Family settings** and choose a PIN.
3. Work through **Phone setup**: calls and contacts, brightness, home screen, one-tap WhatsApp calls.
4. If Android calls the WhatsApp step a restricted setting: open Easy Phone's App info, tap the three dots, choose **Allow restricted settings**, and try again.
5. Add people and YouTube links.
6. In Android settings, use the 3-button navigation bar. With two SIMs, also choose a default SIM for calls.

To leave: **Family settings → Use as home screen**, then pick the original one.

## Known limits

- **Messenger** has no public way to start a call, so the app opens that person's chat and they tap the call icon.
- **WhatsApp** 2.26 stopped letting other apps start calls. Easy Phone opens the chat, and an accessibility service presses the call button. Android limits that service to WhatsApp, and it acts only for a few seconds after someone taps Call. A WhatsApp redesign could break it; **Family settings → Last WhatsApp call** then shows what it saw.
- **Wi-Fi** opens Android's own switch, because Android 10 and later block apps from changing it.
- Incoming call screens belong to the phone, WhatsApp and Messenger.
- Videos stop when the screen turns off, and YouTube may show ads.

## Privacy

Names, numbers, photos and links are stored on the phone, not in this repository. The app has no server. It contacts YouTube for videos, titles and thumbnails. The WhatsApp helper reads the screen only to find the call button, and sends nothing.

## Building

GitHub Actions tests and builds the app on every push to `main`. Download `easy-phone-apk` from the run's page.

Updates install over the old version only if both are signed with the same key. Add it as two repository secrets, and never commit it:

- `KEYSTORE_BASE64`: the key file, base64-encoded (alias `easyphone`)
- `KEYSTORE_PASSWORD`

Without them, each build gets a throwaway key and needs a fresh install, which erases the people and links.

`fakechat` is a blank stand-in for WhatsApp, used only on the test emulator. Do not install it on a phone.

Local build: JDK 17, Android SDK 34, Gradle 8.9, then `gradle assembleRelease`.
