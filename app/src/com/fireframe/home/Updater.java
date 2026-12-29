package com.fireframe.home;

import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageInstaller;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;

// Updates FireFrame from its GitHub releases. Once a day it looks for a newer release; "Update" in the
// settings menu downloads its APK and hands it to Android's installer, which asks for one OK on the TV.
// Releases are signed with the same key, so the update installs over the top and keeps everything.
public class Updater extends BroadcastReceiver {
    static final long DAY = 24 * 60 * 60 * 1000L;
    static final int UP_TO_DATE = 0, AVAILABLE = 1, FAILED = 2;

    interface Result { void done(int state, String version); }

    // The releases of the repo named in res/values/config.xml, so a fork can follow its own releases.
    static String latest(Context c) {
        return "https://api.github.com/repos/" + c.getString(R.string.update_repo) + "/releases/latest";
    }

    static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("fireframe", Context.MODE_PRIVATE);
    }

    // At most once a day, in the background, unless the setting is off. Runs found on the main thread if there's a newer release.
    static void check(final Context c, final Runnable found) {
        final SharedPreferences prefs = prefs(c);
        if ("off".equals(prefs.getString("update_check", "daily"))) return;
        long now = System.currentTimeMillis();
        if (now - prefs.getLong("update_checked", 0) < DAY) return;
        prefs.edit().putLong("update_checked", now).apply();
        ask(c, (state, version) -> { if (state == AVAILABLE) found.run(); });
    }

    // Asks now, whatever the daily limit. r runs on the main thread.
    static void checkNow(final Context c, final Result r) {
        ask(c, r);
    }

    // Reads the latest release and stores its version and APK. A failure (offline, GitHub down, no APK) runs r with FAILED.
    private static void ask(final Context c, final Result r) {
        final SharedPreferences prefs = prefs(c);
        new Thread(() -> {
            int state = FAILED;
            String version = null;
            try {
                JSONObject release = new JSONObject(read(latest(c)));
                String tag = release.getString("tag_name").replaceFirst("^v", "");
                JSONArray assets = release.getJSONArray("assets");
                for (int i = 0; i < assets.length(); i++) {
                    JSONObject a = assets.getJSONObject(i);
                    if (!a.getString("name").endsWith(".apk")) continue;
                    prefs.edit().putString("update_version", tag)
                            .putString("update_url", a.getString("browser_download_url")).apply();
                    String newer = available(c);
                    version = newer != null ? newer : c.getPackageManager().getPackageInfo(c.getPackageName(), 0).versionName;
                    state = newer != null ? AVAILABLE : UP_TO_DATE;
                    break;
                }
            } catch (Exception e) {
                // Offline or GitHub is down: state stays FAILED.
            }
            final int s = state;
            final String v = version;
            new Handler(Looper.getMainLooper()).post(() -> r.done(s, v));
        }).start();
    }

    // The newer version found by check, or null.
    static String available(Context c) {
        String v = prefs(c).getString("update_version", null);
        try {
            return v != null && Version.newer(v, c.getPackageManager().getPackageInfo(c.getPackageName(), 0).versionName) ? v : null;
        } catch (Exception e) {
            return null;
        }
    }

    // The update under way, and Android's prompt for it once there is one. Only used on the main thread.
    static final UpdateStep step = new UpdateStep();
    private static Intent prompt;

    // Downloads the APK straight into an install session. failed runs on the main thread if that fails.
    // While an update is under way this starts no other one, but shows its prompt again if the user has left that.
    static void install(final Context c, final Runnable failed) {
        if (step.now == UpdateStep.CONFIRM && c.getPackageManager().getPackageInstaller().getSessionInfo(step.session) == null) {
            step.ended(step.session); // gone without an answer
        }
        if (!step.start()) {
            if (step.now == UpdateStep.CONFIRM && prompt != null) c.startActivity(prompt);
            return;
        }
        prompt = null;
        final String url = prefs(c).getString("update_url", null);
        new Thread(() -> {
            PackageInstaller pi = c.getPackageManager().getPackageInstaller();
            int id = -1;
            try {
                id = pi.createSession(new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL));
                PackageInstaller.Session s = pi.openSession(id);
                try (InputStream in = open(url); OutputStream out = s.openWrite("fireframe.apk", 0, -1)) {
                    byte[] buf = new byte[64 * 1024];
                    for (int n; (n = in.read(buf)) > 0; ) out.write(buf, 0, n);
                    s.fsync(out);
                }
                final int session = id;
                new Handler(Looper.getMainLooper()).post(() -> { step.committed(session); AppUpdates.refresh(); });
                // In the foreground, or the answer waits for minutes behind the broadcasts of a TV that has just booted.
                Intent answer = new Intent(c, Updater.class).addFlags(Intent.FLAG_RECEIVER_FOREGROUND);
                // The installer adds its result to this intent, so it has to be mutable.
                int flags = PendingIntent.FLAG_UPDATE_CURRENT;
                if (Build.VERSION.SDK_INT >= 31) flags |= PendingIntent.FLAG_MUTABLE;
                s.commit(PendingIntent.getBroadcast(c, id, answer, flags).getIntentSender());
                s.close();
            } catch (Exception e) {
                if (id >= 0) pi.abandonSession(id);
                new Handler(Looper.getMainLooper()).post(() -> { step.ended(step.session); failed.run(); });
            }
        }).start();
    }

    // The installer's answer: show its "Install?" prompt, or say why it failed.
    @Override
    public void onReceive(Context c, Intent i) {
        int status = i.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE);
        int session = i.getIntExtra(PackageInstaller.EXTRA_SESSION_ID, -1);
        if (status == PackageInstaller.STATUS_PENDING_USER_ACTION) {
            Intent confirm = i.getParcelableExtra(Intent.EXTRA_INTENT);
            if (confirm != null && step.asked(session)) c.startActivity(prompt = confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            return;
        }
        if (step.ended(session)) AppUpdates.refresh();
        if (status != PackageInstaller.STATUS_SUCCESS && status != PackageInstaller.STATUS_FAILURE_ABORTED) {
            // A different signing key: the installer refuses, and the message can say why. (Incompatible means
            // minSdk or ABI, so it gets the generic message.)
            boolean otherKey = status == PackageInstaller.STATUS_FAILURE_CONFLICT;
            String text = otherKey
                    ? L.t("This FireFrame was signed by someone else, so Android can't update it from the releases. Install the release APK once, or build and publish your own.")
                    : String.format(L.t("FireFrame couldn't update: %s"), i.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE));
            Toast.makeText(c, text, Toast.LENGTH_LONG).show();
        }
    }

    static InputStream open(String url) throws Exception {
        HttpURLConnection h = (HttpURLConnection) new URL(url).openConnection();
        h.setRequestProperty("User-Agent", "FireFrame"); // GitHub's API requires one
        h.setConnectTimeout(15000);
        h.setReadTimeout(30000);
        if (h.getResponseCode() != 200) throw new Exception("HTTP " + h.getResponseCode());
        return h.getInputStream();
    }

    static String read(String url) throws Exception {
        try (InputStream in = open(url)) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[16 * 1024];
            for (int n; (n = in.read(buf)) > 0; ) out.write(buf, 0, n);
            return out.toString("UTF-8");
        }
    }
}
