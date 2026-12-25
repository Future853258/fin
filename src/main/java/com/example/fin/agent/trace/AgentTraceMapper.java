package com.example.fin.agent.trace;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface AgentTraceMapper {

    /** 插入一条记录 */
    int insert(AgentTrace trace);



    /** 按 traceId 查完整调用链，按 step（执行顺序stepNo） 正序 */
    List<AgentTrace> selectByTraceId(@Param("traceId") String traceId);




}
