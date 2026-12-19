CREATE TABLE shelter (
      id BIGINT IDENTITY(1,1) NOT NULL,
      name NVARCHAR(120) NOT NULL,
      email NVARCHAR(254) NOT NULL,
      phone NVARCHAR(20) NOT NULL,
      city NVARCHAR(100) NOT NULL,
      state NVARCHAR(2) NOT NULL,
      status NVARCHAR(20) NOT NULL,
      created_at DATETIMEOFFSET NOT NULL,

      CONSTRAINT pk_shelter PRIMARY KEY (id),
      CONSTRAINT uk_shelter_email UNIQUE (email),
      CONSTRAINT ck_shelter_status CHECK(status IN ('PENDING', 'APPROVED'))
);
