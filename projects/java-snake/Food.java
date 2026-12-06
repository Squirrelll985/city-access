import java.awt.*;
import java.util.List;
import java.util.Random;

/**
 * Food.java
 * 食物实体类
 * 负责随机生成位置、分值管理和绘制渲染
 */
public class Food {
    private Point position;    // 食物在网格中的坐标
    private int scoreValue;    // 吃掉该食物获得的分数
    private Color color;       // 食物颜色
    private Random random;     // 随机数生成器
    private int gridCount;     // 网格边长

    /**
     * 构造方法
     * @param gridCount 网格边长
     * @param scoreValue 食物分值
     */
    public Food(int gridCount, int scoreValue) {
        this.gridCount = gridCount;
        this.scoreValue = scoreValue;
        this.random = new Random();
        this.color = new Color(255, 80, 80);  // 默认红色
        this.position = new Point(0, 0);
    }

    /**
     * 在网格内随机生成食物位置，确保不与蛇体重叠
     * @param snakeBody 当前蛇体占据的所有坐标
     */
    public void generate(List<Point> snakeBody) {
        boolean valid;
        int maxAttempts = 1000;  // 防止极端情况死循环
        int attempts = 0;

        do {
            valid = true;
            position.x = random.nextInt(gridCount);
            position.y = random.nextInt(gridCount);

            // 确保食物不与蛇体重叠
            for (Point p : snakeBody) {
                if (position.equals(p)) {
                    valid = false;
                    break;
                }
            }
            attempts++;
        } while (!valid && attempts < maxAttempts);
    }

    /**
     * 绘制食物：红色圆形带高光效果
     */
    public void draw(Graphics2D g2d, int cellSize) {
        int x = position.x * cellSize;
        int y = position.y * cellSize;
        int size = cellSize - 4;

        // 外发光效果
        g2d.setColor(new Color(255, 100, 100, 100));
        g2d.fillOval(x, y, size + 4, size + 4);

        // 主体红色
        g2d.setColor(color);
        g2d.fillOval(x + 2, y + 2, size, size);

        // 高光
        g2d.setColor(new Color(255, 200, 200));
        g2d.fillOval(x + 5, y + 5, size / 3, size / 3);

        // 边框
        g2d.setColor(new Color(200, 50, 50));
        g2d.drawOval(x + 2, y + 2, size, size);
    }

    public Point getPosition() {
        return position;
    }

    public int getScoreValue() {
        return scoreValue;
    }

    public void setScoreValue(int value) {
        this.scoreValue = value;
    }

    public void setColor(Color color) {
        this.color = color;
    }
}
