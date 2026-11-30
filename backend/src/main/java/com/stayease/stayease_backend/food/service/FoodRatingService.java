package com.stayease.stayease_backend.food.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.stayease.stayease_backend.User.Entity.Users;
import com.stayease.stayease_backend.User.Repository.UserRepository;
import com.stayease.stayease_backend.food.entity.FoodMenus;
import com.stayease.stayease_backend.food.entity.FoodRatings;
import com.stayease.stayease_backend.food.repository.FoodMenusRepository;
import com.stayease.stayease_backend.food.repository.FoodRatingsRepository;

@Service
public class FoodRatingService {

    @Autowired
    private FoodRatingsRepository foodRatingsRepository;

    @Autowired
    private FoodMenusRepository foodMenusRepository;

    @Autowired
    private UserRepository userRepository;

    // A tenant rates a menu once; submitting again edits the existing rating.
    @Transactional
    public FoodRatings saveRating(FoodRatings request) {
        if (request.getTenant() == null || request.getTenant().getId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Tenant id is required");
        }
        if (request.getMenu() == null || request.getMenu().getId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Menu id is required");
        }
        Integer rating = request.getRating();
        if (rating == null || rating < 1 || rating > 5) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "rating must be an integer from 1 to 5");
        }

        Users tenant = userRepository.findById(request.getTenant().getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Tenant not found"));
        FoodMenus menu = foodMenusRepository.findById(request.getMenu().getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Food menu not found"));

        FoodRatings entry = foodRatingsRepository.findByTenant_IdAndMenu_Id(tenant.getId(), menu.getId())
                .orElseGet(FoodRatings::new);
        entry.setTenant(tenant);
        entry.setMenu(menu);
        entry.setRating(rating);
        entry.setFeedback(request.getFeedback());
        return foodRatingsRepository.save(entry);
    }

    // Individual ratings + average + count for one menu
    public Map<String, Object> getRatingsByMenu(Long menuId) {
        if (!foodMenusRepository.existsById(menuId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Food menu not found");
        }
        List<FoodRatings> ratings = foodRatingsRepository.findByMenu_IdOrderByCreatedAtDesc(menuId);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("menuId", menuId);
        result.put("ratingCount", ratings.size());
        result.put("averageRating", calculateAverageRating(ratings));
        result.put("ratings", ratings);
        return result;
    }

    private BigDecimal calculateAverageRating(List<FoodRatings> ratings) {
        if (ratings.isEmpty()) {
            return BigDecimal.ZERO.setScale(2);
        }
        int sum = ratings.stream().mapToInt(FoodRatings::getRating).sum();
        return BigDecimal.valueOf(sum).divide(BigDecimal.valueOf(ratings.size()), 2, RoundingMode.HALF_UP);
    }
}