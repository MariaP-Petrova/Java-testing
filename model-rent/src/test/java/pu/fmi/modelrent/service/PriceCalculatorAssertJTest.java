package pu.fmi.modelrent.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import pu.fmi.modelrent.exception.ModelRentException;
import pu.fmi.modelrent.model.AiModel;
import pu.fmi.modelrent.model.enums.ModelSize;
import pu.fmi.modelrent.model.enums.Role;

import java.math.BigDecimal;
//import static org.assertj.core.api.Assertions;
import static org.assertj.core.api.Assertions.*;


public class PriceCalculatorAssertJTest {

    private PriceCalculator priceCalculator;
    private AiModel aiModel;

    @BeforeEach
    void setUp(){
        //Arrange
        priceCalculator = new PriceCalculator();
        aiModel = new AiModel("trakia-medium-1", ModelSize.MEDIUM,new BigDecimal("0.40"));


    }

    @Test
    void testEqualToTestThatScaleOfThePrice(){

        //Act
        BigDecimal actualvalue =
        priceCalculator.calculate(aiModel, 10_000, Role.STUDENT);

        //Assert

       assertThat(actualvalue)
               .isEqualTo("2.00")
               .isNotEqualTo("2.0")
               .isNotEqualTo("2");


           /*  .isEqualByComparingTo("2.00")
            .isEqualByComparingTo("2.0")
            .isEqualByComparingTo("2")
            .isNotNull()
            .isNotNegative()
            .isGreaterThan(new BigDecimal(1.99));*/
    }

    @Test
    void testWhenModelIsNullExceptionIsStrong(){

        //Act
        assertThatThrownBy(()->priceCalculator.calculate(null,10_000,Role.PHD))
                .isInstanceOf(ModelRentException.class)
                .hasMessage("Model is required")
                .isInstanceOf(RuntimeException.class);

    }

    @Test
    void testWhenRoleIsNullExceptionIsThrown(){
        assertThatExceptionOfType(ModelRentException.class)
                .isThrownBy(()->priceCalculator.calculate(aiModel,10_000,null))
                .withMessage("Role is required");
    }
}
