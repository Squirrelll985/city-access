package com.ocean.textbook.controller;

import com.ocean.textbook.dao.StockDao;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * 库存查询、库存预警与库存流水
 */
@Controller
@RequestMapping("/stock")
public class StockController {

    private final StockDao stockDao;

    public StockController(StockDao stockDao) {
        this.stockDao = stockDao;
    }

    @GetMapping("/list")
    public String list(@RequestParam(required = false) String kw,
                       @RequestParam(required = false) String state,
                       Model model) {
        model.addAttribute("list", stockDao.stockList(kw, state));
        model.addAttribute("kw", kw == null ? "" : kw);
        model.addAttribute("state", state == null ? "" : state);
        return "stock/list";
    }

    @GetMapping("/warning")
    public String warning(Model model) {
        model.addAttribute("list", stockDao.warning());
        return "stock/warning";
    }

    @GetMapping("/ledger")
    public String ledger(@RequestParam(required = false) String kw,
                         Model model) {
        model.addAttribute("list", stockDao.ledger(kw, null));
        model.addAttribute("kw", kw == null ? "" : kw);
        return "stock/ledger";
    }
}
