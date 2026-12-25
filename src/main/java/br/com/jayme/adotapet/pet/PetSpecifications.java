package br.com.jayme.adotapet.pet;

import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.StringUtils;

final class PetSpecifications {

    private PetSpecifications() {
    }

    static Specification<Pet> matching(PetFilter filter) {
        return Specification.allOf(
                hasSpecies(filter.species()),
                hasStatus(filter.status()),
                hasShelterId(filter.shelterId()),
                hasCity(filter.city()),
                hasState(filter.state())
        );
    }

    private static Specification<Pet> hasSpecies(Species species) {
        if (species == null) {
            return Specification.unrestricted();
        }
        return (root, query, builder) -> builder.equal(root.get("species"), species);
    }

    private static Specification<Pet> hasStatus(PetStatus status) {
        if (status == null) {
            return Specification.unrestricted();
        }
        return (root, query, builder) -> builder.equal(root.get("status"), status);
    }

    private static Specification<Pet> hasShelterId(Long shelterId) {
        if (shelterId == null) {
            return Specification.unrestricted();
        }
        return (root, query, builder) -> builder.equal(root.get("shelter").get("id"), shelterId);
    }

    private static Specification<Pet> hasCity(String city) {
        if (!StringUtils.hasText(city)) {
            return Specification.unrestricted();
        }
        return (root, query, builder) -> builder.equal(root.get("shelter").get("city"), city);
    }

    private static Specification<Pet> hasState(String state) {
        if (!StringUtils.hasText(state)) {
            return Specification.unrestricted();
        }
        return (root, query, builder) -> builder.equal(root.get("shelter").get("state"), state);
    }
}
