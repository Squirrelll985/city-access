package com.ocean.textbook.common;

/**
 * 异常信息处理工具
 */
public final class Msg {

    private Msg() {
    }

    /** 取最底层异常信息，触发器 SIGNAL 抛出的中文提示就在这里 */
    public static String root(Throwable e) {
        Throwable t = e;
        while (t.getCause() != null) {
            t = t.getCause();
        }
        String m = t.getMessage();
        if (m == null) {
            return "操作失败";
        }
        int idx = m.indexOf("### ");
        if (idx >= 0) {
            m = m.substring(idx + 4);
        }
        int idx2 = m.indexOf("###");
        if (idx2 > 0) {
            m = m.substring(0, idx2);
        }
        return m;
    }
}
