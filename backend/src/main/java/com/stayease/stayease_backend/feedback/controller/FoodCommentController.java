package com.stayease.stayease_backend.feedback.controller;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import com.stayease.stayease_backend.feedback.entity.FoodComments;
import com.stayease.stayease_backend.feedback.service.FoodCommentService;

@RestController
@RequestMapping("/api/food-comments")
@CrossOrigin("*")
public class FoodCommentController {

    @Autowired
    private FoodCommentService foodCommentService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public FoodComments createComment(@RequestBody FoodComments comment) {
        return foodCommentService.createComment(comment);
    }

    // comments of a menu, replies nested inside "replies"
    @GetMapping("/menu/{menuId}")
    public List<Map<String, Object>> getCommentsByMenu(@PathVariable Long menuId) {
        return foodCommentService.getCommentsByMenu(menuId);
    }

    @PostMapping("/{id}/replies")
    @ResponseStatus(HttpStatus.CREATED)
    public FoodComments reply(@PathVariable Long id, @RequestBody FoodComments reply) {
        return foodCommentService.replyToComment(id, reply);
    }

    // No login yet -> ?userId=5
    @DeleteMapping("/{id}")
    public String deleteComment(@PathVariable Long id, @RequestParam Long userId) {
        return foodCommentService.deleteComment(id, userId);
    }
}