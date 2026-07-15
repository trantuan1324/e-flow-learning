package com.rabbyte.e_flow_learning.shared.annotation;

import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;

import org.hibernate.annotations.IdGeneratorType;

import com.rabbyte.e_flow_learning.shared.generator.UuidV7Generator;

@IdGeneratorType(UuidV7Generator.class)
@Retention(RetentionPolicy.RUNTIME)
public @interface GenerateUuidV7 {
    
}
