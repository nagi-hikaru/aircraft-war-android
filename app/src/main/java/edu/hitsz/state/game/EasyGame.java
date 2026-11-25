package edu.hitsz.state.game;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.PointF;
import android.graphics.RectF;
import android.view.MotionEvent;

import edu.hitsz.aircraft.instance.AbstractEnemy;
import edu.hitsz.aircraft.instance.HeroAircraft;
import edu.hitsz.application.ImageManager;
import edu.hitsz.basic.AbstractFlyingObject;
import edu.hitsz.bullet.BaseBullet;
import edu.hitsz.factory.EliteFactory;
import edu.hitsz.factory.ElitePlusFactory;
import edu.hitsz.factory.EliteProFactory;
import edu.hitsz.factory.EnemyFactory;
import edu.hitsz.factory.MobFactory;
import edu.hitsz.prop.SubjectProp;
import edu.hitsz.utils.PropReader;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class EasyGame extends BaseGame {
    private static final String MODE = "easy";
    private final Random random = new Random();
    private final List<AbstractEnemy> enemies = new ArrayList<>();
    private final List<BaseBullet> heroBullets = new ArrayList<>();
    private final List<BaseBullet> enemyBullets = new ArrayList<>();
    private final HeroAircraft hero;
    private final EnemyFactory mob, elite, elitePlus, elitePro;
    private final int maxEnemies, spawnCycle, shootCycle, enemyShootCycle;
    private final int eliteWeight, plusWeight, proWeight;
    private final RectF backgroundArea = new RectF();

    private volatile PointF touchTarget;
    private int spawnFrames, shootFrames, enemyShootFrames;
    private int scrollY, collisionCooldown, score;
    private boolean gameOver;

    public EasyGame(Context context) {
        super(context);
        PropReader.init(context.getAssets());
        ImageManager.init(context.getResources());
        SubjectProp.clearObservers();
        hero = HeroAircraft.getInstance();
        hero.reset();
        mob = new MobFactory(MODE);
        elite = new EliteFactory(MODE);
        elitePlus = new ElitePlusFactory(MODE);
        elitePro = new EliteProFactory(MODE);
        maxEnemies = config("enemyMaxNumber");
        spawnCycle = config("enemySpawnCycle");
        shootCycle = config("shootCycle");
        enemyShootCycle = config("enemyShootCycle");
        eliteWeight = config("elitePossibility");
        plusWeight = config("elitePlusPossibility");
        proWeight = config("eliteProPossibility");
    }

    private static int config(String key) {
        return PropReader.getValue(MODE, key);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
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

        checkCollisions();
        enemies.removeIf(AbstractFlyingObject::notValid);
        heroBullets.removeIf(AbstractFlyingObject::notValid);
        enemyBullets.removeIf(AbstractFlyingObject::notValid);
        gameOver = hero.getHp() <= 0;
    }

    private static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }

    private void spawnEnemies() {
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
                if (enemy.notValid()) score += enemy.getScore();
                break;
            }
        }

        for (BaseBullet bullet : enemyBullets) {
            if (!bullet.notValid() && hero.crash(bullet)) {
                if (collisionCooldown == 0) hero.decreaseHp(bullet.getPower());
                bullet.vanish();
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

    @Override
    protected void drawGame(Canvas canvas) {
        Bitmap bg = ImageManager.EASY_BACKGROUND_IMAGE;
        backgroundArea.set(0, scrollY - HEIGHT, WIDTH, scrollY);
        canvas.drawBitmap(bg, null, backgroundArea, paint);
        backgroundArea.set(0, scrollY, WIDTH, scrollY + HEIGHT);
        canvas.drawBitmap(bg, null, backgroundArea, paint);

        for (BaseBullet bullet : enemyBullets) drawObject(canvas, bullet);
        for (BaseBullet bullet : heroBullets) drawObject(canvas, bullet);
        for (AbstractEnemy enemy : enemies) drawObject(canvas, enemy);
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