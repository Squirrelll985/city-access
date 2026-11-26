package hq.lastmakeup.design.springboot.controller;

import hq.lastmakeup.design.springboot.entity.ParkingLot;
import hq.lastmakeup.design.springboot.entity.ParkingSpace;
import hq.lastmakeup.design.springboot.service.ParkingLotService;
import hq.lastmakeup.design.springboot.service.ParkingSpaceService;
import hq.lastmakeup.design.springboot.util.Result;
import org.apache.shiro.authz.annotation.RequiresPermissions;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 前端 Ajax 接口：
 * - /api/lots：动态加载主表停车场（新增从表车位时使用）
 * - /api/spaces：根据停车场动态加载空闲车位（新增停车记录时使用）
 */
@RestController
@RequestMapping("/api")
public class ApiController {

    @Autowired
    private ParkingLotService parkingLotService;

    @Autowired
    private ParkingSpaceService parkingSpaceService;

    @GetMapping("/lots")
    @RequiresPermissions("lot:view")
    public Result lots() {
        List<ParkingLot> lots = parkingLotService.listEnabled();
        return Result.ok(lots);
    }

    @GetMapping("/spaces")
    @RequiresPermissions("space:view")
    public Result spaces(@RequestParam Long lotId) {
        List<ParkingSpace> spaces = parkingSpaceService.listFreeByLot(lotId);
        return Result.ok(spaces);
    }
}
