package com.phuclong.controller;

import com.phuclong.dto.OptionsResponse;
import com.phuclong.service.OptionService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** API tùy chọn món: size, topping, mức đá, mức đường. */
@RestController
@RequestMapping("/api/options")
public class OptionController {

    private final OptionService optionService;

    public OptionController(OptionService optionService) {
        this.optionService = optionService;
    }

    /** GET /api/options */
    @GetMapping
    public OptionsResponse options() {
        return optionService.getOptions();
    }
}
