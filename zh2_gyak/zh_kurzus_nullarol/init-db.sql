-- Create database if not exists (safe for volume-based init)
CREATE DATABASE course_db
    OWNER course_manager
    ENCODING 'UTF8';

\connect course_db;

-- Create tables
CREATE TABLE IF NOT EXISTS student (
                                       id SERIAL PRIMARY KEY,
                                       name VARCHAR(255) NOT NULL,
                                       email VARCHAR(255) UNIQUE NOT NULL
);

CREATE TABLE IF NOT EXISTS course (
                                      id SERIAL PRIMARY KEY,
                                      name VARCHAR(255) NOT NULL,
                                      archived boolean NOT NULL DEFAULT false
);

CREATE TABLE course_student (
                               student_id SERIAL NOT NULL,
                               course_id SERIAL NOT NULL,
                               PRIMARY KEY (student_id,
                                            course_id),
                               CONSTRAINT FK_STUDENT FOREIGN KEY (student_id) REFERENCES student(ID),
                               CONSTRAINT FK_COURSE FOREIGN KEY (course_id) REFERENCES course(ID)
);

-- Demo data
INSERT INTO student (name, email) VALUES ('Teszt Teodor', 'test.teodor@mik.pte.demo.hu');
INSERT INTO student (name, email) VALUES ('Teszt Teobald', 'test.teobald@mik.pte.demo.hu');
INSERT INTO student (name, email) VALUES ('Teszt Tamerlán', 'test.tamerlan@mik.pte.demo.hu');
INSERT INTO student (name, email) VALUES ('Teszt Talabér', 'test.talaber@mik.pte.demo.hu');
INSERT INTO student (name, email) VALUES ('Teszt Tibériusz', 'test.tiberiusz@mik.pte.demo.hu');

INSERT INTO course (name, archived) VALUES ('Munkavédelmi ismeretek', false);
INSERT INTO course (name, archived) VALUES ('Vállalkozói alapismeretek', false);
INSERT INTO course (name, archived) VALUES ('Vállalkozói alapismeretek - régi', true);


