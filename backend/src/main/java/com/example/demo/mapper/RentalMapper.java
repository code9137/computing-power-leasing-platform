package com.example.demo.mapper;

import com.example.demo.bean.RentalBean;
import org.apache.ibatis.annotations.*;

import java.util.List;

/** 租借中的记录
 *   主键: 设备sn
 *   参数:
 *         用户名
 *         时间
 *         结束时间
 *         价格
 *
**/
 @Mapper
public interface RentalMapper {

    //查询单个用户的租借记录
    @Select("select username,time,end_time,sn as lease,price from `use` where username = #{username}")
    List<RentalBean> selectUserRental(
            @Param("username")
            String username
    );

    //查询所有进行中的租借记录（供应端视角）
    @Select("select username,time,end_time,sn as lease,price from `use` order by time desc")
    List<RentalBean> selectAllRental();

    //查询设备是否被租借/被谁租借
    @Select("select username,time,end_time,sn as lease,price from `use` where sn = #{sn}")
    RentalBean selectLeaseUse(
            @Param("sn")
            String sn
    );

    //添加租借信息
    @Insert("insert into `use` (sn, username, time, end_time, price) values(#{sn},#{username},#{time},#{end_time},#{price})")
    int addUse(
            @Param("sn")
            String sn,
            @Param("username")
            String username,
            @Param("time")
            Long time,
            @Param("end_time")
            Long end_time,
            @Param("price")
            int price
    );

    //更新结束时间(例如: 续租)
    @Update("update `use` set end_time = #{endTime}, price = price + #{price} where username = #{username} and sn = #{sn}")
    int renewUse(
            @Param("username")
            String username,
            @Param("sn")
            String sn,
            @Param("endTime")
            Long endTime,
            @Param("price")
            int price);

    //删除租借信息(例如: 退租/到结束时间)
    @Delete("delete from `use` where username = #{username} and sn = #{sn}")
    int removeOne(
            @Param("username")
            String username,
            @Param("sn")
            String sn
    );

    @Delete("delete from `use` where sn = #{sn}")
    int removeBySn(@Param("sn") String sn);


}
