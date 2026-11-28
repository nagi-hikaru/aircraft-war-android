package edu.hitsz.rank;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ImageView;
import android.widget.TextView;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;

import edu.hitsz.R;

public final class RankAdapter extends BaseAdapter {
    private final LayoutInflater inflater;
    private final List<Rank> rows = new ArrayList<>();

    private final NumberFormat numberFormat = NumberFormat.getIntegerInstance();
    private final Bitmap[] medals;

    private static final int[][] ROW_COLORS = {
            {0xFF4F280C, 0xFF885912, 0xFFFFCB55, 0xFFFFE58A},
            {0xFF163575, 0xFF235EAB, 0xFF9CD8FF, 0xFFE4F5FF},
            {0xFF462A43, 0xFF814733, 0xFFFFB77C, 0xFFFFD9A8},
            {0xFF0A2155, 0xFF143D81, 0xFF3B7AC3, 0xFFF1F8FF}
    };

    public RankAdapter(Context context) {
        inflater = LayoutInflater.from(context);
        medals = new Bitmap[] {
                loadMedal(context, R.drawable.rank_medal_gold),
                loadMedal(context, R.drawable.rank_medal_silver),
                loadMedal(context, R.drawable.rank_medal_bronze)
        };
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
        holder.name.setText(record.name);
        holder.score.setText(numberFormat.format(record.score));
        int[] colors = ROW_COLORS[Math.min(position, ROW_COLORS.length - 1)];
        boolean podium = position < medals.length;
        String place = numberFormat.format(position + 1);
        holder.position.setText(place);
        holder.position.setVisibility(podium ? View.GONE : View.VISIBLE);
        holder.medal.setVisibility(podium ? View.VISIBLE : View.GONE);
        holder.medal.setImageBitmap(podium ? medals[position] : null);
        holder.medal.setContentDescription(podium ? place : null);
        holder.score.setTextColor(colors[3]);
        convertView.setMinimumHeight(Math.round(parent.getResources().getDisplayMetrics().density
                * (podium ? 46 : 33)));
        convertView.setBackground(new RowPanel(colors));
        return convertView;
    }

    private static Bitmap loadMedal(Context context, int resourceId) {
        Bitmap source = BitmapFactory.decodeResource(context.getResources(), resourceId);
        Bitmap medal = Bitmap.createBitmap(source.getWidth(), source.getHeight(), Bitmap.Config.ARGB_8888);
        // Keep the original artwork inside the medal's silhouette, including its wings.
        Path outline = new Path();
        outline.moveTo(3, 23);
        int[] points = {
                24, 31, 22, 14, 35, 24, 47, 18, 57, 1, 67, 19, 81, 25,
                92, 14, 90, 31, 112, 23, 108, 46, 103, 54, 102, 61,
                91, 68, 80, 72, 64, 83, 56, 85, 43, 79, 32, 72, 21, 68, 15, 61, 7, 47
        };
        for (int i = 0; i < points.length; i += 2) {
            outline.lineTo(points[i], points[i + 1]);
        }
        outline.close();
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        paint.setShader(new BitmapShader(source, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP));
        new Canvas(medal).drawPath(outline, paint);
        return medal;
    }

    private static final class RowPanel extends Drawable {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path outline = new Path();
        private final int[] colors;
        private Shader gradient;
        private int alpha = 255;

        RowPanel(int[] colors) {
            this.colors = colors;
        }

        @Override
        protected void onBoundsChange(Rect bounds) {
            float inset = 1f;
            float left = bounds.left + inset;
            float right = bounds.right - inset;
            float top = bounds.top + inset;
            float bottom = bounds.bottom - inset;
            float corner = Math.max(0, Math.min(bounds.width() / 4f, bounds.height() * .23f));
            outline.rewind();
            outline.moveTo(left + corner, top);
            outline.lineTo(right - corner, top);
            outline.lineTo(right, top + corner);
            outline.lineTo(right, bottom - corner);
            outline.lineTo(right - corner, bottom);
            outline.lineTo(left + corner, bottom);
            outline.lineTo(left, bottom - corner);
            outline.lineTo(left, top + corner);
            outline.close();
            gradient = new LinearGradient(left, top, right, bottom, colors[0], colors[1],
                    Shader.TileMode.CLAMP);
        }

        @Override
        public void draw(Canvas canvas) {
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0xFFFFFFFF);
            paint.setAlpha(alpha);
            paint.setShader(gradient);
            canvas.drawPath(outline, paint);
            paint.setShader(null);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(1.5f);
            paint.setColor(colors[2]);
            paint.setAlpha(alpha);
            canvas.drawPath(outline, paint);
        }

        @Override
        public void setAlpha(int alpha) {
            this.alpha = alpha;
            invalidateSelf();
        }

        @Override
        public void setColorFilter(ColorFilter filter) {
            paint.setColorFilter(filter);
            invalidateSelf();
        }

        @Override
        public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }
    }

    private static final class RowHolder {
        final TextView position;
        final ImageView medal;
        final TextView name;
        final TextView score;

        RowHolder(View row) {
            position = row.findViewById(R.id.row_position);
            medal = row.findViewById(R.id.row_medal);
            name = row.findViewById(R.id.row_name);
            score = row.findViewById(R.id.row_score);
        }
    }
}
