package com.wagle.wagleserver.service;

import com.wagle.wagleserver.entity.Category;
import com.wagle.wagleserver.exception.BusinessException;
import com.wagle.wagleserver.exception.ErrorCode;
import com.wagle.wagleserver.repository.CategoryRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CategoryServiceTest {

    private CategoryRepository categoryRepository;
    private CategoryService categoryService;

    @BeforeEach
    void setUp() {
        categoryRepository = mock(CategoryRepository.class);
        categoryService = new CategoryService(categoryRepository);
        when(categoryRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void 등록시_이름_공백제거() {
        assertThat(categoryService.createCategory("  게임 ").getName()).isEqualTo("게임");
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "   "})
    void 빈_이름은_CATEGORY_NAME_INVALID(String name) {
        assertError(() -> categoryService.createCategory(name), ErrorCode.CATEGORY_NAME_INVALID);
    }

    @Test
    void 이름_50자까지_허용_51자는_거부() {
        assertThat(categoryService.createCategory("a".repeat(50)).getName()).hasSize(50);
        assertError(() -> categoryService.createCategory("a".repeat(51)), ErrorCode.CATEGORY_NAME_INVALID);
    }

    @Test
    void 중복_이름은_CATEGORY_NAME_DUPLICATED() {
        when(categoryRepository.existsByName("음식")).thenReturn(true);
        assertError(() -> categoryService.createCategory("음식"), ErrorCode.CATEGORY_NAME_DUPLICATED);
    }

    @Test
    void 수정시_자기_자신은_중복이_아님_다른_항목과는_중복() {
        when(categoryRepository.findById(3L)).thenReturn(Optional.of(category(3L, "게임")));
        when(categoryRepository.existsByNameAndIdNot("게임", 3L)).thenReturn(false);
        when(categoryRepository.existsByNameAndIdNot("음식", 3L)).thenReturn(true);

        assertThat(categoryService.updateCategory(3L, "게임").getName()).isEqualTo("게임");
        assertError(() -> categoryService.updateCategory(3L, "음식"), ErrorCode.CATEGORY_NAME_DUPLICATED);
    }

    @Test
    void 사용중이면_삭제_거부() {
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category(1L, "음식")));
        when(categoryRepository.isUsedByBooth(1L)).thenReturn(true);

        assertError(() -> categoryService.deleteCategory(1L), ErrorCode.CATEGORY_IN_USE);
        verify(categoryRepository, never()).delete(any());
    }

    @Test
    void 사용하지_않으면_삭제() {
        Category category = category(3L, "게임");
        when(categoryRepository.findById(3L)).thenReturn(Optional.of(category));

        categoryService.deleteCategory(3L);

        verify(categoryRepository).delete(category);
    }

    @Test
    void 없는_id는_예외() {
        assertThatThrownBy(() -> categoryService.deleteCategory(999L)).hasMessage("카테고리를 찾을 수 없습니다.");
    }

    private void assertError(Runnable action, ErrorCode expected) {
        assertThatThrownBy(action::run)
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(expected);
    }

    private Category category(Long id, String name) {
        Category category = new Category();
        category.setId(id);
        category.setName(name);
        return category;
    }
}
