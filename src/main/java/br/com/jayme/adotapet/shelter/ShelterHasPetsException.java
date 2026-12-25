package br.com.jayme.adotapet.shelter;

import br.com.jayme.adotapet.common.ConflictException;

public class ShelterHasPetsException extends ConflictException {

    public ShelterHasPetsException(Throwable cause) {
        super("Não é possível excluir um abrigo que possui pets.", cause);
    }

}
