package br.com.jayme.adotapet.shelter;

import br.com.jayme.adotapet.common.ResourceNotFoundException;

public class ShelterNotFoundException extends ResourceNotFoundException {
    public ShelterNotFoundException(Long id) {
        super("Abrigo não encontrado: " + id);
    }
}
