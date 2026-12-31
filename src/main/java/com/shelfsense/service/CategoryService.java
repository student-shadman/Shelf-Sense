package com.shelfsense.service;

import static com.shelfsense.util.Rules.*;

import com.shelfsense.entity.Category;
import com.shelfsense.repository.CategoryRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CategoryService {
    private final CategoryRepository category;

    public CategoryService(CategoryRepository category) {
        this.category = category;
    }

    @Transactional
    public Category save(Long id, String name, String description) {
        String label = required(name);
        require(
                category.findByNameIgnoreCase(label).filter(c -> !c.id.equals(id)).isEmpty(),
                "Category already exists.");
        var c = id == null ? new Category(label, clean(description)) : found(category.findById(id));
        c.name = label;
        c.description = clean(description);
        return category.save(c);
    }
}
