package hq.lastmakeup.design.springboot.controller;

import com.github.pagehelper.PageInfo;
import hq.lastmakeup.design.springboot.annotation.Log;
import hq.lastmakeup.design.springboot.entity.ParkingRecord;
import hq.lastmakeup.design.springboot.service.ParkingLotService;
import hq.lastmakeup.design.springboot.service.ParkingRecordService;
import hq.lastmakeup.design.springboot.util.Result;
import hq.lastmakeup.design.springboot.util.WebUtil;
import hq.lastmakeup.design.springboot.vo.RecordVO;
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
 * 停车记录管理：复杂联表分页查询、入场登记、结算、批量删除。
 */
@Controller
@RequestMapping("/record")
public class ParkingRecordController {

    @Autowired
    private ParkingRecordService parkingRecordService;

    @Autowired
    private ParkingLotService parkingLotService;

    @GetMapping("/list")
    @RequiresPermissions("record:view")
    public String list(@RequestParam(required = false) String keyword,
                       @RequestParam(required = false) String status,
                       @RequestParam(required = false) Long lotId,
                       @RequestParam(defaultValue = "1") Integer pageNum,
                       Model model) {
        PageInfo<RecordVO> pageInfo = parkingRecordService.page(
                keyword, status, lotId, WebUtil.pageNum(pageNum), 8);
        model.addAttribute("pageInfo", pageInfo);
        model.addAttribute("lots", parkingLotService.listEnabled());
        model.addAttribute("keyword", keyword == null ? "" : keyword);
        model.addAttribute("status", status == null ? "" : status);
        model.addAttribute("lotId", lotId);
        return "record/list";
    }

    @GetMapping("/add")
    @RequiresPermissions("record:add")
    public String add(Model model) {
        model.addAttribute("lots", parkingLotService.listEnabled());
        return "record/form";
    }

    @PostMapping("/save")
    @ResponseBody
    @RequiresPermissions("record:add")
    @Log(module = "停车记录", operation = "新增停车记录")
    public Result save(ParkingRecord record) {
        try {
            parkingRecordService.addRecord(record);
            return Result.ok("入场登记成功");
        } catch (IllegalArgumentException | IllegalStateException e) {
            return Result.error(e.getMessage());
        }
    }

    @PostMapping("/complete/{id}")
    @ResponseBody
    @RequiresPermissions("record:edit")
    @Log(module = "停车记录", operation = "结算停车记录")
    public Result complete(@PathVariable Long id) {
        try {
            parkingRecordService.completeRecord(id);
            return Result.ok("结算成功");
        } catch (IllegalArgumentException | IllegalStateException e) {
            return Result.error(e.getMessage());
        }
    }

    @PostMapping("/batchDelete")
    @ResponseBody
    @RequiresPermissions("record:delete")
    @Log(module = "停车记录", operation = "批量删除停车记录")
    public Result batchDelete(@RequestParam String ids) {
        try {
            parkingRecordService.batchDelete(WebUtil.parseIds(ids));
            return Result.ok("批量删除成功");
        } catch (IllegalArgumentException | IllegalStateException e) {
            return Result.error(e.getMessage());
        }
    }
}
