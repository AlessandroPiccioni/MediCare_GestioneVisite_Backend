package com.example.mediCareBackend.model;

import java.util.Arrays;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonBackReference;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonManagedReference;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Lob;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

@Entity
public class Doctor {
	
	public static enum Specializzazioni {Cardiologia, Dermatologia, Neurologia};
	
	public static final long Max_file_size= 100000;
	public static List<String> Content_Types = Arrays.asList(
    "image/svg+xml", 
    "image/png", 
    "image/jpeg", 
    "image/jpe", 
    "image/jpg", 
    "application/pdf"
	);
	
	//Chaive Primaria
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY) 
	Long id;
	
	//Relazione onetoone con la tabella Doctor
	//Un utente puo essere solo un medico
	//un medico puo essere soltanto un utente
	@OneToOne
	@JoinColumn(name = "user_id")
	@JsonIgnore
	private User user;
    
    @OneToMany(mappedBy = "doctor")
    @JsonIgnore
    private List<Reservation> reservations;
    
    @OneToMany(mappedBy = "doctor")
    @JsonIgnore
    private List<AvailabilityHours> availabilityHours;
    
	//Crea uan relazione con la tabella MedicalOffice
	//Un dottore puo essere parte di un solo studio medico
	//Uno studio medico puo avere piu dottori
	@ManyToOne
	@JoinColumn(name = "medical_office_id")
	private MedicalOffice medicalOffice;
	
	private String nomeFile;
	
	@Lob
	private byte [] data;
	
	private String residenza;
	
	private String descrizione;
	
	 @NotNull(message = "Specializzazione è obbligatorio")
	private Specializzazioni specializzazione;
	
	//Costruttore di defualt
	public Doctor () {
	}
	
	//getters e setters
	
	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public User getUser() {
		return user;
	}

	public void setUser(User user) {
		this.user = user;
	}

	public MedicalOffice getMedicalOffice() {
		return medicalOffice;
	}

	public void setMedicalOffice(MedicalOffice medicalOffice) {
		this.medicalOffice = medicalOffice;
	}

	public String getNomeFile() {
		return nomeFile;
	}

	public void setNomeFile(String nomeFile) {
		this.nomeFile = nomeFile;
	}

	public byte[] getData() {
		return data;
	}

	public void setData(byte[] data) {
		this.data = data;
	}

	public String getResidenza() {
		return residenza;
	}

	public void setResidenza(String residenza) {
		this.residenza = residenza;
	}

	public String getDescrizione() {
		return descrizione;
	}

	public void setDescrizione(String descrizione) {
		this.descrizione = descrizione;
	}

	public List<Reservation> getReservations() {
		return reservations;
	}

	public void setReservations(List<Reservation> reservations) {
		this.reservations = reservations;
	}

	public List<AvailabilityHours> getAvailabilityHours() {
		return availabilityHours;
	}

	public void setAvailabilityHours(List<AvailabilityHours> availabilityHours) {
		this.availabilityHours = availabilityHours;
	}

	public Specializzazioni getSpecializzazione() {
		return specializzazione;
	}

	public void setSpecializzazione(Specializzazioni specializzazione) {
		this.specializzazione = specializzazione;
	}
	
	
	
	
	
	
	

}
