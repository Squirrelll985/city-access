package com.classlibrary.model;

/**
 * 统计排行项（图书/学生 TOP5）
 */
public class RankItem {

    private String name;
    private int count;

    public RankItem() {
    }

    public RankItem(String name, int count) {
        this.name = name;
        this.count = count;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public int getCount() {
        return count;
    }

    public void setCount(int count) {
        this.count = count;
    }
}
