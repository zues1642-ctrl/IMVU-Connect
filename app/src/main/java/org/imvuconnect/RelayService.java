package org.imvuconnect;

import android.app.*;
import android.content.*;
import android.os.*;
import org.json.JSONObject;
import java.net.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.*;

public class RelayService extends Service {

    public static volatile boolean running = false;
    public static volatile String status = "Offline";
    public static volatile String draft = "";
    public static volatile String draftId = "";

    private String endpoint = "";
    private String token = "";

    private ScheduledExecutorService executor;
    private volatile boolean active;
    private volatile javax.net.ssl.HttpsURLConnection connection;

    private int failures = 0;

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public int onStartCommand(
        Intent intent, int flags, int startId) {

        if(intent == null ||
            "STOP".equals(intent.getAction())) {
            shutdown();
            return START_NOT_STICKY;
        }


        if("SHARE".equals(intent.getAction())) {
            String text = intent.getStringExtra("text");

            if(active && executor != null &&
                text != null && !text.trim().isEmpty()) {
                try {
                    executor.execute(() -> share(text));
                } catch(RejectedExecutionException ignored) {}
            } else if(!active) {
                stopSelf();
            }

            return START_NOT_STICKY;
        }

        if(active) return START_NOT_STICKY;

        endpoint = intent.getStringExtra("endpoint");
        token = intent.getStringExtra("token");

        if(endpoint == null || token == null) {
            shutdown();
            return START_NOT_STICKY;
        }

        endpoint = endpoint.trim();
        token = token.trim();

        try {
            URI uri = new URI(endpoint);

            if(!"https".equals(uri.getScheme()) ||
                uri.getHost() == null ||
                uri.getUserInfo() != null ||
                uri.getQuery() != null ||
                uri.getFragment() != null ||
                !(uri.getPath().isEmpty() ||
                  uri.getPath().equals("/")) ||
                !token.matches("[a-f0-9]{64}")) {
                throw new Exception();
            }
        } catch(Exception e) {
            shutdown();
            return START_NOT_STICKY;
        }

        startForeground(
            RelayNotification.ID,
            RelayNotification.create(
                this,"Connecting to relay"));

        active = true;
        running = true;
        status = "Connecting";

        executor =
            Executors.newSingleThreadScheduledExecutor();

        executor.execute(this::poll);

        return START_NOT_STICKY;
    }

    private void updateStatus(String value) {
        if(!active) return;

        status = value;

        NotificationManager manager =
            getSystemService(NotificationManager.class);

        manager.notify(
            RelayNotification.ID,
            RelayNotification.create(this,value));
    }


    private void share(String text) {
        if(!active) return;

        javax.net.ssl.HttpsURLConnection c = null;

        try {
            URL url = new URL(
                endpoint.replaceAll("/$","")
                + "/phone/share");

            c = (javax.net.ssl.HttpsURLConnection)
                url.openConnection();

            connection = c;

            if(!active) return;

            c.setInstanceFollowRedirects(false);
            c.setConnectTimeout(8000);
            c.setReadTimeout(8000);
            c.setRequestMethod("POST");
            c.setRequestProperty(
                "Authorization","Bearer "+token);
            c.setRequestProperty(
                "Content-Type","application/json");
            c.setDoOutput(true);

            byte[] body = new JSONObject()
                .put("text",text)
                .toString()
                .getBytes(StandardCharsets.UTF_8);

            if(body.length > 65536)
                throw new IOException();

            try(OutputStream out = c.getOutputStream()) {
                out.write(body);
            }

            int code = c.getResponseCode();

            updateStatus(code == 200
                ? "Message shared with relay"
                : "Share failed: HTTP "+code);

        } catch(Exception e) {
            updateStatus("Message sharing failed");
        } finally {
            if(c != null) c.disconnect();
            connection = null;
        }
    }

    private void poll() {

        if(!active) return;

        javax.net.ssl.HttpsURLConnection c = null;

        try {
            URL url = new URL(
                endpoint.replaceAll("/$","")
                + "/phone/poll");

            c = (javax.net.ssl.HttpsURLConnection)
                url.openConnection();

            connection = c;

            c.setInstanceFollowRedirects(false);
            c.setConnectTimeout(8000);
            c.setReadTimeout(8000);
            c.setRequestMethod("POST");
            c.setRequestProperty(
                "Authorization","Bearer "+token);
            c.setRequestProperty(
                "Content-Type","application/json");
            c.setDoOutput(true);

            try(OutputStream out = c.getOutputStream()) {
                out.write("{}".getBytes(
                    StandardCharsets.UTF_8));
            }

            int code = c.getResponseCode();

            if(code != 200)
                throw new IOException("HTTP "+code);

            ByteArrayOutputStream buffer =
                new ByteArrayOutputStream();

            try(InputStream in = c.getInputStream()) {

                byte[] bytes = new byte[4096];
                int count;

                while((count = in.read(bytes)) != -1) {

                    if(buffer.size()+count > 65536)
                        throw new IOException();

                    buffer.write(bytes,0,count);
                }
            }

            JSONObject response =
                new JSONObject(buffer.toString("UTF-8"));

            if(!active) return;

            String id = response.optString("id");

            if(!id.isEmpty() && !id.equals(draftId)) {
                draft = response.optString("draft");
                draftId = id;
            }

            failures = 0;

            updateStatus(draft.isEmpty()
                ? "Relay connected"
                : "Draft ready for review");

        } catch(Exception e) {

            if(active) {
                failures = Math.min(failures+1,5);

                String reason = e.getClass().getSimpleName();

                if(e.getMessage()!=null &&
                    e.getMessage().matches("HTTP [0-9]+"))
                    reason = e.getMessage();

                updateStatus("Reconnecting: "+reason);
            }

        } finally {
            if(c != null) c.disconnect();
            connection = null;
        }

        if(active && executor != null) {

            long delay = failures == 0
                ? 10
                : Math.min(120,10L*(1L << failures));

            try {
                executor.schedule(
                    this::poll,delay,TimeUnit.SECONDS);
            } catch(RejectedExecutionException ignored) {}
        }
    }

    private void shutdown() {
        active = false;
        running = false;

        if(executor != null)
            executor.shutdownNow();

        if(connection != null)
            connection.disconnect();

        token = "";
        endpoint = "";
        draft = "";
        draftId = "";
        status = "Offline";

        stopForeground(STOP_FOREGROUND_REMOVE);
        stopSelf();
    }

    @Override
    public void onTimeout(int startId,int fgsType) {
        shutdown();
    }

    @Override
    public void onDestroy() {
        shutdown();
        super.onDestroy();
    }
}
