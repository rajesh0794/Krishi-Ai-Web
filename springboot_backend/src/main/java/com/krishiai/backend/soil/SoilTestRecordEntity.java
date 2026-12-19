package com.krishiai.backend.soil;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "soil_tests")
public class SoilTestRecordEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private double nitrogen;
    private double phosphorus;
    private double potassium;
    private double ph;
    private double organicCarbon;
    private double ec;
    private Instant createdAt;

    @PrePersist
    void onCreate() {
        this.createdAt = Instant.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public double getNitrogen() { return nitrogen; }
    public void setNitrogen(double nitrogen) { this.nitrogen = nitrogen; }
    public double getPhosphorus() { return phosphorus; }
    public void setPhosphorus(double phosphorus) { this.phosphorus = phosphorus; }
    public double getPotassium() { return potassium; }
    public void setPotassium(double potassium) { this.potassium = potassium; }
    public double getPh() { return ph; }
    public void setPh(double ph) { this.ph = ph; }
    public double getOrganicCarbon() { return organicCarbon; }
    public void setOrganicCarbon(double organicCarbon) { this.organicCarbon = organicCarbon; }
    public double getEc() { return ec; }
    public void setEc(double ec) { this.ec = ec; }
    public Instant getCreatedAt() { return createdAt; }
}
