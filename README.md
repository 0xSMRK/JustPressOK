<img src="docs/images/logo.svg" alt="" width="96">

# JustPressOK

A TV home screen for people who just want to watch TV: a few big tiles, press OK, the picture is there.

Made for older people and anyone who finds streaming sticks confusing. A helper sets it up once, the viewer never sees a menu.

![Modern look with four tiles over a photo of a coast](docs/images/modern.png)
![Classic look with four very large tiles](docs/images/classic.png)

**Status: early version, for helpers who are comfortable with a command line or with an AI assistant.** The Home button needs a one-time setup from a computer, see below. See [what has been tested](#what-has-been-tested) and on which device.

## What it does

- Shows one to six big tiles: installed apps, live streams by address (HLS) or web pages.
- Starts live streams directly in full screen and reconnects by itself after an outage.
- Brings the tiles back when Home is pressed and after the TV stick restarts.
- Two looks: Classic with very large tiles, Modern with a calm grid. Optional background photos.
- High contrast, large text, labels for screen readers.
- English, German and Spanish.
- Logos for streams and web pages, picked by the helper from Wikipedia.
- No ads, no tracking, no account. Your tiles stay on the device. Only a search for a logo sends the name of that tile to Wikipedia, see below.

It comes without any channels and does not replace a subscription.

It does not run on newer Fire TV models with Vega OS. They do not support Android apps.

## What has been tested

Version 0.1.2, as of 31 December 2026:

| | Fire TV Stick 4K Plus, Fire OS 8.1.8.0 (Android 11) | Android TV emulator, Android 7.1 (base of Fire OS 6) |
|---|---|---|
| Update with `adb install -r`, tiles stay | Yes | Not tested |
| Tiles for installed apps | Yes | Earlier build |
| Live streams (HLS, 720p) | Yes | Not tested |
| Web pages | Earlier build, one page | Not tested |
| Both looks | Earlier build | Earlier build |
| All background photos | Earlier build | Earlier build |
| Logo search | Earlier build | Earlier build |
| Home button brings the tiles back | Yes | Not possible, no Amazon home screen |
| Tiles appear after a restart | Earlier build | Not tested |
| Home button after two days of standby | Earlier build | Not tested |
| Setup in German | Earlier build | Not tested |
| Setup in Spanish | Not tested | Earlier build |
| Setup in English | Not tested | Not tested |
| Sound | Not tested | Not tested |
| Screen readers | Not tested | Not tested |

"Earlier build" means version 0.1.0 or 0.1.1, or a development build from the days before. No other Fire TV models have been tested.

If you try another device, please open an [issue](https://github.com/0xSMRK/JustPressOK/issues) with the model, the Fire OS version and what worked.

## Installing with an AI assistant

Not comfortable with a command line? An AI assistant that can run commands on your computer, for example Claude Code, can guide you. You need a computer in the same network as the TV stick, and you press the buttons on the TV yourself. Copy this to the assistant:

> Help me install JustPressOK on my Fire TV. Follow the guide at https://github.com/0xSMRK/JustPressOK/blob/main/AI-SETUP.md and explain every step in simple words.

An assistant can make mistakes, and during the setup it has far-reaching control over the TV stick. Read what it wants to do before you agree, never give it passwords, and switch ADB debugging off at the end.

## Installing by hand

You need a computer with [adb](https://developer.android.com/tools/releases/platform-tools) in the same network as the TV stick.

1. On the Fire TV, open Settings, My Fire TV, About, and press OK on the name of the device seven times. This unlocks the developer options.
2. In My Fire TV, Developer options, switch on ADB debugging.
3. Download the APK from the [releases](https://github.com/0xSMRK/JustPressOK/releases). Find the IP address of the stick under My Fire TV, About, Network. Then run:

   ```
   adb connect <ip address of the stick>
   adb install justpressok-0.1.2.apk
   ```

   Confirm the question on the TV.
4. Open JustPressOK from the list of apps and set up the tiles.
5. Switch on the Home button, see the next section.
6. Switch ADB debugging off again.

To update, run `adb install -r` with the new APK. Your tiles stay.

## Home button

Fire OS always sends the Home button to the Amazon home screen. JustPressOK has an accessibility service that notices this and shows your tiles instead. Fire OS offers no menu to switch it on, so it takes these commands, once.

They replace all other enabled accessibility services. Check first whether there are any:

```
adb shell settings get secure enabled_accessibility_services
```

If the answer is `null` or empty, continue:

```
adb shell settings put secure enabled_accessibility_services justpressok.tv/justpressok.tv.HomeButtonService
adb shell settings put secure accessibility_enabled 1
```

The service only learns which app is in front. It cannot read the screen and stores nothing.

To switch it off, run `adb shell settings delete secure enabled_accessibility_services`, or uninstall the app.

## Setting up tiles

The setup opens on first start. To open it again, press this on the home screen:
up, up, down, down, left, right, left, right.

There you also find the device settings and, for ten minutes, the Amazon home screen, for example to install apps.

### Live streams

Enter the address of a stream (https, ending in `.m3u8`).
Only use streams you are allowed to watch, and check the terms of the broadcaster.

### Web pages

For broadcasters whose stream only runs on their own page. The helper opens the tile once and answers the cookie question.
Not every page works on a TV, so try it before you hand the stick over.
Only use pages you trust: a page can lead to other https pages, and the app does not show the address.

### Logos

Optional, for streams and web pages: in the setup, choose the tile and then "Logo". The app searches for the name of the tile and the helper picks a picture. If nothing fits, renaming the tile may help.

Wikipedia is only contacted while this search is open. It receives the name of the tile and, as with any web request, the IP address of the device and the name and version of this app. The pictures come from Wikipedia's picture server. The picked one is stored on the device, showing it later needs no network.

The app comes without any logos. Logos belong to their owners and are often trademarks.

## Building

You need JDK 17 and the Android SDK (platform 36).

```
./gradlew testDebugUnitTest lintDebug assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

A build of your own has a different signature than the release. Android does not install one over the other, you have to uninstall first and set up the tiles again.

## License

[GPL-3.0](LICENSE). The background photos are CC0, see [PHOTOS.md](PHOTOS.md).

This is a private project. It is not connected to or endorsed by Amazon, Wikipedia or any broadcaster. All names and trademarks belong to their owners.
