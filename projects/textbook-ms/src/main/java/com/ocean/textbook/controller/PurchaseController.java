package com.ocean.textbook.controller;

import com.ocean.textbook.common.SessionUser;
import com.ocean.textbook.dao.BookDao;
import com.ocean.textbook.dao.MasterDao;
import com.ocean.textbook.dao.PurchaseDao;
import com.ocean.textbook.dao.UserDao;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.ArrayList;
import java.util.List;

/**
 * 教材订购管理
 */
@Controller
@RequestMapping("/purchase")
public class PurchaseController {

    private final PurchaseDao purchaseDao;
    private final BookDao bookDao;
    private final MasterDao masterDao;
    private final UserDao userDao;

    public PurchaseController(PurchaseDao purchaseDao, BookDao bookDao,
                              MasterDao masterDao, UserDao userDao) {
        this.purchaseDao = purchaseDao;
        this.bookDao = bookDao;
        this.masterDao = masterDao;
        this.userDao = userDao;
    }

    @GetMapping("/list")
    public String list(@RequestParam(required = false) String kw,
                       @RequestParam(required = false) String status,
                       Model model) {
        model.addAttribute("list", purchaseDao.list(kw, status));
        model.addAttribute("kw", kw == null ? "" : kw);
        model.addAttribute("status", status == null ? "" : status);
        return "purchase/list";
    }

    @GetMapping("/new")
    public String create(Model model) {
        model.addAttribute("pubs", masterDao.publishers(null));
        model.addAttribute("books", bookDao.options());
        return "purchase/form";
    }

    @PostMapping("/save")
    public String save(@RequestParam int pubId,
                       @RequestParam(required = false) String expectDate,
                       @RequestParam(required = false) String remark,
                       @RequestParam(required = false) List<String> bookId,
                       @RequestParam(required = false) List<String> qty,
                       @RequestParam(required = false) List<String> price,
                       HttpServletRequest request,
                       RedirectAttributes ra) {
        SessionUser me = (SessionUser) request.getSession().getAttribute("currentUser");
        List<Integer> ids = new ArrayList<>();
        List<Integer> qtys = new ArrayList<>();
        List<Double> prices = new ArrayList<>();
        if (bookId != null) {
            for (int i = 0; i < bookId.size(); i++) {
                String b = bookId.get(i);
                String q = qty != null && i < qty.size() ? qty.get(i) : "";
                String p = price != null && i < price.size() ? price.get(i) : "";
                if (b == null || b.isBlank() || q == null || q.isBlank()) {
                    continue;
                }
                int n = Integer.parseInt(q.trim());
                if (n <= 0) {
                    continue;
                }
                ids.add(Integer.parseInt(b));
                qtys.add(n);
                prices.add(p == null || p.isBlank() ? 0.0 : Double.parseDouble(p.trim()));
            }
        }
        if (ids.isEmpty()) {
            ra.addFlashAttribute("msg", "至少需要填写一种教材的订购数量");
            ra.addFlashAttribute("fail", true);
            return "redirect:/purchase/new";
        }
        String no = purchaseDao.create(pubId, me.getUserId(), expectDate, remark, ids, qtys, prices);
        userDao.log(me.getUserId(), "订购管理", "新增订购单 " + no, request.getRemoteAddr());
        ra.addFlashAttribute("msg", "订购单 " + no + " 已创建，等待下达");
        return "redirect:/purchase/list";
    }

    @GetMapping("/view/{id}")
    public String view(@PathVariable int id, Model model) {
        model.addAttribute("order", purchaseDao.find(id));
        model.addAttribute("details", purchaseDao.details(id));
        model.addAttribute("books", bookDao.options());
        return "purchase/view";
    }

    @PostMapping("/detail/add")
    public String addDetail(@RequestParam int purId,
                            @RequestParam int bookId,
                            @RequestParam int purQty,
                            @RequestParam double price,
                            RedirectAttributes ra) {
        purchaseDao.addDetail(purId, bookId, purQty, price);
        ra.addFlashAttribute("msg", "明细已追加");
        return "redirect:/purchase/view/" + purId;
    }

    @GetMapping("/detail/remove")
    public String removeDetail(@RequestParam int pdId, @RequestParam int purId, RedirectAttributes ra) {
        purchaseDao.removeDetail(pdId, purId);
        ra.addFlashAttribute("msg", "明细已删除");
        return "redirect:/purchase/view/" + purId;
    }

    @GetMapping("/status")
    public String changeStatus(@RequestParam int purId,
                               @RequestParam String status,
                               HttpServletRequest request,
                               RedirectAttributes ra) {
        purchaseDao.setStatus(purId, status);
        SessionUser me = (SessionUser) request.getSession().getAttribute("currentUser");
        userDao.log(me.getUserId(), "订购管理", "订购单状态改为 " + status, request.getRemoteAddr());
        ra.addFlashAttribute("msg", "订购单状态已更新为" + status);
        return "redirect:/purchase/view/" + purId;
    }
}
