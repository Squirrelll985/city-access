package hq.lastmakeup.design.springboot.controller;

import com.github.pagehelper.PageInfo;
import hq.lastmakeup.design.springboot.annotation.Log;
import hq.lastmakeup.design.springboot.entity.ParkingLot;
import hq.lastmakeup.design.springboot.service.ParkingLotService;
import hq.lastmakeup.design.springboot.util.Result;
import hq.lastmakeup.design.springboot.util.WebUtil;
import org.apache.shiro.authz.annotation.RequiresPermissions;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

/**
 * 停车场管理（主表 CRUD）。
 */
@Controller
@RequestMapping("/lot")
public class ParkingLotController {

    @Autowired
    private ParkingLotService parkingLotService;

    @GetMapping("/list")
    @RequiresPermissions("lot:view")
    public String list(@RequestParam(required = false) String keyword,
                       @RequestParam(defaultValue = "1") Integer pageNum,
                       Model model) {
        PageInfo<ParkingLot> pageInfo = parkingLotService.page(keyword, WebUtil.pageNum(pageNum), 8);
        model.addAttribute("pageInfo", pageInfo);
        model.addAttribute("keyword", keyword == null ? "" : keyword);
        return "lot/list";
    }

    @GetMapping("/add")
    @RequiresPermissions("lot:edit")
    public String add(Model model) {
        model.addAttribute("lot", new ParkingLot());
        return "lot/form";
    }

    @GetMapping("/edit/{id}")
    @RequiresPermissions("lot:edit")
    public String edit(@PathVariable Long id, Model model) {
        model.addAttribute("lot", parkingLotService.get(id));
        return "lot/form";
    }

    @PostMapping("/save")
    @ResponseBody
    @RequiresPermissions("lot:edit")
    @Log(module = "停车场", operation = "保存停车场")
    public Result save(ParkingLot lot) {
        try {
            if (lot.getLotId() == null) {
                parkingLotService.add(lot);
                return Result.ok("新增成功");
            }
            parkingLotService.update(lot);
            return Result.ok("修改成功");
        } catch (IllegalArgumentException | IllegalStateException e) {
            return Result.error(e.getMessage());
        }
    }

    @PostMapping("/delete/{id}")
    @ResponseBody
    @RequiresPermissions("lot:edit")
    @Log(module = "停车场", operation = "删除停车场")
    public Result delete(@PathVariable Long id) {
        try {
            parkingLotService.delete(id);
            return Result.ok("删除成功");
        } catch (IllegalStateException e) {
            return Result.error(e.getMessage());
        }
    }
}
