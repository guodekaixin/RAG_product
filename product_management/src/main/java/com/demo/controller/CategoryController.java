package com.demo.controller;

import com.demo.common.Result;
import com.demo.entity.Category;
import com.demo.service.CategoryService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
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

    /**
     * 分类树：一级分类 + 其下二级分类（parentId/children 结构）。
     */
    @GetMapping("/tree")
    public Result<List<Category>> tree() {
        List<Category> all = categoryService.list(null, null);
        Map<Long, List<Category>> byParent = new HashMap<>();
        for (Category c : all) {
            Long pid = c.getParentId() == null ? 0L : c.getParentId();
            byParent.computeIfAbsent(pid, k -> new ArrayList<>()).add(c);
        }
        List<Category> roots = new ArrayList<>();
        for (Category c : all) {
            Long pid = c.getParentId() == null ? 0L : c.getParentId();
            if (pid == 0L) {
                c.setChildren(byParent.getOrDefault(c.getId(), new ArrayList<>()));
                roots.add(c);
            }
        }
        Comparator<Category> bySort = Comparator.comparingInt(c -> c.getSort() == null ? 0 : c.getSort());
        roots.sort(bySort);
        for (Category r : roots) {
            r.getChildren().sort(bySort);
        }
        return Result.success(roots);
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