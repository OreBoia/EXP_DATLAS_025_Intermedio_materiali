package com.shopflow.inventory;

import org.springframework.context.annotation.Configuration;
import org.springframework.resilience.annotation.EnableResilientMethods;

@Configuration
@EnableResilientMethods                                  // attiva @Retryable
class ResilienzaConfig {}
