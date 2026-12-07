package com.katabox.queueing;

import android.app.Application;

import com.katabox.queueing.data.QueueRepository;
import com.katabox.queueing.net.NetworkUtils;
import com.katabox.queueing.net.QueueHttpServer;

/**
 * Application entry for Kata Box 2 (Android 5.1+, ~1 GB RAM).
 * Starts a LAN HTTP monitor so phones on the same Wi‑Fi can view/control the queue.
 */
public class QueueApp extends Application {

    private QueueRepository queueRepository;
    private QueueHttpServer httpServer;
    private String monitorUrl = "";

    @Override
    public void onCreate() {
        super.onCreate();
        queueRepository = new QueueRepository(this);
        httpServer = new QueueHttpServer(queueRepository);
        httpServer.start();
        refreshMonitorUrl();
    }

    public QueueRepository getQueueRepository() {
        return queueRepository;
    }

    public QueueHttpServer getHttpServer() {
        return httpServer;
    }

    public String getMonitorUrl() {
        if (monitorUrl == null || monitorUrl.isEmpty()) {
            refreshMonitorUrl();
        }
        return monitorUrl;
    }

    public void refreshMonitorUrl() {
        String ip = NetworkUtils.getLanIp(this);
        if (ip == null || ip.isEmpty()) {
            monitorUrl = "Connect Kata Box to Wi‑Fi";
        } else {
            monitorUrl = "http://" + ip + ":" + QueueHttpServer.PORT;
        }
    }
}
