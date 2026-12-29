# Contributing to this fork of FireFrame

Thanks for helping. This page says where a change belongs, how to test and build the code, and which problems are known. For what the app does and how to use it, see the [README](../README.md).

## Where a change belongs

- **In the original.** Whatever isn't about Ukrainian viewers, such as the dock, the wallpapers, the weather or the debloat, is best reported and changed in [FireFrame](https://github.com/dyascj/FireFrame). It reaches this fork with the next version taken over from there.
- **Here.** The Ukrainian texts, Amazon's settings in Ukrainian, the updates of sideloaded apps, the hint about payments without Google Play, the Ukrainian wallpapers, the first apps on the dock, and what makes the fork an app of its own. Issues are switched off in this repository, so send a [pull request](#pull-requests).

If something is wrong on the TV, say which Fire TV it is, its Fire OS version, FireFrame's version, and the scale under Calibrate Display if it's about how something looks. A photo of the TV can show what a screenshot doesn't. Leave out IP addresses and the names of Wi-Fi networks.

## Test

```sh
sh test.sh
sh check-fork.sh
```

- `test.sh` needs only a JDK. It checks the parts that are plain Java, and ends with `All checks passed`.
- `check-fork.sh` checks the app ID, the version, the update address, the dock and the scripts. It ends with `The fork's identity is in order.`

Both also run in Git Bash on Windows. A bug fix should come with a check that fails without it.

Drawing, and everything else that needs Android, isn't covered. Look at such a change on a real TV. `./test-device.sh <tv-ip>` goes through FireFrame's main features there. It presses keys and reads the screen, and changes nothing permanently. It only knows FireFrame's English and German texts, so set FireFrame to one of these languages first.

## Build

```sh
./build.sh
```

It needs Java 17, and platform 34 and build-tools 34.0.0 of the Android SDK. The result is `out/fireframe.apk`. The script is made for macOS and Linux. GitHub also builds every pull request, but doesn't keep that APK.

- **Your build can't update a release.** It's signed with a key of your own, and Android refuses it over an app with another key. Don't uninstall the release for a test: its dock and settings would be lost. Give the test build an app ID of its own instead, by adding `--rename-manifest-package ua.ukrsofttech.fireframe.test` to `aapt2 link` in `build.sh`. Don't commit that.
- **Only one of the two should have the Home button.** Switch the release's accessibility service back on when you're done.
- **On Windows, `aapt2 link -A` writes the paths of the assets with backslashes.** The app then crashes as it starts, with `Font asset not found`. If you run the SDK's tools there yourself, leave `-A` out, and add the folder afterwards, from inside `app`: `jar uf0 <path to the APK> assets`.

## Ukrainian texts

- **FireFrame's own** are in [Uk.java](../app/src/com/fireframe/home/Uk.java). `test.sh` names every text that is missing there, and every one that is no longer used.
- **Amazon's** are in [amazon-uk.txt](../app/assets/amazon-uk.txt), as pairs of `en:` and `uk:`.
  - Leave the `en:` lines alone. They're how FireFrame recognises a text, so they must be exactly what the TV shows.
  - Keep placeholders such as `%1$s` and `$(pn)`. Their order may change.
  - A text that stays in English on purpose goes in as a comment, `# en: …`.
  - A description has room for 18 lines on the TV. The longest one seen there needs 13.

After an update of Fire OS, `./amazon-texts.sh <tv-ip>` lists Amazon's new short texts, and with `--long` also the longer ones.

## Amazon's settings in Ukrainian

| File in `app/src/com/fireframe/home` | What it does |
| --- | --- |
| `AmazonSettings.java` | Reads the page in front through the accessibility service, and shows the copy over it |
| `AmazonPage.java` | Works out what a page shows, and which parts to leave alone |
| `AmazonTexts.java` | Finds the Ukrainian text for one of Amazon's |
| `AmazonCopy.java` | Decides what is drawn, and when |
| `AmazonView.java` | Draws it. Needs Android, so `test.sh` doesn't cover it |

The pages in [test/amazon](../test/amazon) were recorded on a TV, and the checks go through them. The rule for every change: when in doubt, show Amazon's own page.

## App updates

FireFrame looks for updates of apps that didn't come from the Appstore, and installs them from a screen of its own, with APKMirror's download page loaded out of sight. *Settings > Updates > App installs* can choose Downloader or Aurora Store instead.

| File in `app/src/com/fireframe/home` | What it does |
| --- | --- |
| `ApkMirror.java` | Finds an app's page on APKMirror, and its newest version that fits the TV |
| `AppCheck.java` | Decides which apps to check, what to remember and what to offer |
| `AppUpdates.java` | Asks once a day, shows the result, and hands a chosen update to `AppInstalls`. `downloader` is the old way with Downloader. Needs Android and FireFrame's own code, so `test.sh` doesn't cover it |
| `ApkPage.java` | Reads a variant's download page: package, version code, size, the file's SHA-256, the signer's SHA-1, the Download button, and the link with which the page starts the file |
| `ApkChecks.java` | Decides whether a downloaded file may be installed, and which APKs of a bundle (`.apkm`) suit the TV |
| `ApkPageService.java` | Loads the download page in a WebView, in a process of its own (`:web`), and follows its button for the owner. Android |
| `AppInstaller.java` | Downloads the file, reads its package and signer, and installs it in one Android session. Android |
| `InstallScreen.java` | The screen: one app after another, with *Download*, and *Use Downloader* when something fails. Android |
| `InstallWays.java` | The setting *App installs*, the apps waiting to be installed, and Aurora Store's pinned release |
| `AppInstalls.java` | Sends an app the way the setting says, and brings the screen back with the apps still to come. Android |
| `Downloader.java` | Opens a page or a file in the Downloader app, or Downloader's page in the Appstore if it's missing. Needs Android too |
| `AppUpdateTexts.java` | The German texts. The Ukrainian ones are in `Uk.java` |

The original doesn't have this. So that its next version is easy to take over, its files only call it in these six lines, each marked `// App updates`:

| File | Place | Line |
| --- | --- | --- |
| `HomeScreen.java` | `onShown`, after the line with `Updater.check(` | `AppUpdates.check(this);` |
| `HomeScreen.java` | `openSettingsMenu`, before `final String update = Updater.available(ctx);` | `AppUpdates.addTo(items, actions, this, anchor);` |
| `SettingsPages.java` | end of `UPDATE_SETTINGS` | `new Setting("app_updates", "Apps", "", null, null),` |
| `SettingsPages.java` | first line of `settingValue` | `if (AppUpdates.owns(st.key)) return AppUpdates.value(s);` |
| `SettingsPages.java` | first line of a row's click listener, in `openSettingsPage` | `if (AppUpdates.owns(st.key)) { AppUpdates.open(s, v); return; }` |
| `L.java` | after `for (String[] e : m) DE.put(e[0], e[1]);` | `DE.putAll(AppUpdateTexts.DE);` |

One-step installs add three more lines, each marked `// One-step installs`:

| File | Place | Line |
| --- | --- | --- |
| `SettingsPages.java` | end of `UPDATE_SETTINGS`, after the line of `app_updates` | `new Setting("app_installs", "App installs", "auto", InstallWays.VALUES, InstallWays.SHOWN),` |
| `AndroidManifest.xml` | after the receiver of `Updater` | `<service android:name="com.fireframe.home.ApkPageService" android:process=":web" android:exported="false" />` |
| `AndroidManifest.xml` | after that | `<receiver android:name="com.fireframe.home.AppInstaller" android:exported="false" />` |

`check-fork.sh` names every line that is missing. It also checks two settings of FireFrame that `AppUpdates.java` reads, and that the setup guide doesn't promise again that nothing leaves the TV.

APKMirror's robots.txt allows reading its pages, 3 seconds apart, and keeps crawlers away from its download script. So FireFrame reads pages like a crawler only for the daily check, with the user agent `FireFrame`, and downloads only when the owner presses *Download*, the way a browser would:
- one page load per app on the screen, one download per press, in one connection, nothing fetched before the press, and no retries by itself;
- the WebView's own user agent and cookies, for the page and for the file;
- the download page's script clicks its own link to the file after 3 seconds, which a WebView that nobody sees drops. FireFrame takes that link (`ApkPage.isFile`) and downloads it once itself;
- nothing that answers a check, a puzzle, a block page or a dialog. The time runs out, and the screen offers Downloader.

A file is installed only if its SHA-256 is the one on the page, its package and version code are the ones offered, and its signer is the installed app's. For an app that isn't installed yet, the signer must be the one on the page; if Android doesn't say who signed it, FireFrame refuses. Keep these rules. The pages in [test/apkmirror](../test/apkmirror) were recorded there, and the checks go through them.

## Installing apps

Apps from the web go through the install screen (`InstallScreen.java`), the way *Settings > Updates > App installs* says: updates, the setup guide's apps, and Aurora Store. Files that don't come from APKMirror have their version and SHA-256 fixed in the code: Aurora Store 4.8.6 in `InstallWays.java`, TV Bro 3.2.0 in `UaApps.java`. Raising one means raising its hash too. TV Bro's file for the payment hint still opens in Downloader (`Downloader.java`), and so does everything when the screen fails or the owner chose Downloader. FireFrame's own updates are part of the original, in `Updater.java`.

Coming back from Android's prompt closes FireFrame's layers (`HomeScreen.onShown` treats it like Home). So the install screen keeps the apps still to come in `AppInstalls`, and opens again with them once the home screen has closed its layers. The same happens after Downloader or Aurora Store.

What Downloader 2.0.4 does with a link, as tried on a 4K Plus on 2026-12-22:
- The same link a second time only brings Downloader back as it was left: with the window about the last file, or empty after *Done*. So FireFrame starts it afresh each time (`FLAG_ACTIVITY_CLEAR_TASK`).
- Sometimes it downloads a file twice and asks twice. That happened once with the window about the last file still open, and once when it wasn't known whether one was. It never happened after *Done*, in 3 tries. So FireFrame says to choose *Done*.

## Payments without Google Play

An app that can only be paid through Google Play may say something misleading when it's missing. FireFrame recognises such a message through the accessibility service, and explains it on a card with a QR code.

| File in `app/src/com/fireframe/home` | What it does |
| --- | --- |
| `PaymentHints.java` | The list of apps with their messages, and the German texts. The Ukrainian ones are in `Uk.java` |
| `PaymentHint.java` | Gets the service's events, looks for Google Play, reads the film's title from the app's screen, shows the card, checks that the website's search is there, and opens it for the film in TV Bro, or else in Silk. Needs Android, so `test.sh` doesn't cover it |

**To add an app,** see first on a TV that its payment really fails without Google Play. A card would be in the way of an app that takes cards itself. Then add to `APPS` in `PaymentHints.java`:

1. The package, the name, and the website where one can buy with the same account.
2. A part of the message, exactly as the TV shows it, in each language of the app. It must be one of Android's short messages, a toast. FireFrame doesn't hear of texts within a page.
3. The website's search up to the query, such as `megogo.net/search-extended?q=`, or `null`. And the names of the app's views that show the film's title, such as `videoTitle`, or `null`. OK on the code opens the search with the first of those texts on the screen. Don't go by `title` in a name alone: MEGOGO puts actors' names and price groups in such views too. Without a title it opens the website itself. If the title is missed, `adb logcat -s FireFrame` lists the views' names when the card shows. As the card shows, FireFrame asks for the search without a query (a `HEAD` request, redirects followed). If that answers 404 or 410, OK opens the website itself, so a search that moved doesn't end on an error page. The log has the answer, such as `Search of MEGOGO: 200`.
4. A QR code to the website, in `app/assets/pay`: a PNG with one pixel per module and a white border of 4. Read it with a phone before you commit it.

The original doesn't have this. Its files have these lines, each marked `// Payment hint`:

| File | Place | Line |
| --- | --- | --- |
| `HomeService.java` | after the field `amazon` | `PaymentHint payments;` |
| `HomeService.java` | `onServiceConnected`, after `amazon.attach();` | `payments = new PaymentHint(this);` |
| `HomeService.java` | `onAccessibilityEvent`, after the line with `amazon.event(e);` | `if (payments != null) payments.event(e);` |
| `HomeService.java` | in `homePressed`, before `cover();`, and in `onUnbind`, after the line with `amazon.detach();` | `if (payments != null) payments.close();` |
| `L.java` | after the line with `AppUpdateTexts.DE` | `DE.putAll(PaymentHints.DE);` |

`home_service.xml` also has to ask for `typeNotificationStateChanged`. `check-fork.sh` looks for all of it.

**TV Bro or Silk:** MEGOGO's server goes by the browser's name. With "Silk" in the user agent, or the marks of Android's WebView, a film's page has no prices and no way to pay. The same user agent without them gets both (compared on 2026-12-21). TV Bro's normal user agent is accepted.

**A newer TV Bro:** change `TV_BRO_APK` in `PaymentHints.java`. Take the version `geckoExcluded`, and try it on a TV first. An installed TV Bro looks for updates itself.

Why FireFrame doesn't make the payment work, as tried on a 4K Plus on 2026-12-21 with MEGOGO 4.15.0: MEGOGO's server only offers Google Play there. An app that stands in for Google's billing service gets as far as the refusal. microG is refused by Google, because without root it isn't signed like the Play Store.

## Ukrainian wallpapers

Ten Ukrainian photos, as the wallpaper source Ukraine, and in All before the NASA photos.

| File | What it does |
| --- | --- |
| `app/assets/wallpapers-ua` | The photos, 1920×1080 JPEG, about 4 MB together |
| `UaWallpapers.java` | Their list and captions, the German text, and the width of the setup guide's choices |
| `test/com/fireframe/home/UaWallpaperTests.java` | Checks that each listed photo is there, is 1920×1080, has its captions and is credited |

The original doesn't have this. Its files have these lines, each marked `// Ukrainian wallpapers`:

| File | Place | Line |
| --- | --- | --- |
| `Wallpapers.java` | `choices`, before the line that adds `WALLPAPERS` | `if (src.equals("all") \|\| src.equals(UaWallpapers.SOURCE)) c.addAll(UaWallpapers.keys());` |
| `Wallpapers.java` | `nextWallpaper`, after the loop over `WALLPAPERS` | `if (next.startsWith(UaWallpapers.PREFIX)) credit = UaWallpapers.caption(next, L.ukrainian());` |
| `Wallpapers.java` | first line of `open` | `if (key.startsWith(UaWallpapers.PREFIX)) return s.ctx.getAssets().open(UaWallpapers.asset(key));` |
| `Welcome.java` | the size of a choice, in `show` | `new LinearLayout.LayoutParams(s.px(UaWallpapers.tileWidth(st.values.length)), s.px(100));` |
| `L.java` | after the line with `PaymentHints.DE` | `DE.putAll(UaWallpapers.DE);` |

`SettingsPages.java` and `Welcome.java` also have `"ukraine"` / `"Ukraine"` right after `"builtin"` / `"Built-in"` in the choices of `bg_source`. With five choices, the setup guide's would run off the screen at FireFrame's width, so `tileWidth` narrows them. `check-fork.sh` looks for all of it.

**Another photo:** put it in `app/assets/wallpapers-ua` as 1920×1080 JPEG, add a row to `PHOTOS` with the captions, and one to `THIRD_PARTY_NOTICES.md` with its source, author and license. Then run `sh test.sh`. Keep the place and the credit in the caption: CC BY-SA asks for the author and the license.

**Where photos can come from:** Wikimedia Commons, under CC BY, CC BY-SA or public domain, and Unsplash, downloaded by hand under the Unsplash License. Their rules were read on 2026-12-23. The Unsplash API forbids wallpaper apps. Pexels forbids wallpaper apps and passing its photos on through wallpaper platforms. Pixabay forbids handing its pictures out unchanged. WallpaperCave and Magnific (formerly Freepik) forbid use in apps at all.

## Ukrainian apps in the setup guide

On a stick that lacks MEGOGO, Kyivstar TV, SWEET.TV or TV Bro, the setup guide ends with a checklist of them. *Next* installs the checked ones through the install screen.

| File | What it does |
| --- | --- |
| `UaApps.java` | The four apps, which are missing, which to install, and TV Bro's pinned file. Also the fork's apps at the front of the dock, see [the home screen](#the-home-screen) |
| `UaAppsStep.java` | The step itself, drawn into the guide |
| `test/com/fireframe/home/UaAppsTests.java` | Checks the list against the dock in `check-fork.sh`, and what *Next* installs |

`Welcome.java` has these lines, each marked `// Ukrainian apps`. `STEPS` stays as it is:

| Place | Line |
| --- | --- |
| `show`, right after `content.removeAllViews();` | `if (UaAppsStep.show(this)) return;` |
| `show`, the count | `count.setText((index + 1) + " / " + (STEPS.length + UaAppsStep.extra(this)));` |
| `show`, the label of a choice | `label.setText(L.t(UaAppsStep.label(this, value, st.labels[i])));` |
| first line of `choose` | `if (UaAppsStep.next(this, value)) return;` |

## The home screen

`HomeScreen.java` is FireFrame's largest file, and the one that changes most from one version to the next. So the fork's own code isn't in it, and it differs from the original only in these lines, each marked `// Ukrainian home`, and in the two of the [app updates](#app-updates):

| Place | Line | What it does |
| --- | --- | --- |
| `tick` | `("auto".equals(clockPref) && UaHome.tv24Hours(ctx)); // Ukrainian home` | The 12/24-hour clock of the TV, not of the language Android gives the app |
| the constructor, before `L.lang = …` | `L.tv = UaHome.tvLanguage(); // Ukrainian home` | The TV's first language, which Auto follows |
| `onShown`, before `L.lang = …` | the same line | The same, after a change in the TV's settings |
| `dockApps`, instead of the loop over `DEFAULT_DOCK` | `for (String p : UaApps.dock(DEFAULT_DOCK)) …` | MEGOGO, Kyivstar TV, SWEET.TV, YouTube and Silk first, then FireFrame's list, which stays as it is |
| `openSettingsMenu`, after `Updater.install(` | `UaHome.updateStarted(this); // Ukrainian home` | *Confirm on the TV* instead of *Downloading* when Android asks at once |

`UaHome.java` has the code itself, and `UaApps.java` the dock. Put new code for the home screen there too, and call it from a marked line. `check-fork.sh` names every one of these lines that a merge has lost.

## Checked on a real TV

On 2026-12-21, on a Fire TV Stick 4K Plus with Fire OS 8.1.8.6:
- 95 settings with a Ukrainian description. None was cut off.
- No second box with the description on the Network page.
- Installing 1.4.1.1 from its GitHub release over 1.4.0.3. The dock and the Home button stayed.
- App updates, in a test build:
  - The first check took 80 seconds and 22 requests, 3 seconds apart, and later ones 20 seconds and 6 requests. It found the pages of all six sideloaded apps that APKMirror has, and offered SWEET.TV 3.63.2 over 3.63.0.
  - The message on the home screen, the entry in the gear's menu, and the menu under *Settings > Updates > Apps*, also with ten apps. The page of the right variant opened in Downloader.
  - One check at a time, none during the setup guide, and none with the automatic check off. Without a connection, the check failed at once, and the next one came when the home screen appeared more than 10 minutes later.
  - SWEET.TV updated to 3.63.2 with the remote, from the gear's menu to the installed app. FireFrame stopped offering it at once. Downloader didn't offer to open the `.apkm` file, so FireFrame now says to open it with APKMirror Installer: as the page opens, and on the home screen until the update is installed.
  - Downloader or APKMirror Installer missing: its page opened. The message wasn't seen over the Appstore.
- The payment hint, in a test build with MEGOGO 4.15.0, on a TV in Ukrainian:
  - The card appeared after a price was picked, and a phone read the QR code.
  - OK, Back and Home closed it. A second OK right after it appeared didn't.
  - It still appeared after Amazon's settings had been opened and left.
  - OK on the QR code opened megogo.net in Silk 156, and signing in worked there. The film's page then said that the video only plays in the latest Chrome, Firefox, Opera and Edge, so the payment couldn't be reached.

On 2026-12-22, on the same TV, in a test build with MEGOGO 4.15.0 and TV Bro 3.2.0:
- megogo.net in TV Bro: the film's page showed its prices, signing in worked, and the purchase window came up with a saved card. Nothing was bought.
- The card without TV Bro: *Install TV Bro* opened Downloader with the message about *Done*. It downloaded TV Bro once and asked once. After the installation and *Done*, the card offered TV Bro. OK on the QR code had opened Silk before.
- App updates after the move to `Downloader.java`: the check, the list, and MEGOGO's page in Downloader. There was no update to install.
- The card with TV Bro: no button to install it, and OK on the QR code opened megogo.net in TV Bro, still signed in.
- Once, right after the test build was installed again and while Fire OS was closing apps for want of memory, MEGOGO's message came and the card didn't. It came all three times after that, once of them right after installing again too. The cause wasn't found.
- FireFrame's own update, in test builds with a made-up release. Right after a restart, Android's prompt came 55 and 63 seconds after the download with the code of 1.4.1.4, and 34 and 46 milliseconds after it now, once with both in the same boot. The installer's answer no longer waits behind the messages about the boot.
  - Several presses, on the updates page and in the gear's menu: one download and one prompt.
  - Trying again after Back in the prompt, a failed or broken download, and an update signed with another key. After Home in the prompt, a press showed the same prompt again.

On 2026-12-23, on the same TV, the Ukrainian wallpapers in a test build, on a fresh install with the TV in Ukrainian:
- The setup guide's Background step showed all five choices on one line, *Фото дня Wikimedia* too, and the remote reached each. Choosing Україна opened the home screen on Synevyr.
- The picture button went through the ten photos and back to the first, with no NASA photo, each with its caption in Ukrainian. With FireFrame in English, the captions were in English.
- In All, the ten Ukrainian photos came first, then the NASA photos.
- In the first Khotyn photo, the fortress stood low and was mostly behind the dock. Another photo of it, with the fortress in the upper half, took its place.

On 2026-12-24, on the same TV, one-step installs in a test build:
- Kodi 21.2 from kodi.tv, signed like APKMirror's, updated to 23.0-ALPHA1 from the gear's menu: the page was ready in under 15 seconds with the size, the file (71.8 MB) came in under 25 seconds, the checks passed, and Android's prompt came about 20 seconds after the press.
- The first try timed out: the download page's script clicked its link, and the hidden WebView dropped the download (*Dropping new download request*). FireFrame now takes that link itself. The screen said *APKMirror didn't start the download.* and offered Downloader.
- Cancel in Android's prompt: the screen offered *Install* again, and the prompt came back in 2 seconds without a new download. Back at 44.5 of 71.8 MB: no prompt, Kodi stayed as it was, and the `:web` process was gone. FireFrame used 48 MB (PSS) before the screen and 42 MB after it.
- *App installs* on *Aurora Store*, without Aurora: FireFrame installed Aurora Store 4.8.6 from its developers, then came back with Kodi and *Open in Aurora Store*, which opened Aurora's question whether to show `org.xbmc.kodi`.
- Android refuses installs from a test build until it may install apps (`appops set <id> REQUEST_INSTALL_PACKAGES allow`). `fireframe.sh install` does that for a release.
- Home in Android's prompt: back on the screen, OK showed the prompt again. After Back there, the same update started afresh: the prompt left with Home is dropped, so it doesn't block the next install.
- The setup guide, with TV Bro uninstalled: the ads step said *Далі* and *11 / 12*; the checklist (*12 / 12*) showed MEGOGO, Київстар ТБ and SWEET.TV as installed and TV Bro checked; OK unchecked and checked it; *Next* closed the guide, and TV Bro 3.2.0 came from its release after Android's OK.
- A bundle, through the setup guide with SWEET.TV uninstalled: *Пошук застосунків…* found SWEET.TV 3.63.2 (35.6 MB), and Android's prompt came 14 seconds after *Download*. Installed were `base.apk`, `split_config.armeabi_v7a.apk` and `split_config.xhdpi.apk`; the split for `arm64_v8a` was left out. The `:web` process was gone half a minute later.
- ADB over Wi-Fi dropped twice. Both times the stick's Wi-Fi was dropping for about 3.6 seconds every 13 seconds (2.4 GHz), not FireFrame.

Not checked yet:
- One-step installs: several apps in one go from the setup guide, and Cancel or Home in Android's prompt in the middle of them. Aurora Store after its first start: signing in, the remote, and finding MEGOGO, Kyivstar TV and SWEET.TV. Any other Fire TV, and Fire OS 6 and 7, where FireFrame's copy over Amazon's home screen might cover Android's prompt.
- The payment hint: *Install TV Bro* without Downloader on the TV. Paying with a new card in TV Bro, and playing a bought film there.
- The payment hint on any other Fire TV, and in German or English. Nor whether a film bought on megogo.net plays on the TV: that is what MEGOGO says.
- Amazon's settings in Ukrainian on any other Fire TV.
- Descriptions that only other models show.
- The Ukrainian wallpapers on any other Fire TV, and the setup guide's Background step in German.
- App updates on any other Fire TV. On Fire OS 7, the Appstore's page for Downloader could be covered by FireFrame; there is a fix for it that was never tried there.

## Known issues

- **Minor: a thin grey border in the tiles of Amazon's settings,** around the part with the Ukrainian name. Seen in 1.4.1.1 on the 4K Plus, with Calibrate Display at 2%. Before 1.4.1.1 it was black and easy to see.
  - **Why:** below 100%, the TV shrinks FireFrame's layer and Amazon's page separately, and mixes the edge of the grey patch with what is next to it. Since 1.4.1.1, that is a nearly invisible grey rim instead of nothing. The rim is probably too faint to keep its colour: at an alpha of 3, the tile's `#3A3A3A` is stored as about `#555555`, which is lighter than the tile.
  - **What to try,** in `grid()` of `AmazonView.java`: set the rim's alpha to 22, which keeps `#3A3A3A`. The rim lies on a tile of the same colour, so it still can't be seen. If a border stays, fade the patch out over 8 to 14 pixels instead. Both widths showed no border in a test on the same stick. Check that the English name stays covered.
  - **How to check:** only by eye on the TV, with Calibrate Display below 100%. Screenshots never show the border.
- **Minor: the search bar above Amazon's settings grid stays in English,** *Search Your Settings*. Seen on 2026-12-25 on a Fire TV Stick 4K (2nd Gen) with Fire OS 8.1.8.6 and Amazon's launcher 7330553.1. The 4K Plus has no such bar.
  - **Why:** the bar (`settings-search-bar`) is inside `settings_grid_container`, like the tiles. In 1.4.1.7 it counted as a 14th tile without a translation, so the whole grid stayed in English. Since then `AmazonPage.tile()` skips it: the tiles are in Ukrainian, and the bar is Amazon's own.
  - **What to try:** keep the bar's box and whether it's focused in `AmazonPage`, add its text to `amazon-uk.txt`, and in `grid()` of `AmazonView.java` cover only the text, right of the magnifier, in the bar's colour. That colour changes with the focus: light while the bar is selected, as it is when the grid opens, and grey once a tile is. Both need measuring on the TV. The bar moves up 26 px when the grid scrolls to its last row, so take its place from each reading.
  - **How to check:** [test/amazon/grid-search.xml](../test/amazon/grid-search.xml) has the bar selected. Record it once more with a tile selected. On the TV, look at both states and at the last row. Screenshots (`adb exec-out screencap`) do show the copy.

## Take over a newer FireFrame

Merge the original's release into a branch, then run both checks. A merge can bring back the original's app ID, version or update address, and `check-fork.sh` finds that. It also names each line of the [app updates](#app-updates) and the [payment hint](#payments-without-google-play) that a merge has lost: put it back at the place in the table there. New texts of FireFrame need a Ukrainian one in `Uk.java`, and `test.sh` lists them. Since FireFrame 1.5.0 its texts have French too, and `test.sh` wants French for the fork's German texts as well: they are in the `FR` maps beside the `DE` ones.

Two things of the fork aren't in FireFrame's files and survive a merge, but a new FireFrame may need more of them:
- The fork's app ID is `ua.ukrsofttech.fireframe`, so a class in the manifest needs its package (`com.fireframe.home.InputActivity`), and `aapt2` makes `R` in `com.fireframe.home` (`--custom-package` in `build.sh`). `check-fork.sh` checks both.
- `L.tv` is the TV's first language, which Auto follows. Until the home screen sets it, `L.tv()` is Java's own, which FireFrame's tests set.

## Pull requests

1. Make a branch from `main`, and keep to one change.
2. Run `sh test.sh` and `sh check-fork.sh`.
3. Update the [README](../README.md) if users will notice the change. What only matters to developers belongs on this page.
4. Start the commit message with a verb, like the history: "Show no box beside a description that is in Ukrainian already".
5. Open the pull request against this repository's `main`. GitHub may suggest the original's. Say what you changed, how you tested it, and on which Fire TV.

Publishing a release is described [in the README](../README.md#publish-a-release).
