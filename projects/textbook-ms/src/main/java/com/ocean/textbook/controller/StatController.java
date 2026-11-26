package com.ocean.textbook.controller;

import com.ocean.textbook.dao.StatDao;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDate;

/**
 * 统计报表：订购与到货统计、院系领用统计、班级领用历史
 */
@Controller
@RequestMapping("/stat")
public class StatController {

    private final StatDao statDao;

    public StatController(StatDao statDao) {
        this.statDao = statDao;
    }

    /** 各教材订购、到货、发放数量统计（调用存储过程 sp_stat_book_qty） */
    @GetMapping("/book-qty")
    public String bookQty(@RequestParam(required = false) String start,
                          @RequestParam(required = false) String end,
                          Model model) {
        String s = (start == null || start.isBlank()) ? "2025-09-01" : start;
        String e = (end == null || end.isBlank()) ? LocalDate.now().toString() : end;
        model.addAttribute("list", statDao.bookQtyStat(s, e));
        model.addAttribute("start", s);
        model.addAttribute("end", e);
        return "stat/book-qty";
    }

    /** 院系领用统计（调用存储过程 sp_dept_cost_stat） */
    @GetMapping("/dept")
    public String dept(@RequestParam(required = false) String term, Model model) {
        String t = (term == null || term.isBlank()) ? "2025-2026-1" : term;
        model.addAttribute("list", statDao.deptStat(t));
        model.addAttribute("terms", statDao.terms());
        model.addAttribute("term", t);
        model.addAttribute("view", statDao.deptIssueView());
        return "stat/dept";
    }

    /** 订购到货进度（v_purchase_progress 视图） */
    @GetMapping("/purchase")
    public String purchase(Model model) {
        model.addAttribute("list", statDao.purchaseProgress());
        return "stat/purchase";
    }

    /** 班级领用历史（调用存储过程 sp_class_history） */
    @GetMapping("/class")
    public String clazz(@RequestParam(required = false) String className, Model model) {
        String c = (className == null || className.isBlank()) ? "计科2301" : className;
        model.addAttribute("list", statDao.classHistory(c));
        model.addAttribute("className", c);
        return "stat/class";
    }
}
