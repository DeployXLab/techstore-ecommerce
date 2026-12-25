package com.techstore.productservice.service.impl;

import com.techstore.productservice.dto.request.CategoryRequest;
import com.techstore.productservice.dto.response.CategoryResponse;
import com.techstore.productservice.entity.Category;
import com.techstore.productservice.exception.BadRequestException;
import com.techstore.productservice.exception.ConflictException;
import com.techstore.productservice.exception.ResourceNotFoundException;
import com.techstore.productservice.repository.CategoryRepository;
import com.techstore.productservice.repository.ProductRepository;
import com.techstore.productservice.service.CategoryService;
import com.techstore.productservice.service.DtoMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CategoryServiceImpl implements CategoryService {

    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;
    private final DtoMapper dtoMapper;

    @Override
    @Transactional(readOnly = true)
    public List<CategoryResponse> getActiveCategories() {
        return categoryRepository.findByActiveTrueOrderByIdAsc().stream()
                .map(c -> dtoMapper.toCategoryResponse(c, productRepository.countByCategoryIdAndActiveTrue(c.getId())))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<CategoryResponse> getAllCategories() {
        return categoryRepository.findAll().stream()
                .map(c -> dtoMapper.toCategoryResponse(c, productRepository.countByCategoryIdAndActiveTrue(c.getId())))
                .toList();
    }

    @Override
    @Transactional
    public CategoryResponse createCategory(CategoryRequest request) {
        String slug = buildSlug(request.slug(), request.name());
        if (categoryRepository.existsBySlug(slug)) {
            throw new ConflictException("Category with slug '" + slug + "' already exists.");
        }

        Category category = Category.builder()
                .name(request.name().trim())
                .slug(slug)
                .description(request.description())
                .imageUrl(request.imageUrl())
                .iconName(request.iconName())
                .active(request.active() == null || request.active())
                .build();

        Category saved = categoryRepository.save(category);
        return dtoMapper.toCategoryResponse(saved, 0);
    }

    @Override
    @Transactional
    public CategoryResponse updateCategory(Long id, CategoryRequest request) {
        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found with id: " + id));

        String newSlug = buildSlug(request.slug(), request.name());
        if (!category.getSlug().equals(newSlug) && categoryRepository.existsBySlug(newSlug)) {
            throw new ConflictException("Category with slug '" + newSlug + "' already exists.");
        }

        category.setName(request.name().trim());
        category.setSlug(newSlug);
        category.setDescription(request.description());
        category.setImageUrl(request.imageUrl());
        category.setIconName(request.iconName());
        if (request.active() != null) {
            category.setActive(request.active());
        }

        Category saved = categoryRepository.save(category);
        long count = productRepository.countByCategoryIdAndActiveTrue(saved.getId());
        return dtoMapper.toCategoryResponse(saved, count);
    }

    @Override
    @Transactional
    public void deleteCategory(Long id) {
        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found with id: " + id));

        if (!productRepository.findByCategorySlugAndActiveTrue(category.getSlug()).isEmpty()) {
            throw new BadRequestException("Cannot delete category while active products are assigned to it.");
        }
        categoryRepository.delete(category);
    }

    private String buildSlug(String slug, String name) {
        String raw = (slug != null && !slug.isBlank()) ? slug : name;
        return raw.trim().toLowerCase()
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("(^-|-$)+", "");
    }
}
