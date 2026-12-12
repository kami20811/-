package com.kami.exam.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/** 管理端页面入口：/ 与 /app 都指向同一份静态页面。 */
@Controller
public class PageController {

    @GetMapping({"/", "/app", "/app/"})
    public String index() {
        return "forward:/app/index.html";
    }
}
