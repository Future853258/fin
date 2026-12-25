package com.example.fin.mapper;


import com.example.fin.dto.BillQueryDTO;
import com.example.fin.dto.BillUpdateDTO;
import com.example.fin.dto.BillVO;
import com.example.fin.pojo.Bill;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Set;

@Mapper
public interface BillMapper {


    //根据默认用户ID和交易号列表，查询该交易号是否存在已入库
    Set<String> selectExistingNos(@Param("userId") Long userId, @Param("nos") Set<String> nos);

    // 批量插入数据
    int insertBatch(@Param("toInsert") List<Bill> toInsert);



    //分页查询和条件查询
    List<BillVO> pageSelect(@Param("userId") Long userId, @Param("p") BillQueryDTO p);


    //根据ID查询单条记录
    BillVO selectById(@Param("userId") Long userId, @Param("id") Long id);

    //根据单条记录更新
    void updateById(@Param("id") Long id, @Param("userId") Long userId, @Param("u") BillUpdateDTO u);

    //软删除，deleted = 1
    void softDelete(Long id, Long userId);
}
