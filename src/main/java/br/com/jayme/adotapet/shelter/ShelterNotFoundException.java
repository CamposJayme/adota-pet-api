package br.com.jayme.adotapet.shelter;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.NOT_FOUND)
public class ShelterNotFoundException extends RuntimeException {
    public ShelterNotFoundException(Long id) {
        super("Abrigo não encontrado: " + id);
    }
}
