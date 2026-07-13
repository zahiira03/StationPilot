package com.aza.stationmanagement.entities;

import com.aza.stationmanagement.entities.enums.SupplierStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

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

    @Column(name = "code")
    private String code;

    @Column(name = "name")
    private String name;

    @Column(name = "company_name")
    private String companyName;

    @Column(name = "contact_person")
    private String contactPerson;

    @Column(name = "phone")
    private String phone;

    @Column(name = "email")
    private String email;

    @Enumerated(EnumType.STRING)
    @Column(name = "supplier_status")
    private SupplierStatus supplierStatus;

    @Embedded
    private Address address;

    //relation supplier et DeliveryReceipt
    @OneToMany(mappedBy = "supplier",cascade = CascadeType.ALL, orphanRemoval = true)
    private List<DeliveryReceipt> deliveryReceipts;
}
