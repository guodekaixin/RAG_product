package com.demo.service;

import com.demo.entity.Category;
import java.util.List;

public interface CategoryService {

    List<Category> list(String name, Integer status);

    Category getById(long id);

    void save(Category category);

    void updateById(Category category);

    void removeById(long id);
}