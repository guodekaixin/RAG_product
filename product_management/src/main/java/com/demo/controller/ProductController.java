package com.demo.controller;
import com.demo.common.Result;
import com.demo.entity.Product;
import com.demo.vo.ProductVO;
import jakarta.validation.Valid;
import com.demo.service.ProductService;
import com.demo.utils.UserContext;
import org.springframework.web.bind.annotation.*;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
/**
 * 商品控制器
 */

//下面的注解表示这个类是一个控制器,其实是两类注解,@Controller和@RestController.
//其中@ResponseBody表示将返回的数据转为json格式
@RestController
public class ProductController {
    private final ProductService productService;
    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    // 查询商品列表,支持按照名称和状态等进行筛选
    @GetMapping("/products")
    public Result<Page<ProductVO>> getProducts(
            @RequestParam(defaultValue = "1") long pageNum,
            @RequestParam(defaultValue = "5") long pageSize,
            @RequestParam(required = false) String name,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) Long categoryId) {
        return Result.success(productService.list(pageNum, pageSize, name, status, categoryId));    }

    // 我的商品（卖家侧）
    @GetMapping("/products/my/page")
    public Result<Page<ProductVO>> myProducts(
            @RequestParam(defaultValue = "1") long pageNum,
            @RequestParam(defaultValue = "5") long pageSize,
            @RequestParam(required = false) String name,
            @RequestParam(required = false) Integer status) {
        return Result.success(productService.listMine(pageNum, pageSize, name, status, UserContext.getUserId()));
    }

    // 上架/下架（卖家或管理员）
    @PutMapping("/products/{id}/status")
    public Result<String> setStatus(@PathVariable long id, @RequestParam Integer status) {
        productService.setStatus(id, status);
        return Result.success("状态已更新");
    }

    // 热门商品（按浏览量）
    @GetMapping("/products/hot")
    public Result<java.util.List<ProductVO>> hot(@RequestParam(defaultValue = "6") int limit) {
        return Result.success(productService.listHot(limit));
    }
    // 查询单个商品
    @GetMapping("/products/{id}")
    public Result<ProductVO> getProductById(@PathVariable long id) {
        return Result.success(productService.getDetailById(id));
    }
    //新增商品
    @PostMapping("/products")
    public Result<String> addProduct(@Valid @RequestBody Product product) {
        productService.save(product);
        return Result.success("新增商品成功");
    }
    //删除商品
    @DeleteMapping("/products/{id}")
    public Result<String> deleteProduct(@PathVariable long id) {
        productService.removeById(id);
        return Result.success("删除商品成功");
    }
    //修改商品
    @PutMapping("/products/{id}")
    public Result<String> updataProduct(@PathVariable long id, @Valid @RequestBody Product product) {
        product.setId(id);
        productService.updateById(product);
        return Result.success("修改商品成功");
    }
}
