package com.demo.service;

import com.demo.entity.Address;

import java.util.List;

public interface AddressService {

    List<Address> list(Long userId);

    void save(Long userId, Address address);

    void update(Long userId, Address address);

    void remove(Long userId, Long id);

    void setDefault(Long userId, Long id);
}
