package narutoproject;

import javafx.animation.AnimationTimer;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.Image;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.StackPane;
import javafx.scene.media.*;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.TextAlignment;
import javafx.stage.Stage;

import java.util.*;

public class Main extends Application {

    private enum State { MENU, GAME, WIN }
    private State gameState = State.MENU;

    private static final double ULT_SHAKE_POWER = 30;
    private static final double SHAKE_DAMPING = 0.88;

    private final Set<KeyCode> input = new HashSet<>();
    private final List<Projectile> projectiles = new ArrayList<>();

    private Player naruto, sasuke;
    private String winner = "";
    private double shake = 0;

    private Image nImg, nUltImg, sImg, sUltImg;
    private Image rImg, rUltImg, cImg, kImg;
    private Image bgM, bgG, bgW;


    private MediaPlayer music;
    private AudioClip sRas, sChi, sKat, sUlt;


    private MediaView ultView;
    private MediaPlayer ultPlayer;
    private boolean ultPlaying = false;

    private long narutoUltEndTime = 0;
    private long sasukeUltEndTime = 0;

    private static final long ULT_DURATION = 10_000;

    @Override
    public void start(Stage stage) {

        loadAssets();
        reset();
        playMusic("/sounds/menu_music.mp3");

        Canvas canvas = new Canvas(Config.WIDTH, Config.HEIGHT);
        GraphicsContext gc = canvas.getGraphicsContext2D();

        ultView = new MediaView();
        ultView.setFitWidth(Config.WIDTH);
        ultView.setFitHeight(Config.HEIGHT);
        ultView.setVisible(false);

        StackPane root = new StackPane(canvas, ultView);
        Scene scene = new Scene(root);

        scene.setOnKeyPressed(e -> {
            input.add(e.getCode());
            handleKeys(e.getCode());
        });
        scene.setOnKeyReleased(e -> input.remove(e.getCode()));

        new AnimationTimer() {
            @Override
            public void handle(long now) {
                if (gameState == State.GAME) update();
                render(gc);
                if (shake > 0) shake *= SHAKE_DAMPING;
            }
        }.start();

        stage.setScene(scene);
        stage.setTitle("Shinobi Legends");
        stage.show();
    }

    private void handleKeys(KeyCode code) {

        if (gameState == State.MENU && code == KeyCode.ENTER) {
            gameState = State.GAME;
            playMusic("/sounds/battle_music.mp3");
        }

        if (gameState == State.WIN && code == KeyCode.ENTER) {
            reset();
            gameState = State.GAME;
            playMusic("/sounds/battle_music.mp3");
        }

        if (gameState != State.GAME || ultPlaying) return;

        if (code == KeyCode.E && naruto.stamina >= 20) {
            projectiles.add(new Projectile(
                    naruto.x + 40, naruto.y + 30,
                    naruto.direction,
                    naruto.isTransformed ? 4 : 9,
                    "naruto",
                    naruto.isTransformed
            ));
            naruto.stamina -= 20;
            if (sRas != null) { sRas.stop(); sRas.play(); }
        }

        if (code == KeyCode.K && sasuke.stamina >= 20) {
            projectiles.add(new Projectile(
                    sasuke.x + 40, sasuke.y + 30,
                    sasuke.direction,
                    sasuke.isTransformed ? 4 : 9,
                    "sasuke",
                    sasuke.isTransformed
            ));
            sasuke.stamina -= 20;

            if (sasuke.isTransformed && sKat != null) {
                sKat.stop(); sKat.play();
            } else if (sChi != null) {
                sChi.stop(); sChi.play();
            }
        }

        if (code == KeyCode.Q && naruto.ultaCharge >= 15 && !naruto.isTransformed) {
            naruto.isTransformed = true;
            narutoUltEndTime = System.currentTimeMillis() + ULT_DURATION;
            naruto.ultaCharge = 0;
            playUltVideo("/videos/naruto_ult.mp4");
            if (sUlt != null) { sUlt.stop(); sUlt.play(); }
        }

        if (code == KeyCode.J && sasuke.ultaCharge >= 15 && !sasuke.isTransformed) {
            sasuke.isTransformed = true;
            sasukeUltEndTime = System.currentTimeMillis() + ULT_DURATION;
            sasuke.ultaCharge = 0;
            playUltVideo("/videos/sasuke_ult.mp4");
            if (sUlt != null) { sUlt.stop(); sUlt.play(); }
        }
    }


    private void update() {

        if (input.contains(KeyCode.A)) { naruto.x -= Config.MOVE_SPEED; naruto.direction = -1; }
        if (input.contains(KeyCode.D)) { naruto.x += Config.MOVE_SPEED; naruto.direction = 1; }
        if (input.contains(KeyCode.W) && !naruto.isJumping) {
            naruto.velY = Config.JUMP_FORCE;
            naruto.isJumping = true;
        }

        if (input.contains(KeyCode.LEFT)) { sasuke.x -= Config.MOVE_SPEED; sasuke.direction = -1; }
        if (input.contains(KeyCode.RIGHT)) { sasuke.x += Config.MOVE_SPEED; sasuke.direction = 1; }
        if (input.contains(KeyCode.UP) && !sasuke.isJumping) {
            sasuke.velY = Config.JUMP_FORCE;
            sasuke.isJumping = true;
        }

        naruto.update();
        sasuke.update();

        projectiles.removeIf(p -> {
            p.move();

            if (p.owner.equals("naruto") && hit(p, sasuke)) {
                sasuke.hp -= p.isUlt ? 50 : 10;
                if (!naruto.isTransformed)
                    naruto.ultaCharge = Math.min(15, naruto.ultaCharge + 1);
                return true;
            }

            if (p.owner.equals("sasuke") && hit(p, naruto)) {
                naruto.hp -= p.isUlt ? 50 : 10;
                if (!sasuke.isTransformed)
                    sasuke.ultaCharge = Math.min(15, sasuke.ultaCharge + 1);
                return true;
            }
            return p.x < -100 || p.x > Config.WIDTH + 100;
        });

        if (naruto.hp <= 0) { winner = "SASUKE"; finish(); }
        if (sasuke.hp <= 0) { winner = "NARUTO"; finish(); }

        long now = System.currentTimeMillis();

        if (naruto.isTransformed && now >= narutoUltEndTime) {
            naruto.isTransformed = false;
            naruto.ultaCharge = 0;
        }

        if (sasuke.isTransformed && now >= sasukeUltEndTime) {
            sasuke.isTransformed = false;
            sasuke.ultaCharge = 0;
        }
    }

    private boolean hit(Projectile p, Player t) {
        return Math.abs(p.x - t.x) < 60 && Math.abs(p.y - t.y) < 60;
    }

    private void finish() {
        gameState = State.WIN;
        playMusic("/sounds/win_music.mp3");

    }



    private void render(GraphicsContext gc) {

        double ox = 0, oy = 0;
        if (shake > 0) {
            ox = (Math.random() * 2 - 1) * shake;
            oy = (Math.random() * 2 - 1) * shake;
        }

        if (gameState == State.MENU) {
            if (bgM != null) gc.drawImage(bgM, 0, 0, Config.WIDTH, Config.HEIGHT);
            overlay(gc, 0.6);
            drawText(gc, "SHINOBI LEGENDS", 64, 220.0, Color.ORANGERED);
            drawText(gc, "Press ENTER to Start", 22, 300.0, Color.WHITE);
            return;
        }

        if (gameState == State.GAME) {
            if (bgG != null) gc.drawImage(bgG, ox, oy, Config.WIDTH, Config.HEIGHT);

            drawGround(gc, ox, oy);
            drawShadow(gc, naruto, ox, oy);
            drawShadow(gc, sasuke, ox, oy);

            drawPlayer(gc, naruto.isTransformed ? nUltImg : nImg, naruto, ox, oy);
            drawPlayer(gc, sasuke.isTransformed ? sUltImg : sImg, sasuke, ox, oy);

            for (Projectile p : projectiles) {
                if (p.owner.equals("naruto"))
                    gc.drawImage(p.isUlt ? rUltImg : rImg, p.x + ox, p.y + oy, 40, 40);
                else if (p.isUlt)
                    gc.drawImage(kImg, p.x + ox, p.y + oy, 120, 40);
                else
                    gc.drawImage(cImg, p.x + ox, p.y + oy, 80, 30);
            }

            drawHUD(gc);
            return;
        }

        if (bgW != null) gc.drawImage(bgW, 0, 0, Config.WIDTH, Config.HEIGHT);
        overlay(gc, 0.7);
        drawText(gc, winner + " WINS!", 64, 260.0, Color.GOLD);
        drawText(gc, "Press ENTER for Rematch", 22, 330.0, Color.WHITE);
    }



    private void drawGround(GraphicsContext gc, double ox, double oy) {
        gc.setFill(Color.rgb(50, 50, 50));
        gc.fillRect(0 + ox, Config.GROUND_Y + 70 + oy, Config.WIDTH, Config.HEIGHT);
        gc.setStroke(Color.BLACK);
        gc.strokeLine(0 + ox, Config.GROUND_Y + 70 + oy,
                Config.WIDTH + ox, Config.GROUND_Y + 70 + oy);
    }

    private void drawShadow(GraphicsContext gc, Player p, double ox, double oy) {
        gc.setFill(Color.rgb(0, 0, 0, 0.3));
        gc.fillOval(p.x + 15 + ox, Config.GROUND_Y + 65 + oy, 50, 10);
    }

    private void drawPlayer(GraphicsContext gc, Image img, Player p, double ox, double oy) {
        if (img == null) return;
        if (p.direction == -1)
            gc.drawImage(img, p.x + 80 + ox, p.y + oy, -80, 80);
        else
            gc.drawImage(img, p.x + ox, p.y + oy, 80, 80);
    }

    private void drawHUD(GraphicsContext gc) {
        drawBars(gc, 20, 30, naruto, "ULT (Q)");
        drawBars(gc, Config.WIDTH - 270, 30, sasuke, "ULT (J)");
    }

    private void drawBars(GraphicsContext gc, double x, double y, Player p, String ultText) {
        bar(gc, x, y, 250, 14, p.hp / Config.HP_MAX, Color.RED, "HP");
        bar(gc, x, y + 18, 250, 10, p.stamina / 100.0, Color.DODGERBLUE, "STAMINA");

        gc.setFill(Color.WHITE);
        gc.setFont(Font.font("Arial", FontWeight.BOLD, 14));
        gc.fillText(ultText, x, y + 45);

        for (int i = 0; i < 15; i++) {
            gc.setFill(i < p.ultaCharge ? Color.GOLD : Color.rgb(255,255,255,0.2));
            gc.fillOval(x + i * 16, y + 50, 12, 12);
        }

        long now = System.currentTimeMillis();
        long left = (p == naruto)
                ? narutoUltEndTime - now
                : sasukeUltEndTime - now;

        if (p.isTransformed && left > 0) {
            gc.setFill(Color.ORANGE);
            gc.setFont(Font.font("Arial", FontWeight.BOLD, 16));
            gc.fillText("ULT: " + (left / 1000 + 1) + "s", x, y + 80);
        }
    }

    private void bar(GraphicsContext gc, double x, double y, double w, double h,
                     double v, Color c, String t) {

        gc.setFill(Color.rgb(0,0,0,0.6));
        gc.fillRoundRect(x, y, w, h, 8, 8);

        gc.setFill(c);
        gc.fillRoundRect(x, y, w * Math.min(1, v), h, 8, 8);

        gc.setFill(Color.WHITE);
        gc.setFont(Font.font("Arial", FontWeight.BOLD, 14));
        gc.fillText(t, x, y - 2);
    }

    private void overlay(GraphicsContext gc, double a) {
        gc.setFill(Color.rgb(0,0,0,a));
        gc.fillRect(0, 0, Config.WIDTH, Config.HEIGHT);
    }

    private void drawText(GraphicsContext gc, String text, int size, double y, Color color) {
        gc.setFill(color);
        gc.setFont(Font.font("Impact", FontWeight.BOLD, size));
        gc.setTextAlign(TextAlignment.CENTER);
        gc.fillText(text, Config.WIDTH / 2.0, y);
    }


    private void playUltVideo(String path) {
        try {
            if (ultPlayer != null) ultPlayer.stop();
            var res = getClass().getResource(path);
            if (res == null) return;

            ultPlayer = new MediaPlayer(new Media(res.toString()));
            ultView.setMediaPlayer(ultPlayer);
            ultView.setVisible(true);
            ultPlaying = true;

            ultPlayer.setOnEndOfMedia(() -> {
                ultView.setVisible(false);
                ultPlaying = false;
                ultPlayer.stop();
                shake = ULT_SHAKE_POWER;
            });

            ultPlayer.play();
        } catch (Exception ignored) {}
    }

    private void loadAssets() {
        nImg = loadImage("/images/naruto.png");
        nUltImg = loadImage("/images/naruto_ult.png");
        sImg = loadImage("/images/sasuke.png");
        sUltImg = loadImage("/images/sasuke_ult.png");
        rImg = loadImage("/images/rasengan.png");
        rUltImg = loadImage("/images/rasengan_ult.png");
        cImg = loadImage("/images/chidori.png");
        kImg = loadImage("/images/katon.png");
        bgM = loadImage("/images/background_menu.png");
        bgG = loadImage("/images/background.png");
        bgW = loadImage("/images/background_win.png");

        sRas = loadAudio("/sounds/rasengan.mp3");
        sChi = loadAudio("/sounds/chidori.mp3");
        sKat = loadAudio("/sounds/katon.mp3");
        sUlt = loadAudio("/sounds/ult_activate.mp3");

        if (sRas != null) sRas.setVolume(0.3);
        if (sChi != null) sChi.setVolume(0.3);
        if (sKat != null) sKat.setVolume(0.5);
    }

    private Image loadImage(String p) {
        var r = getClass().getResource(p);
        return r == null ? null : new Image(r.toString());
    }

    private AudioClip loadAudio(String p) {
        var r = getClass().getResource(p);
        return r == null ? null : new AudioClip(r.toString());
    }

    private void playMusic(String path) {
        try {
            if (music != null) music.stop();
            var r = getClass().getResource(path);
            if (r == null) return;

            music = new MediaPlayer(new Media(r.toString()));
            music.setCycleCount(MediaPlayer.INDEFINITE);
            music.setVolume(0.6);
            music.play();
        } catch (Exception ignored) {}
    }

    private void reset() {
        naruto = new Player(100, Config.GROUND_Y);
        sasuke = new Player(Config.WIDTH - 180, Config.GROUND_Y);
        projectiles.clear();
        input.clear();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
