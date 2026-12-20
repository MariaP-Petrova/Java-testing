package pu.fmi.modelrent.repository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import pu.fmi.modelrent.model.AiModel;

import java.util.List;

import static org.assertj.core.api.Assertions.*;

public class ModelRepositoryAssertJTest {

    private ModelRepository modelRepository;

    @BeforeEach
    void setUp(){
        modelRepository = new ModelRepository();
    }

    @Test
    void testFindAllReturnAllModelIsWithAssertJ(){
        //Arrange + Act
        List<AiModel> models = modelRepository.findAll();

        assertThat(models)
                .hasSize(4)
                .isNotNull()
                .isNotEmpty()
                /*.extracting(AiModel ->AiModel.getName())*/
                ;
    }
}
