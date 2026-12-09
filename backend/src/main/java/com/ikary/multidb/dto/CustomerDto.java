package com.ikary.multidb.dto;

import com.ikary.multidb.entity.Customer;

public record CustomerDto(Long id, String firstName, String lastName, String email) {

    public static CustomerDto from(Customer customer) {
        return new CustomerDto(
                customer.getId(), customer.getFirstName(), customer.getLastName(), customer.getEmail());
    }
}
