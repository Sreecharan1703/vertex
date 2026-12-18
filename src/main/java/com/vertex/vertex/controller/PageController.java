package com.vertex.vertex.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class PageController {
    @GetMapping("/")
    public String homePage(){
        return "homePage";
    }

    @GetMapping("/upload")
    public String pickerPage(){
        return "pickerPage";
    }

    @GetMapping("/upload/clone")
    public String cloneImage(){
        return "cloneImagePage";
    }
}
