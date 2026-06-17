package com.example.evaluatoroptimizer.ckMapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.evaluatoroptimizer.entity.GpsTrack;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/**
 * @Author：朗朗乾坤
 * @Package：com.example.evaluatoroptimizer.ckmapper
 * @Project：SpringAiGraph
 * @name：GpsTrackMapper
 * @Date：2026/6/16 14:40
 * @Filename：GpsTrackMapper
 * @Description:
 * @Version: 1.0
 */
// 增加此注解
/*@Mapper*/
public interface GpsTrackMapper extends BaseMapper<GpsTrack> {

    // 1. MP自带方法：insert、insertBatch、selectList、selectCount 可直接用
    // 2. 下面更新、删除必须自定义XML，MP自带update/delete会报错

    // 自定义更新：修正指定车辆今日异常速度
    int updateAbnormalSpeed(@Param("vehicleId") String vehicleId, @Param("limitSpeed") Float limitSpeed);

    // 自定义删除：删除指定车辆今日停车无效轨迹
    int deleteStopTrack(@Param("vehicleId") String vehicleId);

    // 按时间范围查询
    List<GpsTrack> selectByVehicleTime(@Param("vehicleId") String vehicleId,
                                       @Param("start") LocalDateTime start,
                                       @Param("end") LocalDateTime end);

    // 批量插入
    int insertBatch(@Param("list") List<GpsTrack> list);
}
