package com.katabox.queueing.net;

import android.content.Context;
import android.net.wifi.WifiManager;
import android.text.format.Formatter;

import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.util.Collections;
import java.util.Enumeration;

/**
 * Finds the LAN IPv4 used by Kata Box Wi‑Fi / Ethernet.
 */
public final class NetworkUtils {

    private NetworkUtils() {
    }

    public static String getLanIp(Context context) {
        String wifiIp = fromWifiManager(context);
        if (wifiIp != null && !wifiIp.equals("0.0.0.0")) {
            return wifiIp;
        }
        return fromInterfaces();
    }

    @SuppressWarnings("deprecation")
    private static String fromWifiManager(Context context) {
        try {
            WifiManager wifi = (WifiManager) context.getApplicationContext()
                    .getSystemService(Context.WIFI_SERVICE);
            if (wifi == null) {
                return null;
            }
            int ip = wifi.getConnectionInfo().getIpAddress();
            if (ip == 0) {
                return null;
            }
            return Formatter.formatIpAddress(ip);
        } catch (Exception ignored) {
            return null;
        }
    }

    private static String fromInterfaces() {
        try {
            Enumeration<NetworkInterface> interfaces = NetworkInterface.getNetworkInterfaces();
            if (interfaces == null) {
                return null;
            }
            for (NetworkInterface nif : Collections.list(interfaces)) {
                if (!nif.isUp() || nif.isLoopback()) {
                    continue;
                }
                for (InetAddress address : Collections.list(nif.getInetAddresses())) {
                    if (address instanceof Inet4Address && !address.isLoopbackAddress()) {
                        return address.getHostAddress();
                    }
                }
            }
        } catch (Exception ignored) {
            // fall through
        }
        return null;
    }
}
