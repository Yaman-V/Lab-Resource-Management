package com.lab.search;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
class SearchPageController {

    @GetMapping("/search")
    String search() {
        return "search/search";
    }
}
