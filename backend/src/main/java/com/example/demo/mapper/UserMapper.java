package com.example.demo.mapper;

import com.example.demo.bean.UserBean;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/**
 * 用户数据库:
 *      主键: username
 *       password
 *       name
 *       idCardNumber
 *       phoneNumber
 *       type
 *       money
 *
 */

@Mapper
public interface UserMapper {
    @Select("select * from user where username = #{username}")
    UserBean getUser(String username);

    @Select("select * from user where lower(user_address) = lower(#{address}) limit 1")
    UserBean getUserByAddress(@Param("address") String address);

    @Insert("insert into user(username,password,idCardNumber,phoneNumber,type,money,carbon_points,user_address) " +
            "values(#{username},#{password},#{idCardNumber},#{phoneNumber},#{type},#{money},#{carbon_points},#{user_address})")
    int addUser(UserBean userBean);

    @Update("update user set password = #{password} where username = #{username}")
    int updatePassword(String username,String password);

    @Select("select * from user where username = #{username} and password = #{password};")
    UserBean login(String username,String password);

    //查询账户类型
    @Select("select type from user where username = #{username};")
    UserBean getType(String username);

    @Update("update user set type = #{type} where username = #{username}")
    int updateType(String username, int type);

    @Update("update user set type = #{type}, user_address = #{userAddress} where username = #{username}")
    int updateTypeAndAddress(String username, int type, String userAddress);

    //设置账户余额/初始化
    @Update("update user set money = #{money} where username = #{username};")
    int updateMoney(String username,int money);

    //加金额
    @Update("update user set money = money + #{money} where username = #{username};")
    int addMoney(String username,int money);

    //减金额
    @Update("update user set money = money - #{money} where username = #{username};")
    int subMoney(String username,int money);

    @Update("update user set carbon_points = carbon_points + #{points} where username = #{username}")
    int addCarbonPoints(@Param("username") String username, @Param("points") int points);

    @Update("update user set carbon_points = carbon_points - #{points} where username = #{username} and carbon_points >= #{points}")
    int consumeCarbonPoints(@Param("username") String username, @Param("points") int points);

    @Update("update user set carbon_points = carbon_points + #{points}, last_carbon_award_points = #{points}, last_carbon_award_at = #{awardAt} where username = #{username}")
    int addCarbonPointsWithRecord(@Param("username") String username, @Param("points") int points, @Param("awardAt") long awardAt);

    @Select("SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'user' AND COLUMN_NAME = 'carbon_points'")
    int hasCarbonPointsColumn();

    @Update("ALTER TABLE user ADD COLUMN carbon_points INT NOT NULL DEFAULT 0")
    int addCarbonPointsColumn();

    @Select("SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'user' AND COLUMN_NAME = 'last_carbon_award_points'")
    int hasLastCarbonAwardPointsColumn();

    @Update("ALTER TABLE user ADD COLUMN last_carbon_award_points INT NOT NULL DEFAULT 0")
    int addLastCarbonAwardPointsColumn();

    @Select("SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'user' AND COLUMN_NAME = 'last_carbon_award_at'")
    int hasLastCarbonAwardAtColumn();

    @Update("ALTER TABLE user ADD COLUMN last_carbon_award_at BIGINT NULL")
    int addLastCarbonAwardAtColumn();


}
