CREATE TABLE pet (
    id BIGINT IDENTITY(1,1) NOT NULL,
    name NVARCHAR(80) NOT NULL,
    species NVARCHAR(20) NOT NULL,
    status NVARCHAR(20) NOT NULL,
    birth_date DATE NULL,
    description NVARCHAR(1000) NULL,
    shelter_id BIGINT NOT NULL,
    created_at DATETIMEOFFSET NOT NULL,

    CONSTRAINT pk_pet PRIMARY KEY (id),
    CONSTRAINT fk_pet_shelter FOREIGN KEY (shelter_id) REFERENCES shelter (id),
    CONSTRAINT ck_pet_species CHECK (species IN ('DOG', 'CAT')),
    CONSTRAINT ck_pet_status CHECK (status IN ('AVAILABLE', 'IN_PROCESS', 'ADOPTED'))
);

CREATE INDEX ix_pet_shelter_id ON pet (shelter_id);
