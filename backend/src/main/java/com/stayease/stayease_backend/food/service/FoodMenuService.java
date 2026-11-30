package com.stayease.stayease_backend.food.service;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.stayease.stayease_backend.food.entity.FoodMenus;
import com.stayease.stayease_backend.food.repository.FoodMenusRepository;
import com.stayease.stayease_backend.properties.entity.Properties;
import com.stayease.stayease_backend.properties.repository.PropertiesRepository;

@Service
public class FoodMenuService {

    private static final Set<String> MEAL_TYPES = Set.of("BREAKFAST", "LUNCH", "SNACKS", "DINNER");

    @Autowired
    private FoodMenusRepository foodMenusRepository;

    @Autowired
    private PropertiesRepository propertiesRepository;

    private String normalizeMealType(String mealType) {
        if (mealType == null || mealType.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "mealType is required");
        }
        String value = mealType.trim().toUpperCase();
        if (!MEAL_TYPES.contains(value)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "mealType must be one of BREAKFAST, LUNCH, SNACKS, DINNER");
        }
        return value;
    }

    private void validateFoodItems(String foodItems) {
        if (foodItems == null || foodItems.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "foodItems is required");
        }
    }

    // Create menu
    public FoodMenus createMenu(FoodMenus menu) {
        if (menu.getProperty() == null || menu.getProperty().getId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Property id is required");
        }
        if (menu.getFoodDate() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "foodDate is required");
        }
        validateFoodItems(menu.getFoodItems());
        String mealType = normalizeMealType(menu.getMealType());

        Properties property = propertiesRepository.findById(menu.getProperty().getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Property not found"));
        if (Boolean.FALSE.equals(property.getIsActive())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Property is not active");
        }

        if (foodMenusRepository.existsByProperty_IdAndFoodDateAndMealType(property.getId(), menu.getFoodDate(),
                mealType)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "A " + mealType + " menu already exists for this property on " + menu.getFoodDate());
        }

        menu.setId(null);
        menu.setProperty(property);
        menu.setMealType(mealType);
        menu.setFoodItems(menu.getFoodItems().trim());
        return foodMenusRepository.save(menu);
    }

    public FoodMenus getMenuById(Long id) {
        return foodMenusRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Food menu not found"));
    }

    // Menus of a property; optional date range (both from and to must be given together)
    public List<FoodMenus> getMenusByProperty(Long propertyId, LocalDate from, LocalDate to) {
        if (!propertiesRepository.existsById(propertyId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Property not found");
        }
        if ((from == null) != (to == null)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Provide both from and to, or neither");
        }
        if (from == null) {
            return foodMenusRepository.findByProperty_IdOrderByFoodDateAscIdAsc(propertyId);
        }
        if (to.isBefore(from)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "to must not be before from");
        }
        return foodMenusRepository.findByProperty_IdAndFoodDateBetweenOrderByFoodDateAscIdAsc(propertyId, from, to);
    }

    // Update menu (property cannot be changed)
    public FoodMenus updateMenu(Long id, FoodMenus updated) {
        FoodMenus existing = getMenuById(id);

        LocalDate newDate = updated.getFoodDate() != null ? updated.getFoodDate() : existing.getFoodDate();
        String newMeal = updated.getMealType() != null ? normalizeMealType(updated.getMealType())
                : existing.getMealType();

        boolean slotChanged = !newDate.equals(existing.getFoodDate()) || !newMeal.equals(existing.getMealType());
        if (slotChanged && foodMenusRepository.existsByProperty_IdAndFoodDateAndMealType(
                existing.getProperty().getId(), newDate, newMeal)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "A " + newMeal + " menu already exists for this property on " + newDate);
        }

        if (updated.getFoodItems() != null) {
            validateFoodItems(updated.getFoodItems());
            existing.setFoodItems(updated.getFoodItems().trim());
        }
        existing.setFoodDate(newDate);
        existing.setMealType(newMeal);
        return foodMenusRepository.save(existing);
    }
}