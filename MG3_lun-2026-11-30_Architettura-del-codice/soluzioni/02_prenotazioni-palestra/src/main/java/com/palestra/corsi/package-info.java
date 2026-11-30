// corsi può dipendere solo dall'API di abbonamenti
@ApplicationModule(allowedDependencies = "abbonamenti")
package com.palestra.corsi;

import org.springframework.modulith.ApplicationModule;
