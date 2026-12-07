package com.katabox.queueing.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.katabox.queueing.QueueApp;
import com.katabox.queueing.R;
import com.katabox.queueing.data.QueueRepository;
import com.katabox.queueing.model.QueueSnapshot;
import com.katabox.queueing.model.ServiceType;
import com.katabox.queueing.model.Ticket;

/**
 * Self-service ticket kiosk — large buttons for remote or USB mouse.
 */
public class KioskActivity extends AppCompatActivity implements QueueRepository.Listener {

    private QueueRepository repository;
    private TextView txtLastTicket;
    private TextView txtWaitingCount;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_kiosk);

        repository = ((QueueApp) getApplication()).getQueueRepository();
        txtLastTicket = findViewById(R.id.txtLastTicket);
        txtWaitingCount = findViewById(R.id.txtWaitingCount);

        Button btnGeneral = findViewById(R.id.btnGeneral);
        Button btnPriority = findViewById(R.id.btnPriority);
        Button btnPayment = findViewById(R.id.btnPayment);

        btnGeneral.setOnClickListener(v -> issue(ServiceType.GENERAL));
        btnPriority.setOnClickListener(v -> issue(ServiceType.PRIORITY));
        btnPayment.setOnClickListener(v -> issue(ServiceType.PAYMENT));

        btnGeneral.requestFocus();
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
    public void onQueueChanged(QueueSnapshot snapshot) {
        txtWaitingCount.setText(getString(R.string.waiting_count, snapshot.getWaitingCount()));
    }

    private void issue(ServiceType service) {
        Ticket ticket = repository.issueTicket(service);
        if (ticket == null) {
            Toast.makeText(this, R.string.queue_full, Toast.LENGTH_SHORT).show();
            return;
        }
        txtLastTicket.setText(ticket.getNumber());
        Toast.makeText(
                this,
                getString(R.string.ticket_issued, ticket.getNumber(), service.getLabel()),
                Toast.LENGTH_SHORT
        ).show();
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
