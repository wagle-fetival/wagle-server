package com.wagle.wagleserver.controller;

import com.wagle.wagleserver.dto.CategoryRequest;
import com.wagle.wagleserver.entity.Category;
import com.wagle.wagleserver.service.AdminGuard;
import com.wagle.wagleserver.service.CategoryService;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.ResponseEntity;

import java.util.List;

@RestController
@RequestMapping("/api/category")
public class CategoryController {

    private final CategoryService categoryService;
    private final AdminGuard adminGuard;

    public CategoryController(CategoryService categoryService, AdminGuard adminGuard) {
        this.categoryService = categoryService;
        this.adminGuard = adminGuard;
    }

    @GetMapping
    public ResponseEntity<List<Category>> getAllCategories() {
        return ResponseEntity.ok(categoryService.getAllCategories());
    }

    /** 카테고리 등록 (관리자) */
    @PostMapping
    public ResponseEntity<Category> createCategory(@RequestBody CategoryRequest request, HttpSession session) {
        adminGuard.requireAdmin(session);
        return ResponseEntity.status(HttpStatus.CREATED).body(categoryService.createCategory(request.name()));
    }

    /** 카테고리 이름 수정 (관리자) */
    @PatchMapping("/{categoryId}")
    public ResponseEntity<Category> updateCategory(@PathVariable Long categoryId,
                                                   @RequestBody CategoryRequest request,
                                                   HttpSession session) {
        adminGuard.requireAdmin(session);
        return ResponseEntity.ok(categoryService.updateCategory(categoryId, request.name()));
    }

    /** 카테고리 삭제 (관리자). 사용 중이면 409 */
    @DeleteMapping("/{categoryId}")
    public ResponseEntity<String> deleteCategory(@PathVariable Long categoryId, HttpSession session) {
        adminGuard.requireAdmin(session);
        categoryService.deleteCategory(categoryId);
        return ResponseEntity.ok("카테고리가 삭제되었습니다.");
    }

}