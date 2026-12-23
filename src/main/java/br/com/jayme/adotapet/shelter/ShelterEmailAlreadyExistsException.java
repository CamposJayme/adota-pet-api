package br.com.jayme.adotapet.shelter;

import br.com.jayme.adotapet.common.ConflictException;

public class ShelterEmailAlreadyExistsException extends ConflictException {

    public ShelterEmailAlreadyExistsException(Throwable cause) {
        super("Já existe um abrigo com este e-mail.", cause);
    }

}
