package com.katabox.queueing.ui;

import android.media.AudioManager;
import android.media.ToneGenerator;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.katabox.queueing.QueueApp;
import com.katabox.queueing.R;
import com.katabox.queueing.data.QueueRepository;
import com.katabox.queueing.model.QueueSnapshot;

/**
 * HDMI TV display board for waiting area.
 * Optimized for 1080p on Kata Box 2; no heavy animation or bitmaps.
 */
public class DisplayActivity extends AppCompatActivity implements QueueRepository.Listener {

    private QueueRepository repository;
    private TextView txtNowServing;
    private TextView txtCounter;
    private TextView txtWaiting;
    private TextView txtRecent;
    private TextView txtWaitingCount;
    private ToneGenerator toneGenerator;
    private String lastServing = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_display);

        repository = ((QueueApp) getApplication()).getQueueRepository();

        txtNowServing = findViewById(R.id.txtNowServing);
        txtCounter = findViewById(R.id.txtCounter);
        txtWaiting = findViewById(R.id.txtWaiting);
        txtRecent = findViewById(R.id.txtRecent);
        txtWaitingCount = findViewById(R.id.txtWaitingCount);

        // Short beep only — avoids large TTS / media files on 1 GB RAM
        try {
            toneGenerator = new ToneGenerator(AudioManager.STREAM_ALARM, 80);
        } catch (RuntimeException ignored) {
            toneGenerator = null;
        }

        hideSystemUi();
    }

    @Override
    protected void onStart() {
        super.onStart();
        repository.addListener(this);
    }

    @Override
    protected void onStop() {
        repository.removeListener(this);
        super.onStop();
    }

    @Override
    protected void onDestroy() {
        if (toneGenerator != null) {
            toneGenerator.release();
            toneGenerator = null;
        }
        super.onDestroy();
    }

    @Override
    public void onQueueChanged(QueueSnapshot snapshot) {
        String serving = snapshot.getNowServing();
        txtNowServing.setText(serving);

        if (snapshot.getServingCounter() > 0) {
            txtCounter.setText(getString(R.string.counter_label, snapshot.getServingCounter()));
        } else {
            txtCounter.setText(R.string.waiting_for_call);
        }

        txtWaitingCount.setText(getString(R.string.waiting_count, snapshot.getWaitingCount()));

        if (snapshot.getWaitingNumbers().isEmpty()) {
            txtWaiting.setText(R.string.no_waiting);
        } else {
            StringBuilder sb = new StringBuilder();
            for (String number : snapshot.getWaitingNumbers()) {
                if (sb.length() > 0) {
                    sb.append("   ");
                }
                sb.append(number);
            }
            txtWaiting.setText(sb.toString());
        }

        if (snapshot.getRecentCalled().isEmpty()) {
            txtRecent.setText(R.string.no_recent);
        } else {
            StringBuilder sb = new StringBuilder();
            for (String item : snapshot.getRecentCalled()) {
                if (sb.length() > 0) {
                    sb.append('\n');
                }
                sb.append(item);
            }
            txtRecent.setText(sb.toString());
        }

        if (serving != null && !serving.equals("--") && !serving.equals(lastServing)) {
            beep();
        }
        lastServing = serving == null ? "" : serving;
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        // Back / Escape returns to mode menu via remote
        if (keyCode == KeyEvent.KEYCODE_BACK || keyCode == KeyEvent.KEYCODE_ESCAPE) {
            finish();
            return true;
        }
        return super.onKeyDown(keyCode, event);
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) {
            hideSystemUi();
        }
    }

    private void beep() {
        if (toneGenerator != null) {
            toneGenerator.startTone(ToneGenerator.TONE_PROP_BEEP, 180);
        }
    }

    private void hideSystemUi() {
        View decor = getWindow().getDecorView();
        decor.setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                        | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
        );
    }
}
