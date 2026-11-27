package edu.hitsz.state.game;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.PointF;
import android.graphics.RectF;
import android.util.Log;
import android.view.MotionEvent;

import edu.hitsz.aircraft.instance.AbstractEnemy;
import edu.hitsz.aircraft.instance.HeroAircraft;
import edu.hitsz.application.ImageManager;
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
import edu.hitsz.prop.SubjectProp;
import edu.hitsz.utils.PropReader;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class AircraftGame extends BaseGame {
    public interface GameEvents {
        void onBossChanged(boolean active);
        void onBulletHit();
        void onSupplyCollected(boolean bomb);
        void onGameOver(int score);
    }

    private final String mode;
    private final GameEvents events;
    private final Bitmap background;
    private final Random random = new Random();
    private final List<AbstractEnemy> enemies = new ArrayList<>();
    private final List<BaseBullet> heroBullets = new ArrayList<>();
    private final List<BaseBullet> enemyBullets = new ArrayList<>();
    private final List<AbstractProp> props = new ArrayList<>();
    private final HeroAircraft hero;
    private final EnemyFactory mob, elite, elitePlus, elitePro;
    private final EnemyFactory bossFactory;
    private final int bossSpawnScore;
    private final int maxEnemies, spawnCycle, shootCycle, enemyShootCycle;
    private final int eliteWeight, plusWeight, proWeight;
    private final RectF backgroundArea = new RectF();

    private volatile PointF touchTarget;
    private int spawnFrames, shootFrames, enemyShootFrames;
    private int scrollY, collisionCooldown, score;
    private boolean gameOver;
    private AbstractEnemy activeBoss;
    private int scoreAtLastBoss;

    public AircraftGame(Context context, String mode, GameEvents events) {
        super(context);
        this.mode = mode;
        this.events = events;
        PropReader.init(context.getAssets());
        ImageManager.init(context.getResources());
        switch (mode) {
            case "medium":
                background = ImageManager.MEDIUM_BACKGROUND_IMAGE;
                break;
            case "hell":
                background = ImageManager.HELL_BACKGROUND_IMAGE;
                break;
            default:
                background = ImageManager.EASY_BACKGROUND_IMAGE;
        }
        SubjectProp.clearObservers();
        hero = HeroAircraft.getInstance();
        hero.reset();
        mob = new MobFactory(mode);
        elite = new EliteFactory(mode);
        elitePlus = new ElitePlusFactory(mode);
        elitePro = new EliteProFactory(mode);
        bossFactory = "easy".equals(mode) ? null : new BossFactory(mode);
        bossSpawnScore = config("bossSpawnScore");
        maxEnemies = config("enemyMaxNumber");
        spawnCycle = config("enemySpawnCycle");
        shootCycle = config("shootCycle");
        enemyShootCycle = config("enemyShootCycle");
        eliteWeight = config("elitePossibility");
        plusWeight = config("elitePlusPossibility");
        proWeight = config("eliteProPossibility");
        Log.d("AircraftWar", "mode=" + mode + ", maxEnemies=" + maxEnemies
                + ", spawnCycle=" + spawnCycle);
    }

    private int config(String key) {
        return PropReader.getValue(mode, key);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (isPaused()) return true;
        int action = event.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_MOVE) {
            RectF area = gameViewport();
            if (!area.isEmpty()) {
                touchTarget = new PointF(
                        (event.getX() - area.left) * WIDTH / area.width(),
                        (event.getY() - area.top) * HEIGHT / area.height());
            }
        }
        if (action == MotionEvent.ACTION_UP) performClick();
        return true;
    }

    @Override
    public boolean performClick() {
        super.performClick();
        return true;
    }

    @Override
    protected void updateGame() {
        if (gameOver) return;
        scrollY = (scrollY + 1) % HEIGHT;
        if (collisionCooldown > 0) collisionCooldown--;

        PointF target = touchTarget;
        if (target != null) {
            float halfW = hero.getWidth() / 2f;
            float halfH = hero.getHeight() / 2f;
            hero.setLocation(clamp(target.x, halfW, WIDTH - halfW),
                    clamp(target.y, halfH, HEIGHT - halfH));
        }

        if (++spawnFrames >= spawnCycle) {
            spawnFrames = 0;
            spawnEnemies();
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

        for (AbstractEnemy enemy : enemies) enemy.forward();
        for (BaseBullet bullet : heroBullets) bullet.forward();
        for (BaseBullet bullet : enemyBullets) bullet.forward();
        for (AbstractProp prop : props) prop.forward();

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
        if (hero.getHp() <= 0) {
            gameOver = true;
            events.onGameOver(score);
        }
    }

    private static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }

    private void spawnEnemies() {
        if (enemies.size() >= maxEnemies) return;
        if (bossFactory != null && activeBoss == null
                && score - scoreAtLastBoss >= bossSpawnScore) {
            activeBoss = bossFactory.createAircraft(0);
            enemies.add(activeBoss);
            scoreAtLastBoss = score;
            events.onBossChanged(true);
        }
        if (enemies.size() >= maxEnemies) return;
        enemies.add(mob.createAircraft(0));

        int total = eliteWeight + plusWeight + proWeight;
        if (enemies.size() >= maxEnemies || total <= 0) return;
        int roll = random.nextInt(total);
        if (roll < eliteWeight) {
            enemies.add(elite.createAircraft(0));
        } else if (roll < eliteWeight + plusWeight) {
            enemies.add(elitePlus.createAircraft(0));
        } else {
            enemies.add(elitePro.createAircraft(0));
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
                    props.addAll(enemy.spawnProp());
                }
                break;
            }
        }

        for (BaseBullet bullet : enemyBullets) {
            if (!bullet.notValid() && hero.crash(bullet)) {
                if (collisionCooldown == 0) hero.decreaseHp(bullet.getPower());
                bullet.vanish();
                events.onBulletHit();
            }
        }
        for (AbstractEnemy enemy : enemies) {
            if (!enemy.notValid() && hero.crash(enemy)) {
                enemy.vanish();
                if (collisionCooldown == 0) {
                    hero.decreaseHp(50);
                    collisionCooldown = 3;
                }
            }
        }
    }

    private void collectProps() {
        for (AbstractProp prop : props) {
            if (!prop.notValid() && hero.crash(prop)) {
                prop.activate();
                prop.vanish();
                events.onSupplyCollected(prop instanceof BombProp);
            }
        }
    }

    @Override
    protected void drawGame(Canvas canvas) {
        backgroundArea.set(0, scrollY - HEIGHT, WIDTH, scrollY);
        canvas.drawBitmap(background, null, backgroundArea, paint);
        backgroundArea.set(0, scrollY, WIDTH, scrollY + HEIGHT);
        canvas.drawBitmap(background, null, backgroundArea, paint);

        for (BaseBullet bullet : enemyBullets) drawObject(canvas, bullet);
        for (BaseBullet bullet : heroBullets) drawObject(canvas, bullet);
        for (AbstractEnemy enemy : enemies) drawObject(canvas, enemy);
        for (AbstractProp prop : props) drawObject(canvas, prop);
        if (!hero.notValid()) drawObject(canvas, hero);

        paint.setColor(Color.WHITE);
        paint.setTextSize(26);
        canvas.drawText("SCORE " + score + "   HP " + hero.getHp(), 12, 32, paint);
        if (gameOver) {
            String message = "GAME OVER";
            float x = (WIDTH - paint.measureText(message)) / 2;
            canvas.drawText(message, x, HEIGHT / 2f, paint);
        }
    }

    private void drawObject(Canvas canvas, AbstractFlyingObject object) {
        drawSprite(canvas, object.getImage(), object.getLocationX(),
                object.getLocationY());
    }
}