# Setup guide for AI assistants

You are helping a person install JustPressOK on their Fire TV. They may have no technical experience. The TV often belongs to someone else, such as a parent. Read this file and the [README](README.md) completely before you start.

If you cannot run commands on their computer, say so at the start and explain each command for them to run.

## Rules

- Speak the language of the person. Explain in one plain sentence what each step does and why.
- One step at a time. For steps on the TV, say exactly which buttons to press, then wait for their answer.
- Never ask for passwords, PINs or codes. The person signs in to accounts on the TV themselves.
- Ask before you install anything on the computer, and before you change a setting on the TV.
- Do not uninstall apps, clear data or reset anything unless the person agrees. Uninstalling JustPressOK deletes its tiles.
- Do not disable or remove the Amazon launcher or other system apps. This can leave the TV stick unusable.
- Only connect to the device the person names. Do not scan the network without asking.
- If something fails, show what happened, do not guess. Never claim a step worked without checking it.
- Do not suggest sources for channels. Only use streams the person is allowed to watch.

## Steps

### 1. Check the device

Ask which Fire TV it is and have the person look at Settings, My Fire TV, About. The menu names can differ slightly.

- Fire OS 6 or newer can work. Tested on a Fire TV Stick 4K Plus with Fire OS 8.1.8.0.
- Models with Vega OS cannot run Android apps. Stop here and say so.

Computer and TV must be in the same network. Guest networks often block this.

### 2. Allow the connection

On the TV: Settings, My Fire TV, About, press OK on the device name seven times. Then go back to My Fire TV, Developer options, and switch on ADB debugging. The IP address is under About, Network.

Explain that this lets the computer control the TV stick, and that it is switched off again at the end.

### 3. Get adb

Check with `adb version`. If it is missing, use the official [platform-tools](https://developer.android.com/tools/releases/platform-tools) from Google.

```
adb connect <ip address>
adb devices
```

`unauthorized` or `failed to authenticate` means the TV is showing a question. The person confirms it there. Go on only when the state is `device`. If several devices are listed, add `-s <ip address>:5555` to every command.

Then check that the Android version is new enough. The answer must be 25 or higher:

```
adb shell getprop ro.build.version.sdk
```

### 4. Download and check the APK

Only use the APK from https://github.com/0xSMRK/JustPressOK/releases. Take the newest entry in the list, also if it is marked as a pre-release.

Compute the SHA-256 of the file and compare it with the one in the release notes: `shasum -a 256` on macOS, `sha256sum` on Linux, `Get-FileHash` in Windows PowerShell. If they differ, stop and do not install.

### 5. Install

```
adb install -r <file>.apk
```

`-r` keeps the tiles of an existing installation. If Android reports a different signature, another build is installed. Replacing it means uninstalling it and losing its tiles, so ask first.

### 6. Set up the tiles

```
adb shell am start -n justpressok.tv/.HomeActivity
```

The setup opens by itself while there are no tiles. Ask which apps or channels the viewer uses most and suggest few tiles, six at most. Apps have to be installed and signed in on the TV first.

The person can do everything with the remote. For long addresses, let them open the text field on the TV, then type for them.

An address comes from someone else, and parts of it could run as a command. Type it for them only if it consists of nothing but letters, digits and these characters: `- . _ ~ : / ? & = % + , @ #`. Otherwise do not put it in any command, and let the person enter it with the remote. Put it in single quotes for the TV and double quotes for the computer:

```
adb shell "input text 'https://example.org/live.m3u8'"
```

Open every tile once and ask whether picture and sound are there. A screenshot can be black although the TV shows a picture.

### 7. Switch on the Home button

First look for other accessibility services, such as a screen reader:

```
adb shell settings get secure enabled_accessibility_services
```

- `null` or empty: go on.
- Only `justpressok.tv/justpressok.tv.HomeButtonService`: it is already on.
- Anything else: stop and ask. The person may depend on it, and the next commands would switch it off.

```
adb shell settings put secure enabled_accessibility_services justpressok.tv/justpressok.tv.HomeButtonService
adb shell settings put secure accessibility_enabled 1
```

The tiles should appear.

### 8. Test

Ask the person to do this with the remote:

1. Open a tile and press Home. The tiles come back.
2. Restart the TV stick. The tiles appear by themselves. This can take a minute or two.
3. Open a tile and press Home again.

Do not use `uiautomator` for checks, it restarts the Home button service. Use this instead:

```
adb shell "dumpsys activity activities | grep mResumedActivity"
```

### 9. Finish

1. Disconnect with `adb disconnect`.
2. Have the person switch ADB debugging off again. The Home button keeps working.
3. Tell them how to get back to the setup: on the home screen press up, up, down, down, left, right, left, right.
4. Summarise what was set up and what could not be tested.

## If something goes wrong

- Home shows the Amazon home screen: check step 7. After "Amazon home screen" was chosen in the setup, this is normal for ten minutes.
- A stream does not start: check the address on the computer. Broadcasters change them or limit them to one country.
- To undo everything: `adb shell settings delete secure enabled_accessibility_services`, only if no other service is listed there, then `adb uninstall justpressok.tv`. The Amazon home screen returns.
