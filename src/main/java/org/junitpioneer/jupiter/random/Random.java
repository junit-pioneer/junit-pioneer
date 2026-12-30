/*
 * Copyright 2024 the original author or authors.
 *
 * All rights reserved. This program and the accompanying materials are
 * made available under the terms of the Eclipse Public License v2.0 which
 * accompanies this distribution and is available at
 *
 * http://www.eclipse.org/legal/epl-v20.html
 */

package org.junitpioneer.jupiter.random;

import java.lang.annotation.ElementType;
import java.lang.annotation.Inherited;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import org.junit.jupiter.api.extension.ExtendWith;

/**
 * {@code @Random} is a JUnit Jupiter extension to inject randomly generated values into test parameters.
 *
 * <p>By default, the values are different in each test run.
 * They are generated from a base seed, which is published as a report entry and added to the exception of failing tests.
 * To reproduce the values, set that base seed with {@link Seed @Random.Seed} or with the configuration parameter
 * {@value #SEED_CONFIGURATION_PARAMETER}.</p>
 *
 * <p>For more details and examples, see
 * <a href="https://junit-pioneer.org/docs/random-parameters/" target="_top">the documentation on <code>Random Parameters</code></a>.</p>
 *
 * @since 3.0.0
 * @see Seed
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.PARAMETER)
@ExtendWith(RandomParameterExtension.class)
public @interface Random {

	/**
	 * Configuration parameter for the base seed of the whole test run. {@link Seed @Random.Seed} takes precedence.
	 */
	String SEED_CONFIGURATION_PARAMETER = "org.junitpioneer.jupiter.random.seed";

	/**
	 * The seed for generating the value of this parameter. It takes precedence over any base seed and is used as is:
	 * parameters with the same type and seed get the same value.
	 *
	 * <p>The default value {@code 0} means that no seed is set and it is derived from the base seed instead.</p>
	 */
	long seed() default 0L;

	/**
	 * Sets the base seed for all {@link Random @Random} parameters of a test method or test class,
	 * including its nested classes. The closest annotation is used.
	 *
	 * <p>The seed of each parameter is derived from the base seed, the test, and the position of the parameter.
	 * This means that parameters with the same type get different values, but they are the same in each test run.</p>
	 *
	 * <p>To set the base seed for constructor parameters, annotate the test class instead of a method.</p>
	 *
	 * @since 3.0.0
	 */
	@Retention(RetentionPolicy.RUNTIME)
	@Target({ ElementType.METHOD, ElementType.TYPE })
	@Inherited
	@interface Seed {

		/**
		 * The base seed.
		 */
		long value();

	}

}
