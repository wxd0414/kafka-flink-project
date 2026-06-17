package com.example;

import java.sql.*;
import java.time.LocalDateTime;

/**
 * @Author：朗朗乾坤
 * @Package：com.example
 * @Project：SpringAiGraph
 * @name：ClickHouseJdbcTest
 * @Date：2026/6/16 14:18
 * @Filename：ClickHouseJdbcTest
 * @Description:
 * @Version: 1.0
 */
public class ClickHouseJdbcTest {


    public static Connection getConnection() throws Exception {
        String url = "jdbc:clickhouse://192.168.228.125:8123/default?server_timezone=Asia/Shanghai";
        String user = "admin";
        String pwd = "Click@123456";
        return DriverManager.getConnection(url, user, pwd);

    }

    public static void main(String[] args) throws Exception {


        //addClickHouseData();
        //batchAddData();
        //updateData(getConnection());
        deleteData(getConnection());


    }

    //添加数据
    public static void addClickHouseData() throws Exception {
        try (Connection conn = getConnection()) {
            // 插入单条
            String insertSql = "INSERT INTO gps_track VALUES (?,?,?,?,now())";
            PreparedStatement pstmt = conn.prepareStatement(insertSql);
            pstmt.setString(1, "dev001");
            pstmt.setDouble(2, 116.405);
            pstmt.setDouble(3, 39.904);
            pstmt.setFloat(4, 45.5f);
            pstmt.execute();

            // 查询
            String querySql = "SELECT * FROM gps_track LIMIT 10";
            ResultSet rs = conn.createStatement().executeQuery(querySql);
            while (rs.next()) {
                System.out.println("车辆:" + rs.getString("vehicle_id")
                        + " 速度:" + rs.getFloat("speed"));
            }
        }
    }


    //批量添加数据
    public static void batchAddData() throws Exception {
        try (Connection conn = getConnection()) {
            String sql = "INSERT INTO gps_track(vehicle_id, lon, lat, speed, create_time) VALUES (?,?,?,?,?)";
            PreparedStatement pst = conn.prepareStatement(sql);

            // 批量组装3条数据
            for (int i = 2; i <= 4; i++) {
                pst.setString(1, "car_00" + i);
                pst.setDouble(2, 116.4000 + i * 0.01);
                pst.setDouble(3, 39.9000 + i * 0.01);
                pst.setFloat(4, 30 + i * 5.0f);
                pst.setTimestamp(5, Timestamp.valueOf(LocalDateTime.now()));
                pst.addBatch(); // 添加批处理
            }
            pst.executeBatch(); // 批量执行
            pst.close();
            System.out.println("✅ 批量3条数据插入成功");

        }
    }

    /** 修改数据：CK不支持标准update，使用 ALTER TABLE UPDATE */
    private static void updateData(Connection conn) throws SQLException {
        // 将car_001速度统一改为50
        String sql = "ALTER TABLE gps_track UPDATE speed = 50 WHERE vehicle_id = 'car_002' AND toDate(create_time) = today()";
        Statement stmt = conn.createStatement();
        int affect = stmt.executeUpdate(sql);
        stmt.close();
        System.out.println("✅ 更新完成，影响行数:" + affect);
    }

    /** 删除数据：CK不支持标准delete，使用 ALTER TABLE DELETE */
    private static void deleteData(Connection conn) throws SQLException {
        // 删除car_004今日轨迹
        String sql = "ALTER TABLE gps_track DELETE WHERE vehicle_id = 'car_004' AND toDate(create_time) = today()";
        Statement stmt = conn.createStatement();
        int affect = stmt.executeUpdate(sql);
        stmt.close();
        System.out.println("✅ 删除完成，影响行数:" + affect);
    }
}