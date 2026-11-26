package hq.lastmakeup.design.springboot.util;

import javax.imageio.ImageIO;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.Random;

/**
 * 图形验证码工具类。
 * 验证码文本保存在 Session 中，登录时由 LoginController 校验。
 */
public final class CaptchaUtil {

    private static final String CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final Random RANDOM = new Random();

    private CaptchaUtil() {
    }

    public static void write(HttpServletResponse response, HttpSession session) throws IOException {
        int width = 120;
        int height = 42;
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();

        // 背景
        g.setColor(new Color(245, 247, 250));
        g.fillRect(0, 0, width, height);

        // 干扰线
        for (int i = 0; i < 8; i++) {
            g.setColor(randomColor(160, 220));
            g.drawLine(RANDOM.nextInt(width), RANDOM.nextInt(height),
                    RANDOM.nextInt(width), RANDOM.nextInt(height));
        }

        // 验证码文字
        StringBuilder code = new StringBuilder();
        for (int i = 0; i < 4; i++) {
            char c = CHARS.charAt(RANDOM.nextInt(CHARS.length()));
            code.append(c);
            g.setColor(randomColor(20, 120));
            g.setFont(new Font("Arial", Font.BOLD, 26));
            g.drawString(String.valueOf(c), 18 + i * 24, 30 + RANDOM.nextInt(4));
        }

        // 干扰点
        for (int i = 0; i < 60; i++) {
            g.setColor(randomColor(120, 220));
            g.fillRect(RANDOM.nextInt(width), RANDOM.nextInt(height), 2, 2);
        }

        g.dispose();
        session.setAttribute("captcha", code.toString());

        response.setContentType("image/png");
        response.setHeader("Pragma", "No-cache");
        response.setHeader("Cache-Control", "no-cache, no-store, must-revalidate");
        response.setDateHeader("Expires", 0);
        ImageIO.write(image, "png", response.getOutputStream());
    }

    private static Color randomColor(int min, int max) {
        int range = max - min;
        return new Color(min + RANDOM.nextInt(range),
                min + RANDOM.nextInt(range),
                min + RANDOM.nextInt(range));
    }
}
