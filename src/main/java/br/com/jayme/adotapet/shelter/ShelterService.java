package br.com.jayme.adotapet.shelter;

import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ShelterService {

    private final ShelterRepository repository;

    private static final String EMAIL_CONSTRAINT = "uk_shelter_email";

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
        return ShelterResponse.from(saveOrThrowConflict(shelter));
    }

    @Transactional
    public ShelterResponse update(Long id, ShelterRequest request) {
        Shelter shelter = getShelter(id);
        shelter.update(request.name(), request.email(), request.phone(), request.city(), request.state());
        return ShelterResponse.from(saveOrThrowConflict(shelter));
    }

    @Transactional
    public void delete(Long id) {
        repository.delete(getShelter(id));
    }

    private Shelter getShelter(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ShelterNotFoundException(id));
    }

    private Shelter saveOrThrowConflict(Shelter shelter) {
        try {
            return repository.saveAndFlush(shelter);
        } catch (DataIntegrityViolationException ex) {
            if (isDuplicatedEmail(ex)) {
                throw new ShelterEmailAlreadyExistsException(ex);
            }
            throw ex;
        }
    }

    private boolean isDuplicatedEmail(DataIntegrityViolationException ex) {
        return ex.getCause() instanceof ConstraintViolationException violation && EMAIL_CONSTRAINT.equalsIgnoreCase(violation.getConstraintName());
    }

}
