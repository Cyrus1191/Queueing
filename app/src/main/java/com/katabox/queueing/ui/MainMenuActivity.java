package com.katabox.queueing.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.katabox.queueing.QueueApp;
import com.katabox.queueing.R;

/**
 * Mode picker — large focusable buttons for Kata Box 2 remote / D-pad.
 * Shows LAN URL so a phone can open the Wi‑Fi monitor.
 */
public class MainMenuActivity extends AppCompatActivity {

    private TextView txtMonitorUrl;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main_menu);

        txtMonitorUrl = findViewById(R.id.txtMonitorUrl);

        Button btnDisplay = findViewById(R.id.btnDisplay);
        Button btnCounter = findViewById(R.id.btnCounter);
        Button btnKiosk = findViewById(R.id.btnKiosk);

        btnDisplay.setOnClickListener(v ->
                startActivity(new Intent(this, DisplayActivity.class)));
        btnCounter.setOnClickListener(v ->
                startActivity(new Intent(this, CounterActivity.class)));
        btnKiosk.setOnClickListener(v ->
                startActivity(new Intent(this, KioskActivity.class)));

        btnDisplay.requestFocus();
        hideSystemUi();
    }

    @Override
    protected void onResume() {
        super.onResume();
        QueueApp app = (QueueApp) getApplication();
        app.refreshMonitorUrl();
        txtMonitorUrl.setText(app.getMonitorUrl());
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) {
            hideSystemUi();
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
