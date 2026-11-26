package com.bs.util;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.Random;

/**
 * 图片验证码工具类：生成 4 位字符与对应的图片，用于登录页面的验证码校验。
 */
public final class CaptchaUtil {

    /** 去掉了容易混淆的 0、O、1、I、L 等字符 */
    private static final String CHARACTERS = "23456789ABCDEFGHJKMNPQRSTUVWXYZ";
    private static final int CODE_LENGTH = 4;
    private static final Random RANDOM = new Random();

    private CaptchaUtil() {
    }

    /**
     * 验证码对象，同时携带文本与图片。
     */
    public static class Captcha {
        private final String code;
        private final BufferedImage image;

        public Captcha(String code, BufferedImage image) {
            this.code = code;
            this.image = image;
        }

        public String getCode() {
            return code;
        }

        public BufferedImage getImage() {
            return image;
        }
    }

    /**
     * 生成指定宽高的验证码图片。
     */
    public static Captcha generate(int width, int height) {
        StringBuilder code = new StringBuilder(CODE_LENGTH);
        for (int i = 0; i < CODE_LENGTH; i++) {
            code.append(CHARACTERS.charAt(RANDOM.nextInt(CHARACTERS.length())));
        }

        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        // 浅色背景
        g.setColor(new Color(244, 246, 250));
        g.fillRect(0, 0, width, height);

        // 干扰线
        for (int i = 0; i < 8; i++) {
            g.setColor(randomColor(170, 215));
            g.setStroke(new BasicStroke(1.2f));
            g.drawLine(RANDOM.nextInt(width), RANDOM.nextInt(height),
                    RANDOM.nextInt(width), RANDOM.nextInt(height));
        }

        // 验证码字符
        String text = code.toString();
        for (int i = 0; i < text.length(); i++) {
            g.setFont(new Font("Arial", Font.BOLD, 25 + RANDOM.nextInt(4)));
            g.setColor(randomColor(25, 90));
            double angle = (RANDOM.nextDouble() - 0.5) * 0.45;
            int x = 10 + i * (width - 20) / CODE_LENGTH;
            int y = height - 10 + RANDOM.nextInt(6);
            g.rotate(angle, x, y);
            g.drawString(String.valueOf(text.charAt(i)), x, y);
            g.rotate(-angle, x, y);
        }

        // 噪点
        for (int i = 0; i < 60; i++) {
            g.setColor(randomColor(140, 210));
            g.fillRect(RANDOM.nextInt(width), RANDOM.nextInt(height), 2, 2);
        }

        g.dispose();
        return new Captcha(code.toString(), image);
    }

    private static Color randomColor(int min, int max) {
        int range = Math.max(1, max - min);
        return new Color(min + RANDOM.nextInt(range), min + RANDOM.nextInt(range), min + RANDOM.nextInt(range));
    }
}
