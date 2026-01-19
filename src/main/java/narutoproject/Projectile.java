package narutoproject;

public class Projectile {
    public double x, y, speed;
    public int direction;
    public String owner;
    public boolean isUlt;

    public Projectile(double x, double y, int dir, double speed, String owner, boolean isUlt) {
        this.x = x;
        this.y = y;
        this.direction = dir;
        this.speed = speed;
        this.owner = owner;
        this.isUlt = isUlt;
    }

    public void move() {
        x += direction * speed;
    }
}