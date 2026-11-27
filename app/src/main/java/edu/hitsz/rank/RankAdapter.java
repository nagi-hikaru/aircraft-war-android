package edu.hitsz.rank;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.TextView;

import com.google.android.material.color.MaterialColors;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import edu.hitsz.R;

public final class RankAdapter extends BaseAdapter {
    private final LayoutInflater inflater;
    private final List<Rank> rows = new ArrayList<>();

    private final Consumer<Rank> onDelete;

    public RankAdapter(Context context, Consumer<Rank> onDelete) {
        inflater = LayoutInflater.from(context);
        this.onDelete = onDelete;
    }

    public void replaceRows(List<Rank> records) {
        rows.clear();
        rows.addAll(records);
        notifyDataSetChanged();
    }

    @Override
    public int getCount() {
        return rows.size();
    }

    @Override
    public Rank getItem(int position) {
        return rows.get(position);
    }

    @Override
    public long getItemId(int position) {
        return position;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        if (convertView == null) {
            convertView = inflater.inflate(R.layout.item_rank, parent, false);
            convertView.setTag(new RowHolder(convertView));
        }

        RowHolder holder = (RowHolder) convertView.getTag();
        Rank record = getItem(position);
        holder.position.setText(String.valueOf(position + 1));
        holder.name.setText(record.name);
        holder.score.setText(String.valueOf(record.score));
        holder.delete.setContentDescription(parent.getContext().getString(
                R.string.rank_delete_description, position + 1, record.name));
        holder.delete.setOnClickListener(view -> onDelete.accept(record));

        boolean first = position == 0;
        holder.position.setTypeface(null, first ? Typeface.BOLD : Typeface.NORMAL);
        convertView.setBackgroundColor(first
                ? MaterialColors.getColor(parent,
                    com.google.android.material.R.attr.colorSecondaryContainer, Color.TRANSPARENT)
                : Color.TRANSPARENT);

        return convertView;
    }

    private static final class RowHolder {
        final TextView position;
        final TextView name;
        final TextView score;
        final Button delete;

        RowHolder(View row) {
            position = row.findViewById(R.id.row_position);
            name = row.findViewById(R.id.row_name);
            score = row.findViewById(R.id.row_score);
            delete = row.findViewById(R.id.row_delete);
        }
    }
}
