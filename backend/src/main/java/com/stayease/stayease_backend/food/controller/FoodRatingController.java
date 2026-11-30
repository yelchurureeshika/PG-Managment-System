package com.stayease.stayease_backend.food.controller;

import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.stayease.stayease_backend.food.entity.FoodRatings;
import com.stayease.stayease_backend.food.service.FoodRatingService;

@RestController
@RequestMapping("/api/food-ratings")
@CrossOrigin("*")
public class FoodRatingController {

    @Autowired
    private FoodRatingService foodRatingService;

    @PostMapping
    public FoodRatings saveRating(@RequestBody FoodRatings rating) {
        return foodRatingService.saveRating(rating);
    }

    @GetMapping("/menu/{menuId}")
    public Map<String, Object> getRatingsByMenu(@PathVariable Long menuId) {
        return foodRatingService.getRatingsByMenu(menuId);
    }
}