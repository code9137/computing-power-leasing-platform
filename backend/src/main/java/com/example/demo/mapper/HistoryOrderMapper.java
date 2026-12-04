package com.example.demo.mapper;


import com.example.demo.bean.HistoryBean;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.ArrayList;
import java.util.List;

/**这是所有的历史交易记录
 *
 *   参数:
 *      username    用户名
 *      start_time  开始时间
 *      end_time    结束时间
 *      lease       设备sn码
 *      price       价格
 */
@Mapper
public interface HistoryOrderMapper {
    //查询指定用户的历史记录
    @Select ("select id,username,start_time,end_time,lease as sn,price from trade_history where username = #{username} order by id desc")
    ArrayList<HistoryBean> selectHistory(
            @Param("username")
            String username
    );

    //查询全部历史记录（供应端视角）
    @Select ("select id,username,start_time,end_time,lease as sn,price from trade_history order by id desc")
    List<HistoryBean> selectAllHistory();

    @Select("select id,username,start_time,end_time,lease as sn,price from trade_history where id = #{id}")
    HistoryBean selectById(@Param("id") Long id);

    //添加历史记录
    @Insert ("insert into trade_history(username,start_time,end_time,lease,price) values(#{username},#{start_time},#{end_time},#{lease},#{price})")
    int addHistory(
            @Param("username")
            String username,
            @Param("start_time")
            Long start_time,
            @Param("end_time")
            Long end_time,
            @Param("lease")
            String lease,
            @Param("price")
            int price
    );

    //续租
    @Select ("update trade_history set end_time = #{time} where username = #{username} and lease = #{lease} and max(start_time)")
    int updateTime(
            @Param("time")
            Long time,
            @Param("username")
            String username,
            @Param("lease")
            String lease
    );
}
