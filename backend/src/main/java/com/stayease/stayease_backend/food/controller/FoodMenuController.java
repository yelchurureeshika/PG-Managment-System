package com.stayease.stayease_backend.food.controller;

import java.time.LocalDate;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.stayease.stayease_backend.food.entity.FoodMenus;
import com.stayease.stayease_backend.food.service.FoodMenuService;

@RestController
@RequestMapping("/api/food-menus")
@CrossOrigin("*")
public class FoodMenuController {

    @Autowired
    private FoodMenuService foodMenuService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public FoodMenus createMenu(@RequestBody FoodMenus menu) {
        return foodMenuService.createMenu(menu);
    }

    @GetMapping("/{id}")
    public FoodMenus getMenuById(@PathVariable Long id) {
        return foodMenuService.getMenuById(id);
    }

    // Optional weekly view: /api/food-menus/property/1?from=2026-12-01&to=2026-12-07
    @GetMapping("/property/{propertyId}")
    public List<FoodMenus> getMenusByProperty(
            @PathVariable Long propertyId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return foodMenuService.getMenusByProperty(propertyId, from, to);
    }

    @PutMapping("/{id}")
    public FoodMenus updateMenu(@PathVariable Long id, @RequestBody FoodMenus menu) {
        return foodMenuService.updateMenu(id, menu);
    }
}