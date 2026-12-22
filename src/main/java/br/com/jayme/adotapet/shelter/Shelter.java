package br.com.jayme.adotapet.shelter;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "shelter")
public class Shelter {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String email;

    @Column(nullable = false)
    private String phone;

    @Column(nullable = false)
    private String city;

    @Column(nullable = false)
    private String state;

    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    private ShelterStatus status;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    protected Shelter() { }

    public Shelter(String name, String email, String phone, String city, String state) {
        this.name = name;
        this.email = email;
        this.phone  = phone;
        this.city = city;
        this.state = state;
        this.status = ShelterStatus.PENDING;
        this.createdAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    public String getPhone() {
        return phone;
    }

    public String getCity() {
        return city;
    }

    public String getState() {
        return state;
    }

    public ShelterStatus getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    @Override
    public boolean equals(Object o) {
        if (!(o instanceof Shelter shelter)) return false;
        return id != null && id.equals(shelter.getId());
    }

    @Override
    public int hashCode() {
        return Shelter.class.hashCode();
    }

    public void update(String name, String email, String phone, String city, String state) {
        this.name = name;
        this.email = email;
        this.phone = phone;
        this.city = city;
        this.state = state;
    }
}
