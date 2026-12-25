package com.techstore.userservice.controller;

import com.techstore.userservice.dto.request.AddressRequest;
import com.techstore.userservice.dto.response.AddressResponse;
import com.techstore.userservice.security.SecurityUtils;
import com.techstore.userservice.service.AddressService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/addresses")
@RequiredArgsConstructor
public class AddressController {

    private final AddressService addressService;

    @GetMapping
    public ResponseEntity<List<AddressResponse>> getMyAddresses() {
        return ResponseEntity.ok(addressService.getUserAddresses(SecurityUtils.getCurrentUser().getId()));
    }

    @PostMapping
    public ResponseEntity<AddressResponse> createAddress(@Valid @RequestBody AddressRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(addressService.createAddress(SecurityUtils.getCurrentUser().getId(), request));
    }

    @PutMapping("/{addressId}")
    public ResponseEntity<AddressResponse> updateAddress(
            @PathVariable Long addressId,
            @Valid @RequestBody AddressRequest request
    ) {
        return ResponseEntity.ok(
                addressService.updateAddress(SecurityUtils.getCurrentUser().getId(), addressId, request)
        );
    }

    @DeleteMapping("/{addressId}")
    public ResponseEntity<Void> deleteAddress(@PathVariable Long addressId) {
        addressService.deleteAddress(SecurityUtils.getCurrentUser().getId(), addressId);
        return ResponseEntity.noContent().build();
    }
}
