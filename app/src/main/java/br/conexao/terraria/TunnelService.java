package br.conexao.terraria;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.os.Build;
import android.os.IBinder;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.Socket;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import javax.net.ssl.SSLParameters;
import javax.net.ssl.SSLSocket;
import javax.net.ssl.SSLSocketFactory;

public final class TunnelService extends Service {
    private volatile boolean stopped;
    private volatile Socket tunnel;
    private volatile Socket game;
    private Thread worker;

    @Override public IBinder onBind(Intent intent) { return null; }

    @Override public int onStartCommand(Intent intent, int flags, int id) {
        if (intent == null) { stopSelf(); return START_NOT_STICKY; }
        if (worker != null) return START_NOT_STICKY;
        String host = intent.getStringExtra("host");
        String token = intent.getStringExtra("token");
        if (host == null || host.isEmpty() || token == null || !token.matches("[a-f0-9]{64}")) {
            stopSelf();
            return START_NOT_STICKY;
        }
        notifyStatus("Conectando ao intermediário");
        worker = new Thread(() -> runTunnel(host, token), "terraria-tunnel");
        worker.start();
        return START_NOT_STICKY;
    }

    private void notifyStatus(String message) {
        Notification.Builder builder;
        if (Build.VERSION.SDK_INT >= 26) {
            getSystemService(NotificationManager.class).createNotificationChannel(
                    new NotificationChannel("tunnel", "Conexão Terraria", NotificationManager.IMPORTANCE_LOW));
            builder = new Notification.Builder(this, "tunnel");
        } else {
            builder = new Notification.Builder(this);
        }
        startForeground(1, builder.setContentTitle("Conexão Terraria")
                .setSmallIcon(android.R.drawable.stat_sys_upload).setContentText(message).build());
    }

    private void runTunnel(String host, String token) {
        while (!stopped) {
            try (Socket upstream = new Socket()) {
                tunnel = upstream;
                if (stopped) return;
                upstream.connect(new InetSocketAddress(host, 7443), 8000);
                SSLSocketFactory factory = (SSLSocketFactory) SSLSocketFactory.getDefault();
                try (SSLSocket relay = (SSLSocket) factory.createSocket(upstream, host, 7443, true)) {
                    SSLParameters parameters = relay.getSSLParameters();
                    parameters.setEndpointIdentificationAlgorithm("HTTPS");
                    relay.setSSLParameters(parameters);
                    relay.setSoTimeout(10000);
                    relay.startHandshake();
                    relay.getOutputStream().write((token + "\n").getBytes(StandardCharsets.US_ASCII));
                    relay.setSoTimeout(0);
                    if (relay.getInputStream().read() != 1) throw new IOException("Tunnel closed");
                    try (Socket local = new Socket()) {
                        game = local;
                        if (stopped) return;
                        local.connect(new InetSocketAddress("127.0.0.1", 7777), 4000);
                        Thread uplink = new Thread(() -> copyAndClose(local, relay), "terraria-uplink");
                        uplink.start();
                        copyAndClose(relay, local);
                        uplink.join();
                    }
                }
            } catch (IOException error) {
                // Retry when the network or game becomes available.
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
                return;
            }
            try { Thread.sleep(1500); } catch (InterruptedException interrupted) { return; }
        }
    }

    private static void copyAndClose(Socket from, Socket to) {
        try {
            InputStream input = from.getInputStream();
            OutputStream output = to.getOutputStream();
            byte[] buffer = new byte[8192];
            int length;
            while ((length = input.read(buffer)) != -1) output.write(buffer, 0, length);
        } catch (IOException closed) {
            // Either side may end the session.
        } finally {
            close(from);
            close(to);
        }
    }

    private static void close(Socket socket) {
        if (socket != null) try { socket.close(); } catch (IOException ignored) { }
    }

    @Override public void onDestroy() {
        stopped = true;
        close(tunnel);
        close(game);
        if (worker != null) worker.interrupt();
        super.onDestroy();
    }
}

