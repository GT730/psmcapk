package com.gt730.psmcpro;

import android.content.Context;
import android.content.res.AssetManager;
import android.util.Log;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.HashMap;
import java.util.Map;

public class WebServer {
    private static final String TAG = "PSMC-SRV";
    private ServerSocket serverSocket;
    private int port;
    private volatile boolean running = false;
    private Thread loopThread;
    private final Context ctx;

    public WebServer(Context ctx) {
        this.ctx = ctx;
    }

    public synchronized boolean start() {
        if (running) return true;
        try {
            serverSocket = new ServerSocket(0);
            port = serverSocket.getLocalPort();
            running = true;
            loopThread = new Thread(new Runnable() {
                @Override
                public void run() {
                    while (running) {
                        Socket client = null;
                        try {
                            client = serverSocket.accept();
                            handle(client);
                        } catch (Exception e) {
                            if (running) Log.w(TAG, "accept err " + e.getMessage());
                        } finally {
                            if (client != null) { try { client.close(); } catch (Exception ignore) {} }
                        }
                    }
                }
            }, "psmc-http");
            loopThread.setDaemon(true);
            loopThread.start();
            Log.i(TAG, "started on port " + port);
            return true;
        } catch (Exception e) {
            Log.e(TAG, "start fail " + e);
            try { if (serverSocket != null) serverSocket.close(); } catch (Exception ignore) {}
            serverSocket = null;
            running = false;
            return false;
        }
    }

    public synchronized void stop() {
        running = false;
        try { if (serverSocket != null) serverSocket.close(); } catch (Exception ignore) {}
        serverSocket = null;
    }

    public int getPort() { return port; }

    private void handle(Socket client) throws Exception {
        try {
            client.setSoTimeout(10000);
            InputStream in = client.getInputStream();
            OutputStream out = client.getOutputStream();
            String line = readLine(in);
            if (line == null) return;
            String[] parts = line.split(" ");
            if (parts.length < 2) return;
            String path = parts[1];
            // 读掉剩余头部
            String h;
            while ((h = readLine(in)) != null && h.length() > 0) { }
            serve(path, out);
            out.flush();
        } finally {
        }
    }

    private String readLine(InputStream in) throws IOException {
        ByteArrayOutputStream buf = new ByteArrayOutputStream();
        int c;
        while ((c = in.read()) != -1) {
            if (c == '\n') break;
            buf.write(c);
        }
        if (buf.size() == 0 && c == -1) return null;
        String s = buf.toString("UTF-8").trim();
        return s;
    }

    private static final Map<String,String> MIME = new HashMap<>();

    static {
        MIME.put("html", "text/html; charset=utf-8");
        MIME.put("js", "application/javascript; charset=utf-8");
        MIME.put("css", "text/css; charset=utf-8");
        MIME.put("json", "application/json; charset=utf-8");
        MIME.put("svg", "image/svg+xml");
        MIME.put("png", "image/png");
        MIME.put("jpg", "image/jpeg");
        MIME.put("jpeg", "image/jpeg");
        MIME.put("ico", "image/x-icon");
        MIME.put("woff", "font/woff");
        MIME.put("woff2", "font/woff2");
        MIME.put("ttf", "font/ttf");
        MIME.put("eot", "application/vnd.ms-fontobject");
        MIME.put("webmanifest", "application/manifest+json");
        MIME.put("txt", "text/plain; charset=utf-8");
    }

    private void serve(String path, OutputStream out) throws IOException {
        if (path == null || path.equals("/")) {
            sendFile("index.html", out);
            return;
        }
        int q = path.indexOf('?');
        if (q >= 0) path = path.substring(0, q);
        if (path.startsWith("/")) path = path.substring(1);
        try {
            sendFile(path, out);
        } catch (IOException notFound) {
            sendNotFound(out);
        }
    }

    private void sendNotFound(OutputStream out) throws IOException {
        byte[] body = "404 Not Found".getBytes("UTF-8");
        out.write(("HTTP/1.1 404 Not Found\r\nContent-Type: text/plain; charset=utf-8\r\nContent-Length: " + body.length + "\r\nConnection: close\r\n\r\n").getBytes("UTF-8"));
        out.write(body);
    }

    private void sendFile(String assetPath, OutputStream out) throws IOException {
        AssetManager am = ctx.getAssets();
        byte[] data = null;
        int phase = 0;
        try {
            InputStream is = am.open(assetPath);
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            byte[] buf = new byte[65536];
            int n;
            while ((n = is.read(buf)) != -1) bos.write(buf, 0, n);
            is.close();
            data = bos.toByteArray();
            phase = 1;
        } catch (IOException e) {
            if (phase == 0) {
                // 尝试 web 子目录一层（部分 -A 部署模式）
                try {
                    InputStream is = am.open("web/" + assetPath);
                    ByteArrayOutputStream bos = new ByteArrayOutputStream();
                    byte[] buf = new byte[65536];
                    int n;
                    while ((n = is.read(buf)) != -1) bos.write(buf, 0, n);
                    is.close();
                    data = bos.toByteArray();
                    phase = 1;
                } catch (IOException e2) { }
            }
            if (data == null) {
                throw new IOException("asset not found: " + assetPath);
            }
        }
        String ext = "";
        int dot = assetPath.lastIndexOf('.');
        if (dot >= 0) ext = assetPath.substring(dot + 1).toLowerCase();
        String mime = MIME.get(ext);
        if (mime == null) mime = "application/octet-stream";
        out.write(("HTTP/1.1 200 OK\r\nContent-Type: " + mime + "\r\nContent-Length: " + data.length + "\r\nConnection: close\r\n\r\n").getBytes("UTF-8"));
        out.write(data);
    }
}