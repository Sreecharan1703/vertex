package com.vertex.vertex.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class PageController {
    @GetMapping("")
    public String choose(){
        return "choosePage";
    }
    @GetMapping("/drop")
    public String drop(){
        return "dropPage";
    }
}
