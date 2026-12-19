package com.krishiai.backend.shop;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ShopProductRepository extends JpaRepository<ShopProductEntity, Long> {
}
