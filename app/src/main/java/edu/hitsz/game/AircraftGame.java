package edu.hitsz.game;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.PointF;
import android.graphics.Rect;
import android.graphics.Shader;
import android.util.Log;
import android.view.MotionEvent;
import android.view.ViewConfiguration;

import androidx.core.graphics.ColorUtils;

import edu.hitsz.R;
import edu.hitsz.aircraft.instance.AbstractEnemy;
import edu.hitsz.aircraft.instance.HeroAircraft;
import edu.hitsz.Image.ChargeBarOverlay;
import edu.hitsz.Image.FreezeOverlay;
import edu.hitsz.Image.HealingOverlay;
import edu.hitsz.Image.ImageManager;
import edu.hitsz.Image.InvincibilityOverlay;
import edu.hitsz.basic.AbstractFlyingObject;
import edu.hitsz.bullet.BaseBullet;
import edu.hitsz.factory.BossFactory;
import edu.hitsz.factory.EliteFactory;
import edu.hitsz.factory.ElitePlusFactory;
import edu.hitsz.factory.EliteProFactory;
import edu.hitsz.factory.EnemyFactory;
import edu.hitsz.factory.MobFactory;
import edu.hitsz.prop.AbstractProp;
import edu.hitsz.prop.BombProp;
import edu.hitsz.prop.FreezeProp;
import edu.hitsz.prop.SubjectProp;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.concurrent.atomic.AtomicReference;

/** 维护一局游戏的飞机、弹道、道具和得分，并将对局事件交给上层页面。 */
public class AircraftGame extends BaseGame<AircraftGame.RenderState> {
    private static final int SPRITE_COMPONENTS = 4;
    private static final int EDGE_EXCLUSION_HEIGHT_DP = 200;
    // 每次逻辑更新间隔目标为 40 毫秒，每三次更新切换一次闪烁明暗。
    private static final int HERO_HIT_BLINK_PHASE_FRAMES = 3;
    private static final int HERO_HIT_INVULNERABILITY_FRAMES = 6 * HERO_HIT_BLINK_PHASE_FRAMES;
    private static final int HERO_HIT_DIM_ALPHA = 90;
    private static final int HEALTH_COLOR_FULL = 0xFF087A63;
    private static final int HEALTH_COLOR_HALF = 0xFF9C6807;
    private static final int HEALTH_COLOR_LOW = 0xFFB9344B;
    private static final int CHARGE_CAPACITY = 100;
    private static final int CHARGE_SHIELD_DURATION_FRAMES = 100;

    /** 游戏线程发出的音效、比分和结算事件。页面可将回调转交主线程处理。 */
    public interface GameEvents {
        void onBossChanged(boolean active);
        void onBulletHit();
        void onSupplyCollected(boolean bomb);
        void onScoreChanged(int score);
        void onGameOver(int score);
    }

    private final String healthLabel;
    private final String scoreLabel;
    private final String gameOverLabel;
    private final GameEvents events;
    private final Bitmap background;
    private final BitmapShader backgroundShader;
    private final Paint backgroundPaint = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final Matrix backgroundTransform = new Matrix();
    private final FreezeOverlay freezeOverlay;
    private final HealingOverlay healingOverlay = new HealingOverlay();
    private final ChargeBarOverlay chargeBarOverlay;
    private final InvincibilityOverlay invincibilityOverlay = new InvincibilityOverlay();
    private final Random random = new Random();
    private final List<AbstractEnemy> enemies = new ArrayList<>();
    private final List<BaseBullet> heroBullets = new ArrayList<>();
    private final List<BaseBullet> enemyBullets = new ArrayList<>();
    private final List<AbstractProp> props = new ArrayList<>();
    private final HeroAircraft hero;
    private final Bitmap heroImage;
    private final EnemyFactory mob, elite, elitePlus, elitePro;
    private final EnemyFactory bossFactory;
    private final int bossSpawnScore;
    private final int maxEnemies, spawnCycle, shootCycle, enemyShootCycle;
    private final int eliteWeight, plusWeight, proWeight;

    // 主线程发布英雄机的拖拽目标，游戏线程更新实际碰撞坐标。
    private final AtomicReference<PointF> heroTarget = new AtomicReference<>();
    private final int dragSlop;
    private int dragPointerId = MotionEvent.INVALID_POINTER_ID;
    private float lastDragX, lastDragY;
    private boolean dragging;
    private int leftGestureInset;
    private int rightGestureInset;
    private float lastTouchHeightFraction = Float.NaN;
    private float backgroundScale;
    private float backgroundLeft;
    private float backgroundPeriod;
    private float scrollY;
    private int spawnFrames, shootFrames, enemyShootFrames;
    private int heroInvulnerabilityFrames, score;
    private int charge;
    private int chargeShieldFrames;
    private boolean gameOver;
    private AbstractEnemy activeBoss;
    private int scoreAtLastBoss;

    public AircraftGame(Context context, Difficulty difficulty, GameEvents events) {
        super(context);
        dragSlop = ViewConfiguration.get(context).getScaledTouchSlop();
        healthLabel = context.getString(R.string.game_hud_health);
        scoreLabel = context.getString(R.string.game_hud_score);
        gameOverLabel = context.getString(R.string.game_over_title);
        chargeBarOverlay = new ChargeBarOverlay(context.getString(R.string.game_hud_charge),
                context.getString(R.string.game_hud_shield_active));
        this.events = events;
        GameConfig.init(context.getAssets());
        ImageManager.init(context.getResources());
        background = ImageManager.loadBackground(context.getResources(), difficulty);
        // 纵向镜像平铺使滚动背景的相邻边缘衔接。
        backgroundShader = new BitmapShader(background, Shader.TileMode.CLAMP, Shader.TileMode.MIRROR);
        backgroundPaint.setShader(backgroundShader);
        freezeOverlay = new FreezeOverlay(ImageManager.getFreezeOverlayImage());
        SubjectProp.clearObservers();
        hero = HeroAircraft.getInstance();
        hero.reset();
        heroImage = hero.getImage();
        mob = new MobFactory(difficulty);
        elite = new EliteFactory(difficulty);
        elitePlus = new ElitePlusFactory(difficulty);
        elitePro = new EliteProFactory(difficulty);
        bossFactory = difficulty == Difficulty.EASY ? null : new BossFactory(difficulty);
        bossSpawnScore = bossFactory == null ? 0 : GameConfig.getValue(difficulty, "bossSpawnScore");
        maxEnemies = GameConfig.getValue(difficulty, "enemyMaxNumber");
        spawnCycle = GameConfig.getValue(difficulty, "enemySpawnCycle");
        shootCycle = GameConfig.getValue(difficulty, "shootCycle");
        enemyShootCycle = GameConfig.getValue(difficulty, "enemyShootCycle");
        eliteWeight = GameConfig.getValue(difficulty, "elitePossibility");
        plusWeight = GameConfig.getValue(difficulty, "elitePlusPossibility");
        proWeight = GameConfig.getValue(difficulty, "eliteProPossibility");
        Log.d("AircraftWar", "mode=" + difficulty.key + ", maxEnemies=" + maxEnemies
                + ", spawnCycle=" + spawnCycle);
    }

    public void setEdgeGestureInsets(int left, int right) {
        leftGestureInset = left;
        rightGestureInset = right;
        updateEdgeGestureExclusion();
    }

    @Override
    protected void onSizeChanged(int width, int height, int oldWidth, int oldHeight) {
        super.onSizeChanged(width, height, oldWidth, oldHeight);
        dragPointerId = MotionEvent.INVALID_POINTER_ID;
        updateEdgeGestureExclusion();
    }

    public void updateEdgeGestureExclusion() {
        int width = getWidth();
        int height = getHeight();
        boolean paused = isPaused();
        if (paused) dragPointerId = MotionEvent.INVALID_POINTER_ID;
        if (paused || width <= 0 || height <= 0
                || (leftGestureInset == 0 && rightGestureInset == 0)) {
            setSystemGestureExclusionRects(Collections.emptyList());
            return;
        }

        int bandHeight = Math.min(height, Math.round(
                EDGE_EXCLUSION_HEIGHT_DP * getResources().getDisplayMetrics().density));
        // Follow the player's drag. Leave the rest of both edges available to Android.
        float centerY = Float.isNaN(lastTouchHeightFraction)
                ? height - Playfield.pixelScaleFor(width, height) * heroImage.getHeight()
                : lastTouchHeightFraction * height;
        int top = Math.max(0, Math.min(height - bandHeight,
                Math.round(centerY - bandHeight / 2f)));
        int bottom = top + bandHeight;
        List<Rect> edges = new ArrayList<>(2);
        if (leftGestureInset > 0) {
            edges.add(new Rect(0, top, Math.min(leftGestureInset, width), bottom));
        }
        if (rightGestureInset > 0) {
            edges.add(new Rect(Math.max(0, width - rightGestureInset), top, width, bottom));
        }
        setSystemGestureExclusionRects(edges);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (isPaused()) return true;
        int action = event.getActionMasked();
        switch (action) {
            case MotionEvent.ACTION_DOWN:
                dragPointerId = event.getPointerId(0);
                lastDragX = event.getX();
                lastDragY = event.getY();
                dragging = false;
                break;
            case MotionEvent.ACTION_MOVE:
                int pointerIndex = event.findPointerIndex(dragPointerId);
                if (pointerIndex >= 0) dragHeroTo(event.getX(pointerIndex), event.getY(pointerIndex));
                break;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_POINTER_UP:
                int liftedIndex = event.getActionIndex();
                if (event.getPointerId(liftedIndex) == dragPointerId) {
                    if (dragging) {
                        float y = event.getY(liftedIndex);
                        dragHeroTo(event.getX(liftedIndex), y);
                        if (getHeight() > 0) {
                            // 手指拖动时保持边缘手势排除区的位置，抬手后再更新。
                            lastTouchHeightFraction = clamp(y / getHeight(), 0f, 1f);
                            updateEdgeGestureExclusion();
                        }
                    } else if (action == MotionEvent.ACTION_UP) {
                        performClick();
                    }
                    dragPointerId = MotionEvent.INVALID_POINTER_ID;
                }
                break;
            case MotionEvent.ACTION_CANCEL:
                dragPointerId = MotionEvent.INVALID_POINTER_ID;
                break;
        }
        return true;
    }

    private void dragHeroTo(float x, float y) {
        float dx = x - lastDragX;
        float dy = y - lastDragY;
        if (!dragging && dx * dx + dy * dy <= dragSlop * dragSlop) return;
        dragging = true;
        lastDragX = x;
        lastDragY = y;

        PointF target = heroTarget.get();
        int width = getWidth();
        int height = getHeight();
        if (target == null || width <= 0 || height <= 0 || (dx == 0f && dy == 0f)) return;

        float scale = Playfield.pixelScaleFor(width, height);
        // 每次只加入这次滑动量，触到边缘后反向拖动可立即离开边缘。
        PointF next = new PointF(
                clampHeroCoordinate(target.x + dx, heroImage.getWidth() * scale, width),
                clampHeroCoordinate(target.y + dy, heroImage.getHeight() * scale, height));
        heroTarget.compareAndSet(target, next);
    }

    @Override
    public boolean performClick() {
        super.performClick();
        return true;
    }

    @Override
    protected void onPlayfieldChanged(Playfield previous, Playfield current) {
        float backgroundPhase = previous == null ? 0f : scrollY / backgroundPeriod;
        backgroundScale = Math.max(current.width / background.getWidth(),
                current.height / background.getHeight());
        backgroundLeft = (current.width - background.getWidth() * backgroundScale) / 2f;
        backgroundPeriod = 2f * background.getHeight() * backgroundScale;
        scrollY = backgroundPhase * backgroundPeriod;

        hero.setPixelScale(current.pixelScale);
        if (previous == null) {
            moveHero(current.width / 2f, current.height - hero.getHeight(), current);
        } else {
            // 现有飞行物按新旧画布比例重定位。
            float scaleX = current.width / previous.width;
            float scaleY = current.height / previous.height;
            moveHero(hero.getLocationX() * scaleX, hero.getLocationY() * scaleY, current);
            resizeObjects(enemies, scaleX, scaleY, current.pixelScale);
            resizeObjects(heroBullets, scaleX, scaleY, current.pixelScale);
            resizeObjects(enemyBullets, scaleX, scaleY, current.pixelScale);
            resizeObjects(props, scaleX, scaleY, current.pixelScale);
        }
        heroTarget.set(new PointF(hero.getLocationX(), hero.getLocationY()));
    }

    private static void resizeObjects(List<? extends AbstractFlyingObject> objects,
                                      float scaleX, float scaleY, float pixelScale) {
        for (AbstractFlyingObject object : objects) {
            object.setLocation(object.getLocationX() * scaleX, object.getLocationY() * scaleY);
            object.setPixelScale(pixelScale);
        }
    }

    @Override
    protected void updateGame(Playfield frame) {
        if (gameOver) return;
        int previousScore = score;
        scrollY = (scrollY + frame.pixelScale) % backgroundPeriod;
        if (heroInvulnerabilityFrames > 0) heroInvulnerabilityFrames--;
        healingOverlay.update();
        if (chargeShieldFrames > 0) chargeShieldFrames--;

        PointF target = heroTarget.get();
        if (target != null) {
            moveHero(target.x, target.y, frame);
        }

        if (++spawnFrames >= spawnCycle) {
            spawnFrames = 0;
            spawnEnemies(frame);
        }
        if (++shootFrames >= shootCycle) {
            shootFrames = 0;
            heroBullets.addAll(hero.shoot());
        }
        if (++enemyShootFrames >= enemyShootCycle) {
            enemyShootFrames = 0;
            for (AbstractEnemy enemy : enemies) {
                enemyBullets.addAll(enemy.shoot());
            }
        }

        for (AbstractEnemy enemy : enemies) enemy.forward(frame.width, frame.height);
        for (BaseBullet bullet : heroBullets) bullet.forward(frame.width, frame.height);
        for (BaseBullet bullet : enemyBullets) bullet.forward(frame.width, frame.height);
        for (AbstractProp prop : props) prop.forward(frame.width, frame.height);

        // 先结算碰撞与拾取，再统一清除这一帧的无效对象。
        checkCollisions();
        if (!hero.notValid()) collectProps();
        if (activeBoss != null && activeBoss.notValid()) {
            activeBoss = null;
            events.onBossChanged(false);
        }
        enemies.removeIf(AbstractFlyingObject::notValid);
        heroBullets.removeIf(AbstractFlyingObject::notValid);
        enemyBullets.removeIf(AbstractFlyingObject::notValid);
        props.removeIf(AbstractFlyingObject::notValid);
        if (score != previousScore) events.onScoreChanged(score);
        if (hero.getHp() <= 0) {
            gameOver = true;
            events.onGameOver(score);
        }
    }

    private void moveHero(float x, float y, Playfield frame) {
        hero.setLocation(clampHeroCoordinate(x, hero.getWidth(), frame.width),
                clampHeroCoordinate(y, hero.getHeight(), frame.height));
    }

    private static float clampHeroCoordinate(float position, float spriteSize, float fieldSize) {
        float halfSize = spriteSize / 2f;
        return clamp(position, halfSize, fieldSize - halfSize);
    }

    private static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }

    private void spawnEnemies(Playfield frame) {
        if (enemies.size() >= maxEnemies) return;
        if (bossFactory != null && activeBoss == null
                && score - scoreAtLastBoss >= bossSpawnScore) {
            activeBoss = bossFactory.createAircraft(frame.width, frame.height, frame.pixelScale);
            enemies.add(activeBoss);
            scoreAtLastBoss = score;
            events.onBossChanged(true);
        }
        if (enemies.size() >= maxEnemies) return;
        enemies.add(mob.createAircraft(frame.width, frame.height, frame.pixelScale));

        int total = eliteWeight + plusWeight + proWeight;
        if (enemies.size() >= maxEnemies || total <= 0) return;
        int roll = random.nextInt(total);
        if (roll < eliteWeight) {
            enemies.add(elite.createAircraft(frame.width, frame.height, frame.pixelScale));
        } else if (roll < eliteWeight + plusWeight) {
            enemies.add(elitePlus.createAircraft(frame.width, frame.height, frame.pixelScale));
        } else {
            enemies.add(elitePro.createAircraft(frame.width, frame.height, frame.pixelScale));
        }
    }

    private void checkCollisions() {
        for (BaseBullet bullet : heroBullets) {
            if (bullet.notValid()) continue;
            for (AbstractEnemy enemy : enemies) {
                if (enemy.notValid() || !enemy.crash(bullet)) continue;
                enemy.decreaseHp(bullet.getPower());
                bullet.vanish();
                events.onBulletHit();
                if (enemy.notValid()) {
                    score += enemy.getScore();
                    awardCharge(enemy);
                    props.addAll(enemy.spawnProp());
                }
                break;
            }
        }

        for (BaseBullet bullet : enemyBullets) {
            if (!bullet.notValid() && hero.crash(bullet)) {
                damageHero(bullet.getPower());
                bullet.vanish();
                events.onBulletHit();
            }
        }
        for (AbstractEnemy enemy : enemies) {
            if (!enemy.notValid() && hero.crash(enemy)) {
                enemy.vanish();
                damageHero(50);
            }
        }
    }

    /** 受击闪烁和充能护盾共用伤害入口，两种状态均会阻挡伤害。 */
    private void damageHero(int damage) {
        if (chargeShieldFrames > 0 || heroInvulnerabilityFrames > 0 || hero.notValid()) return;
        int previousHp = hero.getHp();
        hero.decreaseHp(damage);
        if (!hero.notValid() && hero.getHp() < previousHp) {
            heroInvulnerabilityFrames = HERO_HIT_INVULNERABILITY_FRAMES;
        }
    }

    /** 护盾开启时暂停蓄能，蓄满后立即消耗进度并启动护盾。 */
    private void awardCharge(AbstractEnemy enemy) {
        if (chargeShieldFrames > 0) return;
        charge += enemy.getChargeReward();
        if (charge >= CHARGE_CAPACITY) {
            charge = 0;
            chargeShieldFrames = CHARGE_SHIELD_DURATION_FRAMES;
        }
    }

    private void collectProps() {
        for (AbstractProp prop : props) {
            if (!prop.notValid() && hero.crash(prop)) {
                int previousHp = hero.getHp();
                boolean bomb = prop instanceof BombProp;
                if (bomb) {
                    activateBomb((BombProp) prop);
                } else {
                    prop.activate();
                }
                if (hero.getHp() > previousHp) healingOverlay.activate();
                if (prop instanceof FreezeProp) freezeOverlay.activate();
                prop.vanish();
                events.onSupplyCollected(bomb);
            }
        }
    }

    private void activateBomb(BombProp bomb) {
        // 记录爆炸前存活的敌机，只给本次爆炸消灭的敌机计入充能。
        List<AbstractEnemy> aliveBeforeBlast = new ArrayList<>();
        for (AbstractEnemy enemy : enemies) {
            if (!enemy.notValid()) aliveBeforeBlast.add(enemy);
        }
        bomb.activate();
        for (AbstractEnemy enemy : aliveBeforeBlast) {
            if (enemy.notValid()) awardCharge(enemy);
        }
    }

    @Override
    protected RenderState captureRenderState() {
        return new RenderState(this);
    }

    @Override
    protected void drawGame(Canvas canvas, Playfield frame, RenderState state) {
        backgroundTransform.setScale(state.backgroundScale, state.backgroundScale);
        backgroundTransform.postTranslate(state.backgroundLeft, state.scrollY);
        backgroundShader.setLocalMatrix(backgroundTransform);
        canvas.drawRect(0f, 0f, frame.width, frame.height, backgroundPaint);
        freezeOverlay.draw(canvas, frame.width, frame.height, state.freezeUntilMs);

        for (int index = 0; index < state.sprites.length; index++) {
            int geometry = index * SPRITE_COMPONENTS;
            drawSprite(canvas, state.sprites[index], state.spriteGeometry[geometry],
                    state.spriteGeometry[geometry + 1], state.spriteGeometry[geometry + 2],
                    state.spriteGeometry[geometry + 3]);
        }
        if (state.heroVisible) drawHero(canvas, frame, state);

        drawHud(canvas, frame.pixelScale, state);
        boolean shieldActive = state.shieldFrames > 0;
        float chargeBarFraction = shieldActive
                ? state.shieldFrames / (float) CHARGE_SHIELD_DURATION_FRAMES
                : state.charge / (float) CHARGE_CAPACITY;
        chargeBarOverlay.draw(canvas, frame.width, frame.height, frame.pixelScale,
                chargeBarFraction, shieldActive);
        if (state.gameOver) {
            paint.setTextSize(26f * frame.pixelScale);
            float x = (frame.width - paint.measureText(gameOverLabel)) / 2;
            canvas.drawText(gameOverLabel, x, frame.height / 2f, paint);
        }
    }

    private void drawHud(Canvas canvas, float scale, RenderState state) {
        float health = clamp(state.hp / (float) Math.max(1, state.maxHp), 0f, 1f);
        float left = 12f * scale;
        float width = 168f * scale;
        float top = 12f * scale;
        float bottom = 38f * scale;
        float border = 2f * scale;
        float innerLeft = left + border;
        float innerTop = top + border;
        float innerBottom = bottom - border;
        float innerRadius = 3f * scale;

        paint.setColor(0xFF53B8EF);
        canvas.drawRoundRect(left, top, left + width, bottom, 5f * scale, 5f * scale, paint);
        paint.setColor(0xFF102748);
        canvas.drawRoundRect(innerLeft, innerTop, left + width - border, innerBottom,
                innerRadius, innerRadius, paint);
        if (health > 0f) {
            int healthColor = health <= .5f
                    ? ColorUtils.blendARGB(HEALTH_COLOR_LOW, HEALTH_COLOR_HALF, health * 2f)
                    : ColorUtils.blendARGB(HEALTH_COLOR_HALF, HEALTH_COLOR_FULL, (health - .5f) * 2f);
            paint.setColor(healthColor);
            canvas.drawRoundRect(innerLeft, innerTop, innerLeft + (width - 2f * border) * health,
                    innerBottom, innerRadius, innerRadius, paint);
        }

        paint.setColor(Color.WHITE);
        paint.setShadowLayer(2f * scale, 0f, scale, Color.BLACK);
        paint.setTextSize(18f * scale);
        String healthText = healthLabel + " " + state.hp;
        canvas.drawText(healthText, left + (width - paint.measureText(healthText)) / 2f,
                31f * scale, paint);
        paint.setTextSize(24f * scale);
        canvas.drawText(scoreLabel + " " + state.score, left, 65f * scale, paint);
        paint.clearShadowLayer();
    }

    private void drawHero(Canvas canvas, Playfield frame, RenderState state) {
        // 绘制预览最新的拖拽目标，碰撞仍使用逻辑线程已应用的位置。
        PointF target = isPaused() || state.gameOver ? null : heroTarget.get();
        float width = state.heroWidth;
        float height = state.heroHeight;
        float x = target == null ? state.heroX : clampHeroCoordinate(target.x, width, frame.width);
        float y = target == null ? state.heroY : clampHeroCoordinate(target.y, height, frame.height);
        healingOverlay.draw(canvas, x, y, width, frame.pixelScale, state.healingFrames);
        int previousAlpha = paint.getAlpha();
        int elapsedFrames = HERO_HIT_INVULNERABILITY_FRAMES - state.heroInvulnerabilityFrames;
        if (state.shieldFrames == 0 && state.heroInvulnerabilityFrames > 0
                && elapsedFrames / HERO_HIT_BLINK_PHASE_FRAMES % 2 == 0) {
            paint.setAlpha(HERO_HIT_DIM_ALPHA);
        }
        drawSprite(canvas, heroImage, x, y, width, height);
        paint.setAlpha(previousAlpha);
        invincibilityOverlay.draw(canvas, x, y, width, height, frame.pixelScale,
                state.shieldFrames, CHARGE_SHIELD_DURATION_FRAMES);
    }

    /** 仅在逻辑线程构造，发布后只由绘制线程读取。 */
    static final class RenderState {
        final Bitmap[] sprites;
        // 每个飞行物依次存放中心 X、中心 Y、宽度和高度。
        final float[] spriteGeometry;
        final float backgroundScale, backgroundLeft, scrollY;
        final float heroX, heroY, heroWidth, heroHeight;
        final boolean heroVisible, gameOver;
        final int hp, maxHp, score, charge, shieldFrames, heroInvulnerabilityFrames, healingFrames;
        final long freezeUntilMs;

        private RenderState(AircraftGame game) {
            int spriteCount = game.enemyBullets.size() + game.heroBullets.size()
                    + game.enemies.size() + game.props.size();
            sprites = new Bitmap[spriteCount];
            spriteGeometry = new float[spriteCount * SPRITE_COMPONENTS];
            int index = copySprites(game.enemyBullets, 0);
            index = copySprites(game.heroBullets, index);
            index = copySprites(game.enemies, index);
            copySprites(game.props, index);
            backgroundScale = game.backgroundScale;
            backgroundLeft = game.backgroundLeft;
            scrollY = game.scrollY;
            heroX = game.hero.getLocationX();
            heroY = game.hero.getLocationY();
            heroWidth = game.hero.getWidth();
            heroHeight = game.hero.getHeight();
            heroVisible = !game.hero.notValid();
            gameOver = game.gameOver;
            hp = Math.max(0, game.hero.getHp());
            maxHp = game.hero.getMaxHp();
            score = game.score;
            charge = game.charge;
            shieldFrames = game.chargeShieldFrames;
            heroInvulnerabilityFrames = game.heroInvulnerabilityFrames;
            healingFrames = game.healingOverlay.getRemainingFrames();
            freezeUntilMs = game.freezeOverlay.getVisibleUntilMs();
        }

        private int copySprites(List<? extends AbstractFlyingObject> objects, int startIndex) {
            int index = startIndex;
            for (int i = 0; i < objects.size(); i++, index++) {
                AbstractFlyingObject object = objects.get(i);
                sprites[index] = object.getImage();
                int geometry = index * SPRITE_COMPONENTS;
                spriteGeometry[geometry] = object.getLocationX();
                spriteGeometry[geometry + 1] = object.getLocationY();
                spriteGeometry[geometry + 2] = object.getWidth();
                spriteGeometry[geometry + 3] = object.getHeight();
            }
            return index;
        }
    }
}
