package com.techstore.userservice.service;

import com.techstore.userservice.dto.response.AddressResponse;
import com.techstore.userservice.dto.response.UserResponse;
import com.techstore.userservice.entity.Address;
import com.techstore.userservice.entity.RoleName;
import com.techstore.userservice.entity.User;
import org.springframework.stereotype.Component;

/**
 * Converts user-service entities to API response DTOs.
 * Trimmed from the monolith's DtoMapper: product, cart and order
 * mappings belong to their own services now.
 */
@Component
public class DtoMapper {

    public UserResponse toUserResponse(User user) {
        String role = user.getRoles().stream()
                .anyMatch(r -> r.getName() == RoleName.ROLE_ADMIN)
                ? "ADMIN"
                : "CUSTOMER";
        return new UserResponse(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getPhone(),
                role,
                user.getCreatedAt()
        );
    }

    public AddressResponse toAddressResponse(Address address) {
        return new AddressResponse(
                address.getId(),
                address.getLabel(),
                address.getRecipientName(),
                address.getPhone(),
                address.getStreetAddress(),
                address.getCity(),
                address.getPostalCode(),
                address.isDefaultAddress(),
                address.getCreatedAt()
        );
    }
}
