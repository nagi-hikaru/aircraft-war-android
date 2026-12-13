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
import edu.hitsz.music.GameAudioSettings;
import edu.hitsz.utils.PlayerSettings;

/** 首页入口，管理共用背景上的菜单、难度选择和排行榜，并发起游戏页面跳转。 */
public class MainActivity extends ComponentActivity {
    static final String EXTRA_SHOW_RANK = "show_rank";
    static final String EXTRA_RANK_PLAYER_NAME = "rank_player_name";
    static final String EXTRA_RANK_CLOUD = "rank_cloud";
    private static final int HOME = 0;
    private static final int DIFFICULTY = 1;
    private static final int RANK = 2;
    private static final int SETTINGS = 3;
    private static final int LOBBY = 4;
    private static final int SAVED_MODE_PAGE = 1;
    private static final int SAVED_DIFFICULTY_PAGE = 2;
    private static final int SAVED_RANK_PAGE = 3;
    private static final int SAVED_SETTINGS_PAGE = 4;
    private static final int SAVED_LOBBY_PAGE = 5;
    private static final String SETTINGS_SECTION = "settings_section";
    private static final String MENU_PAGE = "menu_page";
    private static final String GAME_MODE = "game_mode";
    private static final String MODE_EXPANDED = "mode_expanded";
    private static final String RANK_EXPANDED = "rank_expanded";

    private enum GameMode { SINGLE, RANDOM, CREATE_ROOM }
    private enum HomeSplit { NONE, GAME, RANK }

    private final OnBackPressedCallback menuBack = new OnBackPressedCallback(false) {
        @Override
        public void handleOnBackPressed() {
            int page = pages.getDisplayedChild();
            if (page == SETTINGS && settings.goBack()) return;
            showPage(page == DIFFICULTY && mode != GameMode.SINGLE ? LOBBY : HOME);
        }
    };

    private final ActivityResultLauncher<Intent> onlineGame = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), result -> {
                Intent data = result.getData();
                if (result.getResultCode() == Activity.RESULT_OK && data != null) {
                    if (data.getBooleanExtra(GameActivity.EXTRA_FRIEND_MATCH, false)) {
                        showPage(LOBBY);
                        return;
                    }
                    openDifficulty(GameMode.RANDOM);
                    startGame(Difficulty.fromKey(data.getStringExtra(Difficulty.EXTRA)));
                }
            });

    private ViewFlipper pages;
    private MenuArtwork artwork;
    private View menuBackground;
    private ImageButton audioButton;
    private View backButton;
    private View startButton;
    private View singlePlayerButton;
    private View multiplayerButton;
    private View rankButton;
    private View localRankButton;
    private View cloudRankButton;
    private HomeSplit homeSplit = HomeSplit.NONE;
    private GameMode mode = GameMode.SINGLE;
    private MenuLobby lobby;
    private GameDialog menuDialog;
    private MenuMatch matching;
    private MenuRank ranking;
    private MenuSettings settings;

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
        menuBackground = findViewById(R.id.menu_background);
        audioButton = findViewById(R.id.button_home_audio);
        backButton = findViewById(R.id.button_menu_back);
        startButton = findViewById(R.id.button_start);
        singlePlayerButton = findViewById(R.id.button_mode_local);
        multiplayerButton = findViewById(R.id.button_mode_online);
        rankButton = findViewById(R.id.button_rank);
        localRankButton = findViewById(R.id.button_rank_local);
        cloudRankButton = findViewById(R.id.button_rank_cloud);
        artwork = new MenuArtwork(findViewById(R.id.menu_art_frame));
        matching = new MenuMatch(this, onlineGame::launch);
        lobby = new MenuLobby(this, onlineGame::launch);
        getOnBackPressedDispatcher().addCallback(this, menuBack);

        menuBackground.setOnClickListener(view -> collapseHomeSplit());
        audioButton.setOnClickListener(view -> {
            collapseHomeSplit();
            GameAudioSettings.setEnabled(this, !GameAudioSettings.isEnabled(this));
            MenuArtwork.refreshAudioButton(audioButton);
        });
        settings = new MenuSettings(findViewById(R.id.menu_settings), this::editPlayerName);
        findViewById(R.id.button_home_settings).setOnClickListener(view -> showPage(SETTINGS));
        startButton.setOnClickListener(view -> openGameModes());
        rankButton.setOnClickListener(view -> setHomeSplit(HomeSplit.RANK, true));
        localRankButton.setOnClickListener(view -> openRank(Difficulty.EASY, null, false));
        cloudRankButton.setOnClickListener(view -> openRank(Difficulty.EASY, null, true));
        singlePlayerButton.setOnClickListener(view -> openDifficulty(GameMode.SINGLE));
        multiplayerButton.setOnClickListener(view -> showPage(LOBBY));
        findViewById(R.id.button_random_match).setOnClickListener(view -> openDifficulty(GameMode.RANDOM));
        findViewById(R.id.button_create_room).setOnClickListener(view -> openDifficulty(GameMode.CREATE_ROOM));
        findViewById(R.id.button_join_room).setOnClickListener(view -> lobby.promptCode());
        findViewById(R.id.button_easy).setOnClickListener(view -> startGame(Difficulty.EASY));
        findViewById(R.id.button_medium).setOnClickListener(view -> startGame(Difficulty.MEDIUM));
        findViewById(R.id.button_hell).setOnClickListener(view -> startGame(Difficulty.HELL));
        backButton.setOnClickListener(view -> menuBack.handleOnBackPressed());

        if (savedInstanceState == null) {
            showRequestedPage(getIntent());
        } else {
            mode = GameMode.valueOf(savedInstanceState.getString(GAME_MODE, GameMode.SINGLE.name()));
            int savedPage = savedInstanceState.getInt(MENU_PAGE, HOME);
            if (savedPage == SAVED_RANK_PAGE) {
                openRank(Difficulty.fromKey(savedInstanceState.getString(Difficulty.EXTRA)),
                        savedInstanceState.getString(EXTRA_RANK_PLAYER_NAME),
                        savedInstanceState.getBoolean(EXTRA_RANK_CLOUD));
            } else if (savedPage == SAVED_LOBBY_PAGE) {
                showPage(LOBBY);
            } else if (savedPage == SAVED_DIFFICULTY_PAGE) {
                showPage(DIFFICULTY);
            } else if (savedPage == SAVED_SETTINGS_PAGE) {
                showPage(SETTINGS);
                settings.showSection(savedInstanceState.getInt(SETTINGS_SECTION));
            } else {
                showPage(HOME);
                // 重建时仍停留在首页，恢复当时展开的按钮。
                if (savedInstanceState.getBoolean(RANK_EXPANDED)) {
                    setHomeSplit(HomeSplit.RANK, false);
                } else if (savedInstanceState.getBoolean(MODE_EXPANDED, savedPage == SAVED_MODE_PAGE)) {
                    setHomeSplit(HomeSplit.GAME, false);
                }
            }
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        int page = pages.getDisplayedChild();
        outState.putString(GAME_MODE, mode.name());
        if (page == RANK) {
            outState.putInt(MENU_PAGE, SAVED_RANK_PAGE);
            outState.putString(Difficulty.EXTRA, ranking.getDifficulty().key);
            outState.putString(EXTRA_RANK_PLAYER_NAME, ranking.getPlayerName());
            outState.putBoolean(EXTRA_RANK_CLOUD, ranking.isCloud());
        } else if (page == LOBBY) {
            outState.putInt(MENU_PAGE, SAVED_LOBBY_PAGE);
        } else if (page == DIFFICULTY) {
            outState.putInt(MENU_PAGE, SAVED_DIFFICULTY_PAGE);
        } else if (page == SETTINGS) {
            outState.putInt(MENU_PAGE, SAVED_SETTINGS_PAGE);
            outState.putInt(SETTINGS_SECTION, settings.getSection());
        } else {
            outState.putBoolean(MODE_EXPANDED, homeSplit == HomeSplit.GAME);
            outState.putBoolean(RANK_EXPANDED, homeSplit == HomeSplit.RANK);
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
        lobby.setBackground(false);
        MenuArtwork.refreshAudioButton(audioButton);
        if (pages.getDisplayedChild() == RANK) ranking.refresh();
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (artwork != null) {
            artwork.setAnimationRunning(hasFocus);
        }
    }

    @Override
    protected void onStop() {
        artwork.setAnimationRunning(false);
        matching.cancel();
        lobby.setBackground(true);
        super.onStop();
    }

    @Override
    protected void onDestroy() {
        lobby.close();
        if (menuDialog != null) menuDialog.dismiss();
        if (ranking != null) ranking.hide();
        super.onDestroy();
    }

    private void showPage(int page) {
        // 离开排行榜时取消其异步查询。页面切换只替换内容区。
        if (pages.getDisplayedChild() == RANK && page != RANK) ranking.hide();
        if (pages.getDisplayedChild() == LOBBY && page != LOBBY) lobby.close();
        if (page == SETTINGS) settings.showMenu();
        pages.setDisplayedChild(page);
        audioButton.setVisibility(page == RANK ? View.GONE : View.VISIBLE);
        artwork.setButtonGlowEnabled(page != RANK);
        if (page == HOME) {
            setHomeSplit(HomeSplit.NONE, false);
        } else {
            updateNavigationControls();
        }
    }

    private void updateNavigationControls() {
        boolean onHome = pages.getDisplayedChild() == HOME;
        boolean dismissOnTap = onHome && homeSplit != HomeSplit.NONE;
        backButton.setVisibility(onHome ? View.GONE : View.VISIBLE);
        menuBackground.setClickable(dismissOnTap);
        menuBack.setEnabled(!onHome || dismissOnTap);
    }

    private void showRequestedPage(Intent intent) {
        if (intent.getBooleanExtra(EXTRA_SHOW_RANK, false)) {
            openRank(Difficulty.fromKey(intent.getStringExtra(Difficulty.EXTRA)),
                    intent.getStringExtra(EXTRA_RANK_PLAYER_NAME), intent.getBooleanExtra(EXTRA_RANK_CLOUD, false));
        } else {
            showPage(HOME);
        }
    }

    private void openRank(Difficulty difficulty, String name, boolean cloud) {
        if (ranking == null) ranking = new MenuRank(this, findViewById(R.id.menu_rank));
        showPage(RANK);
        ranking.open(difficulty, name, cloud);
    }

    private void openGameModes() {
        if (!PlayerSettings.getName(this).isEmpty()) {
            setHomeSplit(HomeSplit.GAME, true);
            return;
        }

        collapseHomeSplit();
        GameDialog dialog = new GameDialog(this, 0,
                R.string.dialog_cancel, R.string.player_open_settings);
        dialog.setMessage(getString(R.string.player_name_required));
        dialog.primary.setOnClickListener(view -> {
            dialog.dismiss();
            showPage(SETTINGS);
        });
        showMenuDialog(dialog);
    }

    private void collapseHomeSplit() {
        if (pages.getDisplayedChild() == HOME && homeSplit != HomeSplit.NONE) {
            setHomeSplit(HomeSplit.NONE, false);
        }
    }

    private void setHomeSplit(HomeSplit split, boolean animate) {
        homeSplit = split;
        showSplit(startButton, singlePlayerButton, multiplayerButton, split == HomeSplit.GAME, animate);
        showSplit(rankButton, localRankButton, cloudRankButton, split == HomeSplit.RANK, animate);
        updateNavigationControls();
    }

    private void showSplit(View parent, View left, View right, boolean expanded, boolean animate) {
        parent.animate().cancel();
        parent.setClickable(!expanded);
        parent.setEnabled(!expanded);
        parent.setAlpha(1f);
        if (expanded && animate) {
            parent.animate().alpha(0f).setDuration(120)
                    .withEndAction(() -> parent.setVisibility(View.INVISIBLE)).start();
        } else {
            parent.setVisibility(expanded ? View.INVISIBLE : View.VISIBLE);
        }
        showSplitHalf(left, expanded, 1, animate);
        showSplitHalf(right, expanded, -1, animate);
    }

    private void showSplitHalf(View button, boolean expanded, int direction, boolean animate) {
        button.animate().cancel();
        button.setVisibility(expanded ? View.VISIBLE : View.INVISIBLE);
        button.setTranslationX(0);
        button.setAlpha(1f);
        if (expanded && animate) {
            button.setTranslationX(direction * button.getWidth() * .10f);
            button.setAlpha(0f);
            button.animate().translationX(0).alpha(1f).setDuration(250).start();
        }
    }

    private void openDifficulty(GameMode mode) {
        this.mode = mode;
        showPage(DIFFICULTY);
    }

    private void startGame(Difficulty difficulty) {
        String name = PlayerSettings.getName(this);
        if (name.isEmpty()) {
            Toast.makeText(this, R.string.player_name_required, Toast.LENGTH_SHORT).show();
            showPage(HOME);
            return;
        }
        if (mode == GameMode.CREATE_ROOM) {
            showPage(LOBBY);
            lobby.create(difficulty, name);
        } else if (mode == GameMode.RANDOM) {
            matching.start(difficulty, name);
        } else {
            startActivity(new Intent(this, GameActivity.class).putExtra(Difficulty.EXTRA, difficulty.key));
        }
    }

    private void editPlayerName() {
        GameDialog dialog = new GameDialog(this, R.string.player_name,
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
            settings.refreshName();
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
