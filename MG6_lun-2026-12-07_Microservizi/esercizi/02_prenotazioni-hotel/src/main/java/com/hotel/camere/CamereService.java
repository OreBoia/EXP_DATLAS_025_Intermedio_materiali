package com.hotel.camere;

import org.springframework.stereotype.Service;

// Modulo "camere": conosce le camere e il loro prezzo, nient'altro
@Service
public class CamereService {

    private final CameraRepository camere;

    public CamereService(CameraRepository camere) {
        this.camere = camere;
    }

    public Camera trova(Long id) {
        return camere.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Camera inesistente: " + id));
    }
}
