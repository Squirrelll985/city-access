package hq.lastmakeup.design.springboot.controller;

import com.github.pagehelper.PageInfo;
import hq.lastmakeup.design.springboot.service.ParkingLotService;
import hq.lastmakeup.design.springboot.service.ParkingRecordService;
import hq.lastmakeup.design.springboot.service.ParkingSpaceService;
import hq.lastmakeup.design.springboot.service.UserService;
import hq.lastmakeup.design.springboot.vo.RecordVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.time.LocalDate;

/**
 * 首页仪表盘。
 */
@Controller
public class IndexController {

    @Autowired
    private ParkingLotService parkingLotService;

    @Autowired
    private ParkingSpaceService parkingSpaceService;

    @Autowired
    private ParkingRecordService parkingRecordService;

    @Autowired
    private UserService userService;

    @GetMapping("/")
    public String root() {
        return "redirect:/index";
    }

    @GetMapping("/index")
    public String index(Model model) {
        model.addAttribute("lotCount", parkingLotService.count());
        model.addAttribute("spaceCount", parkingSpaceService.count());
        model.addAttribute("freeCount", parkingSpaceService.countFree());
        model.addAttribute("recordCount", parkingRecordService.count());
        model.addAttribute("parkingCount", parkingRecordService.countParking());
        model.addAttribute("userCount", userService.count());

        PageInfo<RecordVO> recent = parkingRecordService.page(null, null, null, 1, 5);
        model.addAttribute("recentRecords", recent.getList());
        model.addAttribute("today", LocalDate.now());
        return "index";
    }
}
