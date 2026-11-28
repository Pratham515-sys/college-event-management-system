package com.college.events.service;

import com.college.events.dto.Dtos.CategoryRequest;
import com.college.events.exception.BusinessException;
import com.college.events.exception.ResourceNotFoundException;
import com.college.events.model.Category;
import com.college.events.repository.CategoryRepository;
import com.college.events.repository.EventRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CategoryService {

    private final CategoryRepository categoryRepository;
    private final EventRepository eventRepository;

    public CategoryService(CategoryRepository categoryRepository, EventRepository eventRepository) {
        this.categoryRepository = categoryRepository;
        this.eventRepository = eventRepository;
    }

    public Category create(CategoryRequest request) {
        String name = request.getName().trim();
        if (categoryRepository.existsByName(name))
            throw new BusinessException("Category already exists: " + name);
        return categoryRepository.save(Category.builder()
                .name(name)
                .description(request.getDescription())
                .build());
    }

    public List<Category> getAll() {
        return categoryRepository.findAll();
    }

    public Category getById(Long id) {
        return categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found: " + id));
    }

    public Category update(Long id, CategoryRequest request) {
        Category category = getById(id);
        String name = request.getName().trim();
        categoryRepository.findByName(name)
                .filter(other -> !other.getId().equals(id))
                .ifPresent(other -> {
                    throw new BusinessException("Category already exists: " + name);
                });
        category.setName(name);
        category.setDescription(request.getDescription());
        return categoryRepository.save(category);
    }

    public void delete(Long id) {
        Category category = getById(id);
        if (eventRepository.countByCategoryId(id) > 0)
            throw new BusinessException("Cannot delete category \"" + category.getName()
                    + "\" because it still has events");
        categoryRepository.delete(category);
    }
}
