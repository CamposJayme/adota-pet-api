package br.com.jayme.adotapet.pet;

import br.com.jayme.adotapet.common.ResourceNotFoundException;

public class PetNotFoundException extends ResourceNotFoundException {
    public PetNotFoundException(Long id) {
        super("Pet não encontrado: " + id);
    }
}
