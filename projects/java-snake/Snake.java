import java.awt.*;
import java.awt.geom.Ellipse2D;
import java.util.LinkedList;
import java.util.List;

/**
 * Snake.java
 * 蛇体实体类
 * 封装蛇的位置、移动、增长和碰撞检测逻辑
 */
public class Snake {
    public static final int UP = 0;
    public static final int DOWN = 1;
    public static final int LEFT = 2;
    public static final int RIGHT = 3;

    private LinkedList<Point> body;  // 蛇身节点，头部在链表首位
    private int direction;         // 当前移动方向
    private boolean growing;       // 本周期是否增长标记

    /**
     * 构造方法：在指定位置创建初始长度为3的蛇
     */
    public Snake(int startX, int startY) {
        body = new LinkedList<>();
        // 蛇头
        body.add(new Point(startX, startY));
        // 身体向下延伸2格
        body.add(new Point(startX, startY + 1));
        body.add(new Point(startX, startY + 2));
        direction = UP;  // 默认向上移动
        growing = false;
    }

    /**
     * 蛇体移动一步：头部向当前方向前进一格
     * 若growing为true则保留尾部（增长），否则移除尾部
     */
    public void move() {
        Point head = body.getFirst();
        Point newHead = new Point(head);

        switch (direction) {
            case UP:    newHead.y--; break;
            case DOWN:  newHead.y++; break;
            case LEFT:  newHead.x--; break;
            case RIGHT: newHead.x++; break;
        }

        body.addFirst(newHead);

        if (!growing) {
            body.removeLast();
        } else {
            growing = false;
        }
    }

    /**
     * 设置下一周期增长标记
     */
    public void grow() {
        growing = true;
    }

    /**
     * 改变移动方向，过滤直接反向操作
     * @param newDir 新方向
     */
    public void changeDirection(int newDir) {
        // 禁止180度掉头，防止立即自撞
        if ((direction == UP && newDir == DOWN) ||
            (direction == DOWN && newDir == UP) ||
            (direction == LEFT && newDir == RIGHT) ||
            (direction == RIGHT && newDir == LEFT)) {
            return;
        }
        direction = newDir;
    }

    /**
     * 检测是否撞墙
     * @param gridCount 网格边长
     * @return true表示撞墙
     */
    public boolean checkWallCollision(int gridCount) {
        Point head = body.getFirst();
        return head.x < 0 || head.x >= gridCount ||
               head.y < 0 || head.y >= gridCount;
    }

    /**
     * 检测是否撞到自身（头部与身体任一节点重合）
     * @return true表示自撞
     */
    public boolean checkSelfCollision() {
        Point head = body.getFirst();
        for (int i = 1; i < body.size(); i++) {
            if (head.equals(body.get(i))) {
                return true;
            }
        }
        return false;
    }

    /**
     * 绘制蛇体：头部为圆形（亮绿色），身体为圆角矩形（深绿色）
     */
    public void draw(Graphics2D g2d, int cellSize) {
        for (int i = 0; i < body.size(); i++) {
            Point p = body.get(i);
            int x = p.x * cellSize;
            int y = p.y * cellSize;
            int size = cellSize - 2;

            if (i == 0) {
                // 蛇头：亮绿色圆形，带眼睛
                g2d.setColor(new Color(0, 220, 0));
                g2d.fillOval(x + 1, y + 1, size, size);

                // 绘制眼睛（根据方向调整）
                g2d.setColor(Color.WHITE);
                int eyeSize = size / 4;
                int eyeOffset = size / 3;
                if (direction == UP || direction == DOWN) {
                    g2d.fillOval(x + eyeOffset, y + eyeOffset, eyeSize, eyeSize);
                    g2d.fillOval(x + size - eyeOffset - eyeSize + 2, y + eyeOffset, eyeSize, eyeSize);
                } else {
                    g2d.fillOval(x + eyeOffset, y + eyeOffset, eyeSize, eyeSize);
                    g2d.fillOval(x + eyeOffset, y + size - eyeOffset - eyeSize + 2, eyeSize, eyeSize);
                }

                // 蛇头边框
                g2d.setColor(new Color(0, 180, 0));
                g2d.drawOval(x + 1, y + 1, size, size);
            } else {
                // 蛇身：深绿色圆角矩形
                int greenValue = Math.max(100, 180 - i * 5);
                g2d.setColor(new Color(0, greenValue, 0));
                g2d.fillRoundRect(x + 2, y + 2, size - 2, size - 2, 6, 6);

                // 身体边框
                g2d.setColor(new Color(0, greenValue - 20, 0));
                g2d.drawRoundRect(x + 2, y + 2, size - 2, size - 2, 6, 6);
            }
        }
    }

    public Point getHead() {
        return body.getFirst();
    }

    public List<Point> getBody() {
        return new java.util.ArrayList<>(body);
    }

    public int getLength() {
        return body.size();
    }

    public int getDirection() {
        return direction;
    }
}
