package com.example.fin.controller;


import com.example.fin.common.Result;
import com.example.fin.dto.ImportResultVO;
import com.example.fin.exception.BizException;
import com.example.fin.service.ImportService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;

@RestController
@RequestMapping("/api/bills")
@RequiredArgsConstructor
public class ImportController {

    private static final long MAX_SIZE = 10L * 1024 * 1024;   // 10MB

    private final ImportService importService;


    @PostMapping("/import")
    //MultipartFile作用是保存文件，方便对文件进行多次操作，否则使用InputStream只能读取一次文件，没有办法回头
    public Result<ImportResultVO> importFile(@RequestParam("file") MultipartFile file) throws IOException {

        // ① 有没有文件
        if (file == null || file.isEmpty()) {
            throw new BizException(1001, "请选择要导入的文件");
        }

        // ② 扩展名是否是.xlsx（即判断文件是否是Excel文件）
        String name = file.getOriginalFilename();
        if (name == null || !name.toLowerCase().endsWith(".xlsx")) {
            throw new BizException(1002, "只支持 .xlsx 文件");
        }

        // ③ 判断大小（yml 里那道是框架层的，这里是代码兜底，两道都要）
        if (file.getSize() > MAX_SIZE) {
            throw new BizException(1003, "文件不能超过 10MB");
        }


        // ④ 文件头校验：xlsx 本质是 zip，前两个字节一定是 PK
        //    只改后缀名的假文件在这里就被挡住了
        try (InputStream head = file.getInputStream()) {
            byte[] magic = head.readNBytes(2);
            if (magic.length < 2 || magic[0] != 'P' || magic[1] != 'K') {
                throw new BizException(1002, "文件已损坏，不是有效的 xlsx");
            }
        }


        // ⑤ 重新开一个流交给解析器 —— 上面那个已经被读掉 2 字节了
        // ⑥ 导入文件
        try (InputStream in = file.getInputStream()) {
            return Result.success(importService.importWechat(in, name));
        }


    }



}
