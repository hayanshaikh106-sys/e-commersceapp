package com.hayan.ecommerseapp.service;

import com.hayan.ecommerseapp.dto.AddressRequest;
import com.hayan.ecommerseapp.entity.Address;
import com.hayan.ecommerseapp.repository.AddressRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.util.List;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AddressService {

    private final AddressRepository addressRepository;

    public Address createAddress(Long userId, AddressRequest request) {

        Address address = Address.builder()
                .userId(userId) // comes from the authenticated request, never from client input
                .fullName(request.fullName())
                .street(request.street())
                .city(request.city())
                .state(request.state())
                .postalCode(request.postalCode())
                .country(request.country())
                .phone(request.phone())
                .build();

        return addressRepository.save(address);
    }

    public List<Address> getMyAddresses(Long userId) {
        return addressRepository.findByUserId(userId);
    }

    public Address updateAddress(Long userId, Long addressId, AddressRequest request) {

        Address address = addressRepository.findById(addressId)
                .orElseThrow(() -> new IllegalArgumentException("Address not found"));

        // Ownership check — same pattern as cart items, orders, reviews
        if (!address.getUserId().equals(userId)) {
            throw new IllegalArgumentException("This address does not belong to you");
        }

        address.setFullName(request.fullName());
        address.setStreet(request.street());
        address.setCity(request.city());
        address.setState(request.state());
        address.setPostalCode(request.postalCode());
        address.setCountry(request.country());
        address.setPhone(request.phone());

        return addressRepository.save(address);
    }

    public void deleteAddress(Long userId, Long addressId) {

        Address address = addressRepository.findById(addressId)
                .orElseThrow(() -> new IllegalArgumentException("Address not found"));

        if (!address.getUserId().equals(userId)) {
            throw new IllegalArgumentException("This address does not belong to you");
        }

        addressRepository.delete(address);
    }

    @Transactional // multiple rows change together — must succeed or fail as one unit
    public Address setDefaultAddress(Long userId, Long addressId) {

        Address newDefault = addressRepository.findById(addressId)
                .orElseThrow(() -> new IllegalArgumentException("Address not found"));

        if (!newDefault.getUserId().equals(userId)) {
            throw new IllegalArgumentException("This address does not belong to you");
        }

        // Un-default every other address this user has, so only one stays true
        List<Address> userAddresses = addressRepository.findByUserId(userId);
        for (Address addr : userAddresses) {
            if (addr.isDefault() && !addr.getId().equals(addressId)) {
                addr.setDefault(false);
                addressRepository.save(addr);
            }
        }

        newDefault.setDefault(true);
        return addressRepository.save(newDefault);
    }
}