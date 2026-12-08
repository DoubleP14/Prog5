package hu.mik.pte.prog5.zh.config;

import hu.mik.pte.prog5.zh.dto.SaveCourseDTO;
import hu.mik.pte.prog5.zh.dto.SaveStudentDTO;
import hu.mik.pte.prog5.zh.entity.Course;
import hu.mik.pte.prog5.zh.entity.Student;
import org.modelmapper.ModelMapper;
import org.modelmapper.convention.MatchingStrategies;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 3. feladat: a ModelMapper vegzi az entitas <-> DTO atalakitast, kezi masolgatas helyett.
 * Beankent egyszer jon letre, a service-ek injektalva kapjak.
 */
@Configuration
public class MapperConfig {

    @Bean
    public ModelMapper modelMapper() {
        ModelMapper modelMapper = new ModelMapper();
        // Csak a pontosan azonos nevu mezoket parositja, ne talalgasson
        modelMapper.getConfiguration().setMatchingStrategy(MatchingStrategies.STRICT);

        // A mentesi DTO-k id mezojet nem masoljuk az entitasba:
        // uj elemnel az adatbazis adja, modositasnal az utvonalbol jon, es egy meglevo entitas id-je nem valtozhat
        modelMapper.typeMap(SaveCourseDTO.class, Course.class)
                .addMappings(m -> m.skip(Course::setId));
        modelMapper.typeMap(SaveStudentDTO.class, Student.class)
                .addMappings(m -> m.skip(Student::setId));
        return modelMapper;
    }
}
