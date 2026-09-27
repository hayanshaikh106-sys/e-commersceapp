package com.hayan.ecommerseapp.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "addresses")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Address {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long userId; // which logged-in user this address belongs to

    @Column(nullable = false)
    private String fullName; // recipient name — may differ from the account holder's name

    @Column(nullable = false)
    private String street;

    @Column(nullable = false)
    private String city;

    @Column(nullable = false)
    private String state;

    @Column(nullable = false)
    private String postalCode;

    @Column(nullable = false)
    private String country;

    @Column(nullable = false)
    private String phone; // needed for delivery contact, separate from account email

    @Column(nullable = false)
    @Builder.Default
    private boolean isDefault = false; // only one address per user should have this true at a time — enforced in AddressService, not by a DB constraint (a boolean can't express "unique per user" the way our Review constraint did)
}