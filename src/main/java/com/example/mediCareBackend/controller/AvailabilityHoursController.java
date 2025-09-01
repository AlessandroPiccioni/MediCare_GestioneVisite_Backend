package com.example.mediCareBackend.controller;

import java.util.Collections;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.mediCareBackend.auth.TokenService;
import com.example.mediCareBackend.model.AvailabilityHours;
import com.example.mediCareBackend.model.Doctor;
import com.example.mediCareBackend.model.User;
import com.example.mediCareBackend.repository.AvailabilityHoursRepository;
import com.example.mediCareBackend.repository.DoctorRepository;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@RestController
@RequestMapping("/availabilityhours")
@Validated
@CrossOrigin("*")
public class AvailabilityHoursController {
	
    @Autowired
    private TokenService tokenService;
    
	@Autowired
	private DoctorRepository doctorRepository;
	
	@Autowired
	private AvailabilityHoursRepository availabilityHoursRepository;
	
    @PostMapping
    public ResponseEntity<Object> createAvailabilityHours(@RequestBody AvailabilityHours availabilityHours, HttpServletRequest request) {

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

        availabilityHours.setDoctor(opDoctor.get());

        availabilityHoursRepository.save(availabilityHours);

        return new ResponseEntity<>(availabilityHours, HttpStatus.CREATED);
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
