package com.ocean.textbook.controller;

import com.ocean.textbook.common.Msg;
import com.ocean.textbook.common.SessionUser;
import com.ocean.textbook.dao.InboundDao;
import com.ocean.textbook.dao.PurchaseDao;
import com.ocean.textbook.dao.UserDao;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.dao.DataAccessException;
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
import java.util.Map;

/**
 * 教材入库管理
 */
@Controller
@RequestMapping("/inbound")
public class InboundController {

    private final InboundDao inboundDao;
    private final PurchaseDao purchaseDao;
    private final UserDao userDao;

    public InboundController(InboundDao inboundDao, PurchaseDao purchaseDao, UserDao userDao) {
        this.inboundDao = inboundDao;
        this.purchaseDao = purchaseDao;
        this.userDao = userDao;
    }

    @GetMapping("/list")
    public String list(@RequestParam(required = false) String kw, Model model) {
        model.addAttribute("list", inboundDao.list(kw));
        model.addAttribute("kw", kw == null ? "" : kw);
        return "inbound/list";
    }

    @GetMapping("/new")
    public String create(@RequestParam(required = false) Integer purId, Model model) {
        model.addAttribute("orders", purchaseDao.options());
        model.addAttribute("purId", purId);
        if (purId != null) {
            model.addAttribute("order", purchaseDao.find(purId));
            model.addAttribute("pending", inboundDao.pendingDetails(purId));
        }
        return "inbound/form";
    }

    @PostMapping("/save")
    public String save(@RequestParam int purId,
                       @RequestParam(required = false) String remark,
                       @RequestParam(required = false) String location,
                       @RequestParam(required = false) List<String> bookId,
                       @RequestParam(required = false) List<String> qty,
                       @RequestParam(required = false) List<String> price,
                       HttpServletRequest request,
                       RedirectAttributes ra) {
        SessionUser me = (SessionUser) request.getSession().getAttribute("currentUser");
        Map<String, Object> order = purchaseDao.find(purId);
        if (order == null) {
            ra.addFlashAttribute("msg", "订购单不存在");
            ra.addFlashAttribute("fail", true);
            return "redirect:/inbound/new";
        }
        int pubId = ((Number) order.get("pub_id")).intValue();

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
            ra.addFlashAttribute("msg", "请至少填写一种教材的到货数量");
            ra.addFlashAttribute("fail", true);
            return "redirect:/inbound/new?purId=" + purId;
        }
        try {
            String no = inboundDao.create(purId, pubId, me.getUserId(), remark,
                    location == null || location.isBlank() ? "A区-待分配" : location, ids, qtys, prices);
            userDao.log(me.getUserId(), "入库管理", "办理入库 " + no, request.getRemoteAddr());
            ra.addFlashAttribute("msg", "入库单 " + no + " 已生成，库存数量已自动更新");
            return "redirect:/inbound/list";
        } catch (DataAccessException e) {
            ra.addFlashAttribute("msg", "入库失败：" + Msg.root(e));
            ra.addFlashAttribute("fail", true);
            return "redirect:/inbound/new?purId=" + purId;
        }
    }

    @GetMapping("/view/{id}")
    public String view(@PathVariable int id, Model model) {
        model.addAttribute("doc", inboundDao.find(id));
        model.addAttribute("details", inboundDao.details(id));
        return "inbound/view";
    }
}
