package com.ocean.textbook.controller;

import com.ocean.textbook.common.Msg;
import com.ocean.textbook.dao.BookDao;
import com.ocean.textbook.dao.MasterDao;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.regex.Pattern;

/**
 * 教材档案管理
 */
@Controller
@RequestMapping("/book")
public class BookController {

    /** 书号格式：ISBN + 10 位数字 */
    private static final Pattern ISBN = Pattern.compile("^ISBN[0-9]{10}$");

    private final BookDao bookDao;
    private final MasterDao masterDao;

    public BookController(BookDao bookDao, MasterDao masterDao) {
        this.bookDao = bookDao;
        this.masterDao = masterDao;
    }

    @GetMapping("/list")
    public String list(@RequestParam(required = false) String kw,
                       @RequestParam(required = false) Integer typeId,
                       @RequestParam(required = false) Integer pubId,
                       @RequestParam(required = false) String orderBy,
                       Model model) {
        model.addAttribute("list", bookDao.search(kw, typeId, pubId, orderBy));
        model.addAttribute("types", masterDao.bookTypes());
        model.addAttribute("pubs", masterDao.publishers(null));
        model.addAttribute("kw", kw == null ? "" : kw);
        model.addAttribute("typeId", typeId);
        model.addAttribute("pubId", pubId);
        model.addAttribute("orderBy", orderBy == null ? "" : orderBy);
        return "book/list";
    }

    @GetMapping("/form")
    public String form(@RequestParam(required = false) Integer id, Model model) {
        model.addAttribute("book", id == null ? null : bookDao.findById(id));
        model.addAttribute("types", masterDao.bookTypes());
        model.addAttribute("pubs", masterDao.publishers(null));
        return "book/form";
    }

    @PostMapping("/save")
    public String save(@RequestParam(required = false) Integer bookId,
                       @RequestParam String isbn,
                       @RequestParam String bookName,
                       @RequestParam(required = false) String author,
                       @RequestParam int pubId,
                       @RequestParam int typeId,
                       @RequestParam(required = false) String edition,
                       @RequestParam double price,
                       @RequestParam int minQty,
                       @RequestParam(required = false) String pubDate,
                       @RequestParam(required = false) String remark,
                       RedirectAttributes ra) {
        String code = isbn == null ? "" : isbn.trim().toUpperCase();
        if (!ISBN.matcher(code).matches()) {
            ra.addFlashAttribute("msg", "书号格式不正确，应为 ISBN 加 10 位数字，例如 ISBN7302120363");
            ra.addFlashAttribute("fail", true);
            return bookId == null ? "redirect:/book/form" : "redirect:/book/form?id=" + bookId;
        }
        if (price <= 0) {
            ra.addFlashAttribute("msg", "单价必须大于 0");
            ra.addFlashAttribute("fail", true);
            return bookId == null ? "redirect:/book/form" : "redirect:/book/form?id=" + bookId;
        }
        if (bookDao.countByIsbn(code, bookId == null ? -1 : bookId) > 0) {
            ra.addFlashAttribute("msg", "书号 " + code + " 已被其他教材使用");
            ra.addFlashAttribute("fail", true);
            return bookId == null ? "redirect:/book/form" : "redirect:/book/form?id=" + bookId;
        }
        try {
            if (bookId == null) {
                bookDao.insert(code, bookName, author, pubId, typeId, edition, price, minQty,
                        pubDate, remark);
                ra.addFlashAttribute("msg", "教材《" + bookName + "》已录入");
            } else {
                bookDao.updateBook(bookId, code, bookName, author, pubId, typeId, edition, price,
                        minQty, pubDate, remark);
                ra.addFlashAttribute("msg", "教材信息已保存");
            }
        } catch (DataAccessException e) {
            ra.addFlashAttribute("msg", "保存失败：" + Msg.root(e));
            ra.addFlashAttribute("fail", true);
            return bookId == null ? "redirect:/book/form" : "redirect:/book/form?id=" + bookId;
        }
        return "redirect:/book/list";
    }

    @GetMapping("/delete/{id}")
    public String delete(@PathVariable int id, RedirectAttributes ra) {
        try {
            bookDao.delete(id);
            ra.addFlashAttribute("msg", "教材已删除");
        } catch (DataAccessException e) {
            ra.addFlashAttribute("msg", "该教材已产生订购或出入库记录，不能删除");
            ra.addFlashAttribute("fail", true);
        }
        return "redirect:/book/list";
    }
}
