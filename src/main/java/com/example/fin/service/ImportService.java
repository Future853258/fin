package com.example.fin.service;

import com.example.fin.dto.ImportResultVO;

import java.io.InputStream;

public interface ImportService {

    // 导入微信账单数据
    public ImportResultVO importWechat(InputStream in, String fileName);
}
