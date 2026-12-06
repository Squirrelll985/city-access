import javax.swing.*;
import javax.swing.Timer;
import java.awt.*;
import java.awt.event.*;

/**
 * GamePanel.java
 * 游戏核心面板类
 * 负责游戏画面绘制、键盘事件处理和游戏主循环
 */
public class GamePanel extends JPanel implements KeyListener {
    private Snake snake;
    private Food food;
    private Timer timer;
    private boolean running = false;
    private boolean paused = false;
    private int score = 0;
    private SnakeGame parent;
    private int difficulty = 1; // 0=简单, 1=普通, 2=困难

    public static final int CELL_SIZE = 20;   // 每个网格像素大小
    public static final int GRID_COUNT = 20;  // 网格行列数 (20x20)

    // 难度对应的速度(毫秒)
    private static final int[] SPEEDS = {250, 180, 120};
    private static final int[] FOOD_SCORES = {10, 20, 30};

    public GamePanel(SnakeGame parent) {
        this.parent = parent;
        initGame();

        timer = new Timer(SPEEDS[difficulty], e -> gameLoop());
        addKeyListener(this);
        setFocusable(true);
    }

    private void initGame() {
        int startX = GRID_COUNT / 2;
        int startY = GRID_COUNT / 2;
        snake = new Snake(startX, startY);
        food = new Food(GRID_COUNT, FOOD_SCORES[difficulty]);
        food.generate(snake.getBody());
        score = 0;
    }

    public void setDifficulty(int diff) {
        this.difficulty = diff;
        food.setScoreValue(FOOD_SCORES[diff]);
    }

    public void startGame() {
        initGame();
        running = true;
        paused = false;
        timer.setDelay(SPEEDS[difficulty]);
        timer.start();
        parent.updateScore(score, snake.getLength());
        requestFocusInWindow();
        repaint();
    }

    public void togglePause() {
        if (!running) return;
        paused = !paused;
        if (paused) {
            timer.stop();
        } else {
            timer.start();
        }
        repaint();
    }

    /**
     * 游戏主循环 - 每周期执行一次
     */
    private void gameLoop() {
        if (paused || !running) return;

        snake.move();

        // 检测吃到食物
        if (snake.getHead().equals(food.getPosition())) {
            snake.grow();
            score += food.getScoreValue();
            food.generate(snake.getBody());
            parent.updateScore(score, snake.getLength());

            // 每得100分加速一次
            int currentDelay = timer.getDelay();
            if (score % 100 == 0 && currentDelay > 60) {
                timer.setDelay(currentDelay - 15);
            }
        }

        // 检测碰撞
        if (snake.checkWallCollision(GRID_COUNT) || snake.checkSelfCollision()) {
            timer.stop();
            running = false;
            parent.gameOver(score);
        }

        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2d = (Graphics2D) g;

        // 开启抗锯齿
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                            RenderingHints.VALUE_ANTIALIAS_ON);

        // 绘制深色背景
        g2d.setColor(new Color(30, 30, 30));
        g2d.fillRect(0, 0, getWidth(), getHeight());

        // 绘制网格线
        g2d.setColor(new Color(50, 50, 50));
        int panelSize = GRID_COUNT * CELL_SIZE;
        for (int i = 0; i <= GRID_COUNT; i++) {
            int pos = i * CELL_SIZE;
            g2d.drawLine(pos, 0, pos, panelSize);  // 竖线
            g2d.drawLine(0, pos, panelSize, pos);  // 横线
        }

        // 绘制食物
        if (food != null) {
            food.draw(g2d, CELL_SIZE);
        }

        // 绘制蛇体
        if (snake != null) {
            snake.draw(g2d, CELL_SIZE);
        }

        // 绘制暂停遮罩
        if (paused) {
            g2d.setColor(new Color(0, 0, 0, 180));
            g2d.fillRect(0, 0, getWidth(), getHeight());
            g2d.setColor(Color.YELLOW);
            g2d.setFont(new Font("微软雅黑", Font.BOLD, 36));
            FontMetrics fm = g2d.getFontMetrics();
            String text = "游戏暂停";
            int textX = (getWidth() - fm.stringWidth(text)) / 2;
            int textY = getHeight() / 2;
            g2d.drawString(text, textX, textY);

            g2d.setFont(new Font("微软雅黑", Font.PLAIN, 16));
            g2d.setColor(Color.WHITE);
            String hint = "按空格键继续";
            int hintX = (getWidth() - g2d.getFontMetrics().stringWidth(hint)) / 2;
            g2d.drawString(hint, hintX, textY + 40);
        }

        // 绘制准备开始提示
        if (!running && score == 0 && snake != null && snake.getLength() == 3) {
            g2d.setColor(new Color(0, 0, 0, 150));
            g2d.fillRect(0, 0, getWidth(), getHeight());
            g2d.setColor(Color.GREEN);
            g2d.setFont(new Font("微软雅黑", Font.BOLD, 28));
            String text = "点击\"开始游戏\"启动";
            FontMetrics fm = g2d.getFontMetrics();
            g2d.drawString(text, (getWidth() - fm.stringWidth(text)) / 2, getHeight() / 2);
        }
    }

    @Override
    public void keyPressed(KeyEvent e) {
        if (!running) {
            if (e.getKeyCode() == KeyEvent.VK_SPACE && !paused) {
                // 未开始时不响应空格
            }
            return;
        }

        switch (e.getKeyCode()) {
            case KeyEvent.VK_UP:
            case KeyEvent.VK_W:
                snake.changeDirection(Snake.UP);
                break;
            case KeyEvent.VK_DOWN:
            case KeyEvent.VK_S:
                snake.changeDirection(Snake.DOWN);
                break;
            case KeyEvent.VK_LEFT:
            case KeyEvent.VK_A:
                snake.changeDirection(Snake.LEFT);
                break;
            case KeyEvent.VK_RIGHT:
            case KeyEvent.VK_D:
                snake.changeDirection(Snake.RIGHT);
                break;
            case KeyEvent.VK_SPACE:
                togglePause();
                break;
            case KeyEvent.VK_ESCAPE:
                if (running) {
                    timer.stop();
                    running = false;
                }
                break;
        }
    }

    @Override public void keyTyped(KeyEvent e) {}
    @Override public void keyReleased(KeyEvent e) {}
}
