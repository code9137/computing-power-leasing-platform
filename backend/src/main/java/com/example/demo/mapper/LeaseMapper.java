package com.example.demo.mapper;

import com.example.demo.bean.LeaseBean;
import org.apache.ibatis.annotations.*;

import java.util.List;
/**设备数据库
 * 主键:
 *      sn码
 *  参数:
 *      green_power 是否为绿色电力
 *      onLine      是否在线/
 *      hash        哈希值
 *      price       价格
 *      cpu         cpu型号
 *      gpu         gpu型号
 *      power       功耗
 *      last_update_hash   上次更新信息哈希值
 *
 *
 *
 *
 * */


@Mapper
public interface LeaseMapper {

    // 查询所有
    @Select("select sn, green_power, onLine, hash, price, cpu, gpu, memory, power, temperature, status_detail as statusDetail, last_update_hash from lease")
    List<LeaseBean> selectAll();

    // 查询单个
    @Select("select sn, green_power, onLine, hash, price, cpu, gpu, memory, power, temperature, status_detail as statusDetail, last_update_hash from lease where sn=#{sn}")
    LeaseBean selectOne(String sn);

    // 添加
    @Insert("insert into lease(sn, green_power, onLine, hash, price, cpu, gpu, memory, power, temperature, status_detail, last_update_hash) " +
            "values(#{sn}, #{green_power}, #{onLine}, #{hash}, #{price}, #{cpu}, #{gpu}, #{memory}, #{power}, #{temperature}, #{statusDetail}, #{last_update_hash})")
    int addLease(LeaseBean leaseBean);

    // 删除
    @Delete("delete from lease where sn=#{sn}")
    int deleteLease(String sn);

    // 修改
    @Update("update lease set green_power=#{green_power}, onLine=#{onLine}, hash=#{hash}, " +
            "price=#{price}, cpu=#{cpu}, gpu=#{gpu}, memory=#{memory}, power=#{power}, temperature=#{temperature}, status_detail=#{statusDetail}, last_update_hash=#{last_update_hash} " +
            "where sn=#{sn}")
    int updateLease(LeaseBean leaseBean);
}
