package com.hayan.ecommerseapp.controller;

import com.hayan.ecommerseapp.dto.AddressRequest;
import com.hayan.ecommerseapp.entity.Address;
import com.hayan.ecommerseapp.entity.User;
import com.hayan.ecommerseapp.service.AddressService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/addresses")
@RequiredArgsConstructor
public class AddressController {

    private final AddressService addressService;

    @PostMapping
    public ResponseEntity<Address> createAddress(@Valid @RequestBody AddressRequest request) {
        return ResponseEntity.ok(addressService.createAddress(requireUserId(), request));
    }

    private Long getCurrentUserId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();

        if (auth != null && auth.isAuthenticated() && auth.getPrincipal() instanceof User user) {
            return user.getId();
        }

        return null;
    }

    @GetMapping
    public ResponseEntity<List<Address>> getMyAddresses() {
        return ResponseEntity.ok(addressService.getMyAddresses(requireUserId()));
    }

    @PutMapping("/{addressId}")
    public ResponseEntity<Address> updateAddress(@PathVariable Long addressId, @Valid @RequestBody AddressRequest request) {
        return ResponseEntity.ok(addressService.updateAddress(requireUserId(), addressId, request));
    }

    @DeleteMapping("/{addressId}")
    public ResponseEntity<Void> deleteAddress(@PathVariable Long addressId) {
        addressService.deleteAddress(requireUserId(), addressId);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{addressId}/default")
    public ResponseEntity<Address> setDefaultAddress(@PathVariable Long addressId) {
        return ResponseEntity.ok(addressService.setDefaultAddress(requireUserId(), addressId));
    }

    // Refactor your existing getCurrentUserId() into this, reused across all 5 endpoints now
    private Long requireUserId() {
        Long userId = getCurrentUserId();
        if (userId == null) {
            throw new IllegalArgumentException("You must be logged in to do this");
        }
        return userId;
    }
}