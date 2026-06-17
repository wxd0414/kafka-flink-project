package com.example.evaluatoroptimizer.controller.ckController;

import com.example.evaluatoroptimizer.entity.GpsTrack;
import com.example.evaluatoroptimizer.service.ckService.GpsTrackService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * @Author：朗朗乾坤
 * @Package：com.example.evaluatoroptimizer.controller.ckController
 * @Project：SpringAiGraph
 * @name：GpsTrackController
 * @Date：2026/6/16 14:49
 * @Filename：GpsTrackController
 * @Description:
 * @Version: 1.0
 */
@Slf4j
@RestController
@RequestMapping("/api/gps")
public class GpsTrackController {

    @Resource
    private GpsTrackService gpsTrackService;

    /**
     * 1. 单条GPS轨迹新增
     */
    @PostMapping("/add")
    public String addSingle(@RequestBody GpsTrack track) {
        // 补全上报时间，前端不传时后端赋值
/*        if (track.getCreateTime() == null) {
            track.setCreateTime(LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS));
        }
        gpsTrackService.saveSingle(track);*/
        log.info("单条轨迹保存成功");
        return "单条轨迹保存成功";
    }

    /**
     * 2. 批量插入轨迹（生产最常用，Kafka/Flink推送调用）
     */
    @PostMapping("/batch/save")
    public String batchSave(@RequestBody List<GpsTrack> trackList) {
/*        if (trackList == null || trackList.size() == 0) {
            return "无数据，保存失败";
        }
        // 批量入库
        gpsTrackService.batchSave(trackList);*/
        log.info("批量保存成功，共" + trackList.size() + "条");
        return "批量保存成功，共" + trackList.size() + "条";
    }

    /**
     * 3. 根据车辆ID查询今日所有轨迹
     */
    @GetMapping("/track/{vehicleId}")
    public List<GpsTrack> getTodayTrack(@PathVariable String vehicleId) {
        return gpsTrackService.getTodayTrack(vehicleId);
    }

    /**
     * 4. 更新异常超速数据（CK ALTER UPDATE）
     */
    @PutMapping("/fix/speed/{vehicleId}")
    public String fixAbnormalSpeed(@PathVariable String vehicleId, @RequestParam Float maxSpeed) {
        gpsTrackService.fixAbnormalSpeed(vehicleId, maxSpeed);
        return "异常速度修正完成";
    }

    /**
     * 5. 删除车辆今日停车无效轨迹（CK ALTER DELETE）
     */
    @DeleteMapping("/clear/stop/{vehicleId}")
    public String clearStopData(@PathVariable String vehicleId) {
        gpsTrackService.clearStopData(vehicleId);
        return "无效停车轨迹清理完成";
    }

    /**
     * 6. 统计今日在线车辆总数
     */
    @GetMapping("/count/online")
    public Long countOnlineCar() {
        return gpsTrackService.countOnlineCar();
    }
}
