package com.fintrack.category;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/categories")
public class CategoryController {

    private final CategoryRepository categories;

    public CategoryController(CategoryRepository categories) {
        this.categories = categories;
    }

    /** Default categories, optionally only those of one type. */
    @GetMapping
    public List<CategoryResponse> list(@RequestParam(required = false) TransactionType type) {
        List<Category> result = type == null
            ? categories.findAllByOrderByIdAsc()
            : categories.findByTypeOrderByIdAsc(type);
        return result.stream().map(CategoryResponse::from).toList();
    }
}
