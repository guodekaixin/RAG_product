package com.demo.controller;

import com.demo.common.Result;
import com.demo.entity.Category;
import com.demo.service.CategoryService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;
/**
 * 分类控制器
 */
@RestController
@RequestMapping("/categories")
public class CategoryController {

    private final CategoryService categoryService;

    public CategoryController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    @GetMapping
    public Result<List<Category>> getCategories(
            @RequestParam(required = false) String name,
            @RequestParam(required = false) Integer status) {
        return Result.success(categoryService.list(name, status));
    }

    @GetMapping("/{id}")
    public Result<Category> getCategoryById(@PathVariable long id) {
        return Result.success(categoryService.getById(id));
    }

    @PostMapping
    public Result<String> addCategory(@Valid @RequestBody Category category) {
        categoryService.save(category);
        return Result.success("新增分类成功");
    }

    @PutMapping("/{id}")
    public Result<String> updateCategory(@PathVariable long id, @Valid @RequestBody Category category) {
        category.setId(id);
        categoryService.updateById(category);
        return Result.success("修改分类成功");
    }

    @DeleteMapping("/{id}")
    public Result<String> deleteCategory(@PathVariable long id) {
        categoryService.removeById(id);
        return Result.success("删除分类成功");
    }
}