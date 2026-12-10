package com.demo.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.demo.common.ResultCode;
import com.demo.entity.Address;
import com.demo.exception.BusinessException;
import com.demo.mapper.AddressMapper;
import com.demo.service.AddressService;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class AddressServiceImpl implements AddressService {

    private final AddressMapper addressMapper;

    public AddressServiceImpl(AddressMapper addressMapper) {
        this.addressMapper = addressMapper;
    }

    @Override
    public List<Address> list(Long userId) {
        return addressMapper.selectList(new LambdaQueryWrapper<Address>()
                .eq(Address::getUserId, userId)
                .eq(Address::getDeleted, 0)
                .orderByDesc(Address::getIsDefault)
                .orderByDesc(Address::getUpdateTime));
    }

    @Override
    public void save(Long userId, Address address) {
        address.setId(null);
        address.setUserId(userId);
        address.setDeleted(0);
        if (address.getIsDefault() == null) {
            address.setIsDefault(0);
        }
        if (address.getIsDefault() == 1) {
            clearDefault(userId);
        }
        address.setCreateTime(LocalDateTime.now());
        address.setUpdateTime(LocalDateTime.now());
        addressMapper.insert(address);
    }

    @Override
    public void update(Long userId, Address address) {
        Address existing = requireOwned(userId, address.getId());
        address.setUserId(userId);
        address.setDeleted(0);
        if (address.getIsDefault() != null && address.getIsDefault() == 1) {
            clearDefault(userId);
        }
        address.setUpdateTime(LocalDateTime.now());
        addressMapper.updateById(address);
    }

    @Override
    public void remove(Long userId, Long id) {
        requireOwned(userId, id);
        Address a = new Address();
        a.setId(id);
        a.setDeleted(1);
        addressMapper.updateById(a);
    }

    @Override
    public void setDefault(Long userId, Long id) {
        requireOwned(userId, id);
        clearDefault(userId);
        addressMapper.update(null, new UpdateWrapper<Address>()
                .eq("id", id).eq("user_id", userId).set("is_default", 1));
    }

    private void clearDefault(Long userId) {
        addressMapper.update(null, new UpdateWrapper<Address>()
                .eq("user_id", userId).set("is_default", 0));
    }

    private Address requireOwned(Long userId, Long id) {
        Address a = addressMapper.selectById(id);
        if (a == null || !userId.equals(a.getUserId()) || Integer.valueOf(1).equals(a.getDeleted())) {
            throw new BusinessException(ResultCode.NOT_FOUND, "地址不存在");
        }
        return a;
    }
}
