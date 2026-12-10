package com.shopflow.inventory;

import org.springframework.data.jpa.repository.JpaRepository;

interface ArticoloJpaRepository extends JpaRepository<ArticoloEntity, String> {}
