package br.com.jayme.adotapet.shelter;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ShelterService {

    private final ShelterRepository repository;

    public ShelterService(ShelterRepository repository) {
        this.repository = repository;
    }

    public Page<ShelterResponse> findAll(Pageable pageable) {
        return repository.findAll(pageable).map(ShelterResponse::from);
    }

    public ShelterResponse findById(Long id) {
        return ShelterResponse.from(getShelter(id));
    }

    @Transactional
    public ShelterResponse create(ShelterRequest request) {
        Shelter shelter = new Shelter(request.name(), request.email(), request.phone(), request.city(), request.state());
        return ShelterResponse.from(repository.save(shelter));
    }

    @Transactional
    public ShelterResponse update(Long id, ShelterRequest request) {
        Shelter shelter = getShelter(id);
        shelter.update(request.name(), request.email(), request.phone(), request.city(), request.state());
        return ShelterResponse.from(shelter);
    }

    @Transactional
    public void delete(Long id) {
        repository.delete(getShelter(id));
    }

    private Shelter getShelter(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ShelterNotFoundException(id));
    }

}
