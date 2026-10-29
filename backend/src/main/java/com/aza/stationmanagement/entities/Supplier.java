package com.aza.stationmanagement.entities;

import com.aza.stationmanagement.entities.enums.SupplierStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "suppliers")
@Getter
@Setter
@NoArgsConstructor
public class Supplier {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "code", nullable = false, unique = true, length = 50)
    private String code;

    @Column(name = "name")
    private String name;

    @Column(name = "company_name", nullable = false, length = 150)
    private String companyName;

    @Column(name = "contact_person")
    private String contactPerson;

    @Column(name = "phone")
    private String phone;

    @Column(name = "email")
    private String email;

    @Enumerated(EnumType.STRING)
    @Column(name = "supplier_status", nullable = false)
    private SupplierStatus supplierStatus;

    @Embedded
    private Address address;

    //relation supplier et DeliveryReceipt
    @Column(name = "tax_identifier", length = 100)
    private String taxIdentifier;
    @Column(name = "notes", length = 500)
    private String notes;
    @OneToMany(mappedBy = "supplier")
    private List<DeliveryReceipt> deliveryReceipts = new ArrayList<>();
}
