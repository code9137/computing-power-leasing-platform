package com.example.demo.service;

import com.example.demo.bean.LeaseBean;
import com.example.demo.dao.Result;

public interface LeaseService {
    //添加算力设备
    public Result addLease(String token, LeaseBean leaseBean);

    //删除算力设备
    Result deleteLease(String token, String lease_sn);

    //修改算力设备
    public Result updateLease(String token, String SN, String cpu, String gpu, int price);

    //查询当前用户的所有算力设备
    public Result queryAllLease(String token);

    //查询单个算力设备
    public Result queryLease(String token, String lease_id);

    //修改设备运行状态详情
    public Result updateLeaseStatus(String token, String sn, String onLine, String statusDetail, Double temperature);


}
