/*
 * Copyright 2016-2023 the original author or authors.
 *
 * All rights reserved. This program and the accompanying materials are
 * made available under the terms of the Eclipse Public License v2.0 which
 * accompanies this distribution and is available at
 *
 * http://www.eclipse.org/legal/epl-v20.html
 */

package org.junitpioneer.jupiter;

import java.lang.annotation.ElementType;
import java.lang.annotation.Inherited;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import org.junit.jupiter.api.extension.ExtendWith;

/**
 * Disables all remaining tests in a container if one of them failed.
 *
 * <p>By default, all exceptions (including assertions, but exempting failed assumptions) will lead to
 * disabling the remaining tests when thrown by a test method. See {@link #with()} and
 * {@link #onAssertion()} to configure the exceptions that will disable tests. To include failures
 * in {@code @BeforeEach} and {@code @AfterEach} methods, see {@link #onLifecycleMethod()}.</p>
 *
 * <p>This annotation can be (meta-)present on classes that contain a nested class. In that case, a
 * failing test in the outer class will disable the nested class (if it runs later) and vice versa.</p>
 *
 * <p>This annotation can be (meta-)present on a class and/or its super types (classes or interfaces).
 * In that case, the exception types given to {@link #with()} are merged. Each of the flags
 * {@link #onAssertion()} and {@link #onLifecycleMethod()} is enabled if any annotation enables it.</p>
 *
 * <p>But if a test fails in a specific class, only other tests in the corresponding container will
 * be disabled. That means if...</p>
 *
 * <ul>
 *     <li>a class {@code SpecificTests} implements interface {@code Tests} and</li>
 *     <li>{@code Tests} is annotated with {@code @DisableIfTestFails} and</li>
 *     <li>a test in {@code SpecificTests} fails</li>
 * </ul>
 *
 * ... then, only remaining tests in {@code SpecificTests} are disabled and other implementations
 * of {@code Tests} remain unaffected, i.e. their tests are not disabled.
 *
 * @see <a href="https://junit-pioneer.org/docs/disable-if-test-fails/">Disable Tests if Others Fail</a>
 */
@Retention(RetentionPolicy.RUNTIME)
@Target({ ElementType.TYPE })
@Inherited
@ExtendWith(DisableIfTestFailsExtension.class)
public @interface DisableIfTestFails {

	/**
	 * Configure on which exceptions remaining tests are disabled (defaults to "any exception").
	 *
	 * <p>If {@code @DisableIfTestFails} is present multiple times (e.g. on multiple super types),
	 * these exceptions are collected across all annotations, meaning if any of the mentioned
	 * exceptions are thrown, the remaining tests are disabled.</p>
	 */
	Class<? extends Throwable>[] with() default {};

	/**
	 * Set to {@code false} if failed assertions should not lead to disabling remaining tests.
	 *
	 * <p>If {@code @DisableIfTestFails} is present multiple times (e.g. on multiple super types),
	 * this value is or'ed, meaning as soon as one annotation says to fail on assertion errors,
	 * that's how the container will behave.</p>
	 */
	boolean onAssertion() default true;

	/**
	 * Set to {@code true} to also disable remaining tests when a {@code @BeforeEach} or
	 * {@code @AfterEach} method fails. The same {@link #with()} and {@link #onAssertion()}
	 * settings apply, and failed assumptions are ignored.
	 */
	boolean onLifecycleMethod() default false;

}
