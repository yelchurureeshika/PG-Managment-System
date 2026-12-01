package com.stayease.stayease_backend.feedback.service;

import java.util.ArrayList;
import java.util.HashMap;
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
import com.stayease.stayease_backend.feedback.entity.FoodComments;
import com.stayease.stayease_backend.feedback.repository.FoodCommentsRepository;
import com.stayease.stayease_backend.food.entity.FoodMenus;
import com.stayease.stayease_backend.food.repository.FoodMenusRepository;

@Service
public class FoodCommentService {

    @Autowired
    private FoodCommentsRepository commentsRepository;

    @Autowired
    private FoodMenusRepository foodMenusRepository;

    @Autowired
    private UserRepository userRepository;

    // Top-level comment on a menu
    @Transactional
    public FoodComments createComment(FoodComments request) {
        validateText(request.getCommentText());
        Users tenant = loadTenant(request.getTenant());
        if (request.getMenu() == null || request.getMenu().getId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Menu id is required");
        }
        FoodMenus menu = foodMenusRepository.findById(request.getMenu().getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Food menu not found"));

        FoodComments c = new FoodComments();
        c.setTenant(tenant);
        c.setMenu(menu);
        c.setParent(null);   // top-level, whatever the client sent
        c.setCommentText(request.getCommentText().trim());
        return commentsRepository.save(c);
    }

    // Reply to a comment. parent comes from the URL, the menu is taken from the parent.
    @Transactional
    public FoodComments replyToComment(Long parentId, FoodComments request) {
        validateText(request.getCommentText());
        Users tenant = loadTenant(request.getTenant());
        FoodComments parent = commentsRepository.findById(parentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Parent comment not found"));

        FoodComments reply = new FoodComments();
        reply.setTenant(tenant);
        reply.setMenu(parent.getMenu());
        reply.setParent(parent);
        reply.setCommentText(request.getCommentText().trim());
        return commentsRepository.save(reply);
    }

    // All comments of a menu with replies nested under their parent
    public List<Map<String, Object>> getCommentsByMenu(Long menuId) {
        if (!foodMenusRepository.existsById(menuId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Food menu not found");
        }
        List<FoodComments> all = commentsRepository.findByMenu_IdOrderByCreatedAtAsc(menuId);

        List<FoodComments> roots = new ArrayList<>();
        Map<Long, List<FoodComments>> children = new HashMap<>();
        for (FoodComments c : all) {
            if (c.getParent() == null) {
                roots.add(c);
            } else {
                children.computeIfAbsent(c.getParent().getId(), k -> new ArrayList<>()).add(c);
            }
        }

        List<Map<String, Object>> result = new ArrayList<>();
        for (FoodComments root : roots) {
            result.add(toNode(root, children));
        }
        return result;
    }

    // Delete own comment, or any comment if the user is an ADMIN. Replies are deleted with it.
    // No login yet, so the acting user id is passed in.
    @Transactional
    public String deleteComment(Long id, Long userId) {
        if (userId == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "userId is required");
        }
        FoodComments comment = commentsRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Comment not found"));
        Users actor = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

        boolean isAuthor = comment.getTenant() != null && comment.getTenant().getId().equals(userId);
        boolean isAdmin = "ADMIN".equalsIgnoreCase(actor.getRole());
        if (!isAuthor && !isAdmin) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You can delete only your own comments");
        }
        deleteWithReplies(comment);
        return "Comment deleted successfully";
    }

    // children first, because parent_id is a foreign key
    private void deleteWithReplies(FoodComments comment) {
        for (FoodComments reply : commentsRepository.findByParent_Id(comment.getId())) {
            deleteWithReplies(reply);
        }
        commentsRepository.delete(comment);
    }

    private Map<String, Object> toNode(FoodComments c, Map<Long, List<FoodComments>> children) {
        Map<String, Object> node = new LinkedHashMap<>();
        node.put("id", c.getId());
        node.put("tenantId", c.getTenant().getId());
        node.put("tenantName", c.getTenant().getFullName());
        node.put("menuId", c.getMenu().getId());
        node.put("parentId", c.getParentId());
        node.put("commentText", c.getCommentText());
        node.put("createdAt", c.getCreatedAt());

        List<Map<String, Object>> replies = new ArrayList<>();
        for (FoodComments reply : children.getOrDefault(c.getId(), List.of())) {
            replies.add(toNode(reply, children));
        }
        node.put("replies", replies);
        return node;
    }

    private Users loadTenant(Users tenant) {
        if (tenant == null || tenant.getId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Tenant id is required");
        }
        return userRepository.findById(tenant.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Tenant not found"));
    }

    private void validateText(String text) {
        if (text == null || text.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "commentText is required");
        }
    }
}