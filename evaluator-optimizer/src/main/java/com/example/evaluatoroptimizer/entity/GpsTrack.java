package com.example.evaluatoroptimizer.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * @Author：朗朗乾坤
 * @Package：com.example.evaluatoroptimizer.entiry
 * @Project：SpringAiGraph
 * @name：GpsTrack
 * @Date：2026/6/16 14:39
 * @Filename：GpsTrack
 * @Description:
 * @Version: 1.0
 */
@Data
@TableName("gps_track")
public class GpsTrack {
    private String vehicleId;
    private Double lon;
    private Double lat;
    private Float speed;
    private LocalDateTime createTime;
}
