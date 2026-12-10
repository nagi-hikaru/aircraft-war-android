package edu.hitsz.network;

import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;

public final class NetworkClient {
    public static final OkHttpClient HTTP = new OkHttpClient.Builder()
            .pingInterval(20, TimeUnit.SECONDS)
            .build();

    private NetworkClient() {}
}
