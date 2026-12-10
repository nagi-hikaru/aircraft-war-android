package edu.hitsz.network;

import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;

/** 联机 WebSocket 与云排行榜请求共用的 OkHttp 客户端。 */
public final class NetworkClient {
    public static final OkHttpClient HTTP = new OkHttpClient.Builder()
            .pingInterval(20, TimeUnit.SECONDS)
            .build();

    private NetworkClient() {}
}
