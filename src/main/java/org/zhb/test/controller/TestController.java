package org.zhb.test.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class TestController {
    @CrossOrigin(origins = "http://localhost:5173")
    @RequestMapping(value = "/test", method = {RequestMethod.GET, RequestMethod.OPTIONS})
    public ResponseEntity<String> test() {
        return ResponseEntity.ok("CORS Test OK");
    }
}