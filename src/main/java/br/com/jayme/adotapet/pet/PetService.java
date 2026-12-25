package br.com.jayme.adotapet.pet;

import br.com.jayme.adotapet.shelter.Shelter;
import br.com.jayme.adotapet.shelter.ShelterNotFoundException;
import br.com.jayme.adotapet.shelter.ShelterRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class PetService {

    private final PetRepository petRepository;
    private final ShelterRepository shelterRepository;

    public PetService(PetRepository petRepository, ShelterRepository shelterRepository) {
        this.petRepository = petRepository;
        this.shelterRepository = shelterRepository;
    }

    public Page<PetResponse> findAll(PetFilter filter, Pageable pageable) {
        return petRepository.findAll(PetSpecifications.matching(filter), pageable).map(PetResponse::from);
    }

    public PetResponse findById(Long id) {
        return PetResponse.from(getPet(id));
    }

    @Transactional
    public PetResponse create(PetCreateRequest request) {
        Shelter shelter = shelterRepository.findById(request.shelterId())
                .orElseThrow(() -> new ShelterNotFoundException(request.shelterId()));
        Pet pet = new Pet(request.name(), request.species(), request.birthDate(), request.description(), shelter);
        return PetResponse.from(petRepository.save(pet));
    }

    @Transactional
    public PetResponse update(Long id, PetUpdateRequest request) {
        Pet pet = getPet(id);
        pet.update(request.name(), request.species(), request.birthDate(), request.description());
        return PetResponse.from(pet);
    }

    @Transactional
    public void delete(Long id) {
        petRepository.delete(getPet(id));
    }

    private Pet getPet(Long id) {
        return petRepository.findById(id)
                .orElseThrow(() -> new PetNotFoundException(id));
    }

}
