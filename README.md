<div align="center">

<img src="docs/icon.svg" width="128" alt="FireFrame">

# FireFrame

### A clean, ad-free home screen for the Amazon Fire TV Stick. No root.

Your apps, a photo and the time. Nothing else.
Plus one command that turns off Amazon's ads, tracking and background bloat.

<img src="docs/home-uk.jpg" alt="FireFrame in Ukrainian on an Amazon Fire TV Stick, with MEGOGO, Kyivstar TV and SWEET.TV on the dock" width="100%">

</div>

## About this fork

This is [UkrSoftTech](https://github.com/UkrSoftTech)'s fork of [FireFrame](https://github.com/dyascj/FireFrame) by [@dyascj](https://github.com/dyascj). It's the same app under an app ID of its own, made for Ukrainian viewers:

- **In Ukrainian** on a Ukrainian TV, or when you choose *Українська* under *Settings > Language*.
- **Amazon's settings in Ukrainian (Beta),** on Fire OS 8. Amazon has no Ukrainian, so FireFrame reads the page and lays a Ukrainian copy over it. See [below](#amazons-settings-in-ukrainian).
- **Updates of sideloaded apps,** such as MEGOGO and SWEET.TV. FireFrame says when there's a newer version, and installs it with one press and Android's OK. No computer needed. See [below](#updates-of-sideloaded-apps).
- **Ukrainian apps on a fresh stick:** the setup guide's last step offers MEGOGO, Kyivstar TV, SWEET.TV and the TV Bro browser, those that are missing, checked. Uncheck what you don't want and press Next.
- **Help when a purchase fails in MEGOGO,** which needs Google Play for it. FireFrame says why, and shows a QR code to buy on your phone, or helps you buy on the TV with the TV Bro browser. See [below](#purchases-without-google-play).
- **Ukrainian apps first:** a new dock starts with MEGOGO, Kyivstar TV, SWEET.TV, YouTube and the Silk browser, as far as they're installed. A dock you've already arranged stays as it is.

What else is different:

- **App ID:** `ua.ukrsofttech.fireframe`. The original is `com.fireframe.home`. Neither can update the other, and only one of them should have the Home button.
- **Version:** FireFrame's version plus the fork's release: 1.4.0.1 is the first release made from FireFrame 1.4.0.
- **Signature:** every release is signed with the same key. An APK with another certificate isn't from here.

  Release certificate, SHA-256: 00ae54586ad666eb2cbecadb747432e1771a824a58138c45edd7a9d372f10d3e

[firetv](https://github.com/UkrSoftTech/fire-tv-ua) installs it on a Fire TV Stick, checks this certificate, and gives it the Home button. The rest of this page is FireFrame's own documentation, and its scripts work here too.

### Amazon's settings in Ukrainian

While FireFrame is in Ukrainian, so are the settings of the Fire TV: the grid they start with, and the settings and their descriptions on nearly every page behind it. Amazon's own page stays underneath and does all the work. The remote works as before, and nothing on the Fire TV is changed.

- **What stays in English:** a few of the descriptions, the search bar above the grid where there is one, pages with a layout of their own such as Help, dialogs such as the question before a factory reset, and everything else of Amazon's. In a list with icons, such as the Wi-Fi networks, the names stay in English too, but the selected setting is explained in Ukrainian.
- **When in doubt, you see Amazon's page.** FireFrame only covers what it fully understands. What it reads is neither stored nor sent.
- **The TV's second language must be English.** FireFrame goes by Amazon's English texts. [firetv](https://github.com/UkrSoftTech/fire-tv-ua) sets a stick that was in English up that way.
- **To switch it off:** FireFrame's settings, *Fire TV settings in Ukrainian (Beta)*. Tested on a Fire TV Stick 4K Plus with Fire OS 8.1.8.6.

For the maintainer: an update of Fire OS can bring new texts, which then show up in English. `./amazon-texts.sh <tv-ip>` lists them. Their translations go into [amazon-uk.txt](app/assets/amazon-uk.txt).

### Updates of sideloaded apps

The Appstore only updates its own apps. For all others, FireFrame looks for newer versions on [APKMirror](https://www.apkmirror.com) once a day. If there is one that fits your TV, it tells you on the home screen, and **Update to …** shows up in the menu of the gear at the top right.

1. Pick the update. FireFrame's install screen opens, with APKMirror's download page loaded out of sight behind it.
2. Press **Download**. FireFrame gets the file the page gives, and checks it (below).
3. Choose **Install** when the TV asks.

- **Checked before it's installed:** the file must have the SHA-256 that APKMirror's page lists, be the package and version offered, and be signed like the installed app. Android itself refuses an update signed by someone else, too.
- **If anything fails,** the screen says why and offers **Use Downloader**: the old way, below.
- **How apps are installed** is up to you, under *Settings > Updates > App installs*:

  | Choice | What happens |
  | --- | --- |
  | Auto (default) | FireFrame's install screen, and Downloader if that fails |
  | Built-in only | The install screen without Downloader: it only says why it failed |
  | Downloader | The old way: the page opens in Downloader (below) |
  | Aurora Store | The app's page in [Aurora Store](https://auroraoss.com), an open-source client of Google Play. If it's missing, FireFrame first installs version 4.8.6 from its developers, checked against a fixed hash. Signing in to Aurora (anonymously, or with your own Google account) is up to you |

- **The old way, with Downloader:** the update's page opens in Downloader. Click the download button there. Downloader can't open most of these files itself, so go to the list of apps, open APKMirror Installer, pick the file there, and choose Install when the TV asks. FireFrame reminds you of this step. You need Downloader from the Appstore, and for most apps also [APKMirror Installer](https://www.apkmirror.com/apk/apkmirror/apkmirror-installer-official/); if one is missing, FireFrame says so and opens its page. Choose *Done* in Downloader after it has installed something: if its window about the file stays open, it can download the next file twice and ask you twice. *Files > Delete All Files* in Downloader removes old downloads.
- **All apps at a glance:** *Settings > Updates > Apps* lists the sideloaded apps that APKMirror has, and checks right away if you ask for it.
- **Not every app is on APKMirror,** and some are old there. For Kyivstar TV, it had nothing newer than 1.14.3 in December 2026. Test releases are offered too: Kodi 23.0-ALPHA1 was, in December 2026.
- **What APKMirror sees:** the package names of your sideloaded apps and the TV's IP address, in addition to the requests listed under [Settings](#settings), and the download page and file of each update you choose, as a browser would load them. To stop the daily check, switch off *Settings > Updates > Automatic update check*. FireFrame then doesn't look for its own updates either.

### Purchases without Google Play

A Fire TV has no Google Play. MEGOGO shows its prices there, but after you pick one it only says that it forgot to put a price in. When that happens, FireFrame explains the reason, and shows a QR code that opens megogo.net. Buy the film there on your phone, with the same account, and watch it on the TV: MEGOGO [says](https://megogo.net/en/features) that purchases are available on all your devices.

- **On the TV itself, with TV Bro:** MEGOGO's website turns Amazon's Silk browser away, but takes [TV Bro](https://github.com/truefedex/tv-bro), a free browser made for the remote. If you don't have it, choose *Install TV Bro* on the card. Downloader gets it from its developer's page on GitHub (4 MB) and offers to install it. Then choose *Done* in Downloader, and pick the price in MEGOGO again.
- **With TV Bro installed,** move right to the QR code and press OK: that opens MEGOGO's search for the film in TV Bro, or megogo.net itself if FireFrame couldn't read the title from the screen. Without TV Bro it opens in Silk, where you can sign in, but not buy.
- **OK on the button, or Back,** closes the card.
- **Only then:** FireFrame shows nothing on a TV with Google Play, and nothing for other apps.
- **Nothing is sent about you.** FireFrame only compares the message with the ones it knows. The film's title goes to megogo.net only when you press OK on the code. Before that, FireFrame asks megogo.net whether its search page is still there, without the title, and opens megogo.net itself if it isn't. On a phone, the QR code opens the website, not the film, so search for the film there.
- **Not on Fire OS 6,** and only while FireFrame has the Home button.

### Publish a release

For the maintainer. **Keep a backup of the key outside this repository.** If it's lost, nobody can update: everyone has to uninstall this app and install it again.

Once, in PowerShell, with any Java installed:

1. Make the key. Choose one password, and press Enter if it asks for a second one:
   ```powershell
   keytool -genkeypair -keystore $HOME\fireframe-key.jks -alias fireframe -keyalg RSA -keysize 4096 -validity 10000 -dname "CN=UkrSoftTech FireFrame"
   ```
2. Show its fingerprints. Put the SHA-256 one into the line above, in lowercase and without colons:
   ```powershell
   keytool -list -v -keystore $HOME\fireframe-key.jks -alias fireframe
   ```
3. Copy the key, and paste it as the secret `KEYSTORE_BASE64` under *Settings > Secrets and variables > Actions*. Add the password as the secret `KEYSTORE_PASS`:
   ```powershell
   [Convert]::ToBase64String([IO.File]::ReadAllBytes("$HOME\fireframe-key.jks")) | Set-Clipboard
   ```
4. Enable workflows under *Actions*. GitHub switches them off in a new fork.

For every release: raise `versionName` and `versionCode` in `app/AndroidManifest.xml`. The code is FireFrame's own code × 100 plus the fork's release, so 1.4.0.2 is 1002. It must grow with every release, or no stick takes the update. Run `./check-fork.sh`, merge to `main`, and push a tag:
```powershell
git tag v1.4.0.1
```
```powershell
git push origin v1.4.0.1
```
GitHub builds the APK, checks its version and certificate, and publishes it.

| Amazon's home screen | FireFrame |
| --- | --- |
| ![Stock Fire TV home screen with a sports betting ad and autoplaying trailers](docs/before.jpg) | ![FireFrame home screen with a glass dock of apps](docs/home.jpg) |

The stock Fire TV home screen above was captured on the stick FireFrame was built on. It had a sportsbook ad in the middle of it.

## What you get

- **A home screen that's just your apps.** A photo, a clock and a frosted glass dock with white app logos. The focused app lifts a little, like on Apple TV. Prefer separate tiles, or each app's own icon in colour? Both are in Settings.
- **The Home button opens FireFrame,** not Amazon's screen. It also opens after a restart.
- **An app drawer** with everything installed, and a row of recently used apps. Hold OK on any app to put it on the dock, put it in a folder, hide it or uninstall it.
- **[HDMI inputs](#hdmi-inputs)** in the app drawer on supported TVs. Pin Inputs to the dock to reach a console with the remote.
- **Folders** on the dock, with their own names. See [Folders](#folders).
- **Move mode.** Hold OK on a dock app: it lifts, the others wiggle, and Left and Right move it. See [Moving apps on the dock](#moving-apps-on-the-dock).
- **[Settings on the TV](#settings).** Choose English, German, French or Ukrainian. Change the clock, date, weather, dock alignment, icon style and labels.
- **A setup guide** on the TV on a fresh install, and `./fireframe.sh setup` on your computer, which explains each option and each group of Amazon apps before changing anything. See [Guided setup](#guided-setup-recommended).
- **Wallpapers.** Ten photos of Ukraine, from the Carpathians to Kyiv and Lviv, five public domain NASA photos of Earth at night, your own photo, a folder of photos as a slideshow, or the Wikimedia or NASA picture of the day. Wallpapers fade into each other.
- **Night mode.** A warm dark veil, on with the moon button or on a schedule, optionally over other apps too (Beta).
- **Quick menu (Beta).** A long press on Home shows FireFrame's own version of Amazon's menu. Off by default. See [Quick menu](#quick-menu-beta).
- **Crash guard.** If FireFrame crashes three times in five minutes, it steps aside for an hour so you are never stuck.
- **A debloat script** that turns off Amazon's ads, screen tracking, telemetry, shopping, Alexa and Prime Video if you want. Every change is undoable.
- **Updates itself** from this repo's releases. One OK on the remote, no computer needed.
- **Small and fast.** A 7 MB app in plain Java with no libraries, made for a stick with 1 GB of RAM.

## Screenshots

All taken on a Fire TV Stick HD.

| App drawer | Moving an app on the dock |
| --- | --- |
| ![FireFrame app drawer listing every installed Fire TV app](docs/drawer.jpg) | ![FireFrame dock menu with Move left, Move right and Remove from Home](docs/menu.jpg) |

The built-in NASA wallpapers, all public domain photos. The ten Ukrainian ones and their authors are listed in [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md):

![Four FireFrame wallpapers: city lights from the ISS, Earthrise from Apollo 17, an aurora over the South Pacific, and sunrise over Earth](docs/wallpapers.jpg)

## Results on a Fire TV Stick HD

Measured on a Fire TV Stick HD (AFTSS), Fire OS 7.7.1.4, which has 900 MB of usable memory.

| | Before | After |
| --- | --- | --- |
| Free memory, idle on the home screen | 222 MB | 284 MB, with YouTube playing |
| Amazon's home screen in memory | 140 MB | 34 MB, sitting in the background |
| Prime Video in memory, never opened | 192 MB | off |
| Alexa in memory | 95 MB | off (optional) |
| Apps Amazon wakes up in the background | Tubi, Fubo, Netflix | none |
| Ads on the home screen | sports betting, trailers | none |

## Will it work on my Fire TV?

| Device | Fire OS | Works? |
| --- | --- | --- |
| Fire TV Stick HD, Lite, 3rd gen, 4K (1st gen), 4K Max (1st gen), Cube | Fire OS 7 | Yes. Tested on Fire TV Stick HD, Fire OS 7.7.1.4, and reported working on 4K Max (1st gen), Fire OS 7.7.1.3, and on an Insignia Fire TV Edition TV, Fire OS 7.7.1.7. |
| Fire TV Stick 4K (1st gen) and others not yet on Fire OS 7 | Fire OS 6 | Yes, with the differences below. Tested on Fire TV Stick 4K (1st gen), Fire OS 6.7.1.1. |
| Fire TV Stick 4K (2nd gen), 4K Max (2nd gen), 4K Plus (2025), newer Cubes | Fire OS 8 (Android 11) | Yes. Tested on a Fire TV Stick 4K Plus (2025, model AFTMA08C15), Fire OS 8.1.5.8 and 8.1.8.6: Home button, settings, folders, quick menu, night mode, weather, pictures of the day, debloat `--list` and `--dry-run`, and the guided setup. Differences: an update always needs one OK on the TV (Android 11 can't install silently), and the Home button runs through the accessibility service only (there is no log fallback). Other Fire OS 8 devices: reports welcome. |
| Fire TV Stick 4K Select and other Vega OS devices | Vega OS | No. Vega OS can't install Android apps. |
| Android TV, Google TV, Chromecast with Google TV | Android | Yes, as a normal launcher. Pick it as the default home screen. |

Not sure which you have? Settings > My Fire TV > About shows the device and its Fire OS version.

## Install it with Claude Code

The easy way. [Claude Code](https://claude.com/claude-code) does the setup, and you press OK on the remote when the TV asks.

**1. Turn on developer mode on the Fire TV.**
Settings > My Fire TV > About. Highlight the device name and press OK 7 times. Go back, open Developer Options and turn on **ADB debugging**. Your Fire TV's IP address is under Settings > My Fire TV > About > Network.

**2. Open Claude Code on a computer on the same Wi-Fi.** Then paste this:

```text
Install FireFrame on my Fire TV: https://github.com/UkrSoftTech/FireFrameUA
My Fire TV's IP address is <ip address>. It's a <model, from Settings > My Fire TV > About>.

1. Clone the repo. Read README.md, fireframe.sh and debloat.txt before running anything.
2. Install what's missing to build it (Java 17, Android SDK, adb), as build.sh describes.
3. Run ./fireframe.sh install <ip>. Tell me when to accept the debugging prompt on the TV.
4. Run ./fireframe.sh debloat <ip> --dry-run and explain each group in debloat.txt in plain
   words. Ask me which groups I want before turning anything off.
5. Run ./fireframe.sh debloat with the groups I chose, then restart the TV and show me
   free memory before and after.
6. Check that pressing Home opens FireFrame, and tell me how to undo everything.
```

## Guided setup (recommended)

```sh
./fireframe.sh setup 192.168.1.50
```

A step-by-step guide on your computer: it installs FireFrame if needed, then explains each group of Amazon apps (what turns off, what you lose, how many are on your TV) and asks before changing anything. It then explains each FireFrame option (language, clock, date, weather, background, night mode, dock, quick menu) and sets what you pick. Enter skips a step and changes nothing. The same options are explained in FireFrame itself: it opens a **setup guide** on the TV on a fresh install (also under **Settings > Setup guide**), and its last screen names the command for the part only a computer can do, turning off Amazon's apps. In this fork that is `firetv provision`.

## Install it by hand

You need `adb` and, to build it yourself, Java 17 and the Android SDK. On a Mac:

```sh
brew install --cask android-platform-tools android-commandlinetools
brew install openjdk@17
sdkmanager "platforms;android-34" "build-tools;34.0.0"
```

On Linux, install a JDK 17 and the SDK with `sdkmanager`, then set `ANDROID_HOME`. `build.sh` also looks in `~/Android/Sdk` and `~/jdk/jdk-17*`.

Then:

```sh
git clone https://github.com/UkrSoftTech/FireFrameUA.git
cd FireFrameUA
./fireframe.sh install 192.168.1.50        # your Fire TV's IP address
```

The first time, the TV asks to allow debugging from your computer. Pick "Always allow" and press OK.

Prefer not to build? Download the APK from [Releases](https://github.com/UkrSoftTech/FireFrameUA/releases/latest), copy it to `out/fireframe.apk` in your clone, and run `./fireframe.sh install <ip>`. The script installs it and turns on the Home button service.

## Debloat

```sh
./fireframe.sh debloat 192.168.1.50 --dry-run          # see what would change
./fireframe.sh debloat 192.168.1.50                    # ads, tracking and junk
./fireframe.sh debloat 192.168.1.50 --also alexa,primevideo,livetv
./fireframe.sh debloat 192.168.1.50 --all              # every group
./fireframe.sh debloat 192.168.1.50 --list             # what's on and off right now
```

Apps are disabled, not deleted. [debloat.txt](debloat.txt) lists every package with a note on what it is. Fire OS protects some packages and refuses to turn them off (on Fire OS 8.1.8.6, 9 of the 39 in `safe`, `telemetry` and `screensaver`); the script says "Fire OS refused" for those and goes on. After it, restart the TV (`./fireframe.sh restart <ip>`, or `debloat ... --restart`): that applies the changes cleanly and shows the free memory before and after. **Measured on a Fire TV Stick 4K Plus (2025, model AFTMA08C15, Fire OS 8.1.8.6):** the restart alone gave back about 200 MB (395 MB available before, 590-630 after); turning off `safe`, `screensaver` and `telemetry` did not add a measurable gain in idle memory on top of that (about 565-575 MB with, 585-620 MB without, within the noise between identical runs; also not when 36 packages were off). What does free memory is stopping the apps Fire OS starts at boot but nobody opened (Netflix about 140 MB, Prime Video about 110 MB): `adb shell am force-stop` gave about 120-180 MB back and they stayed off for the six minutes watched; this is not part of the script. The bigger gains in the table at the top were measured on a Fire TV Stick HD with 900 MB; see [docs/measurements](docs/measurements/README.md).

| Group | What turns off | What you lose |
| --- | --- | --- |
| `safe` (always) | ads, automatic content recognition, recommendations, shopping, News, telemetry, demo mode, tutorials, Amazon Kids, Luna, Wi-Fi password sync, coral reef and jellyfish screensaver apps that ship a proxy SDK | nothing you'd use |
| `alexa` | Alexa and its media, calling, smart home and multi-room audio services | voice search on the mic button. Other users report an "Unable to detect your remote" message and the package switching itself on again on some devices; not tested here (the group was switched on briefly in a measurement, not used day to day) |
| `primevideo` | Prime Video | Prime Video |
| `youtube` | Amazon's YouTube app (about 87 MB in memory) | YouTube on this TV, and casting to it from the YouTube phone app |
| `livetv` | Amazon's Live TV guide | the guide. Channel apps like Tubi and Fubo still work on their own. **Not for TVs with Fire TV built in** (Toshiba, Insignia and others): there the HDMI inputs show no picture or sound without it |
| `amazonapps` | Amazon Music, Amazon Photos, Silk Browser, IMDb TV | those apps |
| `telemetry` | more analytics and tracking: event pipelines, usage statistics, advertising ID, surveys, promotions | nothing you'd use. Goes deeper than `safe`, so Fire OS may refuse some, and they are skipped |
| `screensaver` | Amazon's screensaver and Ambient-TV, which fetch pictures from Amazon on an idle stick | Amazon's screensaver. The TV goes dark or to sleep instead |
| `casting` | Fire TV's screen mirroring and Amazon's cast receiver | mirroring a phone or PC. Casting from the Netflix and YouTube apps keeps working. |
| `updates` | Amazon's forced updater | forced updates. Regular updates are protected and stay on. |

Fire OS protects some packages, like crash reporting and the main metrics service. The script says "Fire OS refused" for those and moves on. Restart the TV afterwards to free the memory.

## How the Home button works

Fire OS won't let you change the home screen, and it refuses to disable, uninstall, hide or suspend Amazon's launcher without root. I tried all four.

FireFrame's accessibility service draws Home in a transparent window while you're in another app. When Amazon's launcher sends `com.amazon.tv.launcher.HOME_PRESSED`, FireFrame makes the window visible. An accessibility event acts as a backup. The window covers Amazon's launcher while Fire OS holds back the FireFrame app for up to five seconds.

On Android 10 and later, the window waits for the app to draw its first frame when hardware acceleration is available. Older versions use a short delay. Keeping the window ready takes extra graphics memory, about 16 MB on the [4K Plus tested for this change](https://github.com/dyascj/FireFrame/pull/36). The window and the app share one scaled wallpaper and its blur.

If you pick an app in those 5 seconds, FireFrame can't start it directly (Fire OS holds it), so it presses that app's tile on Amazon's launcher behind the overlay instead. Amazon's own launches aren't held, so the app opens right away. At boot, FireFrame opens itself as soon as the TV has started, unless you have already opened an app by then.

This reliably keeps Amazon's home screen off the screen in testing, but it's a reaction, not a block: on a slow frame you might catch a flicker. The only way to remove Amazon's launcher outright is root, which this project does not do.

### On Fire OS 6

FireFrame tries to open shortly after the first boot notification, once user storage is available. If it hasn't appeared by the regular boot notification, that still opens it. This avoids opening FireFrame a second time over an app you started.

Fire OS 6 never starts a third-party accessibility service, and keeps Home's broadcasts to Amazon's own apps. So there FireFrame watches the system log instead (`fireframe.sh install` grants it `READ_LOGS` and the overlay permission): Amazon's launcher coming to the front, and the new intent it gets on every Home press. It covers it with the same overlay and opens FireFrame behind it.

Two differences from Fire OS 7:
- An app picked on the overlay in the 5 seconds after Home opens when those 5 seconds are up, since pressing Amazon's tiles needs the accessibility service.
- Back on Amazon's home screen brings FireFrame back. Many TV remotes, which reach the stick over HDMI-CEC, keep Home for the TV and never pass it on, so Back is the way out of Amazon's home screen there.

Amazon's launcher still runs in the background, using about 35 MB instead of 140 MB. To get to it, open Settings on FireFrame's top right and pick "Amazon home screen".

## Quick menu (Beta)

Off by default: turn it on in the settings. Amazon's own menu then stays as it is.

A long press on the Home button opens Amazon's menu with profiles, apps, sleep, display mirroring and settings. FireFrame spots it opening and puts its own version in front: the wallpaper dimmed, the clock, the date and the weather top left, and the five choices on a glass dock. Back closes it and Amazon's menu under it.

Each choice does what Amazon's does: **Profiles** presses Amazon's profile tile (Amazon only lets its own apps open the picker), **Apps** opens FireFrame's app drawer, **Sleep** puts the TV in standby, **Mirror display** opens the mirroring screen and **Settings** opens Amazon's settings. Sleep needs Android 9 or newer, so Fire OS 6 doesn't show it, and on Fire OS 6 Amazon's own menu stays, as FireFrame has no accessibility service there. Amazon's menu can flash for a moment before FireFrame's covers it. Turn it off in the settings if you prefer Amazon's. Nothing is stored or sent.

## HDMI inputs

Open **Apps > Inputs** and pick a port. Press **Back** to leave it. To put the picker on the dock, highlight **Inputs**, press **Menu** or hold **OK**, choose **Add to Home** and press **OK** to finish placing it.

FireFrame shows this tile only when the TV reports visible HDMI inputs. A Fire TV Stick can't switch the ports on the TV it's plugged into. On TVs with Fire TV built in, keep Amazon's Live TV service enabled. If your TV restricts playback in other apps, use the TV's own input menu.

## Folders

Hold OK on a dock app (or press Menu), press Up, and pick **Create folder**: a folder with that app takes its place on the dock. In the app drawer, the same menu entry puts the app in a new folder on the dock. OK on a folder opens it. To put more apps in, use the **+** at the end of the open folder. In the dock's move mode (below), the Menu key makes a folder with the app you just moved past, or puts the app in the folder it is next to. Hold OK on an app inside a folder to take it out again. A folder with no apps left goes away by itself. Renaming needs the keyboard, so open FireFrame from the app list rather than straight after Home.

**Hide app** in an app's menu (drawer, folder or dock) removes it from FireFrame's lists without touching the system, which is useful for Amazon apps that can't be uninstalled. To really switch them off, use `./fireframe.sh debloat`. **Dock and apps > Hidden apps** lists the hidden ones, and OK on one shows it again in its old place.

## Moving apps on the dock

Hold OK on a dock app. It lifts, the other tiles wiggle, and two pulsing arrows show it can move. **Left** and **Right** move it, **OK** puts it down, **Back** puts it back where it was. **Up** and **Down** reach a small menu above it (remove it from the dock, make a folder), and **Menu** makes a folder with the app you just passed. Pressing the Menu key on a dock app does the same as holding OK.

## Settings

Settings at the top right, then **FireFrame settings**. Press OK on a row to go to its next value.

| Setting | Choices |
| --- | --- |
| Language | Auto (follows the TV), English, Deutsch, Français, Українська |
| Clock | Auto (follows the TV), 12-hour, 24-hour |
| Clock size | Small, Normal (default), Large |
| Date | Off, On. Shows e.g. "Mon, 23 Nov" under the clock |
| Weather > Weather | Off, On. Shows e.g. "Cloudy 12°C" next to the date |
| Weather > Weather city | Type a city. Needs FireFrame opened from the app list, since the overlay after Home can't show the keyboard. Or from the computer: `./fireframe.sh weather <ip> "Berlin"` |
| Weather > City name on Home | Off by default. Turn it on to show the city before the forecast, as in "Paris · Cloudy 12°C" |
| Weather > Temperature | Auto (°F in the US), °C, °F |
| Background > Wallpaper source | All (default), Built-in, Ukraine, My photos, Wikimedia daily, NASA daily. Ukraine: the ten built-in photos of Ukraine. The daily pictures download one new picture a day |
| Background > Slideshow | Off, 1 min, 5 min, 15 min, 1 hour. Cycles through the pictures of the chosen source |
| Night mode > Night mode | Off (default), Manual, Schedule. Not Off adds a moon button to the top row; Manual: the moon turns it on and off, Schedule: on between the hours below |
| Night mode > Night strength | Weak, Medium (default), Strong |
| Night mode > Night from / until | 20:00 to 23:00 (default 22:00), 5:00 to 8:00 (default 6:00) |
| Night mode > Also in other apps (Beta) | Off, On. On: dims everything with a window above all apps while it is night. Off by default because it uses extra resources; may not dim protected video on every device. |
| Dock and apps > Dock size | Normal, Compact. Compact tiles are smaller, so more fit on the dock |
| Dock and apps > Dynamic dock | Off, On. When on, the glass bar shrinks to fit the apps and stays centred |
| Dock and apps > Dock alignment | Center or Left. With room to spare, apps now sit in the middle, including after an update. Choose Left for the old layout. This works with both dock styles |
| Dock and apps > Dock style | Glass bar (default), Separate tiles. Separate tiles: no glass bar, the tiles sit a little lower with a gap between them, and only whole tiles are in view (five, or six when compact). The dock scrolls one tile at a time, and arrows at the screen edges show that more apps are off to that side. Dynamic dock has no effect here |
| Dock and apps > App icons | Default, White (Beta), In colour. Default: white logos for the apps FireFrame has one for, and a grey version of the app's icon for the rest. White (Beta): FireFrame cuts the logo out of each app's own icon and shows it in white, so every app matches; an icon it can't separate cleanly stays grey. In colour: every app shows its own icon in colour, with rounded corners, on the dock, in folders and in the app drawer |
| Dock and apps > Icon processing preview | See White (Beta) icons even if you use colour on Home. Hold OK or press Menu on an app to switch between Default and White. The preview marks apps set to Default |
| Dock and apps > Down opens all apps | Off (default), On. On: Down on a dock tile opens the app drawer, like the grid button at the top |
| Dock and apps > Labels | Always (default), Only when selected, Never. The name under each dock app |
| Dock and apps > App names in the drawer | On (default), Off |
| Dock and apps > Glass | Light, Normal, Dark. How dark the dock is |
| Dock and apps > Recently used apps | On (default), Off. A row of the last apps at the top of the app drawer |
| Dock and apps > Hidden apps | The number of apps hidden from FireFrame (see Folders). OK opens them, and OK on one shows it again |
| Block Amazon home screen | On, Off. On: Amazon's home screen is always covered. Off: FireFrame stays out of the way and Amazon's home screen can be used (the "Amazon home screen" entry in the settings menu works either way). |
| Fire TV settings in Ukrainian (Beta) | On (default), Off. Only there while FireFrame is in Ukrainian, on Fire OS 8. See [Amazon's settings in Ukrainian](#amazons-settings-in-ukrainian) |
| Updates > | Check for updates (checks right away; the row shows the result). Automatic update check (On = once a day, Off = never). Install update (appears when a newer release is known; Android asks for one OK on the TV). Apps (the sideloaded apps and their updates). App installs (Auto, Built-in only, Downloader, Aurora Store; see [Updates of sideloaded apps](#updates-of-sideloaded-apps)) |
| Quick menu (Beta) | Off, On. On: a long press on Home shows FireFrame's own menu instead of Amazon's (see below). Off by default |
| Setup guide | Opens the setup guide again (see Guided setup) |

Weather comes from [Open-Meteo](https://open-meteo.com), a free service with no account. It is off until you turn it on and pick a city. Then the TV sends that city's coordinates to Open-Meteo about every 30 minutes, and Open-Meteo sees the TV's IP address as it would for any request. The only other network use is the daily update check on GitHub, and the Wikimedia or NASA picture of the day if you choose it as the wallpaper source (about one request a day, up to 12 MB; they see the TV's IP address too).

**Crash guard.** If FireFrame crashes three times within five minutes, it pauses itself for an hour: it stops covering Amazon's home screen and the quick menu, with a one-time message on the TV, so you are never stuck. Opening FireFrame from the app list resumes it at once.

**Uninstall.** An app's menu (long OK in the drawer or on the dock) has **Uninstall** for apps you installed yourself; Android shows its usual confirmation. System apps can't be uninstalled, so use **Hide app** for those.

## Your own wallpaper

```sh
./fireframe.sh wallpaper 192.168.1.50 ~/Pictures/beach.jpg
```

The photo is resized to 1080p and becomes the wallpaper. The picture button on FireFrame cycles through it and the built-in ones.

For a slideshow, give it a folder. Photos are resized, copied to the TV and added to the wallpapers, and a slideshow is set with the minutes between photos:

```sh
./fireframe.sh wallpaper 192.168.1.50 ~/Pictures/holiday/ --slideshow 15
```

The minutes can be 1, 5, 15 or 60, and 0 turns the slideshow off.

**On Windows**, `fireframe.ps1` does the same. It needs only `adb`, and runs in the PowerShell that comes with Windows:

```powershell
.\fireframe.ps1 wallpaper 192.168.1.50 $HOME\Pictures\beach.jpg
.\fireframe.ps1 wallpaper 192.168.1.50 $HOME\Pictures\holiday -Slideshow 15
```

If Windows says that running scripts is disabled, start it like this, which allows only this one run:

```powershell
powershell -ExecutionPolicy Bypass -File .\fireframe.ps1 wallpaper 192.168.1.50 $HOME\Pictures\beach.jpg
```

The other commands of `fireframe.sh` are not implemented yet in `fireframe.ps1`.

**The photo doesn't show?** FireFrame shows your own photos only when **Settings > Background > Wallpaper source** is All or My photos. Change it there, or add `-ShowMyPhotos` on Windows, which sets it to All.

Sending a folder replaces the photos sent before. USB sticks aren't read directly: Android 11 and newer, which includes Fire OS 8, doesn't let apps browse them.

## Updating

FireFrame checks this repo for a new release once a day. When there is one, it tells you on the home screen, and **Update to FireFrame x.y.z** shows up in Settings at the top right. Pick it, then choose Install when the TV asks. Amazon's home screen shows for a couple of seconds while Android swaps the app, then FireFrame comes back on its own with your dock, wallpaper and Home button as they were.

Fire OS asks for that one OK on every app install outside Amazon's Appstore, so updates can't be fully silent without root.

Settings > Updates > "Check for updates" checks right away, and Settings > Updates > "Automatic update check" (on or off) controls the daily check. Fire OS 8 is Android 11, which can't install silently (only Android 12 and later can, and only for the app that installed it), so every update needs one OK on the TV.

**Forks.** The updater follows the releases of the repo named in `app/res/values/config.xml` (`update_repo`), which is this one. A fork of this fork changes it to its own `owner/name`, and needs an app ID and a key of its own. Android refuses an update that is signed with another key than the build on the TV, so keep the key safe and never commit it.

On FireFrame 1.0.0 or 1.0.1, which came before the updater, update by hand once:

```sh
git pull
./fireframe.sh install 192.168.1.50
```

## Undo

```sh
./fireframe.sh undo 192.168.1.50               # turn every app back on, give Home back to Amazon
./fireframe.sh undo 192.168.1.50 --uninstall   # and remove FireFrame
./fireframe.sh memory 192.168.1.50              # free memory right now
```

The list of what was turned off is saved on the TV as well as in this folder, so undo works from any computer. When you're done, turn ADB debugging off in Developer Options.

## Using it

| Remote | Does |
| --- | --- |
| Left, Right | move along the dock |
| Up | reach the wallpaper, apps and settings buttons |
| OK | open an app |
| Hold OK, or press Menu (☰) | move an app, take it off the dock, or add one from the app drawer |
| Back | close a menu or the app drawer |

## FAQ

**Can I change the Fire TV launcher without root?**
Not officially. Since 2023 Fire OS ignores the default home setting and blocks disabling Amazon's launcher. FireFrame gets the same result with an accessibility overlay, explained above.

**How do I remove ads from the Fire TV home screen?**
Replace the home screen. Ads live in Amazon's launcher, so with FireFrame in front you don't see them. `./fireframe.sh debloat` also turns off the ad services themselves.

**Why is my Fire TV Stick so slow?**
Memory. A Fire TV Stick HD has under 1 GB, and out of the box Amazon keeps Prime Video, Alexa, a recommendation service and a content tracker loaded, and wakes streaming apps in the background for the Live tab. On the test stick that took free memory down to about 220 MB.

**Is it safe?**
It only disables apps, never deletes them, and it never touches the launcher, Settings, the remote, Bluetooth, the Appstore or sign-in. Everything is undoable. It's still your device and your call. If something goes wrong and `undo` can't reach the TV, a factory reset (hold Back and Right on the remote for 10 seconds) puts it back to stock.

**Does voice search still work?**
Yes, unless you turn off the `alexa` group.

**Will an Amazon update break it?**
It could. If Home stops opening FireFrame after an update, run `./fireframe.sh install` again. Open an issue with your Fire OS version if that doesn't fix it.

## Inside

| File | What it is |
| --- | --- |
| `app/src/.../HomeScreen.java` | the whole home screen, one view in plain Java |
| `app/src/.../UaHome.java`, `UaApps.java` | what this fork adds to the home screen: the TV's language and clock, and the Ukrainian apps on the dock. See [CONTRIBUTING](docs/CONTRIBUTING.md#the-home-screen) |
| `app/src/.../HomeService.java` | the Home button: overlay plus redirect |
| `app/src/.../MainActivity.java` | FireFrame as an app, and the boot receiver |
| `app/src/.../Updater.java` | checks GitHub releases and installs updates |
| `app/src/.../Weather.java`, `L.java` | the weather, and the English, German and French texts. The Ukrainian ones are in `Uk.java` |
| `app/src/.../Inputs.java`, `InputActivity.java` | the HDMI picker and full-screen playback through Android's [TvView](https://developer.android.com/reference/android/media/tv/TvView) |
| `test.sh` | checks the plain Java code with a JDK, including translations, weather, HDMI port names and white icons |
| `test-device.sh` | drives an installed copy with Home control enabled. Run `./test-device.sh <tv-ip>` on Fire TV. With an Android TV emulator serial such as `emulator-5554`, it simulates the Home broadcast and skips Amazon's launcher and quick menu |
| `build.sh` | builds the APK with the SDK's own tools, no Gradle, in about ten seconds |
| `fireframe.sh` | guided setup, install, debloat, wallpaper, weather, memory and undo |
| `fireframe.ps1` | the same for Windows, so far only wallpaper. `test/fireframe-ps1/tests.ps1` checks it, with a stand-in for adb |
| `debloat.txt` | every package the debloat can turn off, with notes |

## Credits

For 1.5.0, [DeleuilDev](https://github.com/DeleuilDev) and [Percroy2](https://github.com/Percroy2) translated FireFrame into French. Percroy2 also added dock alignment and weather options. [dmaidaniuk](https://github.com/dmaidaniuk) fixed delayed messages and prepared Home to appear sooner after a video. [Despisepq](https://github.com/Despisepq) supplied the dock focus and icon fixes. [tcrxt](https://github.com/dyascj/FireFrame/issues/34) suggested the Inputs tile. [pulgagr's Insignia notes](https://github.com/pulgagr/tv-vibehack-firetv) helped with HDMI playback.

FireFrame borrows ideas from two projects. [CleanFrame](https://github.com/nthnclrk/CleanFrame) by @nthnclrk did the look, a photo with a glass dock, for Samsung's The Frame. [TV Detox](https://github.com/Ansub/tv-detox) by @Ansub did an agent-run cleanup for Android TV, and FireFrame's build script follows its approach.

Fonts, icons, logos and photos keep their own licenses, listed in [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md). App logos are trademarks of their owners. FireFrame isn't affiliated with Amazon or any streaming service.

MIT licensed. See [LICENSE](LICENSE).
