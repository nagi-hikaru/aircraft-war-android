package edu.hitsz.rank.dao;

import android.content.Context;
import android.util.AtomicFile;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import edu.hitsz.rank.Rank;

public final class FileRankDao implements RankDao {
    private static final Comparator<Rank> RANK_ORDER =
            Comparator.comparingInt((Rank rank) -> rank.score).reversed()
                    .thenComparingLong(rank -> rank.createdAt)
                    .thenComparing(rank -> rank.id);

    private final AtomicFile file;

    public FileRankDao(Context context) {
        file = new AtomicFile(new File(context.getApplicationContext().getFilesDir(), "rank.json"));
    }

    @Override
    public List<Rank> list() {
        List<Rank> ranks = new ArrayList<>();
        try {
            JSONArray data = new JSONArray(new String(file.readFully(), StandardCharsets.UTF_8));
            for (int index = 0; index < data.length(); index++) {
                JSONObject item = data.getJSONObject(index);
                ranks.add(new Rank(item.getString("id"), item.getString("name"),
                        item.getInt("score"), item.getLong("createdAt")));
            }
        } catch (FileNotFoundException error) {
            if (file.getBaseFile().exists()) {
                throw new IllegalStateException("Cannot read rank.json", error);
            }
        } catch (IOException | JSONException error) {
            throw new IllegalStateException("Cannot read rank.json", error);
        }
        ranks.sort(RANK_ORDER);
        return ranks;
    }

    @Override
    public void insert(Rank rank) {
        List<Rank> ranks = list();
        for (Rank existing : ranks) {
            if (existing.id.equals(rank.id)) return;
        }
        ranks.add(rank);
        write(ranks);
    }

    @Override
    public boolean delete(String id) {
        List<Rank> ranks = list();
        if (!ranks.removeIf(rank -> rank.id.equals(id))) return false;
        write(ranks);
        return true;
    }

    private void write(List<Rank> ranks) {
        FileOutputStream stream = null;
        try {
            JSONArray data = new JSONArray();
            for (Rank rank : ranks) {
                JSONObject item = new JSONObject();
                item.put("id", rank.id);
                item.put("name", rank.name);
                item.put("score", rank.score);
                item.put("createdAt", rank.createdAt);
                data.put(item);
            }
            stream = file.startWrite();
            stream.write(data.toString().getBytes(StandardCharsets.UTF_8));
            file.finishWrite(stream);
        } catch (IOException | JSONException error) {
            if (stream != null) file.failWrite(stream);
            throw new IllegalStateException("Cannot write rank.json", error);
        }
    }
}
