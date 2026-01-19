package narutoproject;

public class Player {
    public double x, y, velY = 0;
    public boolean isJumping = false;
    public double hp = Config.HP_MAX;
    public double stamina = 100;
    public int ultaCharge = 0;
    public boolean isTransformed = false;
    public int direction = 1; // 1 - вправо, -1 - влево

    public Player(double x, double y) {
        this.x = x;
        this.y = y;
    }

    public void update() {

        if (stamina < 100) stamina += 0.2;


        y += velY;
        if (y < Config.GROUND_Y) {
            velY += Config.GRAVITY;
        } else {
            y = Config.GROUND_Y;
            isJumping = false;
            velY = 0;
        }
    }
}