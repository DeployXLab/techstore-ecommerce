package com.techstore.userservice.service.impl;

import com.techstore.userservice.dto.request.AddressRequest;
import com.techstore.userservice.dto.response.AddressResponse;
import com.techstore.userservice.entity.Address;
import com.techstore.userservice.entity.User;
import com.techstore.userservice.exception.ResourceNotFoundException;
import com.techstore.userservice.repository.AddressRepository;
import com.techstore.userservice.repository.UserRepository;
import com.techstore.userservice.service.AddressService;
import com.techstore.userservice.service.DtoMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AddressServiceImpl implements AddressService {

    private final AddressRepository addressRepository;
    private final UserRepository userRepository;
    private final DtoMapper dtoMapper;

    @Override
    @Transactional(readOnly = true)
    public List<AddressResponse> getUserAddresses(Long userId) {
        return addressRepository.findByUserIdOrderByDefaultAddressDescCreatedAtDesc(userId)
                .stream()
                .map(dtoMapper::toAddressResponse)
                .toList();
    }

    @Override
    @Transactional
    public AddressResponse createAddress(Long userId, AddressRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found."));

        if (request.defaultAddress()) {
            clearDefaultAddress(userId);
        }

        Address address = Address.builder()
                .user(user)
                .label(request.label().trim())
                .recipientName(request.recipientName().trim())
                .phone(request.phone().trim())
                .streetAddress(request.streetAddress().trim())
                .city(request.city().trim())
                .postalCode(request.postalCode().trim())
                .defaultAddress(request.defaultAddress())
                .build();

        return dtoMapper.toAddressResponse(addressRepository.save(address));
    }

    @Override
    @Transactional
    public AddressResponse updateAddress(Long userId, Long addressId, AddressRequest request) {
        Address address = addressRepository.findByIdAndUserId(addressId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Address not found."));

        if (request.defaultAddress()) {
            clearDefaultAddress(userId);
        }

        address.setLabel(request.label().trim());
        address.setRecipientName(request.recipientName().trim());
        address.setPhone(request.phone().trim());
        address.setStreetAddress(request.streetAddress().trim());
        address.setCity(request.city().trim());
        address.setPostalCode(request.postalCode().trim());
        address.setDefaultAddress(request.defaultAddress());

        return dtoMapper.toAddressResponse(addressRepository.save(address));
    }

    @Override
    @Transactional
    public void deleteAddress(Long userId, Long addressId) {
        Address address = addressRepository.findByIdAndUserId(addressId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Address not found."));
        addressRepository.delete(address);
    }

    private void clearDefaultAddress(Long userId) {
        List<Address> existing = addressRepository.findByUserIdOrderByDefaultAddressDescCreatedAtDesc(userId);
        for (Address addr : existing) {
            if (addr.isDefaultAddress()) {
                addr.setDefaultAddress(false);
                addressRepository.save(addr);
            }
        }
    }
}
