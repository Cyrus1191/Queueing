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
 * Staff / counter controls navigable with Kata Box 2 remote D-pad.
 */
public class CounterActivity extends AppCompatActivity implements QueueRepository.Listener {

    private QueueRepository repository;
    private TextView txtStatus;
    private TextView txtCounterId;
    private TextView txtWaitingCount;
    private int counterId = 1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_counter);

        repository = ((QueueApp) getApplication()).getQueueRepository();
        counterId = repository.getActiveCounter();

        txtStatus = findViewById(R.id.txtStatus);
        txtCounterId = findViewById(R.id.txtCounterId);
        txtWaitingCount = findViewById(R.id.txtWaitingCount);

        Button btnNext = findViewById(R.id.btnNext);
        Button btnRecall = findViewById(R.id.btnRecall);
        Button btnSkip = findViewById(R.id.btnSkip);
        Button btnDone = findViewById(R.id.btnDone);
        Button btnCounterDown = findViewById(R.id.btnCounterDown);
        Button btnCounterUp = findViewById(R.id.btnCounterUp);
        Button btnNextGeneral = findViewById(R.id.btnNextGeneral);
        Button btnNextPriority = findViewById(R.id.btnNextPriority);
        Button btnNextPayment = findViewById(R.id.btnNextPayment);
        Button btnReset = findViewById(R.id.btnReset);

        btnNext.setOnClickListener(v -> handleCall(repository.callNext(counterId)));
        btnRecall.setOnClickListener(v -> {
            Ticket ticket = repository.recall();
            if (ticket == null) {
                toast(R.string.nothing_to_recall);
            } else {
                toast(getString(R.string.recalled, ticket.getNumber()));
            }
        });
        btnSkip.setOnClickListener(v -> handleCall(repository.skipCurrent(counterId)));
        btnDone.setOnClickListener(v -> {
            repository.completeCurrent();
            toast(R.string.marked_done);
        });

        btnCounterDown.setOnClickListener(v -> changeCounter(-1));
        btnCounterUp.setOnClickListener(v -> changeCounter(1));

        btnNextGeneral.setOnClickListener(v ->
                handleCall(repository.callNextForService(ServiceType.GENERAL, counterId)));
        btnNextPriority.setOnClickListener(v ->
                handleCall(repository.callNextForService(ServiceType.PRIORITY, counterId)));
        btnNextPayment.setOnClickListener(v ->
                handleCall(repository.callNextForService(ServiceType.PAYMENT, counterId)));

        btnReset.setOnClickListener(v -> {
            repository.resetDay();
            toast(R.string.day_reset);
        });

        updateCounterLabel();
        btnNext.requestFocus();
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
        txtStatus.setText(getString(R.string.now_serving_status, snapshot.getNowServing()));
        txtWaitingCount.setText(getString(R.string.waiting_count, snapshot.getWaitingCount()));
    }

    private void handleCall(Ticket ticket) {
        if (ticket == null) {
            toast(R.string.queue_empty);
            return;
        }
        toast(getString(R.string.called_ticket, ticket.getNumber(), counterId));
    }

    private void changeCounter(int delta) {
        counterId = Math.max(1, Math.min(9, counterId + delta));
        repository.setActiveCounter(counterId);
        updateCounterLabel();
    }

    private void updateCounterLabel() {
        txtCounterId.setText(getString(R.string.this_counter, counterId));
    }

    private void toast(int resId) {
        Toast.makeText(this, resId, Toast.LENGTH_SHORT).show();
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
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
