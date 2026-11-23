package com.shopflow.comune;

import org.springframework.context.annotation.Configuration;
import org.springframework.resilience.annotation.EnableResilientMethods;

// MG4 Intermedio: attiva @Retryable e @ConcurrencyLimit di Spring Framework 7 (al posto di Spring Retry)
@Configuration
@EnableResilientMethods
class ResilienzaConfig {}
