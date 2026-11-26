package com.blog.util;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.safety.Cleaner;
import org.jsoup.safety.Safelist;

/**
 * 富文本白名单过滤，防止 XSS。
 */
public final class HtmlSanitizer {

    private static final Safelist SAFELIST = Safelist.relaxed()
            .addTags("figure", "figcaption", "h1", "h2", "h3", "h4", "pre", "code", "hr", "s", "span")
            .addAttributes("a", "href", "title", "target", "rel")
            .addAttributes("img", "src", "alt", "title", "width", "height")
            .addAttributes("pre", "class")
            .addAttributes("code", "class")
            .addAttributes("span", "class")
            .addProtocols("a", "href", "http", "https", "mailto")
            .addProtocols("img", "src", "http", "https");

    private HtmlSanitizer() {
    }

    /**
     * 按白名单清洗正文，移除脚本、内联事件与不可信协议。
     */
    public static String clean(String html) {
        if (html == null || html.isBlank()) {
            return "";
        }
        Document dirty = Jsoup.parseBodyFragment(html);
        dirty.outputSettings().prettyPrint(false);
        Document safe = new Cleaner(SAFELIST).clean(dirty);
        safe.select("a").forEach(link -> {
            link.attr("rel", "nofollow noopener");
            link.attr("target", "_blank");
        });
        safe.select("img").forEach(img -> img.removeAttr("onerror"));
        return safe.body().html();
    }

    /**
     * 提取纯文本，用于生成摘要与敏感词检测。
     */
    public static String plainText(String html) {
        if (html == null || html.isBlank()) {
            return "";
        }
        return Jsoup.parse(html).text();
    }
}
