package com.aza.stationmanagement.entities;

import com.aza.stationmanagement.entities.enums.DeliveryStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.List;

@Entity
@Table(name = "delivery_receipts")
@Getter
@Setter
@NoArgsConstructor
public class DeliveryReceipt {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "code")
    private String code;

    @Column(name = "delivery_date")
    private LocalDateTime deliveryDate;

    @Column(name = "supplier_Delivery_Note")
    private String supplierDeliveryNote;

    @Column(name = "truck_Plate_Number")
    private String truckPlateNumber;

    @Enumerated(EnumType.STRING)
    @Column(name = "delivery_status")
    private DeliveryStatus deliveryStatus;

    // relation "deliveredBy"
    @ManyToOne
    @JoinColumn(name = "supplier_id", nullable = false)
    private Supplier supplier;

    @OneToMany(mappedBy = "deliveryReceipt",cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ReceptionDetail> receptionDetails;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "grade_id", nullable = false)
    private Grade grade;


    public void  addreceptionDetail(ReceptionDetail receptionDetail){
        receptionDetails.add(receptionDetail);
        receptionDetail.setDeliveryReceipt(this);

    }
}
