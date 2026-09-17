package com.hayan.ecommerseapp.service;

import com.hayan.ecommerseapp.entity.Category;
import com.hayan.ecommerseapp.repository.CategoryRepository;
import com.hayan.ecommerseapp.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CategoryService {

    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;

    public Category createCategory(String name) {
        if (categoryRepository.existsByName(name)) {
            throw new IllegalArgumentException("Category already exists");
        }
        Category category = Category.builder().name(name).build();
        return categoryRepository.save(category);
    }

    public List<Category> getAllCategories() {
        return categoryRepository.findAll();
    }

    public Category getCategoryById(Long id) {
        return categoryRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Category not found"));
    }

    public Category updateCategory(Long id, String newName) {
        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Category not found"));

        if (categoryRepository.existsByName(newName) && !category.getName().equals(newName)) {
            throw new IllegalArgumentException("Another category already has this name");
        }

        category.setName(newName);
        return categoryRepository.save(category);
    }

    public void deleteCategory(Long id) {
        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Category not found"));

        long productCount = productRepository.countByCategoryId(id);
        if (productCount > 0) {
            throw new IllegalArgumentException(
                    "Cannot delete this category because " + productCount +
                            " product(s) are still assigned to it. Please reassign or delete those products first."
            );
        }

        categoryRepository.delete(category);
    }
}