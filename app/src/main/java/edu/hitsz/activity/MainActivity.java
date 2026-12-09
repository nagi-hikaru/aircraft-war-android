package edu.hitsz.activity;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Insets;
import android.os.Bundle;
import android.text.InputFilter;
import android.view.View;
import android.view.WindowInsets;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.Toast;
import android.widget.ViewFlipper;

import androidx.activity.ComponentActivity;
import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;

import edu.hitsz.R;
import edu.hitsz.game.Difficulty;
import edu.hitsz.utils.PlayerSettings;

public class MainActivity extends ComponentActivity {
    static final String EXTRA_SHOW_RANK = "show_rank";
    static final String EXTRA_RANK_PLAYER_NAME = "rank_player_name";
    private static final int HOME = 0;
    private static final int MODE = 1;
    private static final int DIFFICULTY = 2;
    private static final int RANK = 3;
    private static final String MENU_PAGE = "menu_page";
    private static final String ONLINE_MODE = "online_mode";

    private final OnBackPressedCallback menuBack = new OnBackPressedCallback(false) {
        @Override
        public void handleOnBackPressed() {
            showPage(pages.getDisplayedChild() == DIFFICULTY ? MODE : HOME);
        }
    };

    private final ActivityResultLauncher<Intent> onlineGame = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), result -> {
                Intent data = result.getData();
                if (result.getResultCode() == Activity.RESULT_OK && data != null) {
                    openDifficulty(true);
                    startGame(Difficulty.fromKey(data.getStringExtra(Difficulty.EXTRA)));
                }
            });

    private ViewFlipper pages;
    private ImageButton audioButton;
    private View backButton;
    private boolean online;
    private GameDialog menuDialog;
    private MenuMatch matching;
    private MenuRank ranking;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setDecorFitsSystemWindows(false);
        setContentView(R.layout.activity_main);

        View root = findViewById(R.id.menu_root);
        root.setOnApplyWindowInsetsListener((view, insets) -> {
            Insets bars = insets.getInsets(
                    WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return WindowInsets.CONSUMED;
        });

        pages = findViewById(R.id.menu_pages);
        audioButton = findViewById(R.id.button_home_audio);
        backButton = findViewById(R.id.button_menu_back);
        MenuArtwork.bind(findViewById(R.id.menu_art_frame));
        matching = new MenuMatch(this, onlineGame::launch);
        getOnBackPressedDispatcher().addCallback(this, menuBack);

        findViewById(R.id.button_home_settings).setOnClickListener(view -> showPlayerSettings());
        findViewById(R.id.button_start).setOnClickListener(view -> openGameModes());
        findViewById(R.id.button_rank).setOnClickListener(view -> openRank(Difficulty.EASY, null));
        findViewById(R.id.button_mode_local).setOnClickListener(view -> openDifficulty(false));
        findViewById(R.id.button_mode_online).setOnClickListener(view -> openDifficulty(true));
        findViewById(R.id.button_easy).setOnClickListener(view -> startGame(Difficulty.EASY));
        findViewById(R.id.button_medium).setOnClickListener(view -> startGame(Difficulty.MEDIUM));
        findViewById(R.id.button_hell).setOnClickListener(view -> startGame(Difficulty.HELL));
        backButton.setOnClickListener(view -> menuBack.handleOnBackPressed());

        online = savedInstanceState != null && savedInstanceState.getBoolean(ONLINE_MODE);
        if (savedInstanceState == null) {
            showRequestedPage(getIntent());
        } else if (savedInstanceState.getInt(MENU_PAGE, HOME) == RANK) {
            openRank(Difficulty.fromKey(savedInstanceState.getString(Difficulty.EXTRA)),
                    savedInstanceState.getString(EXTRA_RANK_PLAYER_NAME));
        } else {
            showPage(savedInstanceState.getInt(MENU_PAGE, HOME));
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(MENU_PAGE, pages.getDisplayedChild());
        outState.putBoolean(ONLINE_MODE, online);
        if (pages.getDisplayedChild() == RANK) {
            outState.putString(Difficulty.EXTRA, ranking.getDifficulty().key);
            outState.putString(EXTRA_RANK_PLAYER_NAME, ranking.getPlayerName());
        }
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        showRequestedPage(intent);
    }

    @Override
    protected void onResume() {
        super.onResume();
        MenuArtwork.refreshAudioButton(audioButton);
        if (pages.getDisplayedChild() == RANK) ranking.refresh();
    }

    @Override
    protected void onStop() {
        matching.cancel();
        super.onStop();
    }

    @Override
    protected void onDestroy() {
        if (menuDialog != null) menuDialog.dismiss();
        if (ranking != null) ranking.hide();
        super.onDestroy();
    }

    private void showPage(int page) {
        if (pages.getDisplayedChild() == RANK && page != RANK) ranking.hide();
        pages.setDisplayedChild(page);
        audioButton.setVisibility(page == RANK ? View.GONE : View.VISIBLE);
        backButton.setVisibility(page == HOME ? View.GONE : View.VISIBLE);
        menuBack.setEnabled(page != HOME);
    }

    private void showRequestedPage(Intent intent) {
        if (intent.getBooleanExtra(EXTRA_SHOW_RANK, false)) {
            openRank(Difficulty.fromKey(intent.getStringExtra(Difficulty.EXTRA)),
                    intent.getStringExtra(EXTRA_RANK_PLAYER_NAME));
        } else {
            showPage(HOME);
        }
    }

    private void openRank(Difficulty difficulty, String name) {
        if (ranking == null) ranking = new MenuRank(this, findViewById(R.id.menu_rank));
        showPage(RANK);
        ranking.open(difficulty, name);
    }

    private void openGameModes() {
        if (!PlayerSettings.getName(this).isEmpty()) {
            showPage(MODE);
            return;
        }

        GameDialog dialog = new GameDialog(this, 0,
                R.string.dialog_cancel, R.string.player_open_settings);
        dialog.setMessage(getString(R.string.player_name_required));
        dialog.primary.setOnClickListener(view -> {
            dialog.dismiss();
            showPlayerSettings();
        });
        showMenuDialog(dialog);
    }

    private void openDifficulty(boolean online) {
        this.online = online;
        showPage(DIFFICULTY);
    }

    private void startGame(Difficulty difficulty) {
        String name = PlayerSettings.getName(this);
        if (name.isEmpty()) {
            Toast.makeText(this, R.string.player_name_required, Toast.LENGTH_SHORT).show();
            showPage(HOME);
            return;
        }
        if (online) {
            matching.start(difficulty, name);
        } else {
            startActivity(new Intent(this, GameActivity.class).putExtra(Difficulty.EXTRA, difficulty.key));
        }
    }

    private void showPlayerSettings() {
        GameDialog dialog = new GameDialog(this, R.string.home_settings,
                R.string.dialog_cancel, R.string.dialog_save);
        EditText input = dialog.showPlayerNameInput();
        input.setFilters(new InputFilter[]{new InputFilter.LengthFilter(24)});
        input.setText(PlayerSettings.getName(this));
        input.setSelection(input.length());
        dialog.primary.setOnClickListener(view -> {
            String name = input.getText().toString().trim();
            if (name.isEmpty()) {
                input.setError(getString(R.string.player_name_required));
                return;
            }
            PlayerSettings.setName(this, name);
            dialog.dismiss();
        });
        showMenuDialog(dialog);
    }

    private void showMenuDialog(GameDialog dialog) {
        menuDialog = dialog;
        dialog.setOnDismissListener(ignored -> {
            if (menuDialog == dialog) menuDialog = null;
        });
        dialog.show();
    }
}
