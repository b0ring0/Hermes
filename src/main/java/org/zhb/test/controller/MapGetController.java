package org.zhb.test.controller;

import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.zhb.test.utils.ThreadLocalUtil;

import java.io.File;
import java.util.Map;


@RestController
@CrossOrigin
@RequestMapping

public class MapGetController {
    @GetMapping("/getmap")
    public ResponseEntity<Resource> findmap(@RequestParam String filename) {

        Map<String,Object> map = ThreadLocalUtil.get();
        Integer id = (Integer) map.get("id");

        // 定义本地存储路径，这里使用你之前代码中的路径，你可以根据实际情况修改
        String localPath = "C:\\Users\\zhb\\Desktop\\springbootlearn\\files\\" + id + "\\map\\" + filename;

        File file = new File(localPath);
        if (!file.exists()) {
            return ResponseEntity.notFound().build();
        }

        Resource resource = new FileSystemResource(file);

        HttpHeaders headers = new HttpHeaders();
        headers.add(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=" + file.getName());

        return ResponseEntity.ok()
                .headers(headers)
                .contentLength(file.length())
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(resource);
    }
}