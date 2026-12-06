import javax.swing.*;
import java.awt.*;
import java.awt.event.*;

/**
 * SnakeGame.java
 * 贪吃蛇游戏主窗口类
 * 负责界面组装、游戏状态管理和主程序入口
 */
public class SnakeGame extends JFrame {
    private GamePanel gamePanel;
    private JLabel scoreLabel;
    private JButton btnStart, btnPause, btnRank;
    private ScoreManager scoreManager;
    private JComboBox<String> difficultyCombo;

    public SnakeGame() {
        setTitle("贪吃蛇游戏 - Java Swing版");
        setSize(600, 520);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setResizable(false);

        scoreManager = new ScoreManager();
        initUI();
    }

    private void initUI() {
        // 顶部信息栏
        JPanel topPanel = new JPanel(new BorderLayout());
        scoreLabel = new JLabel("得分: 0  |  长度: 3", SwingConstants.CENTER);
        scoreLabel.setFont(new Font("微软雅黑", Font.BOLD, 18));
        scoreLabel.setForeground(Color.DARK_GRAY);
        topPanel.add(scoreLabel, BorderLayout.CENTER);

        // 难度选择
        JPanel settingPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        settingPanel.add(new JLabel("难度:"));
        difficultyCombo = new JComboBox<>(new String[]{"简单", "普通", "困难"});
        difficultyCombo.setSelectedIndex(1);
        settingPanel.add(difficultyCombo);
        topPanel.add(settingPanel, BorderLayout.EAST);

        add(topPanel, BorderLayout.NORTH);

        // 中部游戏面板
        gamePanel = new GamePanel(this);
        gamePanel.setPreferredSize(new Dimension(400, 400));
        gamePanel.setBackground(new Color(40, 40, 40));
        add(gamePanel, BorderLayout.CENTER);
        gamePanel.setFocusable(true);
        gamePanel.requestFocusInWindow();

        // 底部控制栏
        JPanel bottomPanel = new JPanel();
        bottomPanel.setBackground(new Color(240, 240, 240));
        btnStart = new JButton("开始游戏");
        btnPause = new JButton("暂停");
        btnRank = new JButton("排行榜");

        btnStart.setFont(new Font("微软雅黑", Font.PLAIN, 14));
        btnPause.setFont(new Font("微软雅黑", Font.PLAIN, 14));
        btnRank.setFont(new Font("微软雅黑", Font.PLAIN, 14));

        btnStart.addActionListener(e -> {
            int diff = difficultyCombo.getSelectedIndex();
            gamePanel.setDifficulty(diff);
            gamePanel.startGame();
        });
        btnPause.addActionListener(e -> gamePanel.togglePause());
        btnRank.addActionListener(e -> showRankDialog());

        bottomPanel.add(btnStart);
        bottomPanel.add(btnPause);
        bottomPanel.add(btnRank);
        add(bottomPanel, BorderLayout.SOUTH);
    }

    public void updateScore(int score, int length) {
        scoreLabel.setText("得分: " + score + "  |  长度: " + length);
    }

    public void gameOver(int finalScore) {
        String name = JOptionPane.showInputDialog(this,
            "游戏结束! 最终得分: " + finalScore + "\n请输入您的名字:");
        if (name != null && !name.trim().isEmpty()) {
            scoreManager.addScore(name.trim(), finalScore);
        }

        int option = JOptionPane.showConfirmDialog(this,
            "是否查看排行榜?", "游戏结束", JOptionPane.YES_NO_OPTION);
        if (option == JOptionPane.YES_OPTION) {
            showRankDialog();
        }
    }

    private void showRankDialog() {
        java.util.List<ScoreManager.ScoreRecord> top10 = scoreManager.getTopN(10);
        StringBuilder sb = new StringBuilder();
        sb.append("===== 排行榜 TOP10 =====\n\n");
        if (top10.isEmpty()) {
            sb.append("暂无记录，快来挑战吧!\n");
        } else {
            for (int i = 0; i < top10.size(); i++) {
                ScoreManager.ScoreRecord r = top10.get(i);
                sb.append(String.format("%2d. %-10s %4d分\n", i+1, r.name, r.score));
            }
        }

        JTextArea textArea = new JTextArea(sb.toString());
        textArea.setFont(new Font("微软雅黑", Font.PLAIN, 14));
        textArea.setEditable(false);
        textArea.setBackground(new Color(250, 250, 250));

        JScrollPane scrollPane = new JScrollPane(textArea);
        scrollPane.setPreferredSize(new Dimension(300, 250));

        JOptionPane.showMessageDialog(this, scrollPane,
            "排行榜", JOptionPane.INFORMATION_MESSAGE);
    }

    public static void main(String[] args) {
        // 设置系统外观
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception e) {
            e.printStackTrace();
        }

        SwingUtilities.invokeLater(() -> new SnakeGame().setVisible(true));
    }
}
