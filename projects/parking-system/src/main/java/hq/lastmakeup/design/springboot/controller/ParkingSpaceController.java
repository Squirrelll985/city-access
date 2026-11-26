package hq.lastmakeup.design.springboot.controller;

import com.github.pagehelper.PageInfo;
import hq.lastmakeup.design.springboot.annotation.Log;
import hq.lastmakeup.design.springboot.entity.ParkingSpace;
import hq.lastmakeup.design.springboot.service.ParkingLotService;
import hq.lastmakeup.design.springboot.service.ParkingSpaceService;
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
 * 车位管理（从表 CRUD、批量添加、批量删除）。
 */
@Controller
@RequestMapping("/space")
public class ParkingSpaceController {

    @Autowired
    private ParkingSpaceService parkingSpaceService;

    @Autowired
    private ParkingLotService parkingLotService;

    @GetMapping("/list")
    @RequiresPermissions("space:view")
    public String list(@RequestParam(required = false) Long lotId,
                       @RequestParam(required = false) String keyword,
                       @RequestParam(defaultValue = "1") Integer pageNum,
                       Model model) {
        PageInfo<ParkingSpace> pageInfo = parkingSpaceService.page(lotId, keyword, WebUtil.pageNum(pageNum), 8);
        model.addAttribute("pageInfo", pageInfo);
        model.addAttribute("lots", parkingLotService.listEnabled());
        model.addAttribute("lotId", lotId);
        model.addAttribute("keyword", keyword == null ? "" : keyword);
        return "space/list";
    }

    @GetMapping("/add")
    @RequiresPermissions("space:edit")
    public String add(Model model) {
        ParkingSpace space = new ParkingSpace();
        space.setStatus("FREE");
        space.setSpaceType("NORMAL");
        model.addAttribute("space", space);
        model.addAttribute("lots", parkingLotService.listEnabled());
        return "space/form";
    }

    @GetMapping("/edit/{id}")
    @RequiresPermissions("space:edit")
    public String edit(@PathVariable Long id, Model model) {
        model.addAttribute("space", parkingSpaceService.get(id));
        model.addAttribute("lots", parkingLotService.listEnabled());
        return "space/form";
    }

    @PostMapping("/save")
    @ResponseBody
    @RequiresPermissions("space:edit")
    @Log(module = "车位", operation = "保存车位")
    public Result save(ParkingSpace space) {
        try {
            if (space.getSpaceId() == null) {
                parkingSpaceService.add(space);
                return Result.ok("新增成功");
            }
            parkingSpaceService.update(space);
            return Result.ok("修改成功");
        } catch (IllegalArgumentException | IllegalStateException e) {
            return Result.error(e.getMessage());
        }
    }

    @PostMapping("/delete/{id}")
    @ResponseBody
    @RequiresPermissions("space:edit")
    @Log(module = "车位", operation = "删除车位")
    public Result delete(@PathVariable Long id) {
        try {
            parkingSpaceService.delete(id);
            return Result.ok("删除成功");
        } catch (IllegalStateException e) {
            return Result.error(e.getMessage());
        }
    }

    @PostMapping("/batchDelete")
    @ResponseBody
    @RequiresPermissions("space:edit")
    @Log(module = "车位", operation = "批量删除车位")
    public Result batchDelete(@RequestParam String ids) {
        try {
            parkingSpaceService.batchDelete(WebUtil.parseIds(ids));
            return Result.ok("批量删除成功");
        } catch (IllegalArgumentException | IllegalStateException e) {
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/batchAdd")
    @RequiresPermissions("space:edit")
    public String batchAddPage(Model model) {
        model.addAttribute("lots", parkingLotService.listEnabled());
        return "space/batch";
    }

    @PostMapping("/batchAdd")
    @ResponseBody
    @RequiresPermissions("space:edit")
    @Log(module = "车位", operation = "批量添加车位")
    public Result batchAdd(@RequestParam Long lotId,
                           @RequestParam String prefix,
                           @RequestParam(required = false) String floorNo,
                           @RequestParam(defaultValue = "NORMAL") String spaceType,
                           @RequestParam(defaultValue = "5") Integer count) {
        try {
            parkingSpaceService.batchAdd(lotId, prefix, floorNo, spaceType, count);
            return Result.ok("批量添加成功");
        } catch (IllegalArgumentException | IllegalStateException e) {
            return Result.error(e.getMessage());
        }
    }
}
