package com.example.mediCareBackend.controller;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.example.mediCareBackend.auth.TokenService;
import com.example.mediCareBackend.model.Doctor;
import com.example.mediCareBackend.model.MedicalOffice;
import com.example.mediCareBackend.model.User;
import com.example.mediCareBackend.repository.DoctorRepository;
import com.example.mediCareBackend.repository.MedicalOfficeRepository;
import com.example.mediCareBackend.repository.UserRepository;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/doctor")
@Validated
@CrossOrigin("*")
public class DoctorController {
	
	@Autowired
	private DoctorRepository doctorRepository;
	
	@Autowired
	private UserRepository userRepository;
	
	@Autowired
	private MedicalOfficeRepository medicalOfficeRepository;
	
    @Autowired
    private TokenService tokenService;
    
    /**
     * Endpoint per la registrazione dell'utente al sito
     * 
     * @param utente		Utente da registrare
     * @param request		Oggetto HttpServletRequest che contiene informazioni della richietsa
     * @param response		Oggetto HttpServletResponse che contiene informazioni della risposta 
     * @return ritorna la risposta dell'endpint composta da httpstatus e dal nuovo oggetto User
     */ 
    @PostMapping("/{codiceFiscale}/{nomeSpecializzazione}")
    public ResponseEntity<?> createUtenteDoctor(
            @RequestBody User user,
            @PathVariable String codiceFiscale,
            @PathVariable String nomeSpecializzazione) {

        System.out.println("Sei entrato nel endpoint per creare il nuovo dottore");

        try {
            // Controllare se lo studio medico esista
            Optional<MedicalOffice> opMedicalOffice = medicalOfficeRepository.findByCodiceFiscale(codiceFiscale);
            if (!opMedicalOffice.isPresent()) {
                return ResponseEntity.badRequest().body("Lo studio medico non esiste nel database");
            }

            // Controllare se l'utente esiste già
            Optional<User> existingUser = userRepository.findByEmail(user.getEmail());
            if (existingUser.isPresent()) {
                return ResponseEntity.badRequest().body("L'utente con questa email esiste già");
            }

            // Creare il nuovo user
            user.setRuolo(User.Ruolo.Medico);
            userRepository.save(user);
            System.out.println("Creazione User medico: " + user);

            // Recuperare l'user salvato
            Optional<User> opSaveUser = userRepository.findByEmail(user.getEmail());
            if (!opSaveUser.isPresent()) {
                return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                                     .body("Errore durante il recupero dell'utente appena salvato");
            }

            // Creare il nuovo dottore
            Doctor doctor = new Doctor();
            doctor.setUser(opSaveUser.get());
            doctor.setMedicalOffice(opMedicalOffice.get());

            // Trim della specializzazione per evitare spazi o newline
            doctor.setSpecializzazione(Doctor.Specializzazioni.valueOf(nomeSpecializzazione.trim()));

            // Salviamo il dottore nel database
            doctorRepository.save(doctor);

            // Verifica che il dottore sia stato salvato correttamente
            Optional<Doctor> opSaveDoctor = doctorRepository.findByUserId(opSaveUser.get().getId());
            if (!opSaveDoctor.isPresent()) {
                return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                                     .body("Il dottore non è stato salvato correttamente");
            }

            System.out.println("Il dottore è stato salvato correttamente");
            return ResponseEntity.status(HttpStatus.CREATED).body(opSaveDoctor.get());

        } catch (IllegalArgumentException ex) {
            // Questo cattura errori su valueOf (enum non trovato)
            return ResponseEntity.badRequest().body("Specializzazione non valida: " + nomeSpecializzazione);
        } catch (Exception ex) {
            ex.printStackTrace();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                                 .body("Errore interno: " + ex.getMessage());
        }
    }

    
    @GetMapping("/specializzazioni")
    public ResponseEntity<List<String>> getAllSpecializzazioni() {
        // Convertiamo l'enum in una lista di stringhe
        List<String> specializzazioni = Arrays.stream(Doctor.Specializzazioni.values())
                                              .map(Enum::name) // prendo il nome (es. "Cardiologia")
                                              .collect(Collectors.toList());

        return ResponseEntity.ok(specializzazioni);
    }

    /**
     * fa l'uploaddell'immagine per il prodotto
     * @param id
     * @param file
     * @param request
     * @param response
     * @return Object
     */
    @PostMapping("/image")
    public Object uploadImage(@RequestParam("file") MultipartFile file, HttpServletRequest request, HttpServletResponse response) {
        try {
        	
        	//Controllo del file
        	if(file.isEmpty()) {
        		response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                return Collections.singletonMap("message", "Nessun file caricato");
        	}
            if (file.getSize() > Doctor.Max_file_size) {
                response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                return Collections.singletonMap("message", "Il file è troppo grande. La dimensione massima consentita è " + Doctor.Max_file_size + " byte.");
            }
            //Controlla i mime
            if (!Doctor.Content_Types.contains(file.getContentType())) {
                response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                return Collections.singletonMap("message", "Tipo di file non supportato. I tipi supportati sono: " + String.join(", ", Doctor.Content_Types));
            }
             	
        	//Oggetto Optional che rappresenta l'utente che ha fatto la richiesta
        	Optional<User> authUser = getAuthenticatedUser(request);
        	//Controlla se ha i permessi
        	if (!authUser.isPresent() && !authUser.get().getRuolo().name().equals("Medico")) {
                response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                return Collections.singletonMap("message", "Autenticazione richiesta");
            }
        	Optional<Doctor> OpDoctor = doctorRepository.findByUserId(authUser.get().getId());
        	if(!OpDoctor.isPresent()) {
                response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                return Collections.singletonMap("message", "Richiesta non valida");
        	}
        	Doctor doctor = OpDoctor.get();
        	doctor.setNomeFile(file.getOriginalFilename());
        	doctor.setData(file.getBytes());
        	Doctor savedDoctor = doctorRepository.save(doctor);
            // Restituisce una ResponseEntity con lo stato HTTP 201 (Created) e l'immagine salvata
            return new ResponseEntity<>(savedDoctor, HttpStatus.CREATED);
        } catch (IOException e) {
            // In caso di errore durante la lettura dei dati del file, restituisce lo stato HTTP 500 (Internal Server Error)
            return new ResponseEntity<>(HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }
    

    @GetMapping("/image")
    public ResponseEntity<?> getImage(HttpServletRequest request) {
        try {
            // Controllo presenza del token nell'intestazione Authorization
            String authHeader = request.getHeader("Authorization");
            if (authHeader == null || authHeader.isEmpty()) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(Collections.singletonMap("message", "Autenticazione richiesta."));
            }

            // Recupero dell'utente autenticato
            Optional<User> authUser = getAuthenticatedUser(request);
            if (!authUser.isPresent()) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(Collections.singletonMap("message", "Utente non autenticato."));
            }

            // Verifica del ruolo dell'utente
            if (!"Medico".equals(authUser.get().getRuolo().name())) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body(Collections.singletonMap("message", "Accesso negato: ruolo non autorizzato."));
            }

            // Recupero del medico associato all'utente
            Optional<Doctor> opDoctor = doctorRepository.findByUserId(authUser.get().getId());
            if (!opDoctor.isPresent()) {
                return ResponseEntity.status(HttpStatus.NO_CONTENT)
                        .body(Collections.singletonMap("message", "Nessun medico associato trovato."));
            }

            // Recupero immagine del medico
            Doctor doctor = opDoctor.get();
            if (doctor.getNomeFile() == null || doctor.getData() == null) {
                return ResponseEntity.status(HttpStatus.NO_CONTENT)
                        .body(Collections.singletonMap("message", "Nessuna immagine disponibile per il medico."));
            }

            // Creazione della risposta con informazioni aggiuntive
            Map<String, Object> doctorInfo = new HashMap<>();
            doctorInfo.put("fileName", doctor.getNomeFile());
            doctorInfo.put("doctorName", String.format("%s %s", doctor.getUser().getNome(), doctor.getUser().getCognome()));
            doctorInfo.put("fileSize", doctor.getData().length + " byte");

            // Converti i dati del file in Base64 per la serializzazione
            String base64FileData = Base64.getEncoder().encodeToString(doctor.getData());
            doctorInfo.put("fileData", base64FileData);

            return ResponseEntity.ok(doctorInfo);

        } catch (Exception e) {
            // Log dell'errore
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Collections.singletonMap("message", "Errore interno del server: " + e.getMessage()));
        }
    }




    
    @GetMapping("/top/{id1}/{id2}/{id3}")
    public ResponseEntity<?> getTopDoctor(@PathVariable Long id1, @PathVariable Long id2, @PathVariable Long id3, HttpServletRequest request, HttpServletResponse response) {
        try {
            List<Doctor> doctors = new ArrayList<>();
            Long[] top = {id1, id2, id3};

            // Recupera i medici in base agli ID
            for (int i = 0; i < 3; i++) {
                Optional<Doctor> opDoctor = doctorRepository.findByUserId(top[i]);

                if (opDoctor.isPresent() && opDoctor.get().getNomeFile() != null) {
                    doctors.add(opDoctor.get());
                }
            }

            // Se nessun medico valido è stato trovato
            if (doctors.isEmpty()) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body("Nessun medico trovato o file mancante.");
            }

            // Raggruppa tutte le risposte
            List<Map<String, Object>> responseList = new ArrayList<>();
            for (Doctor doctor : doctors) {
                Map<String, Object> doctorInfo = new HashMap<>();
                doctorInfo.put("fileName", doctor.getNomeFile());
                doctorInfo.put("doctorName", String.format("%s %s", doctor.getUser().getNome(), doctor.getUser().getCognome()));

                // Converti i dati del file in Base64 per la serializzazione
                String base64FileData = Base64.getEncoder().encodeToString(doctor.getData());
                doctorInfo.put("fileData", base64FileData);

                responseList.add(doctorInfo);
            }

            return ResponseEntity.ok(responseList);

        } catch (Exception e) {
            e.printStackTrace();  // Log dell'errore
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Si è verificato un errore durante il recupero dei dati.");
        }
    }

	/**
	 * ottiene tutte le immagini
	 * @return List<ResponseEntity<byte[]>>
	 */
	@GetMapping("/image/all")
	public List<ResponseEntity<byte[]>> getAllImages() {
	    List<ResponseEntity<byte[]>> responses = new ArrayList<>();
	    for (Doctor doctor : doctorRepository.findAll()) {
	        if (doctor.getNomeFile() != null) {
	            ResponseEntity<byte[]> response = ResponseEntity.ok()
	            	.header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + doctor.getNomeFile() + "\"")
	                .body(doctor.getData());
	            responses.add(response);  
	        } else {
	            ResponseEntity<byte[]> response = ResponseEntity.status(HttpStatus.NOT_FOUND).body(null);
	            responses.add(response);  
	        }
	    }
	    return responses;
	}
	
    /**
     * elimina un immagine dato un id
     * @param id
     * @param request
     * @param response
     * @return Object
     */
    @DeleteMapping("/image")
    public Object deleteImage(HttpServletRequest request, HttpServletResponse response) {
    	Optional<User> authUser = getAuthenticatedUser(request);
    	//Controlla se ha i permessi
    	if (!authUser.isPresent()) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            return Collections.singletonMap("message", "Autenticazione richiesta");
        }
    	Optional<Doctor> OpDoctor = doctorRepository.findByUserId(authUser.get().getId());
        if(!OpDoctor.isPresent()) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            return Collections.singletonMap("message", "Richiesta non valida");
        }
        Doctor doctor = OpDoctor.get();
        doctor.setNomeFile(null);
        doctor.setData(null);
        Doctor deleteDoctor = doctorRepository.save(doctor);
        
        //Ritorna la risposta dell'endpoint
        return new ResponseEntity<>(deleteDoctor, HttpStatus.OK);
        
    }
    
    @GetMapping("/{id}")
    public ResponseEntity<?> getDoctorById(@PathVariable Long id, HttpServletRequest request, HttpServletResponse response) {
        try {
            Optional<Doctor> opDoctor = doctorRepository.findById(id);
            
            if (!opDoctor.isPresent()) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body("Nessun medico trovato o file mancante.");
            }

            return ResponseEntity.ok(opDoctor.get());

        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Si è verificato un errore durante il recupero dei dati.");
        }
    }

    
    
    /**
     * Metodo di utilità per estrarre il token di autenticazione dall'header "Authorization".
     * Il token viene inviato nel formato "Bearer <token>".
     *
     * @param request Oggetto HttpServletRequest contenente gli header della richiesta.
     * @return L'oggetto User associato al token, oppure Optional.empty() se il token non è presente o non valido.
     */
    private Optional<User> getAuthenticatedUser(HttpServletRequest request) {
        // Legge l'header "Authorization"
        String authHeader = request.getHeader("Authorization");
        if (authHeader != null && !authHeader.isEmpty()) {
            String token;
            // Se il token è inviato come "Bearer <token>", lo estrae
            if (authHeader.startsWith("Bearer ")) {
                token = authHeader.substring(7);
            } else {
                token = authHeader;
            }
            // Usa il TokenService per ottenere l'utente associato al token
            return tokenService.getAuthUser(token);
        }
        // Se non c'è header "Authorization", restituisce Optional.empty()
        System.out.println("Se non c'è header \"Authorization\", restituisce Optional.empty()");
        return Optional.empty();
    }

}
