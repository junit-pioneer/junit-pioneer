/*
 * Copyright 2024 the original author or authors.
 *
 * All rights reserved. This program and the accompanying materials are
 * made available under the terms of the Eclipse Public License v2.0 which
 * accompanies this distribution and is available at
 *
 * http://www.eclipse.org/legal/epl-v20.html
 */

package org.junitpioneer.internal;

import static java.lang.String.format;
import static java.util.stream.Collectors.toUnmodifiableList;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.lang.reflect.Parameter;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.extension.ParameterResolutionException;

/**
 * Utility class for finding the instance fields of a class and the corresponding field to a constructor parameter.
 */
public final class FieldFinder {

	private FieldFinder() {
	}

	public static Field getMatchingField(Class<?> clazz, Parameter parameter, int constructorIndex) {
		String paramName = parameter.getName();
		Class<?> paramType = parameter.getType();
		List<Field> fields = findInstanceFields(clazz);

		return findFieldByName(fields, paramName)
				.or(() -> findFieldByType(fields, paramType))
				.or(() -> findFieldByIndex(fields, paramType, constructorIndex))
				.orElseThrow(() -> new ParameterResolutionException(
					format("Could not find matching field for constructor parameter %s when trying to instantiate %s",
						parameter, clazz)));
	}

	/**
	 * Returns all fields that are declared by the class, except for static and synthetic (compiler-generated) ones.
	 * Those are not part of the state of an object, so they don't have corresponding constructor parameters or setters.
	 */
	public static List<Field> findInstanceFields(Class<?> clazz) {
		return Arrays
				.stream(clazz.getDeclaredFields())
				.filter(field -> !Modifier.isStatic(field.getModifiers()) && !field.isSynthetic())
				.collect(toUnmodifiableList());
	}

	/**
	 * Parameter names are only available at runtime if the class was compiled with {@code -parameters}, so if there are
	 * multiple fields with the same type, the position is the only information left. This assumes that the constructor
	 * parameters are in the same order as the fields and that {@link Class#getDeclaredFields()} returns the fields in
	 * declaration order. The latter is not guaranteed by the specification but common JVMs behave this way.
	 */
	private static Optional<Field> findFieldByIndex(List<Field> fields, Class<?> paramType, int constructorIndex) {
		if (constructorIndex < fields.size()) {
			Field candidate = fields.get(constructorIndex);
			if (candidate.getType().equals(paramType)) {
				return Optional.of(candidate);
			}
		}
		return Optional.empty();
	}

	private static Optional<Field> findFieldByType(List<Field> fields, Class<?> paramType) {
		List<Field> candidates = fields
				.stream()
				.filter(field -> field.getType().equals(paramType))
				.collect(toUnmodifiableList());
		return candidates.size() == 1 ? Optional.of(candidates.get(0)) : Optional.empty();
	}

	private static Optional<Field> findFieldByName(List<Field> fields, String paramName) {
		return fields.stream().filter(field -> field.getName().equals(paramName)).findFirst();
	}

}
