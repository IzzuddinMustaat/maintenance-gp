
/*
 * Copyright 2012-2025 the original author or authors.
 *
 * Licensed under the Apache License, Version 2.0.
 */
package org.springframework.samples.petclinic.owner;

import java.time.LocalDate;

import org.springframework.util.StringUtils;
import org.springframework.validation.Errors;
import org.springframework.validation.Validator;

/**
 * Validator for Pet forms.
 */
public class PetValidator implements Validator {

    private static final String REQUIRED = "required";

    private static final int MAX_NAME_LENGTH = 30;

    @Override
    public void validate(Object obj, Errors errors) {

        Pet pet = (Pet) obj;

        String name = pet.getName();

        // 1. Pet name validation
        if (!StringUtils.hasText(name)) {
            errors.rejectValue("name", REQUIRED, REQUIRED);
        }
        else if (name.length() > MAX_NAME_LENGTH) {
            errors.rejectValue("name", "size",
                    "Name must be no more than 30 characters");
        }

        // 2. Pet type validation
        if (pet.isNew() && pet.getType() == null) {
            errors.rejectValue("type", REQUIRED, REQUIRED);
        }

        // 3. Pet birth date validation
        if (pet.getBirthDate() == null) {
            errors.rejectValue("birthDate", REQUIRED, REQUIRED);
        }
        else if (pet.getBirthDate().isAfter(LocalDate.now())) {
            errors.rejectValue("birthDate", "invalid",
                    "Pet birth date cannot be in the future");
        }
    }

    @Override
    public boolean supports(Class<?> clazz) {
        return Pet.class.isAssignableFrom(clazz);
    }
}
