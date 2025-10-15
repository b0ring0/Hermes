package org.zhb.test.validation;

import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import org.zhb.test.anno.State;

public class StateValidation implements ConstraintValidator<State,String>{

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context){
        //提供校验规则
        if(value.equals("已发布") || value.equals("草稿")){
            return true;
        }
        return  false;
    }
}

