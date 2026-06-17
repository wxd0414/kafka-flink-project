package com.example.evaluatoroptimizer.service.ckService;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.evaluatoroptimizer.ckMapper.GpsTrackMapper;
import com.example.evaluatoroptimizer.entity.GpsTrack;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * @Author：朗朗乾坤
 * @Package：com.example.evaluatoroptimizer.service.ckService
 * @Project：SpringAiGraph
 * @name：GpsTrackService
 * @Date：2026/6/16 14:46
 * @Filename：GpsTrackService
 * @Description:
 * @Version: 1.0
 */

@Service
public class GpsTrackService {
    @Resource
    private GpsTrackMapper gpsTrackMapper;

    // 1. 新增单条：直接使用MP自带insert
    public void saveSingle(GpsTrack track) {
        // ClickHouse DateTime只支持秒级精度
        if (track.getCreateTime() != null) {
            track.setCreateTime(track.getCreateTime().truncatedTo(ChronoUnit.SECONDS));
        }
        gpsTrackMapper.insert(track);
    }

    // 2. 批量插入：MP批量方法（推荐）
    public void batchSave(List<GpsTrack> trackList) {
        // ClickHouse DateTime只支持秒级精度，截断纳秒/微秒
        trackList.forEach(t -> {
            if (t.getCreateTime() != null) {
                t.setCreateTime(t.getCreateTime().truncatedTo(ChronoUnit.SECONDS));
            }
        });
        gpsTrackMapper.insertBatch(trackList);
    }

    // 3. 查询：使用MP Lambda条件构造器
    public List<GpsTrack> getTodayTrack(String vehicleId) {
        LocalDateTime todayStart = LocalDateTime.now().withHour(0).withMinute(0).withSecond(0).withNano(0);
        LambdaQueryWrapper<GpsTrack> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(GpsTrack::getVehicleId, vehicleId)
                .ge(GpsTrack::getCreateTime, todayStart);
        return gpsTrackMapper.selectList(wrapper);
    }

    // 4. 更新：调用自定义XML（不能用mp.updateById）
    public void fixAbnormalSpeed(String vehicleId, Float maxSpeed) {
        gpsTrackMapper.updateAbnormalSpeed(vehicleId, maxSpeed);
    }

    // 5. 删除：调用自定义XML（不能用mp.deleteById）
    public void clearStopData(String vehicleId) {
        gpsTrackMapper.deleteStopTrack(vehicleId);
    }

    // 统计今日在线车辆总数
    public Long countOnlineCar() {
        LambdaQueryWrapper<GpsTrack> wrapper = new LambdaQueryWrapper<>();
        wrapper.apply("toDate(create_time) = today()");
        return gpsTrackMapper.selectCount(wrapper);
    }
}
