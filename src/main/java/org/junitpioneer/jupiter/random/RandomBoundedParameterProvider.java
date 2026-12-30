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

import static java.lang.String.format;
import static org.junit.platform.commons.support.AnnotationSupport.findAnnotation;
import static org.junit.platform.commons.support.AnnotationSupport.findRepeatableAnnotations;

import java.lang.annotation.Annotation;
import java.lang.reflect.Field;
import java.lang.reflect.Parameter;
import java.util.Optional;
import java.util.function.BinaryOperator;
import java.util.function.Function;

import org.junit.jupiter.api.extension.ParameterResolutionException;
import org.junitpioneer.internal.PioneerPreconditions;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Negative;
import jakarta.validation.constraints.NegativeOrZero;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

public abstract class RandomBoundedParameterProvider<T> extends RandomParameterProvider {

	private final Long defaultMinValue;
	private final Long defaultMaxValue;
	private final Long typeMinValue;
	private final Long typeMaxValue;

	/**
	 * Use this if the default range contains all values that the type supports.
	 *
	 * @param defaultMinValue the smallest value if there are no constraints (inclusive)
	 * @param defaultMaxValue the largest value if there are no constraints (inclusive)
	 */
	public RandomBoundedParameterProvider(Long defaultMinValue, Long defaultMaxValue) {
		this(defaultMinValue, defaultMaxValue, defaultMinValue, defaultMaxValue);
	}

	/**
	 * Use this if constraints can allow values outside of the default range.
	 *
	 * @param defaultMinValue the smallest value if there are no constraints (inclusive)
	 * @param defaultMaxValue the largest value if there are no constraints (inclusive)
	 * @param typeMinValue the smallest value that the type supports (inclusive)
	 * @param typeMaxValue the largest value that the type supports (inclusive)
	 */
	public RandomBoundedParameterProvider(Long defaultMinValue, Long defaultMaxValue, Long typeMinValue,
			Long typeMaxValue) {
		this.defaultMinValue = defaultMinValue;
		this.defaultMaxValue = defaultMaxValue;
		this.typeMinValue = typeMinValue;
		this.typeMaxValue = typeMaxValue;
	}

	@Override
	public Object provideRandomParameter(Parameter parameter, Field field) {
		var min = defaultMinValue;
		var max = defaultMaxValue;
		var excludeZero = false;
		if (IS_JAKARTA_VALIDATION_PRESENT) {
			var minLimit = findStrictestLimit(parameter, field, Min.class, Min::value, Math::max);
			var maxLimit = findStrictestLimit(parameter, field, Max.class, Max::value, Math::min);
			min = Math.max(minLimit.orElse(defaultMinValue), typeMinValue);
			max = Math.min(maxLimit.orElse(defaultMaxValue), typeMaxValue);
			// a single limit can be outside of the default range, but the type might still have matching values
			if (minLimit.isEmpty() && max < min) {
				min = typeMinValue;
			}
			if (maxLimit.isEmpty() && max < min) {
				max = typeMaxValue;
			}
			var positive = findAnnotation(parameter, Positive.class).or(() -> findAnnotation(field, Positive.class));
			var positiveOrZero = findAnnotation(parameter, PositiveOrZero.class)
					.or(() -> findAnnotation(field, PositiveOrZero.class));
			var negative = findAnnotation(parameter, Negative.class).or(() -> findAnnotation(field, Negative.class));
			var negativeOrZero = findAnnotation(parameter, NegativeOrZero.class)
					.or(() -> findAnnotation(field, NegativeOrZero.class));
			PioneerPreconditions.isAtMostOnePresent(positive, positiveOrZero, negative, negativeOrZero);
			// whole numbers exclude zero with the limits, fractional numbers have to do it after generating the number
			excludeZero = isFractional() && (positive.isPresent() || negative.isPresent());
			if (positive.isPresent() && min <= 0) {
				min = isFractional() ? 0L : 1L;
			}
			if (positiveOrZero.isPresent() && min < 0) {
				min = 0L;
			}
			if (negative.isPresent() && max >= 0) {
				max = isFractional() ? 0L : -1L;
			}
			if (negativeOrZero.isPresent() && max > 0) {
				max = 0L;
			}
			// has to be the last step because all constraints can change the range
			if (max < min || (excludeZero && min == 0 && max == 0)) {
				throw new ParameterResolutionException(format(
					"Invalid range between @Max and @Min: no value can be at least %d and at most %d. "
							+ "Note that @Positive, @PositiveOrZero, @Negative, and @NegativeOrZero also limit the range.",
					min, max));
			}

		}
		T number = provideRandomNumber(min, max);
		while (excludeZero && ((Number) number).doubleValue() == 0) {
			number = provideRandomNumber(min, max);
		}
		return number;
	}

	/**
	 * Annotations on the parameter take precedence over annotations on the field.
	 */
	private static <A extends Annotation> Optional<Long> findStrictestLimit(Parameter parameter, Field field,
			Class<A> annotationType, Function<A, Long> value, BinaryOperator<Long> stricter) {
		return findRepeatableAnnotations(parameter, annotationType)
				.stream()
				.map(value)
				.reduce(stricter)
				.or(() -> findRepeatableAnnotations(field, annotationType).stream().map(value).reduce(stricter));
	}

	/**
	 * Whether the generated numbers can have a fractional part. If so, {@code T} has to be a {@link Number}.
	 */
	protected boolean isFractional() {
		return false;
	}

	/**
	 * Creates a random number in the given range.
	 *
	 * @param min the smallest allowed value (inclusive)
	 * @param max the largest allowed value (inclusive)
	 * @return a random number between {@code min} and {@code max}
	 */
	public abstract T provideRandomNumber(Long min, Long max);

}
