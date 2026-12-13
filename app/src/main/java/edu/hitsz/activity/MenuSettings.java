package edu.hitsz.activity;

import android.content.Context;
import android.view.View;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.ViewFlipper;

import edu.hitsz.BuildConfig;
import edu.hitsz.R;
import edu.hitsz.music.GameAudioSettings;
import edu.hitsz.music.GameAudioSettings.Volume;
import edu.hitsz.utils.PlayerSettings;

/** 在首页共用的背景上切换设置列表、音量调节和关于页面。 */
final class MenuSettings {
    private static final int MENU = 0;
    private static final int AUDIO = 1;
    private static final int ABOUT = 2;

    private final ScrollView root;
    private final ViewFlipper sections;
    private final TextView title;
    private final TextView playerName;

    MenuSettings(ScrollView root, Runnable editPlayerName) {
        this.root = root;
        float density = root.getResources().getDisplayMetrics().density;
        root.findViewById(R.id.settings_panel).setBackground(new GameDialogPanel(density, 0));
        sections = root.findViewById(R.id.settings_sections);
        title = root.findViewById(R.id.settings_title);
        playerName = root.findViewById(R.id.settings_player_name);
        root.findViewById(R.id.settings_username).setOnClickListener(view -> editPlayerName.run());
        root.findViewById(R.id.settings_audio).setOnClickListener(view -> showSection(AUDIO));
        root.findViewById(R.id.settings_about).setOnClickListener(view -> showSection(ABOUT));

        bindVolume(R.id.volume_master, R.id.master_percent, Volume.MASTER);
        bindVolume(R.id.volume_music, R.id.music_percent, Volume.MUSIC);
        bindVolume(R.id.volume_effects, R.id.effects_percent, Volume.EFFECTS);
        TextView version = root.findViewById(R.id.about_version);
        version.setText(BuildConfig.VERSION_NAME);
    }

    void refreshName() {
        String name = PlayerSettings.getName(root.getContext());
        playerName.setText(name.isEmpty() ? root.getContext().getString(R.string.settings_no_name) : name);
    }

    void showMenu() {
        refreshName();
        showSection(MENU);
    }

    int getSection() {
        return sections.getDisplayedChild();
    }

    void showSection(int section) {
        int heading = R.string.home_settings;
        if (section == AUDIO) heading = R.string.settings_audio;
        if (section == ABOUT) heading = R.string.settings_about;
        title.setText(heading);
        sections.setDisplayedChild(section);
        root.scrollTo(0, 0);
        root.setAccessibilityPaneTitle(title.getText());
    }

    boolean goBack() {
        if (getSection() == MENU) return false;
        showMenu();
        return true;
    }

    private void bindVolume(int sliderId, int labelId, Volume channel) {
        Context context = root.getContext();
        SeekBar slider = root.findViewById(sliderId);
        TextView label = root.findViewById(labelId);
        int percent = GameAudioSettings.getVolume(context, channel);
        slider.setProgress(percent);
        label.setText(context.getString(R.string.volume_percent, percent));
        slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                label.setText(context.getString(R.string.volume_percent, progress));
                if (fromUser) GameAudioSettings.setVolume(context, channel, progress);
            }

            @Override public void onStartTrackingTouch(SeekBar bar) {}
            @Override public void onStopTrackingTouch(SeekBar bar) {}
        });
    }
}
