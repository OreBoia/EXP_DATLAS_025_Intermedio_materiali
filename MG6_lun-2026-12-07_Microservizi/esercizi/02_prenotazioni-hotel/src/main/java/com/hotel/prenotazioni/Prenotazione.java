package com.hotel.prenotazioni;

import com.hotel.camere.Camera;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

@Entity
@Table(name = "prenotazioni")
public class Prenotazione {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Chiave esterna verso la tabella "camere": il legame che l'esercizio dovrà gestire
    @ManyToOne(optional = false)
    @JoinColumn(name = "camera_id")
    private Camera camera;

    private String cliente;
    private LocalDate arrivo;
    private LocalDate partenza;
    private int totale;

    protected Prenotazione() {
    }

    public Prenotazione(Camera camera, String cliente, LocalDate arrivo, LocalDate partenza) {
        this.camera = camera;
        this.cliente = cliente;
        this.arrivo = arrivo;
        this.partenza = partenza;
        this.totale = (int) (ChronoUnit.DAYS.between(arrivo, partenza) * camera.getPrezzoNotte());
    }

    public Long getId() {
        return id;
    }

    public Camera getCamera() {
        return camera;
    }

    public String getCliente() {
        return cliente;
    }

    public LocalDate getArrivo() {
        return arrivo;
    }

    public LocalDate getPartenza() {
        return partenza;
    }

    public int getTotale() {
        return totale;
    }
}
