package com.example.demo.mapper;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Delete;

import java.util.List;

@Mapper
public interface GreenOwnerMapper {
    @Insert("insert into green_owner (username, id) values (#{username},#{id});")
    int add(
            @Param("username")
            String username,
            @Param("id")
            String id
            );

    @Select("select id from green_owner where username = #{username} order by row_id desc")
    List<String> selectIdsByUsername(@Param("username") String username);

    @Select("select count(*) from green_owner where id = #{id}")
    Integer countByCertId(@Param("id") String id);

    @Delete("delete from green_owner where username = #{username} and id = #{id}")
    int deleteByUsernameAndId(@Param("username") String username, @Param("id") String id);

}
