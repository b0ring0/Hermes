package org.zhb.test.controller;

import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.zhb.test.utils.ThreadLocalUtil;
import org.zhb.test.pojo.Result;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@RestController
@CrossOrigin
@RequestMapping
public class ShowMapController {

    @GetMapping("/showmaps")
    public Result<List<String>> showMaps() {
        // 从 ThreadLocalUtil 中获取用户信息
        Map<String, Object> map = ThreadLocalUtil.get();
        Integer id = (Integer) map.get("id");

        // 定义本地存储路径
        String localPath = "C:\\Users\\zhb\\Desktop\\springbootlearn\\files\\" + id + "\\map\\";

        // 创建文件对象
        File directory = new File(localPath);

        // 检查目录是否存在
        if (!directory.exists() || !directory.isDirectory()) {
            return Result.success(new ArrayList<>());
        }

        // 获取目录下的所有文件
        File[] files = directory.listFiles();
        List<String> fileNames = new ArrayList<>();
        if (files != null) {
            for (File file : files) {
                if (file.isFile()) {
                    fileNames.add(file.getName());
                }
            }
        }

        return Result.success(fileNames);
    }
}