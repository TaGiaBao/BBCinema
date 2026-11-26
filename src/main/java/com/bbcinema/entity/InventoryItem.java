package com.bbcinema.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "inventory_items")
@Getter
@Setter
@NoArgsConstructor
public class InventoryItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 100)
    private String name;

    public static final java.util.List<String> UNITS =
            java.util.List.of("kg", "g", "lít", "chai", "lon", "gói", "cái", "ly", "hộp", "thùng", "bình");

    @Column(nullable = false, length = 20)
    private String unit;

    @Column(nullable = false)
    private boolean active = true;

    public InventoryItem(String name, String unit) {
        this.name = name;
        this.unit = unit;
    }
}
