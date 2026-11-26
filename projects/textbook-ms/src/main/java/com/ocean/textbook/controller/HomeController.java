package com.ocean.textbook.controller;

import com.ocean.textbook.dao.StatDao;
import com.ocean.textbook.dao.StockDao;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * 首页看板
 */
@Controller
public class HomeController {

    private final StatDao statDao;
    private final StockDao stockDao;

    public HomeController(StatDao statDao, StockDao stockDao) {
        this.statDao = statDao;
        this.stockDao = stockDao;
    }

    @GetMapping({"/", "/index"})
    public String index(Model model) {
        model.addAttribute("stat", statDao.dashboard());
        model.addAttribute("recentIn", statDao.recentInbound(5));
        model.addAttribute("recentOut", statDao.recentOutbound(5));
        model.addAttribute("topBooks", statDao.topBooks());
        model.addAttribute("warnings", stockDao.warning());
        return "index";
    }
}
