package com.example.fin.dto;

import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
// 更新账单分类规则DTO
//接收用户输入的分类ID和备注，用于更新账单分类规则
public class BillUpdateDTO {
    private Long categoryId;   // 用户自己定义的分类ID

    /** 备注，数据库 VARCHAR(255)，超了插入会报错 */
    @Size(max = 255, message = "备注不能超过 255 个字")
    private String remark;     // 备注

    // 是否记忆分类，即是否添加该分类规则到数据库
    //前端不传就是 null，传 true 才记住
    private Boolean remember;
}