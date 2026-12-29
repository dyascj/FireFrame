package com.fireframe.home;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.media.AudioManager;
import android.media.tv.TvContract;
import android.media.tv.TvInputInfo;
import android.media.tv.TvInputManager;
import android.media.tv.TvView;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.TextView;

// A private full-screen player for a TV's own HDMI input. Back releases the input and returns to FireFrame.
public final class InputActivity extends Activity {
    private TvView tv;
    private TextView status;
    private AudioManager audio;
    private final AudioManager.OnAudioFocusChangeListener focus = change ->
            tv.setStreamVolume(change == AudioManager.AUDIOFOCUS_GAIN ? 1f : 0f);
    private final Runnable noSignal = () -> message("No HDMI signal. Press Back to return.");
    private static final String UNAVAILABLE = "Can't open this input. Press Back and try the TV's input menu.";

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        FrameLayout root = new FrameLayout(this);
        tv = new TvView(this);
        root.addView(tv, new FrameLayout.LayoutParams(-1, -1));
        status = new TextView(this);
        status.setTextColor(Color.WHITE);
        status.setTypeface(Typeface.createFromAsset(getAssets(), "fonts/Inter-Medium.ttf"));
        status.setGravity(Gravity.CENTER);
        status.setTextSize(18);
        status.setShadowLayer(6, 0, 1, Color.BLACK);
        root.addView(status, new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER));
        setContentView(root);
        audio = (AudioManager) getSystemService(AUDIO_SERVICE);
    }

    private void message(String text) {
        status.removeCallbacks(noSignal);
        status.setText(L.t(text));
        status.setVisibility(View.VISIBLE);
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    }

    @Override protected void onStart() {
        super.onStart();
        String id = getIntent().getStringExtra(TvInputInfo.EXTRA_INPUT_ID);
        status.setText(getIntent().getStringExtra("label"));
        status.setVisibility(View.VISIBLE);
        status.postDelayed(noSignal, 8000);
        tv.setCallback(new TvView.TvInputCallback() {
            @Override public void onConnectionFailed(String id) { message(UNAVAILABLE); }
            @Override public void onDisconnected(String id) { message(UNAVAILABLE); }

            @Override public void onVideoAvailable(String id) {
                status.removeCallbacks(noSignal);
                status.setVisibility(View.GONE);
                getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
            }

            @Override public void onVideoUnavailable(String id, int reason) {
                if (reason != TvInputManager.VIDEO_UNAVAILABLE_REASON_TUNING) noSignal.run();
            }
        });
        try {
            int granted = audio.requestAudioFocus(focus, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN);
            tv.setStreamVolume(granted == AudioManager.AUDIOFOCUS_REQUEST_GRANTED ? 1f : 0f);
            tv.tune(id, TvContract.buildChannelUriForPassthroughInput(id));
        } catch (RuntimeException e) {
            message(UNAVAILABLE);
        }
    }

    @Override protected void onStop() {
        status.removeCallbacks(noSignal);
        tv.setCallback(null);
        tv.reset();
        audio.abandonAudioFocus(focus);
        super.onStop();
    }
}
