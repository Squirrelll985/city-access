package com.ocean.textbook.controller;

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

/**
 * 基础数据维护：出版社、教材类型、班级
 */
@Controller
@RequestMapping("/master")
public class MasterController {

    private final MasterDao masterDao;

    public MasterController(MasterDao masterDao) {
        this.masterDao = masterDao;
    }

    @GetMapping("/publisher")
    public String publisher(@RequestParam(required = false) String kw, Model model) {
        model.addAttribute("list", masterDao.publishers(kw));
        model.addAttribute("kw", kw == null ? "" : kw);
        return "master/publisher";
    }

    @PostMapping("/publisher/save")
    public String savePublisher(@RequestParam(required = false) Integer pubId,
                                @RequestParam String pubName,
                                @RequestParam(required = false) String address,
                                @RequestParam(required = false) String linkman,
                                @RequestParam(required = false) String phone,
                                @RequestParam(required = false) String postcode,
                                RedirectAttributes ra) {
        try {
            if (pubId == null) {
                masterDao.insertPublisher(pubName, address, linkman, phone, postcode);
                ra.addFlashAttribute("msg", "出版社 " + pubName + " 已新增");
            } else {
                masterDao.updatePublisher(pubId, pubName, address, linkman, phone, postcode);
                ra.addFlashAttribute("msg", "出版社信息已保存");
            }
        } catch (DataAccessException e) {
            ra.addFlashAttribute("msg", "保存失败：出版社名称不能重复");
        }
        return "redirect:/master/publisher";
    }

    @GetMapping("/publisher/delete/{id}")
    public String deletePublisher(@PathVariable int id, RedirectAttributes ra) {
        try {
            masterDao.deletePublisher(id);
            ra.addFlashAttribute("msg", "出版社已删除");
        } catch (DataAccessException e) {
            ra.addFlashAttribute("msg", "该出版社已被教材引用，不能删除");
        }
        return "redirect:/master/publisher";
    }

    @GetMapping("/booktype")
    public String bookType(Model model) {
        model.addAttribute("list", masterDao.bookTypes());
        return "master/booktype";
    }

    @PostMapping("/booktype/save")
    public String saveBookType(@RequestParam(required = false) Integer typeId,
                               @RequestParam String typeName,
                               @RequestParam(required = false) String remark,
                               RedirectAttributes ra) {
        try {
            if (typeId == null) {
                masterDao.insertBookType(typeName, remark);
                ra.addFlashAttribute("msg", "教材类型已新增");
            } else {
                masterDao.updateBookType(typeId, typeName, remark);
                ra.addFlashAttribute("msg", "教材类型已保存");
            }
        } catch (DataAccessException e) {
            ra.addFlashAttribute("msg", "保存失败：类型名称不能重复");
        }
        return "redirect:/master/booktype";
    }

    @GetMapping("/booktype/delete/{id}")
    public String deleteBookType(@PathVariable int id, RedirectAttributes ra) {
        try {
            masterDao.deleteBookType(id);
            ra.addFlashAttribute("msg", "教材类型已删除");
        } catch (DataAccessException e) {
            ra.addFlashAttribute("msg", "该类型下已有教材，不能删除");
        }
        return "redirect:/master/booktype";
    }

    @GetMapping("/class")
    public String clazz(@RequestParam(required = false) String kw, Model model) {
        model.addAttribute("list", masterDao.classes(kw));
        model.addAttribute("depts", masterDao.depts());
        model.addAttribute("kw", kw == null ? "" : kw);
        return "master/class";
    }

    @PostMapping("/class/save")
    public String saveClass(@RequestParam int classId,
                            @RequestParam int stuCount,
                            @RequestParam(required = false) String linkman,
                            @RequestParam(required = false) String phone,
                            RedirectAttributes ra) {
        masterDao.updateClass(classId, stuCount, linkman, phone);
        ra.addFlashAttribute("msg", "班级信息已更新");
        return "redirect:/master/class";
    }
}
