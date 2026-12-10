package edu.hitsz.network.rank;

import android.os.Handler;
import android.os.Looper;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

import edu.hitsz.BuildConfig;
import edu.hitsz.game.Difficulty;
import edu.hitsz.network.NetworkClient;
import edu.hitsz.rank.Rank;
import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.HttpUrl;
import okhttp3.MediaType;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

/** Requests share the game's network client and deliver callbacks on the main thread. */
public final class CloudRankClient {
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final MediaType JSON = MediaType.get("application/json; charset=utf-8");
    private static final HttpUrl BASE = HttpUrl.parse(BuildConfig.RANK_SERVER_URL.trim());

    private CloudRankClient() {}

    public static Call list(Difficulty difficulty, Consumer<List<Rank>> success, Runnable failure) {
        Request.Builder request = entries(difficulty);
        if (request == null) return unavailable(failure);
        return execute(request.get().build(), response -> {
            JSONArray array = new JSONArray(readBody(response));
            List<Rank> records = new ArrayList<>(array.length());
            for (int i = 0; i < array.length(); i++) {
                JSONObject entry = array.getJSONObject(i);
                String name = entry.getString("name");
                records.add(new Rank(name, name, entry.getLong("score"), 0, difficulty));
            }
            return records;
        }, success, failure);
    }

    public static void saveBest(Difficulty difficulty, String name, int score,
                                Consumer<Boolean> success, Runnable failure) {
        Request.Builder request = entries(difficulty);
        if (request == null) {
            unavailable(failure);
            return;
        }
        String payload = "{\"name\":" + JSONObject.quote(name) + ",\"score\":" + score + "}";
        execute(request.post(RequestBody.create(payload, JSON)).build(), response -> {
            String outcome = new JSONObject(readBody(response)).getString("outcome");
            switch (outcome) {
                case "created":
                case "improved": return true;
                case "unchanged": return false;
                default: throw new JSONException("Unknown score outcome");
            }
        }, success, failure);
    }

    public static void delete(Difficulty difficulty, String name, Runnable success, Runnable failure) {
        HttpUrl url = entriesUrl(difficulty);
        if (url == null) {
            unavailable(failure);
            return;
        }
        // The server trims names. Keep literal dot usernames from becoming path navigation.
        String segment = name.equals(".") || name.equals("..") ? name + " " : name;
        Request request = new Request.Builder().url(url.newBuilder().addPathSegment(segment).build())
                .delete().build();
        execute(request, response -> {
            if (response.code() != 204 && response.code() != 404) throw new IOException("Delete failed");
            return null;
        }, ignored -> success.run(), failure);
    }

    private static HttpUrl entriesUrl(Difficulty difficulty) {
        if (BASE == null || (!BuildConfig.DEBUG && !BASE.isHttps())) return null;
        return BASE.newBuilder().addPathSegments("api/v1/leaderboards")
                .addPathSegment(difficulty.key).addPathSegment("entries").build();
    }

    private static Request.Builder entries(Difficulty difficulty) {
        HttpUrl url = entriesUrl(difficulty);
        return url == null ? null : new Request.Builder().url(url);
    }

    private static Call unavailable(Runnable failure) {
        MAIN.post(failure);
        return null;
    }

    private static String readBody(Response response) throws IOException {
        if (!response.isSuccessful() || response.body() == null) throw new IOException("Leaderboard request failed");
        return response.body().string();
    }

    private interface Decoder<T> {
        T decode(Response response) throws IOException, JSONException;
    }

    private static <T> Call execute(Request request, Decoder<T> decoder, Consumer<T> success, Runnable failure) {
        Call call = NetworkClient.HTTP.newCall(request);
        call.timeout().timeout(8, TimeUnit.SECONDS);
        call.enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException error) {
                MAIN.post(failure);
            }

            @Override
            public void onResponse(Call call, Response response) {
                try (Response received = response) {
                    T result = decoder.decode(received);
                    MAIN.post(() -> success.accept(result));
                } catch (IOException | JSONException error) {
                    onFailure(call, new IOException(error));
                }
            }
        });
        return call;
    }
}
