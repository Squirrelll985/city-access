package com.ocean.textbook.controller;

import com.ocean.textbook.common.Msg;
import com.ocean.textbook.common.SessionUser;
import com.ocean.textbook.dao.BookDao;
import com.ocean.textbook.dao.RequisitionDao;
import com.ocean.textbook.dao.StatDao;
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

/**
 * 教材领用与审核
 */
@Controller
@RequestMapping("/requisition")
public class RequisitionController {

    private final RequisitionDao requisitionDao;
    private final BookDao bookDao;
    private final StatDao statDao;
    private final UserDao userDao;

    public RequisitionController(RequisitionDao requisitionDao, BookDao bookDao,
                                 StatDao statDao, UserDao userDao) {
        this.requisitionDao = requisitionDao;
        this.bookDao = bookDao;
        this.statDao = statDao;
        this.userDao = userDao;
    }

    @GetMapping("/list")
    public String list(@RequestParam(required = false) String kw,
                       @RequestParam(required = false) String status,
                       Model model) {
        model.addAttribute("list", requisitionDao.list(kw, status));
        model.addAttribute("kw", kw == null ? "" : kw);
        model.addAttribute("status", status == null ? "" : status);
        return "requisition/list";
    }

    @GetMapping("/new")
    public String create(Model model) {
        model.addAttribute("classes", requisitionDao.classOptions());
        model.addAttribute("books", bookDao.options());
        model.addAttribute("terms", statDao.terms());
        return "requisition/form";
    }

    @PostMapping("/save")
    public String save(@RequestParam int classId,
                       @RequestParam String applicant,
                       @RequestParam String term,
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
            ra.addFlashAttribute("msg", "请至少选择一种教材并填写申请数量");
            ra.addFlashAttribute("fail", true);
            return "redirect:/requisition/new";
        }
        try {
            String no = requisitionDao.create(classId, applicant, term, remark, ids, qtys, prices);
            userDao.log(me.getUserId(), "领用管理", "新增领用单 " + no, request.getRemoteAddr());
            ra.addFlashAttribute("msg", "领用单 " + no + " 已提交，等待审核");
        } catch (DataAccessException e) {
            ra.addFlashAttribute("msg", "提交失败：" + Msg.root(e));
            ra.addFlashAttribute("fail", true);
        }
        return "redirect:/requisition/list";
    }

    @GetMapping("/view/{id}")
    public String view(@PathVariable int id, Model model) {
        model.addAttribute("doc", requisitionDao.find(id));
        model.addAttribute("details", requisitionDao.details(id));
        return "requisition/view";
    }

    @PostMapping("/audit")
    public String audit(@RequestParam int reqId,
                        @RequestParam String result,
                        HttpServletRequest request,
                        RedirectAttributes ra) {
        SessionUser me = (SessionUser) request.getSession().getAttribute("currentUser");
        try {
            boolean pass = "pass".equals(result);
            requisitionDao.audit(reqId, pass, me.getUserId());
            userDao.log(me.getUserId(), "领用管理",
                    (pass ? "审核通过领用单 " : "驳回领用单 ") + reqId, request.getRemoteAddr());
            ra.addFlashAttribute("msg", pass ? "领用单已审核通过" : "领用单已驳回");
        } catch (DataAccessException e) {
            ra.addFlashAttribute("msg", "审核失败：" + Msg.root(e));
            ra.addFlashAttribute("fail", true);
        }
        return "redirect:/requisition/view/" + reqId;
    }
}
