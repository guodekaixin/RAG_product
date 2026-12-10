package com.demo.controller;

import com.demo.common.Result;
import com.demo.entity.Address;
import com.demo.service.AddressService;
import com.demo.utils.UserContext;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/address")
public class AddressController {

    private final AddressService addressService;

    public AddressController(AddressService addressService) {
        this.addressService = addressService;
    }

    @GetMapping("/list")
    public Result<List<Address>> list() {
        return Result.success(addressService.list(UserContext.getUserId()));
    }

    @PostMapping
    public Result<String> add(@RequestBody Address address) {
        addressService.save(UserContext.getUserId(), address);
        return Result.success("新增地址成功");
    }

    @PutMapping("/{id}")
    public Result<String> update(@PathVariable Long id, @RequestBody Address address) {
        address.setId(id);
        addressService.update(UserContext.getUserId(), address);
        return Result.success("修改地址成功");
    }

    @DeleteMapping("/{id}")
    public Result<String> remove(@PathVariable Long id) {
        addressService.remove(UserContext.getUserId(), id);
        return Result.success("删除地址成功");
    }

    @PutMapping("/{id}/default")
    public Result<String> setDefault(@PathVariable Long id) {
        addressService.setDefault(UserContext.getUserId(), id);
        return Result.success("已设为默认地址");
    }
}
