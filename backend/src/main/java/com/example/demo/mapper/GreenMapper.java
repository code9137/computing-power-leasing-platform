package com.example.demo.mapper;

import com.example.demo.bean.GreenPowerBean;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface GreenMapper {
    //添加一份绿证的详细信息
    @Insert("insert into green_power (id,type,time_start,time_end,power) values (#{id},#{type},#{time_start},#{time_end},#{power});")
    int addGreen(GreenPowerBean bean);

    //查询一份绿证信息
    @Select("select * from green_power where id = #{id}")
    GreenPowerBean selectGreen(int id);

    @Select("select count(*) from green_power where id = #{id}")
    int existsById(@Param("id") int id);

    @Select("select ifnull(max(id),0) from green_power")
    Integer maxId();

    @Delete("delete from green_power where id = #{id}")
    int deleteById(int id);

    @Select("select * from green_power order by id desc")
    List<GreenPowerBean> selectAll();
}
