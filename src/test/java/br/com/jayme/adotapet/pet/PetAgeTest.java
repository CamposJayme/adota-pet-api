package br.com.jayme.adotapet.pet;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class PetAgeTest {

    @Test
    void shouldCalculateYearsAndMonths() {
        PetAge age = PetAge.between(LocalDate.of(2024, 3, 10), LocalDate.of(2026, 12, 24));

        assertThat(age).isEqualTo(new PetAge(2, 9));
    }

    @Test
    void shouldNotCountIncompleteMonth() {
        PetAge age = PetAge.between(LocalDate.of(2024, 3, 25), LocalDate.of(2026, 12, 24));

        assertThat(age).isEqualTo(new PetAge(2, 8));
    }

    @Test
    void shouldReturnNullWhenBirthDateIsUnknown() {
        assertThat(PetAge.between(null, LocalDate.of(2026, 12, 24))).isNull();
    }
}
