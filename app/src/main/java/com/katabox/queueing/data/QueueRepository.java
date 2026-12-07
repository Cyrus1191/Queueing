package com.katabox.queueing.data;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;

import com.katabox.queueing.model.QueueSnapshot;
import com.katabox.queueing.model.ServiceType;
import com.katabox.queueing.model.Ticket;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * In-memory FIFO queue with tiny SharedPreferences counters.
 * Avoids Room/SQLite overhead on 1 GB Kata Box 2 devices.
 */
public class QueueRepository {

    public interface Listener {
        void onQueueChanged(QueueSnapshot snapshot);
    }

    private static final String PREFS = "katabox_queue_v1";
    private static final String KEY_SEQ_PREFIX = "seq_";
    private static final int MAX_WAITING = 200;
    private static final int MAX_RECENT = 6;

    private final SharedPreferences prefs;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final List<Listener> listeners = new CopyOnWriteArrayList<>();

    private final LinkedList<Ticket> waiting = new LinkedList<>();
    private final LinkedList<Ticket> recentCalled = new LinkedList<>();
    private final Map<ServiceType, Integer> sequences = new EnumMap<>(ServiceType.class);

    private Ticket nowServing;
    private int activeCounter = 1;

    public QueueRepository(Context context) {
        prefs = context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        for (ServiceType type : ServiceType.values()) {
            sequences.put(type, prefs.getInt(KEY_SEQ_PREFIX + type.name(), 0));
        }
    }

    public void addListener(Listener listener) {
        if (listener != null && !listeners.contains(listener)) {
            listeners.add(listener);
            listener.onQueueChanged(snapshot());
        }
    }

    public void removeListener(Listener listener) {
        listeners.remove(listener);
    }

    public synchronized Ticket issueTicket(ServiceType service) {
        if (waiting.size() >= MAX_WAITING) {
            // Drop oldest completed pressure: refuse new tickets when saturated
            return null;
        }
        int next = sequences.get(service) + 1;
        if (next > 999) {
            next = 1;
        }
        sequences.put(service, next);
        prefs.edit().putInt(KEY_SEQ_PREFIX + service.name(), next).apply();

        String number = String.format("%c%03d", service.getPrefix(), next);
        Ticket ticket = new Ticket(number, service, System.currentTimeMillis());
        waiting.addLast(ticket);
        notifyChanged();
        return ticket;
    }

    public synchronized Ticket callNext(int counterId) {
        Ticket next = waiting.pollFirst();
        if (next == null) {
            return null;
        }
        markCalled(next, counterId);
        return next;
    }

    public synchronized Ticket callNextForService(ServiceType service, int counterId) {
        Iterator<Ticket> it = waiting.iterator();
        while (it.hasNext()) {
            Ticket ticket = it.next();
            if (ticket.getService() == service) {
                it.remove();
                markCalled(ticket, counterId);
                return ticket;
            }
        }
        return null;
    }

    public synchronized Ticket recall() {
        if (nowServing == null) {
            return null;
        }
        nowServing.setCalledAt(System.currentTimeMillis());
        notifyChanged();
        return nowServing;
    }

    public synchronized Ticket skipCurrent(int counterId) {
        if (nowServing != null) {
            nowServing.setStatus(Ticket.Status.SKIPPED);
        }
        return callNext(counterId);
    }

    public synchronized void completeCurrent() {
        if (nowServing != null) {
            nowServing.setStatus(Ticket.Status.DONE);
            nowServing = null;
            notifyChanged();
        }
    }

    public synchronized void resetDay() {
        waiting.clear();
        recentCalled.clear();
        nowServing = null;
        SharedPreferences.Editor editor = prefs.edit();
        for (ServiceType type : ServiceType.values()) {
            sequences.put(type, 0);
            editor.putInt(KEY_SEQ_PREFIX + type.name(), 0);
        }
        editor.apply();
        notifyChanged();
    }

    public synchronized void setActiveCounter(int counterId) {
        activeCounter = Math.max(1, Math.min(counterId, 9));
    }

    public synchronized int getActiveCounter() {
        return activeCounter;
    }

    public synchronized QueueSnapshot snapshot() {
        List<String> waitingNumbers = new ArrayList<>(Math.min(waiting.size(), 12));
        int shown = 0;
        for (Ticket ticket : waiting) {
            if (shown >= 12) {
                break;
            }
            waitingNumbers.add(ticket.getNumber());
            shown++;
        }

        List<String> recent = new ArrayList<>(recentCalled.size());
        for (Ticket ticket : recentCalled) {
            recent.add(ticket.getNumber() + " → C" + ticket.getCounterId());
        }

        String serving = nowServing == null ? "--" : nowServing.getNumber();
        int counter = nowServing == null ? 0 : nowServing.getCounterId();

        return new QueueSnapshot(serving, counter, waitingNumbers, recent, waiting.size());
    }

    private void markCalled(Ticket ticket, int counterId) {
        ticket.setStatus(Ticket.Status.CALLED);
        ticket.setCounterId(counterId);
        ticket.setCalledAt(System.currentTimeMillis());
        nowServing = ticket;
        recentCalled.addFirst(ticket);
        while (recentCalled.size() > MAX_RECENT) {
            recentCalled.removeLast();
        }
        notifyChanged();
    }

    private void notifyChanged() {
        final QueueSnapshot snap = snapshot();
        mainHandler.post(() -> {
            for (Listener listener : listeners) {
                listener.onQueueChanged(snap);
            }
        });
    }
}
