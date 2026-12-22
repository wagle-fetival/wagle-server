package com.wagle.wagleserver.service;

import com.wagle.wagleserver.entity.Category;
import com.wagle.wagleserver.exception.BusinessException;
import com.wagle.wagleserver.exception.ErrorCode;
import com.wagle.wagleserver.repository.CategoryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class CategoryService {

    private static final int NAME_MAX_LENGTH = 50;

    private final CategoryRepository categoryRepository;

    public CategoryService(CategoryRepository categoryRepository) {
        this.categoryRepository = categoryRepository;
    }

    /** 카테고리 등록 (관리자). 이름은 앞뒤 공백 제거, 1~50자, 중복 불가 */
    @Transactional
    public Category createCategory(String name) {
        String validName = validateName(name);
        if (categoryRepository.existsByName(validName)) {
            throw new BusinessException(ErrorCode.CATEGORY_NAME_DUPLICATED);
        }
        Category category = new Category();
        category.setName(validName);
        return categoryRepository.save(category);
    }

    public List<Category> getAllCategories() {
        return categoryRepository.findAll();
    }

    public Optional<Category> getCategory(Long categoryId) {
        return categoryRepository.findById(categoryId);
    }

    /** 카테고리 이름 수정 (관리자) */
    @Transactional
    public Category updateCategory(Long categoryId, String name) {
        Category category = find(categoryId);
        String validName = validateName(name);
        if (categoryRepository.existsByNameAndIdNot(validName, categoryId)) {
            throw new BusinessException(ErrorCode.CATEGORY_NAME_DUPLICATED);
        }
        category.setName(validName);
        return categoryRepository.save(category);
    }

    /** 카테고리 삭제 (관리자). 삭제되지 않은 부스가 사용 중이면 CATEGORY_IN_USE */
    @Transactional
    public void deleteCategory(Long categoryId) {
        Category category = find(categoryId);
        if (categoryRepository.isUsedByBooth(categoryId)) {
            throw new BusinessException(ErrorCode.CATEGORY_IN_USE);
        }
        categoryRepository.delete(category);
    }

    private Category find(Long categoryId) {
        return categoryRepository.findById(categoryId)
                .orElseThrow(() -> new RuntimeException("카테고리를 찾을 수 없습니다."));
    }

    private String validateName(String name) {
        String trimmed = name == null ? "" : name.trim();
        if (trimmed.isEmpty() || trimmed.length() > NAME_MAX_LENGTH) {
            throw new BusinessException(ErrorCode.CATEGORY_NAME_INVALID);
        }
        return trimmed;
    }
}
