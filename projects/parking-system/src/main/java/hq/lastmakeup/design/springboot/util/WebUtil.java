package hq.lastmakeup.design.springboot.util;

import java.util.ArrayList;
import java.util.List;

/**
 * 页面参数工具。
 */
public final class WebUtil {

    private WebUtil() {
    }

    /**
     * 把 "1,2,3" 解析成 Long 集合，供批量删除使用。
     */
    public static List<Long> parseIds(String ids) {
        List<Long> result = new ArrayList<>();
        if (ids == null || ids.trim().isEmpty()) {
            return result;
        }
        for (String part : ids.split(",")) {
            if (!part.trim().isEmpty()) {
                result.add(Long.valueOf(part.trim()));
            }
        }
        return result;
    }

    public static int pageNum(Integer pageNum) {
        return pageNum == null || pageNum < 1 ? 1 : pageNum;
    }
}
