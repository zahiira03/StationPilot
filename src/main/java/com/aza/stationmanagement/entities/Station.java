package com.aza.stationmanagement.entities;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Entity
@Table(name = "stations")
@Getter
@Setter
@NoArgsConstructor
public class Station {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "code")
    private String code;

    @Column(name = "name")
    private String name;

    @Embedded
    private Address address;

    @OneToMany(mappedBy = "station",cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Tank> tanks;

    @OneToMany(mappedBy = "station",cascade = CascadeType.ALL, orphanRemoval = true)
    private List<AppUser> appUsers;

    @OneToMany(mappedBy = "station",cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Pump> pumps;




}
