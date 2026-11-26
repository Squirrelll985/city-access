package com.ocean.textbook.controller;

import com.ocean.textbook.common.Msg;
import com.ocean.textbook.common.SessionUser;
import com.ocean.textbook.dao.OutboundDao;
import com.ocean.textbook.dao.RequisitionDao;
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

/**
 * 教材发放出库
 */
@Controller
@RequestMapping("/outbound")
public class OutboundController {

    private final OutboundDao outboundDao;
    private final RequisitionDao requisitionDao;
    private final UserDao userDao;

    public OutboundController(OutboundDao outboundDao, RequisitionDao requisitionDao, UserDao userDao) {
        this.outboundDao = outboundDao;
        this.requisitionDao = requisitionDao;
        this.userDao = userDao;
    }

    @GetMapping("/list")
    public String list(@RequestParam(required = false) String kw, Model model) {
        model.addAttribute("list", outboundDao.list(kw));
        model.addAttribute("kw", kw == null ? "" : kw);
        return "outbound/list";
    }

    @GetMapping("/issue")
    public String issuePage(@RequestParam(required = false) Integer reqId, Model model) {
        model.addAttribute("waiting", requisitionDao.waitingIssue());
        model.addAttribute("reqId", reqId);
        if (reqId != null) {
            model.addAttribute("doc", requisitionDao.find(reqId));
            model.addAttribute("details", requisitionDao.details(reqId));
        }
        return "outbound/issue";
    }

    @PostMapping("/issue")
    public String issue(@RequestParam int reqId, HttpServletRequest request, RedirectAttributes ra) {
        SessionUser me = (SessionUser) request.getSession().getAttribute("currentUser");
        try {
            String no = outboundDao.issue(reqId, me.getUserId());
            userDao.log(me.getUserId(), "出库管理", "发放教材，出库单 " + no, request.getRemoteAddr());
            ra.addFlashAttribute("msg", "出库单 " + no + " 已生成，库存已扣减");
            return "redirect:/outbound/list";
        } catch (DataAccessException e) {
            ra.addFlashAttribute("msg", "发放失败：" + Msg.root(e));
            ra.addFlashAttribute("fail", true);
            return "redirect:/outbound/issue?reqId=" + reqId;
        }
    }

    @GetMapping("/view/{id}")
    public String view(@PathVariable int id, Model model) {
        model.addAttribute("doc", outboundDao.find(id));
        model.addAttribute("details", outboundDao.details(id));
        return "outbound/view";
    }
}
