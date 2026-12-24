package br.com.jayme.adotapet.pet;

import java.time.LocalDate;
import java.time.Period;

public record PetAge(int years, int months) {

    public static PetAge between(LocalDate birthDate, LocalDate today) {
        if (birthDate == null) {
            return null;
        }
        Period period = Period.between(birthDate, today);
        return new PetAge(period.getYears(), period.getMonths());
    }

}
